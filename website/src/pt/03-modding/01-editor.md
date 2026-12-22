---
title: O editor
description: O que o editor de computador do jogo lhe oferece.
---

<!-- Sources: docs/editor.md -->

# O editor

O editor é o editor de computador do LionEngine com a extensão do jogo. Compile-o e inicie-o a partir da raiz do
repositório:

```sh
mvn -q -DskipTests package
java -jar editor/target/lionheart-remake-editor.jar game/src/main/resources
```

Sem janela, o mesmo jar executa comandos: `validate`, `playtest`, `render`, `serve` e `help`.

| Parte | O que faz |
|---|---|
| Formatos | Conhece todos os ficheiros de dados do jogo: mundo, fase, tema, tipo de ator, placement, e outros |
| Marcas das células | Pinta `rope`, `climbing`, `damaging`, `deadly` e `destructible` |
| Verificações de uma fase | Assinala um início em falta, uma saída para lado nenhum, pares de tiles nunca vistos nos mapas originais |
| Jogar | Joga qualquer ficheiro de fase isoladamente; um script termina quando a fase termina pela sua saída |
| Pincel | Desenha o chão, com um assistente que aprende com os mapas |
| Ferramenta de linha | Desenha uma linha de chão como uma polilinha, com as extremidades e o preenchimento aprendidos dos mapas |
| Fase dusk | Uma fase curta desenhada com o pincel, com um tema do gerador |

Voltar a [Como fazer mods](./index.md).
