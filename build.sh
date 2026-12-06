#!/bin/bash
# Azul OS — gera a ISO.
# Uso (em Debian/Ubuntu, como root):   sudo ./build.sh
# Uso via Docker (qualquer Linux):      ./build.sh --docker
set -euo pipefail

cd "$(dirname "$(readlink -f "$0")")"
VERSION="${AZUL_VERSION:-$(cat config/includes.chroot/usr/share/azul-os/version)}"

if [[ "${1:-}" == "--docker" ]]; then
	exec docker run --rm --privileged \
		-e AZUL_VERSION="$VERSION" \
		-v "$PWD":/build -w /build \
		debian:trixie ./build.sh
fi

if [[ $EUID -ne 0 ]]; then
	echo "Execute como root (sudo ./build.sh) ou use ./build.sh --docker" >&2
	exit 1
fi

export DEBIAN_FRONTEND=noninteractive
if ! command -v lb >/dev/null 2>&1; then
	apt-get update
	apt-get install -y --no-install-recommends \
		live-build debootstrap squashfs-tools xorriso \
		grub-efi-amd64-bin grub-pc-bin mtools dosfstools \
		syslinux syslinux-common isolinux ca-certificates
fi

echo "$VERSION" > config/includes.chroot/usr/share/azul-os/version

lb clean --purge || true
lb config
lb build

ISO_SRC=$(ls -1 azul-os-*.hybrid.iso azul-os-*.iso 2>/dev/null | head -n1)
mkdir -p out
ISO_OUT="out/azul-os-${VERSION}-amd64.iso"
mv "$ISO_SRC" "$ISO_OUT"
(cd out && sha256sum "$(basename "$ISO_OUT")" > "$(basename "$ISO_OUT").sha256")

echo
echo "ISO gerada: $ISO_OUT"
ls -lh out/
