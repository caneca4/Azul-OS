#!/usr/bin/env python3
"""Gera os assets do Azul OS Mobile a partir do branding do PC (tudo desenhado do zero).

- Ícones modernos de traço fino: squircle em degradê vertical suave com desenho em linha branca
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


# ------------------------------------------------------------------ ícones em traço
# Ícone moderno de traço fino: squircle em degradê vertical suave (claro em cima), contorno interno claro
# e desenho em linha branca (sem preenchimento). Tudo desenhado aqui, do zero.
T = 'fill="none" stroke="#FFFFFF" stroke-width="5" stroke-linecap="round" stroke-linejoin="round"'
PONTO = 'fill="none" stroke="#FFFFFF" stroke-width="7" stroke-linecap="round"'
BRANCO = 'fill="#FFFFFF"'

# paleta (nome -> (cor de cima, cor de baixo))
COR = {
    # tons do papel de parede: pêssego e laranja em cima, rosa e magenta na onda, violeta e azul embaixo
    "ygara": ("#6FA0FF", "#2F4FD6"), "telefone": ("#FFA98A", "#EC6448"), "mensagens": ("#F59BD6", "#C94FB0"),
    "camera": ("#8C86F0", "#4E3FC2"), "configuracoes": ("#AC93D2", "#6E56A3"), "contatos": ("#FFB892", "#F27A52"),
    "galeria": ("#FF97BE", "#E24684"), "calculadora": ("#FFC57E", "#F08C3A"), "relogio": ("#A390F5", "#6248D8"),
    "agenda": ("#FF948A", "#E2505E"), "musica": ("#E8A0F2", "#B24ECF"), "sobre": ("#94A8FF", "#4A5CDB"),
    "mapa": ("#C89BF5", "#8752D6"),
    "radio": ("#FFAE9E", "#E5677A"),
}


def ladrilho(nome, glifo, extra_defs=""):
    """Squircle em degradê vertical suave, com contorno interno claro e o desenho em traço branco."""
    claro, escuro = COR[nome]
    d = lin("fundo", (0, claro, None), (1, escuro, None)) + extra_defs
    c = ('<rect x="8" y="8" width="112" height="112" rx="30" fill="url(#fundo)"/>'
         '<rect x="9.5" y="9.5" width="109" height="109" rx="28.5" fill="none" stroke="#FFFFFF" '
         'stroke-opacity=".35" stroke-width="1.5"/>'
         f'<g>{glifo}</g>')
    return svg(c, d)


def l_telefone():
    g = (f'<path {T} d="M46,34 c3,-2 7,-1.5 9,2 l5.5,9.5 c1.5,3 0.8,6.5 -1.9,8.4 l-3.8,2.7 '
         'c3.4,7.6 9.2,13.4 16.8,16.8 l2.7,-3.8 c1.9,-2.7 5.4,-3.4 8.4,-1.9 l9.5,5.5 c3.4,1.9 4.2,5.7 1.9,8.8 '
         'l-4.6,5.4 c-3,3.4 -7.6,4.6 -12.2,3 c-18.3,-6.5 -31.7,-19.9 -38.2,-38.2 c-1.5,-4.6 -0.4,-9.2 3,-12.2 Z"/>')
    return ladrilho("telefone", g)


def l_mensagens():
    g = (f'<path {T} d="M64,34 c-18.5,0 -32,11.5 -32,26 c0,8 4.3,15 11.3,19.8 l-3,11.2 l13,-6.8 '
         'c3.4,0.9 7,1.3 10.7,1.3 c18.5,0 32,-11.5 32,-25.5 S82.5,34 64,34 Z"/>'
         f'<path {PONTO} d="M50,60 h0.1 M64,60 h0.1 M78,60 h0.1"/>')
    return ladrilho("mensagens", g)


def l_contatos():
    g = (f'<circle cx="64" cy="50" r="13" {T}/>'
         f'<path {T} d="M38,94 c0,-15 11.5,-23 26,-23 s26,8 26,23"/>')
    return ladrilho("contatos", g)


def l_camera():
    g = (f'<path {T} d="M36,48 h11 l5,-8 h24 l5,8 h11 q6,0 6,6 v32 q0,6 -6,6 H36 q-6,0 -6,-6 V54 q0,-6 6,-6 Z"/>'
         f'<circle cx="64" cy="69" r="12" {T}/><circle cx="87" cy="57" r="2.6" {BRANCO}/>')
    return ladrilho("camera", g)


def l_galeria():
    """Moldura com sol e montanhas; as montanhas são recortadas pela moldura (terminam certinho nas bordas)."""
    defs = '<clipPath id="moldura"><rect x="32" y="38" width="64" height="52" rx="9"/></clipPath>'
    g = (f'<rect x="32" y="38" width="64" height="52" rx="9" {T}/>'
         f'<circle cx="79" cy="53" r="5.5" {T}/>'
         f'<path {T} clip-path="url(#moldura)" d="M28,86 L50,64 L63,77 L72,69 L100,93"/>')
    return ladrilho("galeria", g, extra_defs=defs)


def l_calculadora():
    g = (f'<rect x="34" y="32" width="60" height="64" rx="10" {T}/>'
         f'<path {T} d="M46,50 h36"/>'
         f'<path {PONTO} d="M47,66 h0.1 M64,66 h0.1 M81,66 h0.1 M47,81 h0.1 M64,81 h0.1 M81,81 h0.1"/>')
    return ladrilho("calculadora", g)


def l_relogio():
    g = (f'<circle cx="64" cy="64" r="32" {T}/>'
         f'<path {T} d="M64,64 V46 M64,64 L76,72"/>')
    return ladrilho("relogio", g)


def l_agenda():
    """Calendário em traço; o número do dia é escrito pelo launcher (muda todo dia)."""
    g = (f'<rect x="32" y="38" width="64" height="58" rx="10" {T}/>'
         f'<path {T} d="M32,54 h64 M48,31 v13 M80,31 v13"/>')
    return ladrilho("agenda", g)


def l_musica():
    g = (f'<path {T} d="M56,82 V40 l34,-7 v42"/>'
         f'<circle cx="48" cy="83" r="8.5" {T}/><circle cx="82" cy="76" r="8.5" {T}/>')
    return ladrilho("musica", g)


def l_configuracoes():
    import math
    dentes = 8
    pts = []
    for i in range(dentes * 2):
        a0 = i * math.pi / dentes - math.pi / dentes / 2
        r = 33 if i % 2 == 0 else 26
        for da in (-0.17, 0.17):
            pts.append(f"{64 + r * math.cos(a0 + da):.1f},{64 + r * math.sin(a0 + da):.1f}")
    g = (f'<polygon points="{" ".join(pts)}" {T}/>'
         f'<circle cx="64" cy="64" r="10" {T}/>')
    return ladrilho("configuracoes", g)


def l_sobre():
    g = (f'<circle cx="64" cy="64" r="32" {T}/>'
         f'<circle cx="64" cy="49" r="3.8" {BRANCO}/>'
         f'<path {T} d="M64,61 V82"/>')
    return ladrilho("sobre", g)


def l_mapa():
    """Mapa dobrado com um marcador."""
    g = (f'<path {T} d="M30,44 l20,-8 l28,8 l20,-8 v50 l-20,8 l-28,-8 l-20,8 Z"/>'
         f'<path {T} d="M50,36 v50 M78,44 v50" stroke-opacity=".55"/>'
         f'<path fill="#FFFFFF" d="M64,48 c-8,0 -13,6 -13,12.5 c0,9 13,21 13,21 s13,-12 13,-21 C77,54 72,48 64,48 Z"/>'
         f'<circle cx="64" cy="60.5" r="4.5" fill="{COR["mapa"][1]}"/>')
    return ladrilho("mapa", g)


def l_radio():
    """Rádio: caixa com alto-falante, dial e antena."""
    g = (f'<path {T} d="M50,46 L80,32"/>'
         f'<rect x="30" y="46" width="68" height="46" rx="9" {T}/>'
         f'<circle cx="51" cy="69" r="11" {T}/>'
         f'<path {T} d="M72,60 H86 M72,69 H86"/>'
         f'<path {PONTO} d="M79,80 h0.1"/>')
    return ladrilho("radio", g)


def l_ygara():
    """Ygara: globo em traço com meridianos (eixo e uma elipse) e três paralelos (equador e dois retos)."""
    g = (f'<circle cx="64" cy="64" r="32" {T}/>'
         f'<ellipse cx="64" cy="64" rx="18" ry="32" {T}/>'
         f'<path {T} d="M64,32 V96 M32,64 H96 M36.3,48 H91.7 M36.3,80 H91.7"/>')
    return ladrilho("ygara", g)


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
    "ic_mapa": l_mapa,
    "ic_radio": l_radio,
}


def papel_de_parede():
    """Papel de parede: tools/papel-de-parede.png (onda magenta sobre degradê laranja, violeta e azul escolhida para o Azul OS Mobile),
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
        a = 0.05
        if t < 0.5:
            a += 0.26 * (1 - t / 0.5) ** 1.2
        elif t > 0.6:
            a += 0.12 * ((t - 0.6) / 0.4) ** 1.2
        veu.putpixel((0, y), round(255 * a))
    escuro = Image.new("RGB", im.size, (10, 20, 40))
    im = Image.composite(escuro, im, veu.resize(im.size))
    im.save(os.path.join(LAUNCHER_RES, "drawable-nodpi", "papel_de_parede.jpg"), quality=90, optimize=True)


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
        render(l_ygara(), os.path.join(YGARA_RES, f"mipmap-{dens}", "ic_launcher.png"), px)
    os.makedirs(YGARA_ASSETS, exist_ok=True)
    shutil.copy(os.path.join(BRANDING, "ygara", "policies.json"), os.path.join(YGARA_ASSETS, "policies.json"))
    print(f"ok: {len(ICONES_LAUNCHER)} ícones, papel de parede, logo e ícones dos apps")


if __name__ == "__main__":
    main()
