---
title: Como funciona o remake
description: Os módulos, um step da lógica, quem é dono de quê, os ficheiros de dados e os testes.
---

<!-- Sources: docs/game.md, docs/architecture.md, docs/levels.md, README.md -->

# Como funciona o remake

Esta página é para si se conhece Java e jogos, mas não este código.

## As regras do código

| Regra | Porque importa |
|---|---|
| Uma única lógica de 50 steps por segundo | Todas as posições, velocidades e timers estão na lógica. O desenho apenas interpola |
| Nenhum nome de mundo, fase ou inimigo no código | Uma fase nomeia o seu tema, os seus objetos e as suas regras nos dados |
| Nenhum herói global | Entradas por jogador, uma câmara por vista, um gerador aleatório com seed por mundo |
| Os números das specs são dados ou constantes com nome | Pode descobrir de onde vem cada um |
| Os ficheiros convertidos nunca são editados à mão | Altere o conversor, ou escreva um override ao lado do ficheiro |

Um tile mede 16 píxeis e 1 metro. As specs contam em píxeis, com o eixo y para baixo; o motor usa metros, com o eixo y
para cima, e segundos. Uma classe, `core.Scale`, faz todas as conversões.

## Os módulos

| Módulo | Contém | Distribuído |
|---|---|---|
| `game` | Toda a lógica, o desenho e os recursos, independente da plataforma | Nos dois launchers |
| `desktop` | O launcher de desktop: uma janela OpenGL, ou AWT onde OpenGL não está disponível, teclado, rato e comandos | Sim |
| `android` | O build Gradle de `game` com a sua activity | Sim |
| `editor` | O editor dos dados, com playtests | Nunca |
| `convert` | Os conversores dos ficheiros originais para os recursos | Nunca |

## Um step

Em cada step, a cena chama a simulação, que faz o seguinte:

1. Lê as entradas de cada jogador, dos dispositivos ou de frames gravadas nos testes.
2. Guarda a posição de cada câmara.
3. Executa os sistemas por ordem: herói, atores, movimento, colisão, contactos, combate, pickups, spawn, regras da fase.
   Depois aplica as criações e remoções.
4. Entrega os eventos do step (som, golpe, pickup, fim da fase) aos listeners, pela ordem de publicação.
5. Move cada câmara.

O desenho corre à frequência do seu ecrã. Cada posição é desenhada entre o seu valor no início e no fim do último step.
O desenho não altera nada.

## Quem é dono de quê

| O quê | Regra |
|---|---|
| Estado de uma partida | Uma `Simulation` e o seu mundo. Nenhum campo estático que mude |
| Aleatoriedade | Um gerador aleatório com seed por mundo |
| Entradas | Apenas ações, nunca teclas |
| Câmaras | Uma por vista; a fase define os seus limites, o herói é o seu alvo |
| Eventos | Publicados pelos sistemas, lidos pelo som, pelo painel e pela fase |

## Ficheiros de dados

Cada ficheiro de dados é JSON estrito, com `format` e `version` em primeiro lugar. Mundos, fases, temas, tipos de
atores, níveis de dificuldade e histórias são ficheiros. Os conversores escrevem os mesmos bytes para a mesma entrada,
por isso uma verificação pode dizer-lhe o que difere.

## Decisões

| Número | Decisão |
|---|---|
| 1 | Unidades e escala |
| 2 | Packages, para que muitos trabalhos possam avançar sem partilhar um ficheiro |
| 3 | As três vistas e as suas margens |
| 4 | O step a 50 por segundo e a interpolação |
| 5 | Os tipos de atores divididos entre os lotes de trabalho |
| 6 | Formatos de dados |
| 7 | Opções e gravações na pasta de dados de utilizador |
| 8 | Ficheiros convertidos |
| 9 | O build de desenvolvimento, com uma galeria e uma vista de debug |

## Testes

| Verificação | O que mostra |
|---|---|
| Testes headless | As regras do jogo, sem janela |
| Playtests | Entradas gravadas jogam uma fase até à saída e verificam o que acontece pelo caminho |
| Testes da história completa | A história é percorrida nos quatro níveis de dificuldade, e jogada com percursos gravados em Normal e Hard |
| Teste de ecrã | A primeira cena, num ecrã isolado |
| Verificações de dados | Nomes, tamanhos, proveniência e esquemas dos assets |
| Verificação Android | Instalação, arranque e toque num emulador |

Execute `mvn clean verify`, e `python3 -I scripts/check-assets.py` para os assets.
