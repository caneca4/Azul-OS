#!/bin/bash
# Teste no emulador Android 13: instala os APKs, provisiona via adb (dpm set-device-owner)
# e tira os prints pedidos. Roda dentro do android-emulator-runner (GitHub Actions).
set -x
S=${PRINTS:-prints}
mkdir -p $S
L=io.github.caneca4.azulos
Y=io.github.caneca4.ygara

print() { sleep "${2:-3}"; adb exec-out screencap -p > "$S/$1.png"; }
atividade() { adb shell dumpsys activity activities | grep -m3 -E "mResumedActivity|topResumedActivity|ResumedActivity"; }
# toca no elemento com a descrição (content-desc) ou o texto dado, achado pelo uiautomator
tocar() {
	adb shell uiautomator dump /sdcard/ui.xml >/dev/null
	adb shell cat /sdcard/ui.xml > ui.xml
	B=$(python3 - "$1" <<'PY'
import re, sys
xml = open("ui.xml", encoding="utf-8").read()
for no in re.finditer(r'<node [^>]*>', xml):
    n = no.group(0)
    alvo = sys.argv[1].lower()  # o Android 8.x escreve os botões dos diálogos em maiúsculas
    if f'content-desc="{alvo}"' in n.lower() or f'text="{alvo}"' in n.lower():
        x1, y1, x2, y2 = map(int, re.search(r'bounds="\[(\d+),(\d+)\]\[(\d+),(\d+)\]"', n).groups())
        print((x1 + x2) // 2, (y1 + y2) // 2)
        break
PY
)
	echo "tocar '$1' em: $B"
	[ -n "$B" ] && adb shell input tap $B
}

adb wait-for-device
adb shell 'while [ "$(getprop sys.boot_completed)" != 1 ]; do sleep 2; done'
adb shell settings put global window_animation_scale 0
adb shell settings put global transition_animation_scale 0
adb shell settings put global animator_duration_scale 0
adb shell settings put system screen_off_timeout 1800000
adb shell svc power stayon true
adb shell input keyevent KEYCODE_WAKEUP
adb shell wm dismiss-keyguard

# tela 1080x1920 a 480 dpi no teste do Android 8.1
if [ -n "$DENSIDADE" ]; then
	adb shell wm size 1080x1920
	adb shell wm density "$DENSIDADE"
	sleep 3
fi
adb shell getprop ro.build.version.release
adb shell wm size; adb shell wm density

adb install -r saida/azul-os-launcher.apk
adb install -r saida/ygara-x86_64.apk

echo "== provisionamento"
adb shell dpm set-device-owner $L/.AdminReceiver
adb shell dumpsys device_policy | grep -i -A2 "Device Owner" | head -6

# o Device Owner aplica as políticas (tela inicial padrão, modo travado) logo depois
sleep 8
adb shell am start -n $L/.MainActivity
sleep 6

echo "== tela inicial"
adb shell input keyevent KEYCODE_HOME
adb shell am start -W -a android.intent.action.MAIN -c android.intent.category.HOME
print 1-tela-inicial 8
atividade
adb shell dumpsys activity activities | grep -i -m2 "lockTaskModeState\|mLockTaskModeState"
echo "== navegadores visíveis (Chrome deve estar escondido)"
adb shell pm list packages | grep -i -E "chrome|browser|firefox" || echo "(nenhum outro navegador visível)"
adb shell pm list packages -u | grep -i -E "chrome|browser" || true
echo "== Configurações do Android visíveis? (no Android 8.x o modo travado as esconde)"
adb shell pm list packages | grep -x "package:com.android.settings" || echo "(com.android.settings escondido)"

echo "== Ygara"
tocar "Ygara"
print 2-ygara-gov-cs 45
atividade

echo "== Calculadora: 12 + 30 × 2 = 72 (× antes do +)"
adb shell input keyevent KEYCODE_HOME
sleep 3
tocar "Calculadora"
sleep 3
for t in 1 2 + 3 0 "×" 2; do tocar "$t"; done
print 5a-calculadora-conta 1
tocar "="
print 5-calculadora 2
atividade

echo "== Relógio"
adb shell input keyevent KEYCODE_HOME
sleep 3
tocar "Relógio"
print 6-relogio 3
atividade
tocar "Cronômetro"
sleep 1
# com o cronômetro rodando a tela muda a cada centésimo; os botões Volta/Parar ficam onde estavam Zerar/Iniciar
tocar "Zerar"; ESQ="$B"
tocar "Iniciar"; DIR="$B"
sleep 3
adb shell input tap $ESQ
sleep 2
print 6b-cronometro 1
adb shell input tap $DIR
tocar "Temporizador"
print 6c-temporizador 2

echo "== Alarme: cria um para o próximo minuto e espera tocar"
tocar "Alarme"
sleep 2
tocar "Novo alarme"
print 7-novo-alarme 2
tocar "Salvar"
print 8-alarmes 2
adb shell dumpsys alarm | grep -i -A3 "io.github.caneca4.azulos" | head -12
adb shell input keyevent KEYCODE_HOME
TOCOU=""
for i in $(seq 1 50); do
	sleep 3
	if adb shell dumpsys activity activities | grep -E "ResumedActivity" | grep -q TocandoActivity; then TOCOU=1; break; fi
done
print 9-alarme-tocando 2
atividade
echo "alarme tocou: ${TOCOU:-NÃO}"
tocar "Parar"
sleep 2

echo "== Configurações bloqueadas"
adb shell input keyevent KEYCODE_HOME
sleep 3
adb shell am start -a android.settings.SETTINGS
print 3a-sistema-nao-abre-configuracoes 4
atividade
tocar "Configurações"
print 3-configuracoes-bloqueadas 3
atividade
adb shell input keyevent KEYCODE_BACK

echo "== sem botão de apps recentes e sem tela de bloqueio"
adb shell input keyevent KEYCODE_HOME
sleep 2
adb shell input keyevent KEYCODE_APP_SWITCH
print 10-sem-apps-recentes 3
atividade
adb shell input keyevent KEYCODE_POWER
sleep 3
adb shell input keyevent KEYCODE_POWER
print 11-sem-tela-de-bloqueio 3
adb shell dumpsys window | grep -i -m3 "mShowingLockscreen\|isStatusBarKeyguard\|mKeyguardShowing\|KeyguardController" || true
adb shell dumpsys activity activities | grep -i -m3 "KeyguardShowing\|keyguardShowing" || true
adb shell input keyevent KEYCODE_HOME

echo "== site de outro navegador bloqueado no Ygara"
adb shell am start -a android.intent.action.VIEW -d https://www.google.com/chrome/
print 4-ygara-bloqueio 15
atividade

echo "== X (Twitter) e site adulto bloqueados no Ygara"
adb shell am start -a android.intent.action.VIEW -d https://x.com/
print 4b-ygara-x-bloqueado 10
adb shell am start -a android.intent.action.VIEW -d https://www.reddit.com/
print 4d-ygara-reddit-bloqueado 10
adb shell am start -a android.intent.action.VIEW -d https://www.pornhub.com/
print 4c-ygara-adulto-bloqueado 10
echo "== administrador abre as Configurações do Android"
adb shell input keyevent KEYCODE_HOME
sleep 3
tocar "Configurações"
sleep 2
adb shell input text 21062024
tocar "Entrar"
sleep 2
tocar "Abrir Configurações do Android (sai do modo travado)"
print 12-configuracoes-do-android 5
atividade
adb shell dumpsys activity activities | grep -q -E "ResumedActivity.*(settings|Settings)" && echo "configurações do Android: abriram" || echo "configurações do Android: NÃO abriram"
adb shell input keyevent KEYCODE_HOME
adb logcat -d -s AzulOS:* GeckoSession:E | tail -40
ls -la $S
