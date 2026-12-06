#!/usr/bin/env python3
"""Gera os assets do visual clássico do Azul OS (tudo desenhado do zero).

Saída:
  branding/xfwm4/Azul-Classico/xfwm4/   tema de janelas (botões redondos à esquerda)
  branding/painel/                      fundos da barra superior e do dock de vidro
  branding/wallpaper/azul-aurora*.png   papel de parede padrão

Requer: rsvg-convert (librsvg2-bin).
"""
import os
import subprocess
import tempfile

RAIZ = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
XFWM = os.path.join(RAIZ, "xfwm4", "Azul-Classico", "xfwm4")
PAINEL = os.path.join(RAIZ, "painel")
WALL = os.path.join(RAIZ, "wallpaper")

TITULO_H = 24


def png(svg, destino, w, h):
    with tempfile.NamedTemporaryFile("w", suffix=".svg", delete=False) as f:
        f.write(svg)
        nome = f.name
    subprocess.run(["rsvg-convert", "-w", str(w), "-h", str(h), nome, "-o", destino], check=True)
    os.unlink(nome)


def svg(w, h, corpo, defs=""):
    return (f'<svg xmlns="http://www.w3.org/2000/svg" width="{w}" height="{h}" '
            f'viewBox="0 0 {w} {h}"><defs>{defs}</defs>{corpo}</svg>')


# ---------------- Tema de janelas (xfwm4) ----------------
GRAD = {
    "active": ("#F4F4F4", "#D2D2D2", "#9C9C9C"),
    "inactive": ("#F7F7F7", "#E9E9E9", "#BDBDBD"),
}


def faixa_titulo(estado, largura, cantos=None):
    topo, base, borda = GRAD[estado]
    defs = (f'<linearGradient id="g" x1="0" y1="0" x2="0" y2="1">'
            f'<stop offset="0" stop-color="{topo}"/><stop offset="1" stop-color="{base}"/></linearGradient>')
    if cantos == "esq":
        corpo = (f'<path d="M0,{TITULO_H} V6 A6,6 0 0 1 6,0 H{largura} V{TITULO_H} Z" fill="url(#g)"/>'
                 f'<path d="M0.5,{TITULO_H} V6 A5.5,5.5 0 0 1 6,0.5 H{largura}" fill="none" stroke="{borda}"/>'
                 f'<path d="M1.5,{TITULO_H} V6.5 A4.5,4.5 0 0 1 6,1.5 H{largura}" fill="none" stroke="#FFFFFF" stroke-opacity=".7"/>')
    elif cantos == "dir":
        corpo = (f'<path d="M0,0 H{largura-6} A6,6 0 0 1 {largura},6 V{TITULO_H} H0 Z" fill="url(#g)"/>'
                 f'<path d="M0,0.5 H{largura-6} A5.5,5.5 0 0 1 {largura-0.5},6 V{TITULO_H}" fill="none" stroke="{borda}"/>'
                 f'<path d="M0,1.5 H{largura-6} A4.5,4.5 0 0 1 {largura-1.5},6.5 V{TITULO_H}" fill="none" stroke="#FFFFFF" stroke-opacity=".7"/>')
    else:
        corpo = (f'<rect width="{largura}" height="{TITULO_H}" fill="url(#g)"/>'
                 f'<rect width="{largura}" height="1" fill="{borda}"/>'
                 f'<rect y="1" width="{largura}" height="1" fill="#FFFFFF" fill-opacity=".7"/>')
    corpo += f'<rect y="{TITULO_H-1}" width="{largura}" height="1" fill="{borda}"/>'
    return svg(largura, TITULO_H, corpo, defs)


# Botões: fechar = vermelho, minimizar = amarelo da bandeira, maximizar = azul da bandeira
CORES = {"close": "#F0473E", "hide": "#FECE01", "maximize": "#0A77FB", "maximize-toggled": "#0A77FB"}
GLIFO = {
    "close": '<path d="M7.6,7.6 L12.4,12.4 M12.4,7.6 L7.6,12.4" stroke="#5a0c08" stroke-width="1.4" stroke-linecap="round"/>',
    "hide": '<path d="M7,10 H13" stroke="#6b5200" stroke-width="1.6" stroke-linecap="round"/>',
    "maximize": '<path d="M7,10 H13 M10,7 V13" stroke="#032f66" stroke-width="1.5" stroke-linecap="round"/>',
    "maximize-toggled": '<path d="M7,10 H13" stroke="#032f66" stroke-width="1.5" stroke-linecap="round"/><path d="M8,8 L12,12" stroke="#032f66" stroke-width="1.2" stroke-linecap="round"/>',
}


def botao(cor, glifo, escuro=False):
    W, H = 20, TITULO_H
    topo, base, borda = GRAD["active"]
    defs = (f'<linearGradient id="g" x1="0" y1="0" x2="0" y2="1">'
            f'<stop offset="0" stop-color="{topo}"/><stop offset="1" stop-color="{base}"/></linearGradient>'
            f'<radialGradient id="b" cx="10" cy="13" r="8" gradientUnits="userSpaceOnUse">'
            f'<stop offset="0" stop-color="#FFFFFF" stop-opacity=".55"/>'
            f'<stop offset=".55" stop-color="{cor}" stop-opacity="0"/></radialGradient>'
            f'<linearGradient id="h" x1="0" y1="0" x2="0" y2="1">'
            f'<stop offset="0" stop-color="#FFFFFF" stop-opacity=".9"/>'
            f'<stop offset="1" stop-color="#FFFFFF" stop-opacity="0"/></linearGradient>')
    fundo = (f'<rect width="{W}" height="{H}" fill="url(#g)"/><rect width="{W}" height="1" fill="{borda}"/>'
             f'<rect y="1" width="{W}" height="1" fill="#FFFFFF" fill-opacity=".7"/>'
             f'<rect y="{H-1}" width="{W}" height="1" fill="{borda}"/>')
    if cor is None:
        return svg(W, H, fundo, defs)
    sombra = "#00000055"
    circ = (f'<g transform="translate(0,2)">'
            f'<circle cx="10" cy="10" r="6.5" fill="{cor}" stroke="{sombra}"/>'
            f'<circle cx="10" cy="10" r="6.5" fill="url(#b)"/>'
            f'<ellipse cx="10" cy="7" rx="4.2" ry="2.6" fill="url(#h)"/>'
            + (f'<circle cx="10" cy="10" r="6.5" fill="#000" fill-opacity=".18"/>' if escuro else "")
            + (glifo or "") + '</g>')
    return svg(W, H, fundo + circ, defs)


def gerar_xfwm():
    os.makedirs(XFWM, exist_ok=True)
    for est in ("active", "inactive"):
        _, _, borda = GRAD[est]
        png(faixa_titulo(est, 8, "esq"), f"{XFWM}/top-left-{est}.png", 8, TITULO_H)
        png(faixa_titulo(est, 8, "dir"), f"{XFWM}/top-right-{est}.png", 8, TITULO_H)
        for i in range(1, 6):
            png(faixa_titulo(est, 4), f"{XFWM}/title-{i}-{est}.png", 4, TITULO_H)
        for parte in ("left", "right", "bottom", "bottom-left", "bottom-right"):
            png(svg(2, 2, f'<rect width="2" height="2" fill="{borda}"/>'), f"{XFWM}/{parte}-{est}.png", 1, 1)
    cinza = "#C8C8C8"
    for nome, cor in CORES.items():
        png(botao(cor, None), f"{XFWM}/{nome}-active.png", 20, TITULO_H)
        png(botao(cor, GLIFO[nome]), f"{XFWM}/{nome}-prelight.png", 20, TITULO_H)
        png(botao(cor, GLIFO[nome], escuro=True), f"{XFWM}/{nome}-pressed.png", 20, TITULO_H)
        png(botao(cinza, None), f"{XFWM}/{nome}-inactive.png", 20, TITULO_H)
    # botões fora do layout padrão: espaços neutros
    for nome in ("menu", "shade", "stick", "shade-toggled", "stick-toggled"):
        for st in ("active", "inactive", "prelight", "pressed"):
            png(botao(None, None), f"{XFWM}/{nome}-{st}.png", 20, TITULO_H)
    with open(f"{XFWM}/themerc", "w") as f:
        f.write("""# Azul-Classico — tema de janelas do Azul OS
button_offset=4
button_spacing=0
button_layout=CHM|
title_alignment=center
full_width_title=true
title_vertical_offset_active=1
title_vertical_offset_inactive=1
active_text_color=#2A2A2A
inactive_text_color=#8C8C8C
title_shadow_active=false
title_shadow_inactive=false
shadow_delta_height=2
shadow_delta_width=0
shadow_delta_x=0
shadow_delta_y=-4
shadow_opacity=55
""")


# ---------------- Painéis ----------------
def gerar_paineis():
    os.makedirs(PAINEL, exist_ok=True)
    # Barra superior prateada
    defs = ('<linearGradient id="g" x1="0" y1="0" x2="0" y2="1">'
            '<stop offset="0" stop-color="#FBFBFB"/><stop offset=".5" stop-color="#EDEDED"/>'
            '<stop offset="1" stop-color="#D6D6D6"/></linearGradient>')
    png(svg(8, 28, '<rect width="8" height="28" fill="url(#g)"/><rect y="27" width="8" height="1" fill="#8E8E8E"/>', defs),
        f"{PAINEL}/barra-superior.png", 8, 28)
    # Dock de vidro (prateleira translúcida com brilho superior e reflexo)
    defs = ('<linearGradient id="g" x1="0" y1="0" x2="0" y2="1">'
            '<stop offset="0" stop-color="#FFFFFF" stop-opacity=".18"/>'
            '<stop offset=".55" stop-color="#E8F1FF" stop-opacity=".30"/>'
            '<stop offset=".56" stop-color="#C9D8EC" stop-opacity=".55"/>'
            '<stop offset="1" stop-color="#9DB3D1" stop-opacity=".70"/></linearGradient>')
    corpo = ('<rect width="8" height="76" fill="url(#g)"/>'
             '<rect width="8" height="1" fill="#FFFFFF" fill-opacity=".85"/>'
             '<rect y="1" width="8" height="1" fill="#FFFFFF" fill-opacity=".35"/>'
             '<rect y="75" width="8" height="1" fill="#2B4E80" fill-opacity=".6"/>')
    png(svg(8, 76, corpo, defs), f"{PAINEL}/dock-vidro.png", 8, 76)


# ---------------- Papel de parede "Aurora" ----------------
def gerar_wallpaper():
    defs = '''
    <radialGradient id="fundo" cx="1380" cy="640" r="1500" gradientUnits="userSpaceOnUse">
      <stop offset="0" stop-color="#5DAEFF"/><stop offset=".28" stop-color="#1B6FE0"/>
      <stop offset=".62" stop-color="#0A3C96"/><stop offset="1" stop-color="#03163F"/>
    </radialGradient>
    <radialGradient id="nucleo" cx="1380" cy="640" r="420" gradientUnits="userSpaceOnUse">
      <stop offset="0" stop-color="#FFFFFF" stop-opacity=".55"/><stop offset="1" stop-color="#FFFFFF" stop-opacity="0"/>
    </radialGradient>
    <filter id="glow" x="-20%" y="-20%" width="140%" height="140%"><feGaussianBlur stdDeviation="7"/></filter>
    <filter id="glow2" x="-20%" y="-20%" width="140%" height="140%"><feGaussianBlur stdDeviation="22"/></filter>
    '''
    arcos = ""
    # arcos concêntricos ao redor do núcleo luminoso, cada um cobrindo só parte da volta
    specs = [  # raio, opacidade, espessura, deslocamento do traço
        (300, .55, 2.5, 0), (380, .35, 1.5, 300), (470, .45, 3, 650), (560, .25, 1.2, 150),
        (660, .35, 2, 900), (780, .2, 1.2, 400), (920, .28, 2.2, 1300),
    ]
    import math
    for r, op, sw, off in specs:
        circ = 2 * math.pi * r
        dash = f"{circ*0.42:.0f} {circ*0.58:.0f}"
        arco = (f'<ellipse cx="1380" cy="640" rx="{r*1.25:.0f}" ry="{r*0.62:.0f}" fill="none" '
                f'stroke="#FFFFFF" stroke-opacity="{op}" stroke-width="{sw}" stroke-dasharray="{dash}" '
                f'stroke-dashoffset="{off}" stroke-linecap="round" transform="rotate(-18 1380 640)"/>')
        arcos += arco.replace(f'stroke-width="{sw}"', f'stroke-width="{sw*5}" filter="url(#glow)"').replace(
            f'stroke-opacity="{op}"', f'stroke-opacity="{op*0.5:.2f}"') + arco
    # um arco dourado (cor da bandeira)
    r = 520
    circ = 2 * math.pi * r
    ouro = (f'<ellipse cx="1380" cy="640" rx="{r*1.25:.0f}" ry="{r*0.62:.0f}" fill="none" stroke="#FECE01" '
            f'stroke-opacity="{{op}}" stroke-width="{{sw}}" stroke-dasharray="{circ*0.3:.0f} {circ*0.7:.0f}" '
            f'stroke-dashoffset="1100" stroke-linecap="round" transform="rotate(-18 1380 640)"{{f}}/>')
    arcos += ouro.format(op=.5, sw=12, f=' filter="url(#glow)"') + ouro.format(op=.95, sw=2.5, f="")
    corpo = ('<rect width="1920" height="1080" fill="url(#fundo)"/>'
             '<circle cx="1380" cy="640" r="420" fill="url(#nucleo)"/>'
             '<ellipse cx="1380" cy="640" rx="520" ry="120" fill="#FFFFFF" fill-opacity=".18" '
             'filter="url(#glow2)" transform="rotate(-18 1380 640)"/>' + arcos)
    s = svg(1920, 1080, corpo, defs)
    with open(f"{WALL}/azul-aurora.svg", "w") as f:
        f.write(s)
    png(s, f"{WALL}/azul-aurora.png", 1920, 1080)
    png(s, f"{WALL}/azul-aurora-4k.png", 3840, 2160)


if __name__ == "__main__":
    gerar_xfwm()
    gerar_paineis()
    gerar_wallpaper()
    print("ok")
