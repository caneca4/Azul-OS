Azul OS Mobile para celulares Android 13/14 (testado para o Samsung Galaxy A32).

**Instalação por QR Code** (o celular precisa estar restaurado de fábrica):
1. Na tela de boas-vindas, toque 6 vezes no mesmo ponto da tela.
2. Conecte ao Wi-Fi se o celular pedir e leia o QR Code `azul-os-mobile-qr.png`.
3. O celular baixa o launcher `azul-os-launcher.apk`, confere o SHA-256 e o Azul OS passa a administrar o aparelho.
4. Ao chegar na tela inicial, o Azul OS baixa e instala o Ygara sozinho.

Arquivos:
- `azul-os-launcher.apk`: launcher Azul OS + modo travado (Device Owner)
- `ygara-arm64-v8a.apk`: navegador Ygara para celulares (A32); `ygara-x86_64.apk`: para emulador
- `azul-os-mobile-qr.png` e `azul-os-mobile-provisionamento.json`: QR Code de instalação
- `print-*.png`: prints do teste automático num emulador Android 13

Troque a senha de administrador padrão no primeiro uso (Configurações → Trocar a senha de administrador).
