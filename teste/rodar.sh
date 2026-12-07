#!/bin/bash
set -x
sed -i "s/Components: main/Components: main contrib non-free-firmware/" /etc/apt/sources.list.d/debian.sources
apt-get update -qq
DEBIAN_FRONTEND=noninteractive apt-get install -y -qq firefox-esr firefox-esr-l10n-pt-br xvfb xdotool imagemagick locales fonts-noto-core xfwm4 x11-utils dbus-x11 python3 >/dev/null
sed -i "s/^# *pt_BR.UTF-8/pt_BR.UTF-8/" /etc/locale.gen; locale-gen >/dev/null
cp teste/azul-so-ygara /etc/apt/preferences.d/
set +x; echo "== apt chromium"; apt-get install -s chromium 2>&1 | tail -2; set -x
printf "\n" >> /etc/firefox-esr/firefox-esr.js; cat teste/prefs.js >> /etc/firefox-esr/firefox-esr.js
YGARA_ARTE=/w/teste/arte python3 teste/ygara-marca || exit 1
install -d /usr/lib/firefox-esr/browser/defaults/profile/chrome
cp teste/arte/userChrome.css /usr/lib/firefox-esr/browser/defaults/profile/chrome/
mkdir -p /usr/share/azul/ygara; cp teste/arte/userChrome.css /usr/share/azul/ygara/
cp teste/arte/autoconfig.js /usr/lib/firefox-esr/defaults/pref/autoconfig.js
cp teste/arte/ygara.cfg /usr/lib/firefox-esr/ygara.cfg
ls -l /usr/lib/firefox-esr/defaults/pref/
install -d /usr/share/firefox-esr/distribution; cp teste/arte/policies.json /usr/share/firefox-esr/distribution/
cp teste/ygara /usr/bin/ygara; chmod +x /usr/bin/ygara
mkdir -p /usr/share/themes/Azul-Classico; cp -a teste/tema/. /usr/share/themes/Azul-Classico/
useradd -m u
mkdir -p /home/u/.config/gtk-3.0; printf "[Settings]\ngtk-theme-name=Azul-Classico\ngtk-font-name=Noto Sans 10\ngtk-enable-animations=0\n" > /home/u/.config/gtk-3.0/settings.ini
for t in "Azul OS|Bem-vindo ao Azul OS" "Notícias|Notícias do dia" "Canoa|Ygara: canoa em tupi"; do
  N=${t%%|*}; C=${t#*|}; f=/home/u/$(echo "$N" | tr -dc 'a-zA-Z').html
  printf '<!doctype html><meta charset=utf-8><title>%s</title><body style="font:14px Noto Sans;padding:30px"><h1>%s</h1><p>Página de teste do Ygara.</p><p><a href="#">um link</a></p>' "$N" "$C" > $f
done
chown -R u /home/u
mkdir -p resultados
Xvfb :3 -screen 0 1280x800x24 & sleep 2
export DISPLAY=:3
su u -c "DISPLAY=:3 HOME=/home/u xfwm4 --compositor=off >/dev/null 2>&1 &"
su u -c "DISPLAY=:3 HOME=/home/u xfconf-query -c xfwm4 -p /general/theme -n -t string -s Azul-Classico" || true
sleep 2
su u -c "cd /home/u; DISPLAY=:3 HOME=/home/u LANG=pt_BR.UTF-8 setsid ygara >/tmp/ff.log 2>&1 &"
sleep 30
import -window root resultados/0-inicio.png
W=$(xdotool search --class Ygara | tail -1)
set +x; echo "== janela"; xdotool getwindowname $W; xprop -id $W WM_CLASS; set -x
xdotool windowmove $W 20 10 windowsize $W 1240 760; sleep 3
xdotool windowactivate --sync $W 2>/dev/null || xdotool windowfocus $W
sleep 1
mkdir -p resultados
for P in AzulOS Notcias Canoa; do xdotool key --window $W ctrl+t; sleep 1; xdotool type --delay 30 "file:///home/u/$P.html"; xdotool key Return; sleep 2; done
xdotool key --window $W ctrl+2; sleep 1
# navega da 1ª para a 2ª página na mesma aba: o botão voltar fica ativo (azul)
xdotool key --window $W ctrl+l; sleep 1; xdotool type --delay 40 "file:///home/u/Notcias.html"; xdotool key Return; sleep 3
xdotool mousemove 300 300; sleep 1
import -window root resultados/1-abas.png
xdotool mousemove 50 79; sleep 1
import -window root resultados/1b-voltar-hover.png
# barra de endereço com foco
xdotool key --window $W ctrl+l; sleep 1; xdotool type --delay 80 "azul"; sleep 2
import -window root resultados/2-endereco.png
xdotool key Escape Escape; sleep 1
# menu principal (botão ☰ no canto direito da barra de ferramentas)
eval $(xdotool getwindowgeometry --shell $W)
for Y in 70 75 80 85 65 90; do
  xdotool mousemove $((X + WIDTH - 24)) $((Y)) click 1; sleep 2
  import -window root /tmp/m.png
  if [ $(convert /tmp/m.png -crop 300x300+$((X + WIDTH - 330))+$((Y + 20)) -format "%[fx:mean]" info:) != "" ]; then break; fi
done
import -window root resultados/3-menu.png
xdotool mousemove $((X + WIDTH - 150)) $((Y + 175)); sleep 1
import -window root resultados/4-menu-hover.png
xdotool key Escape; sleep 1
# menu de contexto na página
xdotool mousemove $((X + 400)) $((Y + 300)) click 3; sleep 2
xdotool mousemove_relative --sync 40 60; sleep 1
import -window root resultados/5-contexto.png
xdotool key Escape
# site de outro navegador (deve ser bloqueado)
xdotool key --window $W ctrl+t; sleep 1; xdotool type --delay 40 "https://www.google.com/chrome/"; xdotool key Return; sleep 8
import -window root resultados/6-bloqueio.png
xdotool key --window $W ctrl+t; sleep 1; xdotool type --delay 40 "about:policies"; xdotool key Return; sleep 4
import -window root resultados/7-politicas.png
set +x; echo "== log firefox"; grep -v "^$" /tmp/ff.log | tail -25
chmod -R a+rw resultados
