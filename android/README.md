# Azul OS Mobile

Versão do Azul OS para celulares Android 8.1 a 14, de 64 bits (`arm64-v8a`, ex.: Samsung Galaxy A32) e de
32 bits (`armeabi-v7a`). Não mexe no ISO de PC.

| Parte | Pasta | Pacote |
|---|---|---|
| Launcher "Azul OS" + modo travado (Device Owner) | `launcher/` | `io.github.caneca4.azulos` |
| Navegador Ygara (GeckoView) | `ygara/` | `io.github.caneca4.ygara` |
| Ícones, papel de parede, logo e lista de bloqueio | `tools/gerar-assets.py` | — |
| JSON e QR Code de provisionamento | `tools/gerar-qr.py` | — |
| Arquivo da atualização automática | `tools/gerar-atualizacao.py` | — |
| Teste no emulador | `teste/emulador.sh` | — |

## O que faz

- **Launcher**: visual moderno (anos 2020): papel de parede com onda magenta sobre degradê laranja, violeta e azul (`tools/papel-de-parede.png`)
  atrás das barras do sistema transparentes; logo e nome "Azul OS" (Liberation Sans, fonte livre com as
  medidas da Arial; licença GPL com exceção para fontes) só no canto superior esquerdo; pesquisa em pílula de
  vidro fosco (abre no Ygara); relógio grande e fino com a data; ícones de traço fino (squircle em degradê suave) com desenho em linha branca
  (a Agenda mostra o dia de hoje); temperatura de agora ao lado da data (Open-Meteo, sem chave, com a
  localização aproximada do celular ou o Rio de Janeiro); Mapas (app de mapas do celular, ou o
  OpenStreetMap no Ygara) e TikTok, Kwai e Shopee (aparecem e são liberados no modo travado se já vierem instalados no celular), nomes em branco, grade de 4 colunas e dock de vidro fosco com Ygara,
  Telefone, Mensagens, Câmera e Configurações; diálogos e animações do próprio Android. Ícones desenhados em
  `tools/gerar-assets.py`.
- **Calculadora e Relógio próprios** (dentro do launcher, funcionam em qualquer celular e no modo travado):
  calculadora com precedência (× e ÷ antes de + e −), vírgula, %, ± e contas exatas (BigDecimal); relógio de
  ponteiros, **alarmes** (uma vez ou todo dia; tocam com a tela apagada e por cima da tela de bloqueio, com
  soneca de 10 min), cronômetro com voltas e temporizador.
- **Atualização automática**: a cada envio para a `main`, o GitHub Actions publica os APKs e o
  `atualizacao.json` na release `mobile`. O celular confere a cada 3 horas (com a tela apagada) e sempre que
  volta à tela inicial (no máximo a cada 30 min); havendo versão nova, baixa, confere SHA-256 e assinatura e
  instala sozinho (primeiro o launcher, depois o Ygara). Também dá para forçar em Configurações → senha →
  **Procurar atualização agora**. Exige a chave de assinatura permanente (abaixo).
- **Modo travado** (Device Owner): no Android 9+, Lock Task Mode só com os apps permitidos (Home,
  notificações e menu de desligar liberados por `setLockTaskFeatures`; **sem** o botão de apps recentes e sem
  tela de bloqueio). Fora do modo travado e no Android 8.x a tela de bloqueio também é desligada
  (`setKeyguardDisabled`, vale enquanto o celular não tiver PIN/senha/padrão). No Android 8.x, que não tem
  `setLockTaskFeatures` (lá o Lock Task desliga Home e notificações), esconde com `setApplicationHidden` todo app
  com ícone fora da lista, inclusive as Configurações do Android, e mostra de novo ao sair do modo travado; bloqueia instalar de fontes
  desconhecidas, restaurar de fábrica pelo menu, modo de segurança e novos usuários; esconde todo outro
  navegador (Chrome, Samsung Internet, Firefox, Edge, Opera...) com `setApplicationHidden`, inclusive os
  instalados depois; define o Azul OS como tela inicial e o Ygara como navegador padrão.
  O ícone **Configurações** pede a **senha de administrador** (padrão de fábrica: a definida em
  `Senha.kt`), que abre o menu: abrir as Configurações do Android (sai do modo travado), voltar ao modo
  travado, trocar a senha e remover o Azul OS do celular.
- **Ygara**: app próprio com GeckoView (não é fork do Fenix); abas, barra de endereço branca com foco azul,
  voltar/avançar azuis, barra branca lisa e endereço em pílula; página inicial https://caneca4.github.io/gov.cs/; bloqueia os
  mesmos sites e arquivos da `branding/ygara/policies.json` do PC, mais APKs e páginas de outros navegadores
  para Android; só no celular, também bloqueia sites pornográficos e veículos de notícia (sites
  de jornais, revistas, TVs e agências, do Brasil e do mundo) pela lista `ygara/src/main/assets/bloqueio-celular.txt` (domínios com
  subdomínios, palavras no nome do site e TLDs .xxx/.porn/.adult/.sex) bloqueia pesquisas com termos da lista (`busca:`, hoje "taiwan") e força a pesquisa segura
  (DuckDuckGo `kp=1`, Google `safe=active`, Bing `adlt=strict`, Yahoo `vm=r`); `about:config` desligado.
  Um APK por arquitetura (`ygara-arm64-v8a`, `ygara-armeabi-v7a`, `ygara-x86_64`); o launcher baixa o da
  arquitetura do celular. GeckoView 161: tem bibliotecas `armeabi-v7a` e minSdk 26 (Android 8.0+).
- **Leve em aparelho fraco**: Ygara limita a 4 abas em celulares com até ~3 GB de RAM (12 nos demais) e deixa as
  abas de fundo paradas; papel de parede em JPEG 720x1281 (4,6 MB na memória em vez de 10 MB); grade e dock do
  launcher se ajustam a telas de 360x640 dp (1080x1920 a 480 dpi).
- **Instalação por QR Code**: o celular baixa o launcher da release `mobile`, confere o certificado de
  assinatura (por isso o QR continua valendo depois das atualizações), vira Device Owner e o launcher baixa
  e instala o Ygara sozinho (só se tiver a mesma assinatura).

## Chave de assinatura (secret do repositório)

Sem a chave, o workflow assina com uma chave **temporária** a cada build: funciona, mas um celular
instalado com ela **não recebe a atualização automática** (o atualizador recusa APK assinado com outra chave)
e o QR Code muda a cada build. Com a chave configurada, instale uma vez pelo QR e, daí em diante, tudo se
atualiza sozinho e o QR Code não muda mais.
Crie a chave uma vez, no Mac (não precisa de Java):

```bash
openssl req -x509 -newkey rsa:4096 -nodes -days 10000 -subj "/CN=Azul OS Mobile" -keyout azul.key -out azul.crt
```

```bash
openssl pkcs12 -export -inkey azul.key -in azul.crt -name azul -out azul-android.p12
```

O segundo comando pede uma senha: invente uma forte e guarde. Depois copie o arquivo em base64:

```bash
base64 -i azul-android.p12 | pbcopy
```

No GitHub: **Settings → Secrets and variables → Actions → New repository secret**, crie dois secrets:

- `AZUL_ANDROID_KEYSTORE`: cole o texto copiado (base64 do `.p12`)
- `AZUL_ANDROID_KEYSTORE_SENHA`: a senha escolhida

Guarde `azul-android.p12` e a senha num lugar seguro (sem eles não dá para publicar atualizações) e apague
`azul.key`. Depois rode o workflow de novo (Actions → Azul OS Mobile → Run workflow): ele gera APKs e um
QR Code novos assinados com a sua chave.

## Build e testes (GitHub Actions: `.github/workflows/android.yml`)

Roda só quando muda algo em `android/`. Compila os APKs release assinados, gera o JSON e o PNG do QR Code,
sobe dois emuladores, Android 13 (API 33) e Android 8.1 (API 27, x86_64, tela 1080x1920 a 480 dpi, 3 GB de
RAM; não existe imagem `armeabi-v7a` para API 27), instala os APKs, provisiona com `adb shell dpm set-device-owner` e tira prints
(tela inicial, Ygara no gov.cs, calculadora, relógio, um alarme de verdade tocando, Configurações bloqueadas,
site bloqueado). Na branch `main`, move a tag `mobile` para o commit e publica tudo na release `mobile`
(versão `1.2.N`, `versionCode` 100 + N, N = número da execução do workflow).

Assets: `python3 android/tools/gerar-assets.py` (precisa de `rsvg-convert` e Pillow) regenera ícones, papel de
parede, logos e `ygara/src/main/assets/policies.json`.

## Instalar no celular

1. Faça backup. O celular precisa estar **restaurado de fábrica** e sem conta Google/Samsung.
2. Na primeira tela ("Bem-vindo"), **toque 6 vezes** no mesmo ponto vazio da tela. No Android 9+ abre o leitor de
   QR Code (se pedir, conecte ao Wi-Fi antes). No Android 8.x o celular pede o Wi-Fi, baixa um leitor de QR Code
   e só então abre a câmera.
3. Leia o QR Code `azul-os-mobile-qr.png` da release `mobile`.
4. Aceite os avisos ("Este dispositivo pertence à sua organização"). O celular baixa o Azul OS e termina a
   configuração.
5. Na tela inicial do Azul OS, aguarde "Baixando/Instalando o Ygara…" (precisa de internet).
6. Toque em **Configurações**, entre com a senha padrão e troque a senha de administrador.

Para tirar o Azul OS: Configurações → senha → **Remover o Azul OS deste celular**; depois é possível
desinstalar os apps ou restaurar o celular normalmente.
