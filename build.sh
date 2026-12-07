#!/usr/bin/env bash
# Gera a ISO do Azul OS. Precisa rodar como root em Debian 13 (trixie) com live-build.
#   sudo apt install live-build librsvg2-bin
#   sudo ./build.sh
set -euo pipefail
cd "$(dirname "$(readlink -f "$0")")"

if [ "$(id -u)" -ne 0 ]; then
	exec sudo "$0" "$@"
fi
command -v lb >/dev/null || { echo "ERRO: instale o live-build (apt install live-build)"; exit 1; }

INC=config/includes.chroot

echo ">> Copiando identidade visual para o chroot"
rm -rf "$INC/usr/share/azul" "$INC/usr/share/plymouth/themes/azul" "$INC/usr/share/icons/hicolor" "$INC/usr/share/themes"
install -d "$INC/usr/share/azul/logo" "$INC/usr/share/azul/wallpapers" "$INC/usr/share/azul/boot"
cp branding/logo/*.svg branding/logo/*.png "$INC/usr/share/azul/logo/"
cp branding/wallpaper/*.svg branding/wallpaper/*.png "$INC/usr/share/azul/wallpapers/"
cp branding/boot/splash.png "$INC/usr/share/azul/boot/"
install -d "$INC/usr/share/azul/painel"
cp branding/painel/*.png "$INC/usr/share/azul/painel/"
install -d "$INC/usr/share/azul/ygara"
cp branding/ygara/ygara.svg branding/ygara/wordmark.svg branding/ygara/policies.json branding/ygara/userChrome.css branding/ygara/ygara.cfg branding/ygara/autoconfig.js "$INC/usr/share/azul/ygara/"
for s in 16 32 48 64 128 192 384; do
	rsvg-convert -w "$s" -h "$s" branding/ygara/ygara.svg -o "$INC/usr/share/azul/ygara/icon$s.png"
done
install -d "$INC/usr/share/azul/calamares"
cp branding/calamares/users.conf "$INC/usr/share/azul/calamares/"
rm -rf "$INC/usr/share/themes/Azul-Classico"
install -d "$INC/usr/share/themes/Azul-Classico"
cp -a branding/gtk/Azul-Classico/. "$INC/usr/share/themes/Azul-Classico/"
cp -a branding/xfwm4/Azul-Classico/xfwm4 "$INC/usr/share/themes/Azul-Classico/"
rm -rf "$INC/usr/share/icons/Azul-2010"
# Cria a pasta de destino antes: sem ela, "cp -a" copiaria o conteúdo direto em icons/
install -d "$INC/usr/share/icons/Azul-2010"
cp -a branding/icones/Azul-2010/. "$INC/usr/share/icons/Azul-2010/"
install -d "$INC/usr/share/plymouth/themes/azul"
cp branding/plymouth/azul.plymouth branding/plymouth/azul.script branding/plymouth/*.png \
	"$INC/usr/share/plymouth/themes/azul/"
install -Dm644 branding/logo/azul-logo-icon.svg "$INC/usr/share/icons/hicolor/scalable/apps/azul-logo.svg"
for s in 16 22 24 32 48 64 128 256; do
	install -Dm644 "branding/logo/azul-logo-icon-$s.png" \
		"$INC/usr/share/icons/hicolor/${s}x${s}/apps/azul-logo.png"
done

echo ">> Limpando build anterior"
lb clean --purge || true

echo ">> Configurando"
lb config

echo ">> Personalizando o menu de boot (splash com a marca no canto superior esquerdo)"
rm -rf config/bootloaders
cp -a /usr/share/live/build/bootloaders config/bootloaders
find config/bootloaders -name 'splash.svg.in' -exec cp branding/boot/splash.svg {} \;
find config/bootloaders -name 'splash.png' -exec cp branding/boot/splash.png {} \;
# troca o título "Debian" do menu, quando existir
grep -rl 'Debian GNU/Linux' config/bootloaders 2>/dev/null | xargs -r sed -i 's/Debian GNU\/Linux/Azul OS/g' || true

echo ">> Construindo (pode levar 30-60 min)"
lb build

ISO=$(ls -1 ./*.iso 2>/dev/null | head -n1 || true)
if [ -n "$ISO" ]; then
	sha256sum "$ISO" > "$ISO.sha256"
	echo ">> Pronto: $ISO"
else
	echo "ERRO: ISO não foi gerada — veja build.log"; exit 1
fi
