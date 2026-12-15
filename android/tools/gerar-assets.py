#!/usr/bin/env python3
"""Gera os assets do Azul OS Mobile a partir do branding do PC (tudo desenhado do zero).

- Ícones planos e modernos: squircle de cor sólida com desenho branco simples, sem degradê nem sombra
  (telefone, mensagens, câmera, contatos, relógio, agenda, música...). Nada copiado de outro sistema.
- Papel de parede: tools/papel-de-parede.png em 720 px com véu escuro suave (JPEG).
- Logo do Azul OS (canto superior esquerdo do launcher) e ícones dos apps.
- assets/policies.json do Ygara: cópia de branding/ygara/policies.json.

Requer: rsvg-convert (librsvg2-bin) e Pillow. Uso: python3 android/tools/gerar-assets.py
"""
import importlib.util
import os
import re
import shutil
import subprocess
import tempfile

ANDROID = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
REPO = os.path.dirname(ANDROID)
BRANDING = os.path.join(REPO, "branding")

spec = importlib.util.spec_from_file_location("gerar_icones", os.path.join(BRANDING, "tools", "gerar-icones.py"))
gi = importlib.util.module_from_spec(spec)
spec.loader.exec_module(gi)
svg, lin, rad, BRILHO = gi.svg, gi.lin, gi.rad, gi.BRILHO

LAUNCHER_RES = os.path.join(ANDROID, "launcher", "src", "main", "res")
YGARA_RES = os.path.join(ANDROID, "ygara", "src", "main", "res")
YGARA_ASSETS = os.path.join(ANDROID, "ygara", "src", "main", "assets")

# densidades do ícone do app (mipmap): 48dp
MIPMAP = {"mdpi": 48, "hdpi": 72, "xhdpi": 96, "xxhdpi": 144, "xxxhdpi": 192}


def render(svg_texto, destino, w, h=None):
    os.makedirs(os.path.dirname(destino), exist_ok=True)
    with tempfile.NamedTemporaryFile("w", suffix=".svg", delete=False) as f:
        f.write(svg_texto)
        nome = f.name
    subprocess.run(["rsvg-convert", "-w", str(w), "-h", str(h or w), nome, "-o", destino], check=True)
    os.unlink(nome)


# ------------------------------------------------------------------ ícones planos
# Ícone plano e moderno: squircle de cor sólida (sem degradê, sem sombra, sem brilho) com desenho branco
# simples; detalhes internos recortados na própria cor do fundo. Tudo desenhado aqui, do zero.
BRANCO = 'fill="#FFFFFF"'

# paleta (nome -> cor sólida do fundo)
COR = {
    "ygara": "#2F6FEB", "telefone": "#12A37F", "mensagens": "#7B5CFA", "camera": "#1F2937",
    "configuracoes": "#4B5563", "contatos": "#F2735E", "galeria": "#E8A512", "calculadora": "#0E9DB8",
    "relogio": "#262B5C", "agenda": "#FFFFFF", "musica": "#E8436A", "sobre": "#5E6AD2",
}


def ladrilho(cor, glifo, borda=None, extra_defs=""):
    """Ícone plano: quadrado bem arredondado (squircle) de cor sólida com o desenho por cima."""
    c = (f'<rect x="8" y="8" width="112" height="112" rx="30" fill="{cor}"'
         + (f' stroke="{borda}" stroke-width="1.5"' if borda else '') + '/>'
         + f'<g>{glifo}</g>')
    return svg(c, extra_defs)


def l_telefone():
    g = (f'<path {BRANCO} d="M44,32 c3.5,-2.5 8,-1.8 10,2 l6,10.5 c1.7,3.4 0.9,7.3 -2.1,9.4 l-4.2,3 '
         'c3.8,8.5 10.2,14.9 18.7,18.7 l3,-4.2 c2.1,-3 6,-3.8 9.4,-2.1 l10.6,6 c3.8,2.1 4.7,6.4 2.1,9.8 '
         'l-5.1,6 c-3.4,3.8 -8.5,5.1 -13.6,3.4 c-20.4,-7.2 -35.3,-22.1 -42.5,-42.5 c-1.7,-5.1 -0.4,-10.2 3.4,-13.6 Z"/>')
    return ladrilho(COR["telefone"], g)


def l_mensagens():
    c = COR["mensagens"]
    g = (f'<path {BRANCO} d="M64,32 c-20,0 -35,12.5 -35,28 c0,8.6 4.7,16.3 12.4,21.5 l-3.4,12.5 l14.5,-7.5 '
         'c3.6,0.9 7.5,1.4 11.5,1.4 c20,0 35,-12.5 35,-28 S84,32 64,32 Z"/>'
         f'<circle cx="50" cy="60" r="4.5" fill="{c}"/><circle cx="64" cy="60" r="4.5" fill="{c}"/>'
         f'<circle cx="78" cy="60" r="4.5" fill="{c}"/>')
    return ladrilho(c, g)


def l_contatos():
    g = (f'<circle cx="64" cy="50" r="15" {BRANCO}/>'
         f'<path {BRANCO} d="M36,96 c0,-17 12.5,-26 28,-26 s28,9 28,26 q0,3 -3,3 H39 q-3,0 -3,-3 Z"/>')
    return ladrilho(COR["contatos"], g)


def l_camera():
    c = COR["camera"]
    g = (f'<path {BRANCO} d="M34,46 h12 l5.5,-8 h25 l5.5,8 h12 q7,0 7,7 v33 q0,7 -7,7 H34 q-7,0 -7,-7 V53 q0,-7 7,-7 Z"/>'
         f'<circle cx="64" cy="69" r="15" fill="{c}"/><circle cx="64" cy="69" r="9" {BRANCO}/>')
    return ladrilho(c, g)


def l_galeria():
    c = COR["galeria"]
    g = (f'<rect x="30" y="36" width="68" height="56" rx="9" {BRANCO}/>'
         f'<circle cx="80" cy="53" r="6.5" fill="{c}"/>'
         f'<path d="M38,84 l18,-21 l12,13 l8,-8 l14,16 Z" fill="{c}"/>')
    return ladrilho(c, g)


def l_calculadora():
    t = 'stroke="#FFFFFF" stroke-width="6.5" stroke-linecap="round"'
    g = (f'<path {t} d="M46,36 v20 M36,46 h20"/>'
         f'<path {t} d="M74,46 h18"/>'
         f'<path {t} d="M38,74 l15,15 M53,74 l-15,15"/>'
         f'<path {t} d="M74,77 h18 M74,87 h18"/>')
    return ladrilho(COR["calculadora"], g)


def l_relogio():
    c = COR["relogio"]
    g = (f'<circle cx="64" cy="64" r="36" {BRANCO}/>'
         f'<path d="M64,64 V42 M64,64 L79,72" stroke="{c}" stroke-width="5.5" stroke-linecap="round" fill="none"/>'
         '<circle cx="64" cy="64" r="4.5" fill="#F2735E"/>')
    return ladrilho(c, g)


def l_agenda():
    """Calendário plano: fundo branco com faixa colorida; o número do dia é escrito pelo launcher."""
    g = '<path d="M8,38 q0,-30 30,-30 h52 q30,0 30,30 v2 H8 Z" fill="#F2735E"/>'
    return ladrilho(COR["agenda"], g, borda="#E3E6EB")


def l_musica():
    g = (f'<path {BRANCO} d="M54,36 L92,29 V80 a12,10 0 1 1 -7,-9 V44 L61,48.5 V88 a12,10 0 1 1 -7,-9 Z"/>')
    return ladrilho(COR["musica"], g)


def l_configuracoes():
    import math
    dentes = 8
    pts = []
    for i in range(dentes * 2):
        a0 = i * math.pi / dentes - math.pi / dentes / 2
        r = 36 if i % 2 == 0 else 28
        for da in (-0.17, 0.17):
            pts.append(f"{64 + r * math.cos(a0 + da):.1f},{64 + r * math.sin(a0 + da):.1f}")
    g = (f'<polygon points="{" ".join(pts)}" {BRANCO}/>'
         f'<circle cx="64" cy="64" r="12" fill="{COR["configuracoes"]}"/>')
    return ladrilho(COR["configuracoes"], g)


def l_sobre():
    g = (f'<circle cx="64" cy="64" r="34" fill="none" stroke="#FFFFFF" stroke-width="6.5"/>'
         f'<circle cx="64" cy="47" r="5.5" {BRANCO}/>'
         '<path d="M64,60 V83" stroke="#FFFFFF" stroke-width="8" stroke-linecap="round"/>')
    return ladrilho(COR["sobre"], g)


def l_ygara():
    """Ladrilho azul liso: o globo do Ygara (com a canoa) é colado por cima em ladrilho_ygara()."""
    return ladrilho(COR["ygara"], "")


# nome do drawable -> função que devolve o SVG
ICONES_LAUNCHER = {
    "ic_ygara": l_ygara,
    "ic_telefone": l_telefone,
    "ic_mensagens": l_mensagens,
    "ic_camera": l_camera,
    "ic_galeria": l_galeria,
    "ic_calculadora": l_calculadora,
    "ic_configuracoes": l_configuracoes,
    "ic_contatos": l_contatos,
    "ic_relogio": l_relogio,
    "ic_agenda": l_agenda,
    "ic_musica": l_musica,
    "ic_sobre": l_sobre,
}


def ladrilho_ygara(destino):
    """Cola o globo do Ygara (com a canoa) no centro do ladrilho azul."""
    from PIL import Image
    globo = os.path.join(tempfile.gettempdir(), "ygara-globo.png")
    with open(os.path.join(BRANDING, "ygara", "ygara.svg")) as f:
        render(f.read(), globo, 136)
    fundo = Image.open(destino).convert("RGBA")
    g = Image.open(globo).convert("RGBA")
    fundo.alpha_composite(g, ((192 - 136) // 2, (192 - 136) // 2 - 4))
    fundo.save(destino)
    os.unlink(globo)


def papel_de_parede():
    """Papel de parede: tools/papel-de-parede.png (praia ao pôr do sol escolhida para o Azul OS Mobile),
    redimensionado para 720 px de largura, com um véu escuro suave no alto (título, busca e relógio) e embaixo
    (dock) para o texto branco continuar legível sobre o céu claro, e salvo em JPEG."""
    from PIL import Image
    im = Image.open(os.path.join(ANDROID, "tools", "papel-de-parede.png")).convert("RGB")
    larg = 720
    im = im.resize((larg, round(im.height * larg / im.width)), Image.LANCZOS)
    alt = im.height
    veu = Image.new("L", (1, alt))
    for y in range(alt):
        t = y / alt
        a = 0.14
        if t < 0.55:
            a += 0.36 * (1 - t / 0.55) ** 1.1
        elif t > 0.58:
            a += 0.24 * ((t - 0.58) / 0.42) ** 1.2
        veu.putpixel((0, y), round(255 * a))
    escuro = Image.new("RGB", im.size, (10, 20, 40))
    im = Image.composite(escuro, im, veu.resize(im.size))
    im.save(os.path.join(LAUNCHER_RES, "drawable-nodpi", "papel_de_parede.jpg"), quality=90, optimize=True)


def main():
    nodpi = os.path.join(LAUNCHER_RES, "drawable-nodpi")
    for nome, f in ICONES_LAUNCHER.items():
        render(f(), os.path.join(nodpi, f"{nome}.png"), 192)
    ladrilho_ygara(os.path.join(nodpi, "ic_ygara.png"))
    papel_de_parede()
    with open(os.path.join(BRANDING, "logo", "azul-logo-icon.svg")) as f:
        logo = f.read()
    render(logo, os.path.join(nodpi, "logo_azul.png"), 128)
    with open(os.path.join(BRANDING, "ygara", "ygara.svg")) as f:
        globo = f.read()
    render(globo, os.path.join(YGARA_RES, "drawable-nodpi", "ygara_globo.png"), 256)
    for dens, px in MIPMAP.items():
        render(logo, os.path.join(LAUNCHER_RES, f"mipmap-{dens}", "ic_launcher.png"), px)
        render(globo, os.path.join(YGARA_RES, f"mipmap-{dens}", "ic_launcher.png"), px)
    os.makedirs(YGARA_ASSETS, exist_ok=True)
    shutil.copy(os.path.join(BRANDING, "ygara", "policies.json"), os.path.join(YGARA_ASSETS, "policies.json"))
    print(f"ok: {len(ICONES_LAUNCHER)} ícones, papel de parede, logo e ícones dos apps")


if __name__ == "__main__":
    main()
