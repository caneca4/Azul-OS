#!/usr/bin/env python3
"""Gera o tema de ícones "Azul-2010" (esqueuomórfico, desenhado do zero).

Cada ícone imita um objeto real — vidro, metal, papel — com volume, brilho e
sombra, no espírito das interfaces de 2010. Nenhum desenho é copiado de outro
sistema. Saída: branding/icones/Azul-2010/{scalable,48x48,...}/apps/*.{svg,png}
Requer: rsvg-convert (librsvg2-bin).
"""
import os
import subprocess

RAIZ = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
TEMA = os.path.join(RAIZ, "icones", "Azul-2010")
TAMANHOS = (16, 22, 24, 32, 48, 64, 128, 256)


def svg(corpo, defs=""):
    return ('<?xml version="1.0" encoding="UTF-8"?>\n'
            '<svg xmlns="http://www.w3.org/2000/svg" width="128" height="128" viewBox="0 0 128 128">'
            f'<defs>{SOMBRA}{defs}</defs>{corpo}</svg>\n')


def lin(id_, *paradas, x1=0, y1=0, x2=0, y2=1):
    s = "".join(f'<stop offset="{o}" stop-color="{c}"' + (f' stop-opacity="{a}"' if a is not None else "") + "/>"
                for o, c, a in paradas)
    return f'<linearGradient id="{id_}" x1="{x1}" y1="{y1}" x2="{x2}" y2="{y2}">{s}</linearGradient>'


def rad(id_, cx, cy, r, *paradas, fx=None, fy=None):
    f = f' fx="{fx}" fy="{fy}"' if fx is not None else ""
    s = "".join(f'<stop offset="{o}" stop-color="{c}"' + (f' stop-opacity="{a}"' if a is not None else "") + "/>"
                for o, c, a in paradas)
    return (f'<radialGradient id="{id_}" cx="{cx}" cy="{cy}" r="{r}"{f} gradientUnits="userSpaceOnUse">'
            f'{s}</radialGradient>')


SOMBRA = ('<filter id="sombra" x="-20%" y="-20%" width="140%" height="150%">'
          '<feGaussianBlur in="SourceAlpha" stdDeviation="2.2"/><feOffset dy="2.5" result="b"/>'
          '<feComponentTransfer><feFuncA type="linear" slope="0.45"/></feComponentTransfer>'
          '<feMerge><feMergeNode/><feMergeNode in="SourceGraphic"/></feMerge></filter>')

# brilho de vidro reutilizável (arco claro na metade de cima)
BRILHO = lin("brilho", (0, "#FFFFFF", 0.85), (1, "#FFFFFF", 0.05))

ICONES = {}


def icone(*nomes):
    def reg(f):
        for n in nomes:
            ICONES[n] = f
        return f
    return reg


# ------------------------------------------------------------------ Arquivos
@icone("org.xfce.thunar", "thunar", "Thunar", "system-file-manager", "file-manager", "azul-arquivos")
def arquivos():
    d = (lin("aba", (0, "#8FC6F5", None), (1, "#4E95D9", None))
         + lin("frente", (0, "#A9D5FA", None), (0.5, "#6FB1EE", None), (1, "#3D86D3", None))
         + lin("papel", (0, "#FFFFFF", None), (1, "#E4E9EF", None)) + BRILHO)
    c = ('<g filter="url(#sombra)">'
         '<path d="M10,30 q0,-6 6,-6 h30 l8,8 h58 q6,0 6,6 v66 q0,6 -6,6 H16 q-6,0 -6,-6 Z" fill="url(#aba)" stroke="#2C6CB4" stroke-width="1.5"/>'
         '<rect x="22" y="34" width="84" height="44" rx="2" fill="url(#papel)" stroke="#B8C2CE"/>'
         '<path d="M30,44 h50 M30,52 h62 M30,60 h44" stroke="#C9D3DE" stroke-width="3" stroke-linecap="round"/>'
         '<path d="M6,52 q0,-6 6,-6 h104 q6,0 6,6 l-4,52 q-1,6 -7,6 H17 q-6,0 -7,-6 Z" fill="url(#frente)" stroke="#2C6CB4" stroke-width="1.5"/>'
         '<path d="M8,53 q0,-5 5,-5 h102 q5,0 5,5 l-1.5,20 q-56,10 -110,0 Z" fill="url(#brilho)" opacity=".55"/>'
         '<path d="M40,80 h48" stroke="#2E74C2" stroke-opacity=".45" stroke-width="3" stroke-linecap="round"/>'
         '</g>')
    return svg(c, d)


# ------------------------------------------------------------------ Navegador (globo)
@icone("ygara", "firefox-esr", "firefox", "web-browser", "internet-web-browser", "azul-navegador")
def navegador():
    """Ygara: globo reto (oceano, continentes, meridianos e paralelos) com uma canoa amarela na frente."""
    d = (rad("mar", 50, 42, 76, (0, "#9EDBFF", None), (0.5, "#2C8EEA", None), (1, "#0A3A88", None))
         + lin("terra", (0, "#A6E383", None), (1, "#3C962C", None))
         + rad("borda", 64, 64, 52, (0.80, "#000", 0), (1, "#001A40", 0.5))
         + BRILHO
         + lin("canoa", (0, "#FFE36B", None), (0.55, "#FECE01", None), (1, "#D99A00", None))
         + '<clipPath id="globo"><circle cx="64" cy="64" r="52"/></clipPath>')
    grade = ('<g fill="none" stroke="#FFFFFF" stroke-opacity=".38" stroke-width="1.6">'
             '<ellipse cx="64" cy="64" rx="18" ry="52"/>'
             '<ellipse cx="64" cy="64" rx="38" ry="52"/>'
             '<path d="M64,12 V116"/>'
             '<path d="M12,64 H116"/>'
             '<path d="M19,38 H109"/><path d="M19,90 H109"/>'
             '</g>')
    terra = ('<g fill="url(#terra)" stroke="#2A6E1E" stroke-opacity=".5" stroke-width="1">'
             # Américas (esquerda)
             '<path d="M30,30 q12,-8 26,-4 q4,6 -2,10 q-8,0 -10,8 q6,4 4,10 q-6,2 -10,-2 q-6,-4 -12,-2 q-4,-10 4,-20 Z"/>'
             '<path d="M44,66 q10,-2 14,6 q2,10 -4,18 q-4,10 -8,16 q-4,-2 -4,-12 q-2,-10 -6,-16 q0,-10 8,-12 Z"/>'
             # Europa/África (direita)
             '<path d="M74,26 q12,-4 22,4 q-2,6 -10,6 q-6,4 -2,8 q-8,2 -12,-4 q-4,-8 2,-14 Z"/>'
             '<path d="M72,50 q14,-4 24,4 q4,10 -2,18 q-6,8 -8,18 q-4,6 -8,-2 q-2,-10 -6,-16 q-6,-6 -4,-14 q0,-6 4,-8 Z"/>'
             '<path d="M100,84 q6,-2 8,4 q-2,6 -8,6 q-4,-4 0,-10 Z"/>'
             '</g>')
    c = ('<g filter="url(#sombra)">'
         '<circle cx="64" cy="64" r="52" fill="url(#mar)"/>'
         f'<g clip-path="url(#globo)">{terra}{grade}</g>'
         '<circle cx="64" cy="64" r="52" fill="url(#borda)"/>'
         '<ellipse cx="64" cy="38" rx="38" ry="24" fill="url(#brilho)" opacity=".75"/>'
         '<circle cx="64" cy="64" r="51.5" fill="none" stroke="#0A2F6E" stroke-opacity=".7" stroke-width="1.5"/>'
         # canoa (ygara, em tupi) navegando na frente do globo
         '<g transform="rotate(-8 64 96)">'
         '<path d="M6,84 Q14,94 26,97 Q64,104 102,97 Q114,94 122,84 '
         'Q116,104 98,109 Q64,116 30,109 Q12,104 6,84 Z" '
         'fill="url(#canoa)" stroke="#8A5A00" stroke-width="1.6" stroke-linejoin="round"/>'
         '<path d="M12,90 Q20,97 30,99.5 Q64,106 98,99.5 Q108,97 116,90" fill="none" stroke="#FFF6C8" '
         'stroke-opacity=".9" stroke-width="2" stroke-linecap="round"/>'
         '<path d="M28,106 Q64,113 100,106" fill="none" stroke="#A86E00" stroke-opacity=".55" stroke-width="1.5"/>'
         '</g>'
         '</g>')
    return svg(c, d)


def folha(cor_faixa, conteudo, defs_extra=""):
    d = (lin("folha", (0, "#FFFFFF", None), (1, "#E9EDF2", None))
         + lin("dobra", (0, "#FFFFFF", None), (1, "#C6CDD6", None)) + defs_extra)
    c = ('<g filter="url(#sombra)">'
         '<path d="M26,8 h56 l22,22 v86 q0,4 -4,4 H26 q-4,0 -4,-4 V12 q0,-4 4,-4 Z" fill="url(#folha)" stroke="#9AA6B4" stroke-width="1.5"/>'
         '<path d="M82,8 v18 q0,4 4,4 h18 Z" fill="url(#dobra)" stroke="#9AA6B4" stroke-width="1.5" stroke-linejoin="round"/>'
         f'<rect x="23" y="96" width="80" height="22" rx="1" fill="{cor_faixa}"/>'
         '<rect x="23" y="96" width="80" height="10" fill="#FFFFFF" fill-opacity=".28"/>'
         f'{conteudo}</g>')
    return svg(c, d)


# ------------------------------------------------------------------ Escritório
@icone("libreoffice-writer", "libreoffice-main", "x-office-document", "azul-texto")
def texto():
    linhas = "".join(f'<rect x="34" y="{y}" width="{w}" height="4" rx="2" fill="#9EA9B8"/>'
                     for y, w in ((32, 40), (42, 58), (52, 52), (62, 58), (72, 46), (82, 54)))
    caneta = ('<g transform="rotate(35 92 60)">'
              '<rect x="86" y="20" width="12" height="62" rx="3" fill="url(#caneta)" stroke="#0B3E8E"/>'
              '<rect x="86" y="20" width="5" height="62" rx="2" fill="#FFFFFF" fill-opacity=".35"/>'
              '<path d="M86,82 h12 l-6,16 Z" fill="#E8C34A" stroke="#8A6D10"/>'
              '<rect x="85" y="40" width="14" height="5" fill="#E8C34A"/></g>')
    d = lin("caneta", (0, "#4AA0FF", None), (1, "#0A57C2", None), x2=1, y2=0)
    return folha("#1F6FD6", linhas + caneta + '<text x="32" y="113" font-family="Noto Sans,sans-serif" font-weight="700" font-size="13" fill="#fff">TEXTO</text>', d)


@icone("libreoffice-calc", "x-office-spreadsheet", "azul-planilha")
def planilha():
    grade = '<rect x="32" y="28" width="62" height="60" fill="#FFFFFF" stroke="#A8B3C0"/>'
    grade += "".join(f'<path d="M32,{y} h62" stroke="#C7CFD9"/>' for y in range(38, 88, 10))
    grade += "".join(f'<path d="M{x},28 v60" stroke="#C7CFD9"/>' for x in (52, 72))
    grade += '<rect x="32" y="28" width="62" height="10" fill="#DDE6F0" stroke="#A8B3C0"/>'
    barras = "".join(f'<rect x="{x}" y="{88-h}" width="11" height="{h}" fill="url(#barra)" stroke="#1E7A1E"/>'
                     for x, h in ((38, 20), (54, 34), (70, 44)))
    d = lin("barra", (0, "#8BE07A", None), (1, "#2E9A2E", None), x2=1, y2=0)
    return folha("#2E9A2E", grade + barras + '<text x="32" y="113" font-family="Noto Sans,sans-serif" font-weight="700" font-size="13" fill="#fff">PLANILHA</text>', d)


@icone("libreoffice-impress", "x-office-presentation", "azul-apresentacao")
def apresentacao():
    d = (lin("quadro", (0, "#FFFFFF", None), (1, "#DCE3EA", None))
         + lin("madeira", (0, "#C98B4E", None), (1, "#8A5526", None), x2=1, y2=0)
         + lin("fatia", (0, "#FFB347", None), (1, "#E86A10", None)))
    c = ('<g filter="url(#sombra)">'
         '<path d="M40,96 L28,124 M88,96 L100,124 M64,96 v26" stroke="url(#madeira)" stroke-width="6" stroke-linecap="round"/>'
         '<rect x="10" y="14" width="108" height="80" rx="4" fill="url(#quadro)" stroke="#7D8895" stroke-width="2"/>'
         '<rect x="10" y="10" width="108" height="8" rx="3" fill="url(#madeira)"/>'
         '<circle cx="48" cy="56" r="24" fill="#4A90E2" stroke="#1F5FAF"/>'
         '<path d="M48,56 V32 A24,24 0 0 1 70,64 Z" fill="url(#fatia)" stroke="#B4500C"/>'
         '<path d="M48,56 L70,64 A24,24 0 0 1 40,79 Z" fill="#FECE01" stroke="#B08E00"/>'
         '<rect x="80" y="40" width="28" height="4" rx="2" fill="#9EA9B8"/><rect x="80" y="50" width="22" height="4" rx="2" fill="#9EA9B8"/>'
         '<rect x="80" y="60" width="26" height="4" rx="2" fill="#9EA9B8"/>'
         '<path d="M12,16 h104 v26 q-52,10 -104,0 Z" fill="#FFFFFF" fill-opacity=".35"/>'
         '</g>')
    return svg(c, d)


@icone("atril", "org.gnome.Evince", "evince", "application-pdf", "azul-pdf")
def pdf():
    linhas = "".join(f'<rect x="34" y="{y}" width="{w}" height="4" rx="2" fill="#9EA9B8"/>'
                     for y, w in ((32, 56), (42, 60), (52, 48), (62, 58), (72, 40)))
    lupa = ('<circle cx="86" cy="70" r="16" fill="url(#vidro)" stroke="#5A6472" stroke-width="5"/>'
            '<path d="M97,82 l14,14" stroke="#3A414B" stroke-width="9" stroke-linecap="round"/>'
            '<ellipse cx="81" cy="64" rx="8" ry="5" fill="#FFFFFF" fill-opacity=".8"/>')
    d = rad("vidro", 86, 70, 16, (0, "#E8F4FF", 0.9), (1, "#9CC8F0", 0.6))
    return folha("#C9302C", linhas + lupa + '<text x="32" y="113" font-family="Noto Sans,sans-serif" font-weight="700" font-size="13" fill="#fff">PDF</text>', d)


# ------------------------------------------------------------------ Mídia
@icone("vlc", "multimedia-video-player", "applications-multimedia", "azul-video")
def video():
    d = (lin("tela", (0, "#2B3440", None), (1, "#0B0F14", None))
         + lin("moldura", (0, "#E9EDF1", None), (0.5, "#B9C1CA", None), (1, "#8C95A0", None))
         + rad("play", 64, 56, 30, (0, "#FFE680", None), (1, "#F0A800", None)) + BRILHO)
    furos = "".join(f'<rect x="{x}" y="20" width="8" height="6" rx="1" fill="#0B0F14"/>'
                    f'<rect x="{x}" y="102" width="8" height="6" rx="1" fill="#0B0F14"/>' for x in range(16, 112, 14))
    c = ('<g filter="url(#sombra)">'
         '<rect x="8" y="14" width="112" height="100" rx="8" fill="url(#moldura)" stroke="#6B7480" stroke-width="1.5"/>'
         f'{furos}'
         '<rect x="16" y="32" width="96" height="64" rx="3" fill="url(#tela)"/>'
         '<circle cx="64" cy="64" r="24" fill="url(#play)" stroke="#9C6E00" stroke-width="1.5"/>'
         '<path d="M56,50 L80,64 L56,78 Z" fill="#FFFFFF"/>'
         '<ellipse cx="64" cy="54" rx="18" ry="10" fill="url(#brilho)" opacity=".7"/>'
         '<path d="M16,32 h96 v18 q-48,8 -96,0 Z" fill="#FFFFFF" fill-opacity=".1"/>'
         '</g>')
    return svg(c, d)


@icone("org.xfce.ristretto", "ristretto", "image-viewer", "eog", "azul-imagens")
def imagens():
    d = (lin("ceu", (0, "#6FB8FF", None), (1, "#CFE8FF", None))
         + lin("monte", (0, "#7CC860", None), (1, "#2F7F22", None)))
    def foto(t, x, y, interno=""):
        return (f'<g transform="rotate({t} {x+42} {y+34})">'
                f'<rect x="{x}" y="{y}" width="84" height="68" fill="#FFFFFF" stroke="#A9B2BE"/>'
                f'<rect x="{x+6}" y="{y+6}" width="72" height="50" fill="url(#ceu)"/>{interno}</g>')
    paisagem = ('<path d="M24,82 l18,-22 l12,12 l16,-24 l22,34 Z" fill="url(#monte)"/>'
                '<circle cx="80" cy="44" r="7" fill="#FECE01"/>')
    c = ('<g filter="url(#sombra)">' + foto(-12, 14, 30) + foto(8, 30, 22)
         + foto(-3, 20, 26, paisagem.replace("M24,82", "M26,82")) + '</g>')
    return svg(c, d)


# ------------------------------------------------------------------ Acessórios
@icone("accessories-calculator", "galculator", "org.gnome.Calculator", "azul-calculadora")
def calculadora():
    d = (lin("metal", (0, "#F4F6F8", None), (0.5, "#C9CED4", None), (1, "#A2A9B1", None))
         + lin("visor", (0, "#C9E3C2", None), (1, "#9FC497", None))
         + lin("tecla", (0, "#FFFFFF", None), (1, "#D4D9DF", None))
         + lin("laranja", (0, "#FFC266", None), (1, "#F07B00", None)))
    teclas = ""
    for lin_ in range(4):
        for col in range(4):
            x, y = 26 + col * 20, 52 + lin_ * 16
            cor = "url(#laranja)" if col == 3 else "url(#tecla)"
            teclas += f'<rect x="{x}" y="{y}" width="16" height="12" rx="3" fill="{cor}" stroke="#8C949E"/>'
    c = ('<g filter="url(#sombra)">'
         '<rect x="18" y="8" width="92" height="114" rx="10" fill="url(#metal)" stroke="#6F7782" stroke-width="1.5"/>'
         '<rect x="26" y="18" width="76" height="26" rx="3" fill="url(#visor)" stroke="#5E6B5A"/>'
         '<text x="98" y="38" text-anchor="end" font-family="DejaVu Sans Mono,monospace" font-size="16" fill="#2A3A28">1.985</text>'
         f'{teclas}'
         '<rect x="26" y="116" width="76" height="2" fill="#FFFFFF" fill-opacity=".5"/>'
         '<path d="M20,10 h88 v30 q-44,8 -88,0 Z" fill="#FFFFFF" fill-opacity=".35"/>'
         '</g>')
    return svg(c, d)


@icone("com.github.maoschanz.drawing", "drawing", "applications-graphics", "kolourpaint", "azul-pintura")
def pintura():
    """Paleta de madeira com tintas e um pincel, estilo programa de pintura."""
    d = (lin("madeira", (0, "#F2C98A", None), (0.5, "#D9A25C", None), (1, "#B07434", None))
         + lin("cabo", (0, "#E85A3C", None), (1, "#A8261A", None), x2=1, y2=0)
         + lin("virola", (0, "#F4F6F8", None), (1, "#9AA3AD", None), x2=1, y2=0)
         + BRILHO)
    tintas = ""
    for cx, cy, cor in ((40, 40, "#E53935"), (64, 30, "#FECE01"), (88, 38, "#43A047"),
                        (34, 66, "#0A77FB"), (44, 90, "#8E24AA")):
        tintas += (f'<ellipse cx="{cx}" cy="{cy + 1.5}" rx="9" ry="7.5" fill="#000" fill-opacity=".18"/>'
                   f'<ellipse cx="{cx}" cy="{cy}" rx="9" ry="7.5" fill="{cor}"/>'
                   f'<ellipse cx="{cx - 2.5}" cy="{cy - 3}" rx="4" ry="2.2" fill="#FFFFFF" fill-opacity=".6"/>')
    paleta = ('M64,12 C96,12 118,30 118,56 C118,74 104,80 92,78 C82,76 76,82 80,92 '
              'C84,104 76,116 58,116 C30,116 10,96 10,64 C10,34 32,12 64,12 Z')
    c = ('<g filter="url(#sombra)">'
         f'<path d="{paleta}" fill="url(#madeira)" stroke="#7A4A1A" stroke-width="1.5"/>'
         '<ellipse cx="68" cy="94" rx="7" ry="6" fill="#7A4A1A" fill-opacity=".55"/>'
         f'<path d="{paleta}" fill="url(#brilho)" opacity=".35"/>'
         f'{tintas}'
         '<g transform="rotate(-40 92 84)">'
         '<rect x="87" y="70" width="10" height="52" rx="4" fill="url(#cabo)" stroke="#6E1A10"/>'
         '<rect x="86" y="58" width="12" height="14" fill="url(#virola)" stroke="#5E6670"/>'
         '<path d="M86,58 q6,-26 12,0 Z" fill="#3A2A1A"/>'
         '<path d="M88,52 q4,-14 8,0 Z" fill="#0A77FB"/>'
         '</g></g>')
    return svg(c, d)


@icone("pychess", "org.gnome.Chess", "gnome-chess", "chess", "applications-games", "azul-xadrez")
def xadrez():
    """Tabuleiro de madeira em perspectiva com um cavalo preto envernizado."""
    d = (lin("claro", (0, "#F6E3C0", None), (1, "#E2C48E", None))
         + lin("escuro", (0, "#A0662E", None), (1, "#6E3E14", None))
         + lin("lateral", (0, "#7A4A1A", None), (1, "#4A2A0C", None))
         + lin("peca", (0, "#5A6270", None), (0.45, "#1E232B", None), (1, "#05070A", None), x2=1, y2=0)
         + BRILHO)
    # tabuleiro 4x4 visto em perspectiva (losango achatado)
    def ponto(i, j):
        return 64 + (i - j) * 13, 66 + (i + j) * 6.5

    casas = ""
    for i in range(4):
        for j in range(4):
            a, b, c2, d2 = ponto(i, j), ponto(i + 1, j), ponto(i + 1, j + 1), ponto(i, j + 1)
            cor = "url(#claro)" if (i + j) % 2 == 0 else "url(#escuro)"
            casas += (f'<path d="M{a[0]},{a[1]} L{b[0]},{b[1]} L{c2[0]},{c2[1]} L{d2[0]},{d2[1]} Z" '
                      f'fill="{cor}"/>')
    topo, dir_, base, esq = ponto(0, 0), ponto(4, 0), ponto(4, 4), ponto(0, 4)
    contorno = f"M{topo[0]},{topo[1]} L{dir_[0]},{dir_[1]} L{base[0]},{base[1]} L{esq[0]},{esq[1]} Z"
    laterais = (f'<path d="M{esq[0]},{esq[1]} L{base[0]},{base[1]} L{base[0]},{base[1] + 9} L{esq[0]},{esq[1] + 9} Z" fill="url(#lateral)"/>'
                f'<path d="M{base[0]},{base[1]} L{dir_[0]},{dir_[1]} L{dir_[0]},{dir_[1] + 9} L{base[0]},{base[1] + 9} Z" fill="#5A3412"/>')
    cavalo = ('<g transform="translate(40 4)">'
              '<ellipse cx="24" cy="92" rx="22" ry="6" fill="#000" fill-opacity=".3"/>'
              '<path d="M6,90 h36 q2,-8 -6,-10 h-24 q-8,2 -6,10 Z" fill="url(#peca)" stroke="#000" stroke-width="1"/>'
              '<path d="M12,80 C10,64 18,56 22,48 C14,52 8,52 4,46 C2,40 10,30 18,24 C20,16 26,12 30,12 '
              'L32,6 L36,14 C46,20 48,36 44,52 C42,62 40,70 38,80 Z" fill="url(#peca)" stroke="#000" stroke-width="1.2" stroke-linejoin="round"/>'
              '<circle cx="24" cy="26" r="2.2" fill="#E8EEF6"/>'
              '<path d="M30,14 C40,20 42,34 40,46" fill="none" stroke="#FFFFFF" stroke-opacity=".55" stroke-width="2.5" stroke-linecap="round"/>'
              '<path d="M10,84 h26" stroke="#FFFFFF" stroke-opacity=".35" stroke-width="1.5"/>'
              '</g>')
    c = ('<g filter="url(#sombra)">'
         f'{laterais}{casas}'
         f'<path d="{contorno}" fill="none" stroke="#3A200A" stroke-width="1.5" stroke-linejoin="round"/>'
         f'<path d="{contorno}" fill="url(#brilho)" opacity=".25"/>'
         f'{cavalo}</g>')
    return svg(c, d)


@icone("org.xfce.mousepad", "mousepad", "accessories-text-editor", "text-editor", "azul-notas")
def notas():
    d = (lin("bloco", (0, "#FFF6B8", None), (1, "#F4E27A", None))
         + lin("lapis", (0, "#FFD34D", None), (1, "#E09A00", None), x2=1, y2=0))
    linhas = "".join(f'<path d="M26,{y} h70" stroke="#C9B85A" stroke-width="1.5"/>' for y in range(44, 112, 12))
    espiral = "".join(f'<rect x="{x}" y="8" width="5" height="16" rx="2.5" fill="#B8BEC6" stroke="#6F7782"/>'
                      for x in range(28, 100, 12))
    c = ('<g filter="url(#sombra)">'
         '<rect x="18" y="16" width="86" height="104" rx="4" fill="url(#bloco)" stroke="#B49A2A" stroke-width="1.5"/>'
         '<path d="M34,16 v104" stroke="#E88" stroke-width="1.5"/>'
         f'{linhas}{espiral}'
         '<g transform="rotate(40 96 70)">'
         '<rect x="90" y="24" width="12" height="70" fill="url(#lapis)" stroke="#8A6200"/>'
         '<rect x="90" y="24" width="12" height="9" fill="#F49AC1" stroke="#A85A7E"/>'
         '<rect x="90" y="33" width="12" height="5" fill="#C5CBD2"/>'
         '<path d="M90,94 h12 l-6,14 Z" fill="#F2D3A2" stroke="#8A6200"/><path d="M94,103 h4 l-2,5 Z" fill="#333"/>'
         '</g></g>')
    return svg(c, d)


@icone("org.xfce.terminal", "xfce4-terminal", "utilities-terminal", "terminal", "azul-terminal")
def terminal():
    d = (lin("aro", (0, "#EEF1F4", None), (0.5, "#B3BAC3", None), (1, "#7D8692", None))
         + lin("tela", (0, "#26303B", None), (1, "#05080B", None)) + BRILHO)
    c = ('<g filter="url(#sombra)">'
         '<rect x="8" y="14" width="112" height="96" rx="10" fill="url(#aro)" stroke="#5F6873" stroke-width="1.5"/>'
         '<rect x="16" y="22" width="96" height="80" rx="4" fill="url(#tela)"/>'
         '<text x="24" y="50" font-family="DejaVu Sans Mono,monospace" font-weight="700" font-size="20" fill="#6CFF6C">&gt;_</text>'
         '<rect x="24" y="60" width="52" height="4" fill="#6CFF6C" fill-opacity=".5"/>'
         '<rect x="24" y="70" width="36" height="4" fill="#6CFF6C" fill-opacity=".35"/>'
         '<path d="M16,22 h96 v26 q-48,10 -96,0 Z" fill="url(#brilho)" opacity=".18"/>'
         '</g>')
    return svg(c, d)


def engrenagem(cx, cy, r, dentes, cor, borda):
    import math
    pts = []
    for i in range(dentes * 4):
        a = 2 * math.pi * i / (dentes * 4)
        rr = r if (i % 4) in (0, 1) else r * 0.8
        pts.append(f"{cx + rr * math.cos(a):.1f},{cy + rr * math.sin(a):.1f}")
    return (f'<polygon points="{" ".join(pts)}" fill="{cor}" stroke="{borda}" stroke-width="1.5" stroke-linejoin="round"/>'
            f'<circle cx="{cx}" cy="{cy}" r="{r*0.32:.1f}" fill="#5A626C" stroke="{borda}"/>'
            f'<circle cx="{cx}" cy="{cy}" r="{r*0.16:.1f}" fill="#2B3036"/>')


@icone("org.xfce.settings.manager", "xfce-settings-manager", "preferences-system", "preferences-desktop",
       "applications-system", "azul-configuracoes")
def configuracoes():
    d = (rad("aco", 50, 44, 60, (0, "#FBFCFD", None), (0.6, "#BFC6CE", None), (1, "#868F9A", None))
         + rad("aco2", 84, 80, 40, (0, "#FFFFFF", None), (1, "#9BA3AD", None)))
    c = ('<g filter="url(#sombra)">'
         + engrenagem(52, 54, 40, 10, "url(#aco)", "#5D6672")
         + engrenagem(90, 90, 26, 8, "url(#aco2)", "#5D6672")
         + '<ellipse cx="44" cy="34" rx="18" ry="8" fill="#FFFFFF" fill-opacity=".55"/>'
         '</g>')
    return svg(c, d)


@icone("computer", "azul-sobre", "system-help", "help-about")
def computador():
    d = (lin("caixa", (0, "#F7F8FA", None), (1, "#C4CAD1", None))
         + lin("tela", (0, "#5DB0FF", None), (0.6, "#1E6FD6", None), (1, "#0B3E8E", None))
         + lin("pe", (0, "#D9DEE3", None), (1, "#8E97A2", None)) + BRILHO)
    c = ('<g filter="url(#sombra)">'
         '<path d="M50,92 h28 l6,20 H44 Z" fill="url(#pe)" stroke="#6F7782"/>'
         '<rect x="34" y="110" width="60" height="8" rx="4" fill="url(#pe)" stroke="#6F7782"/>'
         '<rect x="8" y="14" width="112" height="80" rx="7" fill="url(#caixa)" stroke="#6F7782" stroke-width="1.5"/>'
         '<rect x="15" y="21" width="98" height="62" rx="2" fill="url(#tela)" stroke="#3A4450"/>'
         '<path d="M15,70 q30,-16 98,-24 v37 H15 Z" fill="#FFFFFF" fill-opacity=".15"/>'
         '<path d="M15,74 q40,-14 98,-20" stroke="#FECE01" stroke-width="2" fill="none" stroke-opacity=".9"/>'
         '<path d="M15,21 h98 v24 q-49,8 -98,0 Z" fill="url(#brilho)" opacity=".35"/>'
         '</g>')
    return svg(c, d)


# ------------------------------------------------------------------ Sistema
def lixeira(cheia):
    d = (lin("metal", (0, "#7D8692", None), (0.25, "#F2F4F6", None), (0.55, "#B9C0C8", None), (1, "#6B7480", None), x2=1, y2=0)
         + lin("boca", (0, "#3A414A", None), (1, "#9AA3AD", None)))
    malha = "".join(f'<path d="M{x},34 L{x + (x - 64) * -0.12:.1f},116" stroke="#59626D" stroke-opacity=".55" stroke-width="1.2"/>'
                    for x in range(30, 100, 7))
    malha += "".join(f'<path d="M{26 + i*0.6:.1f},{y} H{102 - i*0.6:.1f}" stroke="#59626D" stroke-opacity=".45" stroke-width="1"/>'
                     for i, y in enumerate(range(44, 116, 9)))
    papeis = ('<path d="M40,30 l10,-18 l22,6 l-6,16 Z" fill="#FFFFFF" stroke="#9AA6B4"/>'
              '<path d="M62,30 l18,-14 l14,16 l-12,6 Z" fill="#F6F0C8" stroke="#B3A35A"/>'
              '<path d="M48,30 q8,-10 22,-4 l-2,6 Z" fill="#DDE8F5" stroke="#8FA3BC"/>') if cheia else ""
    c = ('<g filter="url(#sombra)">'
         f'{papeis}'
         '<path d="M24,34 L32,116 q1,6 8,6 h48 q7,0 8,-6 L104,34 Z" fill="url(#metal)" stroke="#4E5661" stroke-width="1.5"/>'
         f'{malha}'
         '<ellipse cx="64" cy="34" rx="40" ry="8" fill="url(#boca)" stroke="#4E5661" stroke-width="1.5"/>'
         '<ellipse cx="64" cy="33" rx="37" ry="6" fill="none" stroke="#FFFFFF" stroke-opacity=".7"/>'
         '<path d="M40,40 L45,114" stroke="#FFFFFF" stroke-opacity=".6" stroke-width="4" stroke-linecap="round"/>'
         '</g>')
    return svg(c, d)


ICONES["user-trash"] = lambda: lixeira(False)
ICONES["user-trash-full"] = lambda: lixeira(True)


@icone("system-software-install", "calamares", "install-debian", "azul-instalar")
def instalar():
    d = (lin("disco", (0, "#F2F4F6", None), (0.5, "#C2C9D0", None), (1, "#8A939E", None))
         + lin("seta", (0, "#6FB8FF", None), (1, "#0A62D9", None)) + BRILHO)
    c = ('<g filter="url(#sombra)">'
         '<rect x="12" y="66" width="104" height="48" rx="8" fill="url(#disco)" stroke="#5F6873" stroke-width="1.5"/>'
         '<rect x="22" y="94" width="50" height="6" rx="3" fill="#5F6873" fill-opacity=".5"/>'
         '<circle cx="100" cy="97" r="4" fill="#6CFF6C" stroke="#2E7A2E"/>'
         '<path d="M14,68 h100 v14 q-50,6 -100,0 Z" fill="#FFFFFF" fill-opacity=".5"/>'
         '<path d="M50,10 h28 v30 h18 L64,72 L32,40 h18 Z" fill="url(#seta)" stroke="#073F8E" stroke-width="2" stroke-linejoin="round"/>'
         '<path d="M52,12 h24 v14 q-12,4 -24,0 Z" fill="#FFFFFF" fill-opacity=".45"/>'
         '</g>')
    return svg(c, d)


@icone("synaptic", "system-software-update", "package-x-generic", "azul-pacotes")
def pacotes():
    d = (lin("papelao", (0, "#E8C28C", None), (1, "#B98446", None))
         + lin("lado", (0, "#C9995C", None), (1, "#93622C", None)))
    c = ('<g filter="url(#sombra)">'
         '<path d="M16,44 L64,24 L112,44 L64,64 Z" fill="#F1D3A6" stroke="#7A5224" stroke-width="1.5"/>'
         '<path d="M16,44 L64,64 V118 L16,98 Z" fill="url(#papelao)" stroke="#7A5224" stroke-width="1.5"/>'
         '<path d="M112,44 L64,64 V118 L112,98 Z" fill="url(#lado)" stroke="#7A5224" stroke-width="1.5"/>'
         '<path d="M40,34 L88,54 V70 L80,66 V58 L32,38 Z" fill="#F7E3C2" stroke="#7A5224"/>'
         '<path d="M24,74 l30,12" stroke="#0A77FB" stroke-width="6" stroke-linecap="round"/>'
         '</g>')
    return svg(c, d)


INDEX = """[Icon Theme]
Name=Azul-2010
Comment=Ícones esqueuomórficos do Azul OS (estética 2010)
Inherits=Faenza,elementary-xfce,gnome,hicolor
Example=org.xfce.thunar
Directories={dirs}

{secoes}
"""


def main():
    import shutil
    if os.path.isdir(TEMA):
        shutil.rmtree(TEMA)
    dirs, secoes = [], []
    os.makedirs(f"{TEMA}/scalable/apps")
    dirs.append("scalable/apps")
    secoes.append("[scalable/apps]\nSize=128\nMinSize=8\nMaxSize=512\nType=Scalable\nContext=Applications\n")
    for nome, f in ICONES.items():
        with open(f"{TEMA}/scalable/apps/{nome}.svg", "w") as fh:
            fh.write(f())
    for t in TAMANHOS:
        d = f"{t}x{t}/apps"
        os.makedirs(f"{TEMA}/{d}")
        dirs.append(d)
        secoes.append(f"[{d}]\nSize={t}\nContext=Applications\nType=Fixed\n")
        for nome in ICONES:
            subprocess.run(["rsvg-convert", "-w", str(t), "-h", str(t),
                            f"{TEMA}/scalable/apps/{nome}.svg", "-o", f"{TEMA}/{d}/{nome}.png"], check=True)
    with open(f"{TEMA}/index.theme", "w") as fh:
        fh.write(INDEX.format(dirs=",".join(dirs), secoes="\n".join(secoes)))
    print(f"ok: {len(ICONES)} nomes de ícone")


if __name__ == "__main__":
    main()
