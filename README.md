# Azul OS

![Azul OS](docs/wallpaper-preview.jpg)

**Azul OS** é uma distribuição Linux baseada no **Debian 13 "trixie"**, com desktop **XFCE**, configurada em **português do Brasil** e gerada automaticamente pelo **GitHub Actions**.

| Item | Escolha |
|---|---|
| Base | Debian 13 (trixie) stable, amd64 |
| Desktop | XFCE 4 + Whisker Menu, tema Arc-Dark, ícones Papirus |
| Login | LightDM (GTK greeter) com identidade Azul OS |
| Instalador | Calamares (gráfico) |
| Boot | ISO híbrida (pendrive/DVD), UEFI + BIOS legado |
| Idioma | pt_BR.UTF-8, teclado ABNT2, fuso America/Sao_Paulo |
| Apps | Firefox ESR, Thunderbird, LibreOffice, VLC, GParted, Synaptic, Flatpak |
| Firmware | non-free-firmware incluído (Wi-Fi Intel/Realtek/Atheros, GPU AMD, microcode) |

## Baixar a ISO

- **Builds de desenvolvimento:** aba **Actions** → workflow *Build Azul OS ISO* → execução mais recente → artefato `azul-os-<versão>-amd64`.
- **Versões estáveis:** aba **Releases** (criadas automaticamente a cada tag `v*`).

Para gerar uma release:

```bash
git tag v1.0 && git push origin v1.0
```

## Gravar e testar

Pendrive (substitua `/dev/sdX` pelo dispositivo correto — **isso apaga o pendrive**):

```bash
sudo dd if=azul-os-1.0-amd64.iso of=/dev/sdX bs=4M status=progress oflag=sync
```

Ou use o Balena Etcher / Ventoy. Para testar em VM:

```bash
qemu-system-x86_64 -enable-kvm -m 4096 -cdrom azul-os-1.0-amd64.iso
```

Sessão live: usuário `azul`, senha `live`. O atalho **Instalar o Azul OS** fica na área de trabalho.

## Compilar localmente

Requer ~15 GB livres e acesso à internet.

```bash
./build.sh --docker
```

Ou, num Debian/Ubuntu como root: `sudo ./build.sh`. A ISO sai em `out/`.

## Estrutura

```
auto/config                     opções do live-build (base, boot, idioma)
config/package-lists/           pacotes instalados na ISO
config/hooks/normal/            scripts que rodam no chroot (branding, desktop)
config/includes.chroot/         arquivos copiados para o sistema (wallpaper, logo, temas)
build.sh                        script de build (local ou Docker)
.github/workflows/build-iso.yml build automático + release
```

## Personalizar

- **Adicionar/remover programas:** edite `config/package-lists/azul.list.chroot` (nomes de pacotes Debian).
- **Wallpaper/logo:** substitua os SVGs em `config/includes.chroot/usr/share/azul-os/`.
- **Versão:** `config/includes.chroot/usr/share/azul-os/version` (em tags, a versão vem do nome da tag).
- **Tema do XFCE:** `config/includes.chroot/etc/skel/.config/xfce4/`.
