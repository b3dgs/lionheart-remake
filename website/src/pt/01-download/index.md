---
title: Downloads
description: Os pacotes do remake, como compilá-lo a partir do código-fonte, e os controlos.
---

<!-- Sources: docs/release-notes.md, README.md -->

# Downloads

::: warning A versão 2.0.0 ainda não foi publicada
A versão 2.0.0 é uma release candidate. O proprietário ainda não a publicou. Até lá, a
[página de releases](https://github.com/b3dgs/lionheart-remake/releases) contém as releases do remake anterior, até à
1.3.0. Este site não disponibiliza nenhum ficheiro.
:::

<img src="/shots/remake-title.png" alt="O menu principal do remake, com o logótipo do original">

## Pacotes

O build longo do repositório cria os pacotes, como artefactos das suas execuções.

| Pacote | Conteúdo |
|---|---|
| Windows | A aplicação com o seu próprio runtime Java |
| Linux | A aplicação com o seu próprio runtime Java |
| Android | Um APK de debug para testes, e um bundle de release não assinado (Android 8 e posterior) |

A release, quando existir, estará na [página de releases](https://github.com/b3dgs/lionheart-remake/releases).

## Compilar a partir do código-fonte

Precisa de um JDK 21 ou 25 e do Maven 3.9. Execute estes comandos a partir do repositório. O primeiro instala o
LionEngine na revisão fixada pelo pin do repositório.

```sh
bash scripts/install-engine.sh
mvn clean verify
java -jar desktop/target/lionheart-remake.jar
```

Acrescente `--original` para obter a apresentação original: 320 x 240 numa janela, o jogo em 280 x 208, 50 imagens por
segundo. Impõe a opção "Jogo original".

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

| Ação | Teclado | Comando | Ecrã tátil |
|---|---|---|---|
| Mover-se, ajoelhar-se, trepar | Setas | Cruzeta, manípulo esquerdo | Cruzeta à esquerda |
| Salto | Space, ou Up com a opção "1 botão" | A | Botão |
| Espada | Control esquerdo ou direito | X | Botão |
| Pausa | P | Start | |
| Voltar ao menu | Escape | Back | |
| Captura de ecrã | F12 | | |

Define as teclas e os botões do comando de cada jogador no menu do launcher (Opções, Controles, Teclas). As teclas do
segundo jogador são para os modos de dois jogadores, ainda por vir. As opções são guardadas em
`options.json` na sua pasta de dados de utilizador (`~/.local/share/lionheart-remake/` no Linux,
`%APPDATA%\lionheart-remake\` no Windows).
