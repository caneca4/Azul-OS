# Azul OS

<img src="branding/logo/azul-logo.svg" width="72" alt="Logo do Azul OS"/>

Distribuição Linux baseada em **Debian 13 (trixie)**, com desktop **XFCE** customizado,
em português do Brasil, gerada como ISO live + instalável (Calamares).

![Prévia do desktop](docs/preview.png)

> A prévia foi renderizada a partir das configurações deste repositório num display virtual.
> Na ISO, o dock usa o plugin *docklike* (apps fixados + janelas abertas).

## Identidade visual

| Elemento | Decisão |
|---|---|
| Logo | Bandeira de três faixas horizontais: azul `#0A77FB`, branco `#FFFFFF`, amarelo `#FECE01` (proporção 3:2) |
| Posição da marca | **Somente no canto superior esquerdo** da barra, como botão do menu de aplicativos. O papel de parede, o splash de boot e o Plymouth não têm logo no centro |
| Papel de parede | "Ondas": degradê azul com fios de luz branco e amarelo (as cores da bandeira) |
| Tema | Arc (GTK/xfwm4), ícones Papirus, fonte Noto Sans |
| Layout | Barra superior escura (menu "Azul", locais, bandeja, relógio) + dock inferior centralizado com lixeira |

## Estrutura

```
auto/                     scripts do live-build (config, build, clean)
branding/                 fontes da identidade (SVG) e PNGs renderizados
  logo/  wallpaper/  boot/  plymouth/
config/
  package-lists/          pacotes da ISO
  hooks/normal/           hook de branding (os-release, Plymouth, Calamares, locale)
  includes.chroot/        arquivos copiados para o sistema
    etc/skel/.config/     layout do XFCE (painéis, tema, dock)
    usr/bin/azul-sobre    janela "Sobre o Azul OS" (Python/GTK3)
    usr/bin/azul-primeiro-login   ajustes no 1º login (papel de parede, atalho do instalador)
build.sh                  copia o branding e gera a ISO
.github/workflows/        build automático da ISO no GitHub Actions
```

## Gerar a ISO

### Pelo GitHub Actions (recomendado)

Cada push na `main` (ou execução manual em *Actions → Build da ISO do Azul OS → Run workflow*)
gera a ISO e a publica como artefato `azul-os-iso`. Criar uma tag `v*` (ex.: `v1.0`) publica
uma **Release** com a ISO (dividida em partes de 1,9 GB se passar do limite de 2 GB do GitHub).

### Localmente (Debian 13 ou container)

```bash
sudo apt install live-build librsvg2-bin
sudo ./build.sh
```

Ou em qualquer Linux com Docker:

```bash
sudo docker run --rm --privileged -v "$PWD":/azul -w /azul debian:trixie \
  bash -c 'apt-get update && apt-get install -y live-build librsvg2-bin && ./build.sh'
```

Resultado: `azul-os-1.0-amd64.hybrid.iso` (+ `.sha256`). Grave em pendrive com
`dd`, balenaEtcher ou Ventoy, ou teste numa VM (UEFI ou BIOS).

### Sessão live

- Usuário: `azul` (sem senha, sudo liberado pelo live-config)
- Idioma `pt_BR.UTF-8`, teclado ABNT2, fuso `America/Sao_Paulo`
- Atalho **Instalar o Azul OS** na área de trabalho

## Personalizar

- **Pacotes:** `config/package-lists/azul.list.chroot`
- **Logo / papel de parede:** edite os SVGs em `branding/` e re-renderize, ex.:
  `rsvg-convert -w 1920 -h 1080 branding/wallpaper/azul-ondas.svg -o branding/wallpaper/azul-ondas.png`
- **Painéis e dock:** `config/includes.chroot/etc/skel/.config/xfce4/`
- **Nome/versão:** variáveis no topo de `config/hooks/normal/9000-azul-branding.hook.chroot`
  e `--iso-*`/`--image-name` em `auto/config`

## Créditos

Construído sobre Debian, XFCE, Arc theme, Papirus e Calamares — cada um sob sua própria licença.
