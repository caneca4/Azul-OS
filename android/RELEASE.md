Azul OS Mobile para celulares Android 8.1 a 14, de 64 bits (ex.: Samsung Galaxy A32) e de 32 bits (`armeabi-v7a`).

**Instalação por QR Code** (o celular precisa estar restaurado de fábrica, sem conta Google/Samsung):
1. Na tela de boas-vindas, toque 6 vezes no mesmo ponto da tela.
2. Conecte ao Wi-Fi. No Android 8.x o celular baixa primeiro um leitor de QR Code (do Google) e só então abre a câmera.
3. Leia o QR Code `azul-os-mobile-qr.png`.
4. O celular baixa o launcher `azul-os-launcher.apk`, confere a assinatura e o Azul OS passa a administrar o aparelho.
5. Ao chegar na tela inicial, o Azul OS baixa e instala sozinho o Ygara da arquitetura do celular.

Novidades: visual moderno (papel de parede com onda magenta sobre degradê laranja, violeta e azul, ícones de traço fino em degradê suave, vidro fosco, diálogos e
animações do Android atual; Ygara com barra branca lisa), Calculadora e Relógio (alarmes, cronômetro e
temporizador) próprios e **atualização automática**: o celular confere esta release a cada 3 horas e ao voltar
à tela inicial e se atualiza sozinho. A atualização só é aceita se os APKs forem assinados com a mesma chave do
Azul OS instalado.

Arquivos:
- `azul-os-launcher.apk`: launcher Azul OS + modo travado (Device Owner)
- `ygara-arm64-v8a.apk` (celulares de 64 bits), `ygara-armeabi-v7a.apk` (Android de 32 bits) e `ygara-x86_64.apk` (emuladores): navegador Ygara
- `azul-os-mobile-qr.png` e `azul-os-mobile-provisionamento.json`: QR Code de instalação
- `atualizacao.json`: versão publicada e SHA-256 dos APKs (lido pela atualização automática)
- `print-api33-*.png` e `print-api27-*.png`: prints do teste automático nos emuladores Android 13 e Android 8.1

Ygara bloqueia sites pornográficos e veículos de notícia e força a pesquisa segura no DuckDuckGo, Google, Bing e Yahoo.

Temperatura ao lado da data. Mapas na tela inicial; TikTok, Kwai e Shopee aparecem se já vierem instalados no celular. O administrador abre as Configurações do Android sem travar. Tela inicial em páginas de duas fileiras. Rádio: o rádio FM do celular ou, sem ele, as rádios online no Ygara.

Modo travado: no Android 9 ou mais novo usa o Lock Task Mode (Home, notificações e menu de desligar liberados; sem o botão de apps recentes). Sem tela de bloqueio: o celular liga direto na tela inicial (enquanto não tiver PIN/senha/padrão). No Android 8.x esconde os apps que não são permitidos (inclusive as Configurações do Android), deixando Home, notificações e menu de desligar funcionando normalmente.

Troque a senha de administrador padrão no primeiro uso (Configurações → Trocar a senha de administrador).
