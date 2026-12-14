#!/usr/bin/env python3
"""Gera os assets do Azul OS Mobile a partir do branding do PC (tudo desenhado do zero).

- Ícones modernos: squircle em degradê diagonal com desenho branco, sem brilho de vidro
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


# ------------------------------------------------------------------ ícones em ladrilho
# Ícone moderno: squircle em degradê diagonal, sombra leve e desenho branco no meio. Tudo desenhado
# aqui, do zero.
BRANCO = 'fill="#FFFFFF"'


def ladrilho(claro, escuro, glifo, borda=None, extra_defs=""):
    """Ícone moderno: quadrado bem arredondado (squircle) em degradê diagonal, sem brilho de vidro."""
    d = (lin("fundo", (0, claro, None), (1, escuro, None), x1=0, y1=0, x2=1, y2=1)
         + '<filter id="leve" x="-20%" y="-20%" width="140%" height="150%">'
           '<feGaussianBlur in="SourceAlpha" stdDeviation="2.5"/><feOffset dy="2"/>'
           '<feComponentTransfer><feFuncA type="linear" slope="0.22"/></feComponentTransfer>'
           '<feMerge><feMergeNode/><feMergeNode in="SourceGraphic"/></feMerge></filter>'
         + extra_defs)
    c = ('<g filter="url(#leve)">'
         + (f'<rect x="8" y="6" width="112" height="112" rx="32" fill="url(#fundo)"'
            + (f' stroke="{borda}" stroke-width="1"' if borda else '') + '/>')
         + f'<g>{glifo}</g>'
         '</g>')
    return svg(c, d)


def l_telefone():
    g = (f'<path {BRANCO} d="M42,28 c4,-3 9,-2 11.5,2.5 l7,12.5 c2,4 1,8.5 -2.5,11 l-5,3.5 '
         'c4.5,10 12,17.5 22,22 l3.5,-5 c2.5,-3.5 7,-4.5 11,-2.5 l12.5,7 c4.5,2.5 5.5,7.5 2.5,11.5 '
         'l-6,7 c-4,4.5 -10,6 -16,4 c-24,-8.5 -41.5,-26 -50,-50 c-2,-6 -0.5,-12 4,-16 Z"/>')
    return ladrilho("#8BEA6F", "#1E9A2C", g)


def l_mensagens():
    g = (f'<path {BRANCO} d="M64,26 c-23,0 -40,14 -40,32 c0,10 5.5,19 14.5,25 l-4.5,15 l17,-9 c4,1 8.5,1.5 13,1.5 '
         'c23,0 40,-14 40,-32.5 S87,26 64,26 Z"/>'
         '<circle cx="48" cy="58" r="5" fill="#1E8BE0"/><circle cx="64" cy="58" r="5" fill="#1E8BE0"/>'
         '<circle cx="80" cy="58" r="5" fill="#1E8BE0"/>')
    return ladrilho("#7FD6FF", "#0A6FE0", g)


def l_contatos():
    g = (f'<circle cx="64" cy="48" r="17" {BRANCO}/>'
         f'<path {BRANCO} d="M30,98 c0,-20 15,-30 34,-30 s34,10 34,30 q0,4 -4,4 H34 q-4,0 -4,-4 Z"/>')
    return ladrilho("#FFE46B", "#EE9A00", g)


def l_camera():
    g = (f'<path {BRANCO} d="M30,44 h14 l6,-9 h28 l6,9 h14 q8,0 8,8 v38 q0,8 -8,8 H30 q-8,0 -8,-8 V52 q0,-8 8,-8 Z"/>'
         '<circle cx="64" cy="70" r="17" fill="#3A3F48"/><circle cx="64" cy="70" r="11" fill="#6FA8FF"/>'
         '<circle cx="60" cy="66" r="3.5" fill="#FFFFFF" fill-opacity=".8"/>'
         '<circle cx="92" cy="53" r="3" fill="#3A3F48"/>')
    return ladrilho("#8C929C", "#262A31", g)


def l_galeria():
    g = (f'<rect x="26" y="32" width="76" height="62" rx="7" {BRANCO}/>'
         '<circle cx="84" cy="50" r="7" fill="#FFB400"/>'
         '<path d="M32,88 l22,-26 l14,16 l9,-9 l19,19 Z" fill="#E0307F"/>')
    return ladrilho("#FF9AD5", "#C81C72", g)


def l_calculadora():
    t = 'stroke="#FFFFFF" stroke-width="7" stroke-linecap="round"'
    g = (f'<path {t} d="M44,30 v24 M32,42 h24"/>'
         f'<path {t} d="M74,42 h22"/>'
         f'<path {t} d="M35,77 l18,18 M53,77 l-18,18"/>'
         f'<path {t} d="M74,80 h22 M74,92 h22"/>')
    return ladrilho("#FFB766", "#E4500B", g)


def l_relogio():
    g = (f'<circle cx="64" cy="62" r="38" {BRANCO}/>'
         + "".join(f'<circle cx="{64 + 30 * __import__("math").sin(k * 3.14159 / 6):.1f}" '
                   f'cy="{62 - 30 * __import__("math").cos(k * 3.14159 / 6):.1f}" r="{2.6 if k % 3 == 0 else 1.6}" '
                   'fill="#4B2DB8"/>' for k in range(12))
         + '<path d="M64,62 V40 M64,62 L80,70" stroke="#2B1A78" stroke-width="5" stroke-linecap="round"/>'
           '<path d="M64,62 L50,82" stroke="#FF4A6B" stroke-width="2.4" stroke-linecap="round"/>'
           '<circle cx="64" cy="62" r="4" fill="#FF4A6B"/>')
    return ladrilho("#A88BFF", "#3F23A8", g)


def l_agenda():
    """Calendário branco com faixa vermelha; o número do dia é escrito pelo launcher (muda todo dia)."""
    d_faixa = lin("faixa", (0, "#FF6B5E", None), (1, "#D41E2A", None))
    g = '<path d="M8,38 q0,-32 32,-32 h48 q32,0 32,32 v2 H8 Z" fill="url(#faixa)"/>'
    return ladrilho("#FFFFFF", "#ECEFF3", g, borda="#D5DAE1", extra_defs=d_faixa)


def l_musica():
    g = (f'<path {BRANCO} d="M52,32 L94,24 V82 a13,11 0 1 1 -8,-10 V42 L60,47 V90 a13,11 0 1 1 -8,-10 Z"/>')
    return ladrilho("#FF8A72", "#D11F3C", g)


def l_configuracoes():
    import math
    dentes = 8
    pts = []
    for i in range(dentes * 2):
        a0 = i * math.pi / dentes - math.pi / dentes / 2
        r = 40 if i % 2 == 0 else 31
        for da in (-0.17, 0.17):
            pts.append(f"{64 + r * math.cos(a0 + da):.1f},{62 + r * math.sin(a0 + da):.1f}")
    g = (f'<polygon points="{" ".join(pts)}" {BRANCO}/>'
         '<circle cx="64" cy="62" r="13" fill="#7A828E"/>')
    return ladrilho("#D5DAE1", "#5F6774", g)


def l_sobre():
    g = (f'<circle cx="64" cy="62" r="38" fill="none" stroke="#FFFFFF" stroke-width="7"/>'
         f'<circle cx="64" cy="42" r="6" {BRANCO}/>'
         '<path d="M64,56 V84" stroke="#FFFFFF" stroke-width="9" stroke-linecap="round"/>')
    return ladrilho("#62E6D6", "#0C8A80", g)


def l_ygara():
    """Ladrilho azul vazio: o globo do Ygara (com a canoa) é colado por cima em ladrilho_ygara()."""
    return ladrilho("#66C2FF", "#0A4FC8", "")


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
