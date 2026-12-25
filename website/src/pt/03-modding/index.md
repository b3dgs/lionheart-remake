---
title: Como fazer mods
description: Os ficheiros de uma fase e os passos para criar uma.
---

<!-- Sources: docs/modding.md, docs/levels.md, docs/editor.md -->

# Como fazer mods

Uma fase é uma simples pasta de ficheiros de dados. O jogo lê-a e o editor verifica-a. Sem código:
ponha os seus ficheiros numa pasta `data` ao lado do jogo, com os caminhos que têm em `game/src/main/resources/`, e
inicie-o. Um ficheiro dessa pasta substitui o do jogo, um ficheiro novo junta-se a ele. No Android a pasta é
`Android/data/com.b3dgs.lionheart/files/data`.

A pasta `worlds/custom/levels/dusk/` em `game/src/main/resources/` é um exemplo completo. Comece por ela.

## Os ficheiros de uma fase

| Ficheiro | Formato | Contém |
|---|---|---|
| `worlds/<world>/levels/<stage>/stage.json` | `lionheart.stage` | Tema, nível, dificuldades, atores, regras (música, linha do herói) |
| `worlds/<world>/levels/<stage>/level.json` | `lionengine.level` | A camada de tiles `ground` e a camada de objetos `objects`: início, checkpoints, saídas |
| `worlds/<world>/levels/<stage>/placement.json` | `lionheart.placement` | Os objetos da fase (opcional) |
| `worlds/<world>/theme/<theme>.json` | `lionheart.theme` | Céu, cores dos tiles por linha, camadas, chão, água, e as imagens ao lado |
| `playtests/<name>.json` | `lionengine.playtest` | Entradas gravadas do início até à saída, com o que se espera |
| `provenance.json` | `game.provenance` | Autor, origem, licença e ferramentas de cada ficheiro da pasta |

Um nível nomeia o seu tileset por chave, por isso uma fase nova pode usar os tiles de um mundo original. As cores vêm
então do seu tema. A colisão vem do tile: nunca a desenha à mão. As marcas (`rope`, `climbing`, `damaging`, `deadly`,
`destructible`) são pintadas sobre uma célula onde esta tem de ser diferente.

## Os passos

1. Copie a pasta da fase dusk, mude-lhe o nome e altere as chaves de `stage.json`.
2. Abra `level.json` no [editor](./01-editor.md). Desenhe o chão com o pincel, ou coloque blocos recortados dos mapas
   originais. Corrija as células vermelhas à mão. Coloque o início, os checkpoints e a saída.
3. Crie o tema: copie um do original e execute o gerador sobre ele, depois altere as cores que quiser.
4. Escreva um playtest que termine a fase, e execute-o.
5. Verifique os dados e os assets.

```sh
java -jar editor/target/lionheart-remake-editor.jar playtest <script> game/src/main/resources
java -jar editor/target/lionheart-remake-editor.jar validate game/src/main/resources
python3 -I scripts/check-assets.py --require-editor
```

Uma fase jogada isoladamente recomeça no fim. Para a pôr no jogo, uma história tem de a nomear em
`stories/<story>/story.json`.
