---
title: Descarregamentos
description: Os pacotes do remake, como compilá-lo a partir do código-fonte, e os controlos.
---

<!-- Sources: docs/release-notes.md, README.md -->

# Descarregamentos

::: warning A versão 2.0.0 ainda não foi publicada
A versão 2.0.0 é uma candidata a lançamento. O proprietário ainda não a publicou. Até lá, a [página de releases](https://github.com/b3dgs/lionheart-remake/releases)
contém as versões do remake anterior, até à 1.3.0. Este site não disponibiliza nenhum ficheiro.
:::

<img src="/shots/remake-title.png" alt="O menu principal do remake, com o logótipo do original">

## Pacotes

A compilação longa do repositório cria os pacotes, como artefactos das suas execuções.

| Pacote | Conteúdo |
|---|---|
| Windows | A aplicação com o seu próprio runtime Java |
| Linux | A aplicação com o seu próprio runtime Java |
| Android | Um APK de debug para testes, e um bundle de release não assinado (Android 8 e posterior) |

A release, quando existir, estará na [página de releases](https://github.com/b3dgs/lionheart-remake/releases).

## Compilar a partir do código-fonte

Precisa de um JDK 21 ou 25 e do Maven 3.9. Execute estes comandos a partir do repositório. O primeiro instala o
LionEngine a partir da revisão que o repositório fixa.

```sh
bash scripts/install-engine.sh
mvn clean verify
java -jar desktop/target/lionheart-remake.jar
```

Acrescente `--original` para obter a apresentação original: 320 x 240 numa janela, o jogo em 280 x 208, 50 imagens por
segundo.

### Android

Precisa do Android SDK Platform 37.2, das Build Tools 36.0.0 e das platform-tools, e de um dispositivo ou emulador com
API 26 ou posterior.

```sh
./android/gradlew -p android assembleDebug lintDebug
adb install -r android/build/outputs/apk/debug/lionheart-remake-debug.apk
adb shell am start -n com.b3dgs.lionheart/.android.GameActivity
```

No Windows, use `android/gradlew.bat`.

## Controlos

| Ação | Teclado | Comando (Android) | Ecrã tátil |
|---|---|---|---|
| Mover, ajoelhar, trepar | Setas | Cruzeta | Cruzeta à esquerda |
| Salto | Space, ou Up com a opção "1 botão" | A | Botão |
| Golpe | Left Control | X | Botão |
| Pausa | P | Start | |
| Voltar ao menu | Escape | Back | |
| Captura de ecrã | F12 | | |

Define as teclas do primeiro jogador no menu do lançador (Opções, Controles, Teclas). As opções são guardadas em
`options.json` na sua pasta de dados de utilizador (`~/.local/share/lionheart-remake/` no Linux,
`%APPDATA%\lionheart-remake\` no Windows).
