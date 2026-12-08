Azul OS Mobile para celulares Android 8.1 a 14, de 64 bits (ex.: Samsung Galaxy A32) e de 32 bits (`armeabi-v7a`).

**Instalação por QR Code** (o celular precisa estar restaurado de fábrica, sem conta Google/Samsung):
1. Na tela de boas-vindas, toque 6 vezes no mesmo ponto da tela.
2. Conecte ao Wi-Fi. No Android 8.x o celular baixa primeiro um leitor de QR Code (do Google) e só então abre a câmera.
3. Leia o QR Code `azul-os-mobile-qr.png`.
4. O celular baixa o launcher `azul-os-launcher.apk`, confere o SHA-256 e o Azul OS passa a administrar o aparelho.
5. Ao chegar na tela inicial, o Azul OS baixa e instala sozinho o Ygara da arquitetura do celular.

Arquivos:
- `azul-os-launcher.apk`: launcher Azul OS + modo travado (Device Owner)
- `ygara-arm64-v8a.apk` (celulares de 64 bits), `ygara-armeabi-v7a.apk` (Android de 32 bits) e `ygara-x86_64.apk` (emuladores): navegador Ygara
- `azul-os-mobile-qr.png` e `azul-os-mobile-provisionamento.json`: QR Code de instalação
- `print-api33-*.png` e `print-api27-*.png`: prints do teste automático nos emuladores Android 13 e Android 8.1

Modo travado: no Android 9 ou mais novo usa o Lock Task Mode (Home, notificações e menu de desligar liberados). No Android 8.x esconde os apps que não são permitidos (inclusive as Configurações do Android), deixando Home, notificações e menu de desligar funcionando normalmente.

Troque a senha de administrador padrão no primeiro uso (Configurações → Trocar a senha de administrador).
