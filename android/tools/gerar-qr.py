#!/usr/bin/env python3
"""Gera o JSON de provisionamento (Android Enterprise, QR Code) e a imagem do QR Code.

Uso: gerar-qr.py <launcher.apk> <pasta de saída>
O celular, na tela de boas-vindas recém-restaurado (toque 6 vezes), lê o QR Code, baixa o launcher
do GitHub Releases, confere o SHA-256 e transforma o Azul OS em Device Owner.
"""
import base64
import hashlib
import json
import os
import subprocess
import sys

VERSAO = "1.1"
ENDERECO = f"https://github.com/caneca4/Azul-OS/releases/download/mobile-v{VERSAO}/azul-os-launcher.apk"


def main():
    apk, saida = sys.argv[1], sys.argv[2]
    with open(apk, "rb") as f:
        sha = hashlib.sha256(f.read()).digest()
    # SHA-256 do arquivo em base64 "url-safe" e sem "=" no fim, como o Android espera
    checksum = base64.urlsafe_b64encode(sha).decode().rstrip("=")
    dados = {
        "android.app.extra.PROVISIONING_DEVICE_ADMIN_COMPONENT_NAME":
            "io.github.caneca4.azulos/io.github.caneca4.azulos.AdminReceiver",
        "android.app.extra.PROVISIONING_DEVICE_ADMIN_PACKAGE_DOWNLOAD_LOCATION": ENDERECO,
        "android.app.extra.PROVISIONING_DEVICE_ADMIN_PACKAGE_CHECKSUM": checksum,
        "android.app.extra.PROVISIONING_SKIP_ENCRYPTION": False,
        "android.app.extra.PROVISIONING_LEAVE_ALL_SYSTEM_APPS_ENABLED": True,
        "android.app.extra.PROVISIONING_LOCALE": "pt_BR",
        "android.app.extra.PROVISIONING_TIME_ZONE": "America/Sao_Paulo",
    }
    os.makedirs(saida, exist_ok=True)
    texto = json.dumps(dados, separators=(",", ":"))
    with open(os.path.join(saida, "azul-os-mobile-provisionamento.json"), "w") as f:
        json.dump(dados, f, indent=2)
        f.write("\n")
    png = os.path.join(saida, "azul-os-mobile-qr.png")
    subprocess.run(["qrencode", "-l", "M", "-s", "10", "-m", "4", "-o", png], input=texto.encode(), check=True)
    print(texto)
    print(f"QR Code: {png}")


if __name__ == "__main__":
    main()
