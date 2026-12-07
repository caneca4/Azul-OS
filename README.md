# Azul OS

<img src="branding/logo/azul-logo-icon.svg" width="96" alt="Logo do Azul OS"/>

Distribuição Linux baseada em **Debian 13 (trixie)**, com desktop **XFCE** customizado,
em português do Brasil, gerada como ISO live + instalável (Calamares).

![Prévia do desktop](docs/preview.png)

> A prévia foi renderizada a partir das configurações deste repositório num display virtual.
> Prévia gerada a partir das configurações deste repositório num display virtual (Xvfb).

## Identidade visual — "Azul Clássico" (padrão)

| Elemento | Decisão |
|---|---|
| Logo | A bandeira de três faixas (azul `#0A77FB`, branco, amarelo `#FECE01`) dentro de uma bolha brilhante, estilo ícone de 2010 |
| Posição da marca | **Somente no canto superior esquerdo** da barra, como botão do menu "Azul OS". Papel de parede, splash de boot e Plymouth não têm logo no centro |
| Barra superior | Prateada, com menu global do aplicativo ativo (`xfce4-appmenu-plugin`), bandeja e relógio |
| Janelas | Tema próprio **Azul-Classico**: barra de título em degradê prateado e botões "semáforo" à esquerda (vermelho = fechar, amarelo = minimizar, verde = maximizar) |
| Controles (GTK3) | Botões em relevo, seleção azul brilhante, barras de rolagem em cápsula, barra lateral azulada |
| Dock | **Dock** (`azul-dock`, próprio): prateleira de vidro em perspectiva 3D com reflexo dos ícones, divisor tracejado, luz azul sob os apps abertos, rótulo ao passar o mouse e lixeira no fim. Sem zoom, pulos ou deslizes |
| Ícones | Tema próprio **Azul-2010**: ícones esqueuomórficos (vidro, metal, papel) desenhados do zero por `branding/tools/gerar-icones.py`; o que não tiver ícone próprio herda do Faenza |
| Papel de parede | "Brisa" (arte original): céu azul com feixes de luz e faixas luminosas brancas, cianas e amarelas. "Aurora" e "Ondas" continuam disponíveis |

Todos os gráficos são desenhados do zero por `branding/tools/gerar-tema.py` e pelos SVGs em
`branding/` — nenhum arquivo de outro sistema é usado.

## Aplicativos próprios

Escritos em Python 3 + GTK3 (PyGObject), em português, herdando o tema Azul-Classico e sem
animações. Ficam em `config/includes.chroot/usr/bin/azul-*`, com os atalhos em
`config/includes.chroot/usr/share/applications/`. Os ícones são genéricos do tema (Faenza): a
logo aparece só no canto superior esquerdo da barra.

| App | Comando | O que faz |
|---|---|---|
| **Sobre o Azul OS** | `azul-sobre` | Informações do sistema e do computador |
| **Boas-vindas** | `azul-boas-vindas` | Apresentação do dock, menu, menu global e atalhos no primeiro login |
| **Modo persistente** | `azul-persistencia` | No modo live, prepara um disco vazio para guardar configurações, arquivos e aplicativos entre os desligamentos |

### Guardar tudo entre os desligamentos

- **Instalado** (`Instalar o Azul OS`): tudo fica no disco, como em qualquer sistema.
- **Live com modo persistente**: o boot já procura uma partição com rótulo `persistence`; o app **Modo persistente** cria essa partição em um disco vazio (`/ union`).
- A sessão do XFCE é salva ao sair; o Ygara sempre abre na página inicial https://caneca4.github.io/gov.cs/

## Estrutura

```
auto/                     scripts do live-build (config, build, clean)
branding/                 fontes da identidade (SVG) e PNGs renderizados
  logo/  wallpaper/  boot/  plymouth/
  gtk/Azul-Classico/       tema GTK3 (CSS)
  xfwm4/  painel/          tema de janelas e fundos dos painéis (gerados por tools/gerar-tema.py)
  icones/Azul-2010/        tema de ícones (gerado por tools/gerar-icones.py)
config/
  package-lists/          pacotes da ISO
  hooks/normal/           8000: pacotes opcionais do visual · 9000: branding (os-release, Plymouth, Calamares, locale)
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
gera a ISO e a publica como artefato `azul-os-iso`. Criar uma tag `v*` (ex.: `v1.1`) publica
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

Resultado: `azul-os-1.1-amd64.hybrid.iso` (+ `.sha256`). Grave em pendrive com
`dd`, balenaEtcher ou Ventoy, ou teste numa VM (UEFI ou BIOS).

### Sessão live

- Usuário: `azul` sem senha (live e instalado) e **sem poder de administrador**: sem sudo, root travado, polkit sem administradores (boot com `noroot`; no instalado, conta fora do grupo `sudo`). Exceção só no live: **Instalar o Azul OS** e **Modo persistente** (`/etc/polkit-1/rules.d/49-azul-live.rules`)
- Terminal escondido: fora do menu, do dock e dos atalhos (Ctrl+Alt+T, Alt+F2, Alt+F3), executável só pelo root; sem troca para consoles de texto (Ctrl+Alt+F1–F6); barra superior travada (kiosk)
- Sem tela de bloqueio
- **Ygara**, o navegador do Azul OS: Firefox ESR com nome, logos e ícones próprios (`/usr/lib/azul/ygara-marca`), políticas em `branding/ygara/policies.json`. É o único navegador: os sites de download de outros navegadores e os pacotes `.deb`/`.AppImage`/`.rpm`/`.snap`/`.flatpak` são bloqueados, o APT recusa outros navegadores (`/etc/apt/preferences.d/azul-so-ygara`) e a pasta pessoal e as pastas temporárias não permitem executar programas (`azul-sem-execucao.service`)
- Aplicativos de série: **Ygara** (navegador), LibreOffice (Writer, Calc, Impress), Thunar, Ristretto, **Drawing** (pintura, estilo Paint), **Galculator**, **PyChess** (xadrez, com Stockfish), Mousepad, Atril, VLC, Arquivador
- Idioma `pt_BR.UTF-8`, teclado ABNT2, fuso `America/Sao_Paulo`
- Atalho **Instalar o Azul OS** na área de trabalho

## Personalizar

- **Pacotes:** `config/package-lists/azul.list.chroot`
- **Logo / papel de parede:** edite os SVGs em `branding/` e re-renderize, ex.:
  `rsvg-convert -w 1920 -h 1080 branding/wallpaper/azul-ondas.svg -o branding/wallpaper/azul-ondas.png`
- **Barra superior:** `config/includes.chroot/etc/skel/.config/xfce4/`
- **Dock:** itens padrão em `config/includes.chroot/etc/xdg/azul-dock/itens`; cada usuário ajusta com o botão direito no dock ("Manter no Dock" / "Remover do Dock")
- **Nome/versão:** variáveis no topo de `config/hooks/normal/9000-azul-branding.hook.chroot`
  e `--iso-*`/`--image-name` em `auto/config`

## Créditos

Construído sobre Debian, XFCE, Arc theme, Papirus e Calamares — cada um sob sua própria licença.
