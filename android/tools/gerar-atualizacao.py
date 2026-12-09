#!/usr/bin/env python3
"""Gera atualizacao.json, lido pelo atualizador automático do Azul OS Mobile.

Uso: gerar-atualizacao.py <pasta com os APKs> <versionCode> <versionName>
O celular compara o versionCode com o instalado, baixa o APK, confere o SHA-256 daqui e a
assinatura (tem de ser a mesma chave do launcher instalado) e instala sozinho.
"""
import hashlib
import json
import os
import sys


def sha(caminho):
    h = hashlib.sha256()
    with open(caminho, "rb") as f:
        for bloco in iter(lambda: f.read(1 << 16), b""):
            h.update(bloco)
    return h.hexdigest()


def main():
    pasta, codigo, nome = sys.argv[1], int(sys.argv[2]), sys.argv[3]
    dados = {
        "versionCode": codigo,
        "versao": nome,
        "launcher": {"arquivo": "azul-os-launcher.apk", "sha256": sha(os.path.join(pasta, "azul-os-launcher.apk"))},
        "ygara": {"versionCode": codigo},
    }
    for abi in ("arm64-v8a", "armeabi-v7a", "x86_64"):
        arq = f"ygara-{abi}.apk"
        dados["ygara"][abi] = {"arquivo": arq, "sha256": sha(os.path.join(pasta, arq))}
    with open(os.path.join(pasta, "atualizacao.json"), "w") as f:
        json.dump(dados, f, indent=2)
        f.write("\n")
    print(json.dumps(dados, indent=2))


if __name__ == "__main__":
    main()
