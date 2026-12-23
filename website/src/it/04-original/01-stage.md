---
title: Di che cosa è fatto un livello
description: I file di un livello dell'originale e che cosa contiene ciascuno.
---

<!-- Sources: docs/reference/formats/README.md, docs/reference/formats/stage.md, docs/reference/formats/map.md, docs/reference/formats/plf.md, docs/reference/formats/colors.md, docs/reference/formats/mus.md -->

# Di che cosa è fatto un livello

## Che cosa vedi

Una grotta, una palude o un castello che scorre, con nemici, uno sfondo e la musica.

<img src="/shots/original-2-1.png" alt="L'inizio di un livello di grotta: una fila di rocce sopra una grotta buia con ragnatele">

## Come faceva la macchina

Uno script elenca i livelli, con dei flag per ciascuno: un secondo sfondo, acqua, cielo alternato, luna, cavalcata,
immagine di caricamento. Ogni livello carica poi i suoi file.

| Tipo di file | Contiene |
|---|---|
| `.MAC` | Intestazione: dimensione della mappa, 32 colori, numero di bitplane, quali oggetti si usano |
| `.MAP`, `.HMA` | Le tile e il terreno, cella per cella. `.HMA` è la mappa delle difficoltà più alte |
| `.MOB` | Le immagini delle tile |
| `.NMY`, `.GEG`, `.HGE` | Tipi e animazioni dei nemici, e dove è posizionato ciascuno |
| `.OBJ` | Le immagini degli oggetti. Quelle inutilizzate sono scartate dopo il caricamento |
| `.PLF` | I layer dello sfondo |
| `.SKY`, `.BCK`, `.FOR` | Le [liste di colori](./02-colours.md) |
| `.MUS` | La musica, che contiene anche gli [effetti sonori](./05-sound-effects.md) |
| `.PIC` | L'immagine mostrata durante il caricamento |

## I numeri

| Dato | Valore |
|---|---|
| Dimensione di una tile | 16 x 16 pixel |
| Byte per cella di una mappa | 3 (tile e flag in due, terreno in uno) |
| Larghezze massime delle mappe | 898 tile (livello 4_1), 760 (6_1) |
| Bitplane delle tile | 3, 4 o 6, secondo il mondo |
| Forme del terreno | Piano, o pendii di 30, 45 e 60 gradi, con muri e soffitto |

Il mondo 2 usa 6 bitplane: i suoi secondi 32 colori sono i primi 32 a metà luminosità.
