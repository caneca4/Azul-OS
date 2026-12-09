#!/usr/bin/env python3
"""Gera os assets do Azul OS Mobile a partir do branding do PC (tudo desenhado do zero).

- Ícones em ladrilho: quadrado arredondado em degradê vivo com brilho de vidro e desenho branco
  (telefone, mensagens, câmera, contatos, relógio, agenda, música...). Nada copiado de outro sistema.
- Papel de parede "Aurora Vibrante" em retrato (720x1600, JPEG): faixas de luz coloridas.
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
# Ladrilho quadrado de cantos bem arredondados, em degradê vivo, com brilho de vidro na metade de
# cima e um desenho branco no meio (estética dos celulares coloridos dos anos 2010). Tudo desenhado
# aqui, do zero.
BRANCO = 'fill="#FFFFFF"'
SOMBRA_GLIFO = ('<filter id="sg" x="-20%" y="-20%" width="140%" height="140%">'
                '<feGaussianBlur in="SourceAlpha" stdDeviation="1.6"/><feOffset dy="2"/>'
                '<feComponentTransfer><feFuncA type="linear" slope="0.35"/></feComponentTransfer>'
                '<feMerge><feMergeNode/><feMergeNode in="SourceGraphic"/></feMerge></filter>')


def ladrilho(claro, escuro, glifo, borda=None, extra_defs=""):
    borda = borda or escuro
    d = (lin("fundo", (0, claro, None), (1, escuro, None))
         + lin("vidro", (0, "#FFFFFF", 0.75), (1, "#FFFFFF", 0.08))
         + SOMBRA_GLIFO + extra_defs)
    c = ('<g filter="url(#sombra)">'
         f'<rect x="8" y="6" width="112" height="112" rx="28" fill="url(#fundo)" stroke="{borda}" stroke-width="1.5"/>'
         '<path d="M10,36 q0,-28 28,-28 h52 q28,0 28,28 v14 q-54,16 -108,0 Z" fill="url(#vidro)"/>'
         '<rect x="9.5" y="7.5" width="109" height="109" rx="26.5" fill="none" stroke="#FFFFFF" '
         'stroke-opacity=".35" stroke-width="1.2"/>'
         f'<g filter="url(#sg)">{glifo}</g>'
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
    g = ('<path d="M9.5,34 q0,-26.5 26.5,-26.5 h56 q26.5,0 26.5,26.5 v4 H9.5 Z" fill="url(#faixa)"/>'
         '<circle cx="40" cy="22" r="4" fill="#FFFFFF"/><circle cx="88" cy="22" r="4" fill="#FFFFFF"/>')
    return ladrilho("#FFFFFF", "#D9DDE3", g, borda="#A9B0BA", extra_defs=d_faixa)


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
    """Papel de parede "Aurora Vibrante": faixas de luz curvas em violeta, magenta, laranja e azul,
    com brilhos. Desenhado aqui; sai em JPEG 720x1600 (leve para celulares fracos)."""
    import random
    random.seed(2010)
    W, H = 720, 1600
    defs = (
        '<linearGradient id="ceu" x1="0" y1="0" x2="0.35" y2="1">'
        '<stop offset="0" stop-color="#140A3C"/><stop offset=".32" stop-color="#4A1683"/>'
        '<stop offset=".58" stop-color="#B0227E"/><stop offset=".78" stop-color="#F2643A"/>'
        '<stop offset="1" stop-color="#2A0E5A"/></linearGradient>'
        '<linearGradient id="f1" x1="0" y1="0" x2="1" y2="0"><stop offset="0" stop-color="#FF4FD8" stop-opacity="0"/>'
        '<stop offset=".5" stop-color="#FF7BE5"/><stop offset="1" stop-color="#7A5CFF" stop-opacity="0"/></linearGradient>'
        '<linearGradient id="f2" x1="0" y1="0" x2="1" y2="0"><stop offset="0" stop-color="#3DB8FF" stop-opacity="0"/>'
        '<stop offset=".45" stop-color="#7FD8FF"/><stop offset="1" stop-color="#B36BFF" stop-opacity="0"/></linearGradient>'
        '<linearGradient id="f3" x1="0" y1="0" x2="1" y2="0"><stop offset="0" stop-color="#FFB23D" stop-opacity="0"/>'
        '<stop offset=".55" stop-color="#FFD36B"/><stop offset="1" stop-color="#FF4F7B" stop-opacity="0"/></linearGradient>'
        '<radialGradient id="sol" cx="520" cy="1020" r="420" gradientUnits="userSpaceOnUse">'
        '<stop offset="0" stop-color="#FFE7A8" stop-opacity=".85"/><stop offset=".35" stop-color="#FF8A4F" stop-opacity=".45"/>'
        '<stop offset="1" stop-color="#FF4F7B" stop-opacity="0"/></radialGradient>'
        '<filter id="desfoque" filterUnits="userSpaceOnUse" x="-300" y="-200" width="1400" height="2000"><feGaussianBlur stdDeviation="18"/></filter>'
        '<filter id="leve" filterUnits="userSpaceOnUse" x="-300" y="-200" width="1400" height="2000"><feGaussianBlur stdDeviation="3"/></filter>'
        '<radialGradient id="bolha"><stop offset="0" stop-color="#FFFFFF" stop-opacity=".55"/>'
        '<stop offset="1" stop-color="#FFFFFF" stop-opacity="0"/></radialGradient>'
    )
    faixas = [
        ("f1", "M-120,760 C120,560 360,980 840,640", 120, .55),
        ("f2", "M-140,900 C160,760 420,1120 860,820", 90, .5),
        ("f3", "M-100,1060 C200,900 460,1240 860,980", 110, .55),
        ("f1", "M-160,1240 C140,1120 480,1400 880,1160", 70, .4),
        ("f2", "M-120,420 C200,300 420,600 860,380", 60, .35),
    ]
    corpo = f'<rect width="{W}" height="{H}" fill="url(#ceu)"/><rect width="{W}" height="{H}" fill="url(#sol)"/>'
    for gid, d, larg, op in faixas:
        corpo += (f'<path d="{d}" stroke="url(#{gid})" stroke-width="{larg}" fill="none" opacity="{op}" '
                  'filter="url(#desfoque)"/>'
                  f'<path d="{d}" stroke="url(#{gid})" stroke-width="{max(3, larg // 14)}" fill="none" '
                  f'opacity="{min(1, op + .35)}" filter="url(#leve)"/>')
    for _ in range(26):  # bolhas de luz
        x, y, r = random.randint(0, W), random.randint(300, 1450), random.randint(8, 46)
        corpo += f'<circle cx="{x}" cy="{y}" r="{r}" fill="url(#bolha)" opacity="{random.uniform(.25, .7):.2f}"/>'
    for _ in range(40):  # estrelinhas
        x, y, r = random.randint(0, W), random.randint(0, 700), random.uniform(.8, 2.2)
        corpo += f'<circle cx="{x}" cy="{y}" r="{r:.1f}" fill="#FFFFFF" opacity="{random.uniform(.4, .9):.2f}"/>'
    s = (f'<svg xmlns="http://www.w3.org/2000/svg" width="{W}" height="{H}" viewBox="0 0 {W} {H}">'
         f'<defs>{defs}</defs>{corpo}</svg>')
    png = os.path.join(tempfile.gettempdir(), "azul-papel.png")
    render(s, png, W, H)
    from PIL import Image
    Image.open(png).convert("RGB").save(os.path.join(LAUNCHER_RES, "drawable-nodpi", "papel_de_parede.jpg"),
                                        quality=88, optimize=True, progressive=False)
    os.unlink(png)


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
