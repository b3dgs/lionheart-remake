---
layout: home
title: O jogo
description: Lionheart, o jogo de Amiga de 1993, e o seu remake.
hero:
  name: Lionheart Remake
  text: O jogo de Amiga de 1993, feito de novo
  tagline: Um remake sobre LionEngine 11, para Windows, Linux e Android, com a imagem o mais próxima possível do original.
  image:
    src: /shots/original-1-1.png
    alt: O início da primeira fase, reconstruído a partir dos dados do original
  actions:
    - theme: brand
      text: Jogar no navegador
      link: /pt/05-play/
    - theme: alt
      text: Downloads
      link: /pt/01-download/
    - theme: alt
      text: Como funciona o original
      link: /pt/04-original/
features:
  - title: A história completa
    details: 14 fases em 8 mundos, cinco combates contra chefes, a fase secreta, os dois finais, a intro e a extro.
  - title: Três vistas
    details: Uma vista base de 320 x 240 ou uma larga até 426 x 240, e a original 280 x 208 com a opção "Jogo original".
  - title: Aberto a mudanças
    details: Textos, imagens, sons, fases, temas e mundos são ficheiros simples em pastas, lidos e verificados pelo editor do jogo.
---

<!-- Sources: README.md, docs/release-notes.md, docs/requirements.md -->

## O que é o Lionheart

O Lionheart foi feito pela Thalion Software e publicado em 1993 para o Amiga. Os seus autores, tal como o jogo os nomeia
no final:

| Autor | Função |
|---|---|
| Erwin Kloibhofer | Programação geral |
| Michael Bittner | Programação adicional, intro, extro, scroller 3D, ideias |
| Henk Nieborg | Gráficos, animações, ideias |
| Erik Simon | Conceito, game design, algumas cores |
| Matthias Steinwachs | Composição, música, efeitos sonoros |
| Matthias Moerstedt | Patch da rotina de som |
| Jurie Horneman | Escrita da história, ideias |
| Dieter Rottermund | Ilustração da capa |

Testes e ajuda: Manfred Trenz, Karsten Koeper, Matthias Rieke, Frans Beumer, Marcel Vloetgraven, Wolfgang Breyha e
Reinhardt Franz.

## O que é o remake

O remake é escrito pela Byron 3D Games Studio sobre [LionEngine](https://github.com/b3dgs/lionengine) 11, em Java 21,
sob a GNU General Public License 3. Permite jogar a história completa, e a jogabilidade segue o original. O código está
no [repositório](https://github.com/b3dgs/lionheart-remake).

<img src="/shots/remake-launcher.png" alt="O menu do launcher do remake: modo de jogo, cenário, nível, começar jogo, opções">

| Nível | O que é |
|---|---|
| Beginner | Novo. Mais um coração e mais uma tentativa do que em Normal, golpes duas vezes mais fortes |
| Normal, Hard, Lionhard | Como no original, com as suas próprias fases |

| Vista | Tamanho | Nota |
|---|---|---|
| Original | 280 x 208, num ecrã de 320 x 240 numa janela | Com a opção "Jogo original": o jogo como no Amiga |
| 4:3 | 320 x 240 | |
| Larga | 240 de altura, até 426 de largura | Tão larga como o seu ecrã, com margens pretas a partir daí |

A opção "Jogo original" faz do remake o jogo original em tudo: a sua vista, as suas regras e os seus tempos, a
cintilação do céu e das ondas num ecrã de 50 Hz, o voo a 25 imagens por segundo nenhum efeito dinâmico nas cinemáticas e nenhum ambiente nos mundos. Sem
ela, escolhe 4:3 ou Larga.

Pode jogar em seis línguas: inglês, francês, alemão, espanhol, português e italiano.

<img src="/shots/remake-1-1-side-by-side.png" alt="O início da primeira fase: o original à esquerda, o remake à direita">

## O que é diferente, de propósito

| Mudança | No remake |
|---|---|
| Bugs do original | 13 estão corrigidos, 4 são mantidos (os tiles partidos continuam partidos depois de uma morte, um golpe recebido em guarda provoca um contra-ataque, uma plataforma flutuante afunda-se sem limite, o primeiro chefe termina o seu ataque depois de ser morto) |
| Recomeço | No checkpoint mais avançado, não no último em que tocou |
| Imagem do herói | Mostrada de imediato, sem o atraso de dois steps |
| Cintilação | Nenhuma por predefinição: mostra-se a média de tudo o que alterna, as cores do céu e as ondas da água e da lava. A opção "Jogo original" repõe o original num ecrã de 50 Hz |
| Explosões e destroços | Os efeitos de um Amiga rápido em todo o lado, e um arco de fogo com o dobro dos elementos |
| Extras | Um menu de launcher, a opção "Jogo original", um nível Beginner, um salto assistido, os modos Speedrun, Batalha, Versus, Cooperativo e Rede, efeitos dinâmicos nas cinemáticas e um ambiente dos mundos |

::: tip O que ainda não está feito
Alguns textos da
intro e dos créditos estão apenas em inglês.
:::
