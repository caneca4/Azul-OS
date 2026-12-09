#!/usr/bin/env python3
"""Gera o JSON de provisionamento (Android Enterprise, QR Code) e a imagem do QR Code.

Uso: gerar-qr.py <SHA-256 do certificado de assinatura, em hex> <pasta de saída>
O celular, na tela de boas-vindas recém-restaurado (toque 6 vezes), lê o QR Code, baixa o launcher
da release "mobile" do GitHub, confere a assinatura e transforma o Azul OS em Device Owner.

O QR Code confere a ASSINATURA do APK (certificado), não o arquivo: assim ele continua valendo
depois das atualizações do launcher, enquanto a chave de assinatura for a mesma.
"""
import base64
import json
import os
import subprocess
import sys

ENDERECO = "https://github.com/caneca4/Azul-OS/releases/download/mobile/azul-os-launcher.apk"


def main():
    cert_hex, saida = sys.argv[1].replace(":", "").strip(), sys.argv[2]
    # SHA-256 do certificado em base64 "url-safe" e sem "=" no fim, como o Android espera
    checksum = base64.urlsafe_b64encode(bytes.fromhex(cert_hex)).decode().rstrip("=")
    dados = {
        "android.app.extra.PROVISIONING_DEVICE_ADMIN_COMPONENT_NAME":
            "io.github.caneca4.azulos/io.github.caneca4.azulos.AdminReceiver",
        "android.app.extra.PROVISIONING_DEVICE_ADMIN_PACKAGE_DOWNLOAD_LOCATION": ENDERECO,
        "android.app.extra.PROVISIONING_DEVICE_ADMIN_SIGNATURE_CHECKSUM": checksum,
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
