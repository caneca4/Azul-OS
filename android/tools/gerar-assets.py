#!/usr/bin/env python3
"""Gera os assets do Azul OS Mobile a partir do branding do PC (tudo desenhado do zero).

- Ícones Azul-2010: reaproveita branding/tools/gerar-icones.py (globo do Ygara, calculadora,
  imagens, configurações, computador) e acrescenta os ícones de celular no mesmo estilo
  (telefone, mensagens, câmera, contatos, relógio, agenda, música). Nada copiado de outro sistema.
- Papel de parede "Aurora" em retrato (1080x2400), recortado do SVG do PC.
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


# ------------------------------------------------------------------ ícones novos (celular)
def telefone():
    """Telefone de mesa antigo: base marfim com disco e fone preto brilhante."""
    d = (lin("base", (0, "#FFF8E6", None), (1, "#D8C9A3", None))
         + lin("fone", (0, "#5A5F66", None), (0.45, "#23272C", None), (1, "#0E1013", None))
         + rad("disco", 64, 82, 26, (0, "#FFFFFF", None), (1, "#C9CED4", None)))
    furos = "".join(
        f'<circle cx="{64 + 17 * __import__("math").cos(a):.1f}" cy="{82 + 17 * __import__("math").sin(a):.1f}" r="3.6" '
        'fill="#8A919A" stroke="#5D6672" stroke-width=".8"/>'
        for a in [i * 0.5 - 2.6 for i in range(10)])
    c = ('<g filter="url(#sombra)">'
         '<path d="M20,112 L32,58 q2,-8 10,-8 h44 q8,0 10,8 l12,54 q1,6 -6,6 H26 q-7,0 -6,-6 Z" '
         'fill="url(#base)" stroke="#8C7A4E" stroke-width="1.5"/>'
         '<circle cx="64" cy="82" r="26" fill="url(#disco)" stroke="#8C949E" stroke-width="1.2"/>'
         f'{furos}<circle cx="64" cy="82" r="8" fill="#FECE01" stroke="#B38E00"/>'
         '<path d="M10,40 q0,-18 18,-20 q36,-6 72,0 q18,2 18,20 q0,8 -8,8 h-14 q-6,0 -6,-6 v-4 q-26,-6 -52,0 v4 '
         'q0,6 -6,6 h-14 q-8,0 -8,-8 Z" fill="url(#fone)" stroke="#000" stroke-width="1"/>'
         '<path d="M20,30 q44,-12 88,0" stroke="#FFFFFF" stroke-opacity=".45" stroke-width="3" fill="none" '
         'stroke-linecap="round"/>'
         '</g>')
    return svg(c, d)


def mensagens():
    """Balão de conversa de vidro azul com linhas de texto."""
    d = (lin("balao", (0, "#8CCBFF", None), (0.5, "#2D8EF0", None), (1, "#0A5FC8", None)) + BRILHO)
    c = ('<g filter="url(#sombra)">'
         '<path d="M64,14 C34,14 10,32 10,56 c0,14 8,26 20,34 l-6,22 l26,-14 c4,1 9,1.5 14,1.5 '
         'c30,0 54,-19 54,-43 S94,14 64,14 Z" fill="url(#balao)" stroke="#0A4FA8" stroke-width="1.6"/>'
         '<path d="M36,46 h56 M36,58 h56 M36,70 h36" stroke="#FFFFFF" stroke-width="6" stroke-linecap="round"/>'
         '<path d="M16,48 C20,26 44,18 64,18 C86,18 108,28 112,46 C82,38 46,38 16,48 Z" fill="url(#brilho)" '
         'opacity=".7"/>'
         '</g>')
    return svg(c, d)


def camera():
    """Câmera compacta prateada com lente de vidro."""
    d = (lin("corpo", (0, "#F7F8FA", None), (0.5, "#C3C9D0", None), (1, "#8C949E", None))
         + rad("lente", 58, 60, 30, (0, "#7FC4FF", None), (0.35, "#1B4F9A", None), (1, "#05132C", None))
         + rad("aro", 64, 68, 34, (0, "#E9ECEF", None), (1, "#4E5661", None)))
    c = ('<g filter="url(#sombra)">'
         '<rect x="10" y="32" width="108" height="76" rx="10" fill="url(#corpo)" stroke="#5D6672" stroke-width="1.5"/>'
         '<rect x="22" y="24" width="26" height="12" rx="3" fill="url(#corpo)" stroke="#5D6672"/>'
         '<rect x="88" y="40" width="20" height="12" rx="2" fill="#2B3138" stroke="#14181C"/>'
         '<circle cx="64" cy="72" r="32" fill="url(#aro)" stroke="#4E5661" stroke-width="1.5"/>'
         '<circle cx="64" cy="72" r="23" fill="url(#lente)" stroke="#0A1A33" stroke-width="2"/>'
         '<ellipse cx="56" cy="62" rx="9" ry="6" fill="#FFFFFF" fill-opacity=".7"/>'
         '<circle cx="100" cy="30" r="5" fill="#FECE01" stroke="#B38E00"/>'
         '<path d="M12,42 q0,-8 8,-8 h88 q8,0 8,8 v6 q-52,10 -104,0 Z" fill="#FFFFFF" fill-opacity=".45"/>'
         '</g>')
    return svg(c, d)


def contatos():
    """Caderno de endereços de couro azul com uma pessoa."""
    d = (lin("capa", (0, "#3D8DEB", None), (1, "#0B4AA6", None), x2=1, y2=0)
         + lin("folhas", (0, "#FFFFFF", None), (1, "#DCE2E9", None))
         + lin("pessoa", (0, "#FFFFFF", None), (1, "#D6E6FA", None)))
    abas = "".join(f'<rect x="104" y="{24 + i * 20}" width="12" height="14" rx="2" fill="{c}" stroke="#6F7782"/>'
                   for i, c in enumerate(["#FECE01", "#7CC860", "#FF8A5B", "#9CC8FF"]))
    c = ('<g filter="url(#sombra)">'
         '<rect x="24" y="12" width="84" height="108" rx="4" fill="url(#folhas)" stroke="#9AA6B4"/>'
         f'{abas}'
         '<rect x="14" y="8" width="88" height="112" rx="8" fill="url(#capa)" stroke="#08398A" stroke-width="1.5"/>'
         '<path d="M22,8 v112" stroke="#08398A" stroke-opacity=".6" stroke-width="2"/>'
         '<circle cx="62" cy="50" r="16" fill="url(#pessoa)" stroke="#0A3A88"/>'
         '<path d="M34,96 q0,-26 28,-26 q28,0 28,26 Z" fill="url(#pessoa)" stroke="#0A3A88"/>'
         '<path d="M16,14 q0,-6 8,-6 h70 q8,0 8,6 v30 q-43,10 -86,0 Z" fill="#FFFFFF" fill-opacity=".25"/>'
         '</g>')
    return svg(c, d)


def relogio():
    """Relógio de parede: aro prateado, mostrador branco, ponteiros e segundos em amarelo."""
    import math
    d = (rad("aro", 50, 40, 70, (0, "#FFFFFF", None), (0.6, "#BFC6CE", None), (1, "#6F7782", None))
         + rad("face", 64, 56, 50, (0, "#FFFFFF", None), (1, "#E3E8EE", None)) + BRILHO)
    marcas = "".join(
        f'<path d="M{64 + 40 * math.cos(a):.1f},{64 + 40 * math.sin(a):.1f} L{64 + 34 * math.cos(a):.1f},'
        f'{64 + 34 * math.sin(a):.1f}" stroke="#3A4450" stroke-width="{4 if i % 3 == 0 else 2}" stroke-linecap="round"/>'
        for i, a in enumerate([k * math.pi / 6 for k in range(12)]))
    c = ('<g filter="url(#sombra)">'
         '<circle cx="64" cy="64" r="56" fill="url(#aro)" stroke="#4E5661" stroke-width="1.5"/>'
         '<circle cx="64" cy="64" r="46" fill="url(#face)" stroke="#8C949E"/>'
         f'{marcas}'
         '<path d="M64,64 L64,36" stroke="#1E252D" stroke-width="5" stroke-linecap="round"/>'
         '<path d="M64,64 L86,74" stroke="#1E252D" stroke-width="4" stroke-linecap="round"/>'
         '<path d="M64,64 L44,90" stroke="#E0A800" stroke-width="2" stroke-linecap="round"/>'
         '<circle cx="64" cy="64" r="4" fill="#0A77FB" stroke="#04449A"/>'
         '<ellipse cx="64" cy="40" rx="38" ry="22" fill="url(#brilho)" opacity=".55"/>'
         '</g>')
    return svg(c, d)


def agenda():
    """Calendário de mesa com espiral, cabeçalho azul e o dia em destaque."""
    d = (lin("topo", (0, "#5DA9FF", None), (1, "#0A5FC8", None))
         + lin("papel", (0, "#FFFFFF", None), (1, "#E4E9EF", None)))
    espiral = "".join(f'<rect x="{26 + i * 16}" y="10" width="6" height="20" rx="3" fill="#C9CED4" stroke="#5D6672"/>'
                      for i in range(5))
    c = ('<g filter="url(#sombra)">'
         '<rect x="14" y="18" width="100" height="102" rx="8" fill="url(#papel)" stroke="#8C949E" stroke-width="1.5"/>'
         '<path d="M14,26 q0,-8 8,-8 h84 q8,0 8,8 v18 H14 Z" fill="url(#topo)" stroke="#08398A"/>'
         f'{espiral}'
         '<text x="64" y="102" text-anchor="middle" font-family="DejaVu Sans,sans-serif" font-weight="bold" '
         'font-size="50" fill="#2B3138">31</text>'
         '<path d="M30,108 h68" stroke="#FECE01" stroke-width="3" stroke-linecap="round"/>'
         '</g>')
    return svg(c, d)


def musica():
    """Disco de vidro azul com nota musical amarela."""
    d = (rad("disco", 54, 44, 70, (0, "#9EDBFF", None), (0.5, "#2C8EEA", None), (1, "#0A3A88", None))
         + lin("nota", (0, "#FFE36B", None), (1, "#E0A800", None)) + BRILHO)
    c = ('<g filter="url(#sombra)">'
         '<circle cx="64" cy="64" r="54" fill="url(#disco)" stroke="#0A2F6E" stroke-width="1.5"/>'
         '<path d="M54,30 L92,22 V80 a12,10 0 1 1 -8,-9 V40 L62,45 V88 a12,10 0 1 1 -8,-9 Z" fill="url(#nota)" '
         'stroke="#8A5A00" stroke-width="1.5" stroke-linejoin="round"/>'
         '<ellipse cx="64" cy="38" rx="40" ry="22" fill="url(#brilho)" opacity=".6"/>'
         '</g>')
    return svg(c, d)


# nome do drawable -> função que devolve o SVG
ICONES_LAUNCHER = {
    "ic_ygara": gi.ICONES["ygara"],
    "ic_telefone": telefone,
    "ic_mensagens": mensagens,
    "ic_camera": camera,
    "ic_galeria": gi.ICONES["azul-imagens"],
    "ic_calculadora": gi.ICONES["azul-calculadora"],
    "ic_configuracoes": gi.ICONES["azul-configuracoes"],
    "ic_contatos": contatos,
    "ic_relogio": relogio,
    "ic_agenda": agenda,
    "ic_musica": musica,
    "ic_sobre": gi.ICONES["azul-sobre"],
}


def papel_de_parede():
    """Recorte em retrato (9:20) do papel de parede Aurora do PC, centrado no núcleo de luz.
    Sai em JPEG 720x1600 (~60 KB, 4,6 MB na memória em vez de 10 MB): leve para celulares fracos;
    o desenho é só de degradês e arcos suaves, então a ampliação para 1080 px não aparece."""
    with open(os.path.join(BRANDING, "wallpaper", "azul-aurora.svg")) as f:
        s = f.read()
    largura = 1080 * 1080 / 2400  # largura do recorte na escala original (altura 1080)
    x = 1380 - largura / 2
    s = re.sub(r'<svg [^>]*>', f'<svg xmlns="http://www.w3.org/2000/svg" width="1080" height="2400" '
               f'viewBox="{x:.0f} 0 {largura:.0f} 1080" preserveAspectRatio="xMidYMid slice">', s, count=1)
    png = os.path.join(tempfile.gettempdir(), "azul-papel.png")
    render(s, png, 720, 1600)
    from PIL import Image
    Image.open(png).convert("RGB").save(os.path.join(LAUNCHER_RES, "drawable-nodpi", "papel_de_parede.jpg"),
                                        quality=90, optimize=True, progressive=False)
    os.unlink(png)
    antigo = os.path.join(LAUNCHER_RES, "drawable-nodpi", "papel_de_parede.png")
    if os.path.exists(antigo):
        os.unlink(antigo)


def main():
    nodpi = os.path.join(LAUNCHER_RES, "drawable-nodpi")
    for nome, f in ICONES_LAUNCHER.items():
        render(f(), os.path.join(nodpi, f"{nome}.png"), 192)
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
