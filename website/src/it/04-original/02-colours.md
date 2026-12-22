---
title: Colori per riga
description: Il cielo, la sfumatura del primo piano e la luna, un cambio di colore per riga.
---

<!-- Sources: docs/reference/formats/colors.md, docs/reference/formats/copper.md, docs/reference/specs/camera-display.md -->

# Colori per riga

## Che cosa vedi

Un cielo che va dal viola al rosa. Muri di pietra che cambiano tono mentre sali. Molti più colori di quanti 8 o 16
dovrebbero dare.

<img src="/shots/original-3-2.png" alt="Un castello con un portale a forma di teschio sotto un cielo che sfuma dal giallo al rosa">

## Come faceva la macchina

Il copper aspetta ogni riga dello schermo, poi scrive nuovi colori nei registri colore. Tre liste lo alimentano:

| Lista | Cambia | Indicizzata da |
|---|---|---|
| `.SKY` | Il registro colore 0, dietro a tutto | La riga dello sfondo, o la riga dello schermo più una parte della posizione |
| `.FOR` | I colori da 1 a 6 (tile e oggetti) | La riga della mappa |
| `.BCK` | I colori da 9 a 15 (secondo playfield) | La riga dello sfondo |

Il trucco è che **una voce cambia un solo colore**. Una lista passa in rassegna i colori, uno per riga. Un registro
conserva il suo valore finché un'altra voce non lo cambia, quindi due righe vicine possono differire di un solo colore.
Questo dà una sfumatura morbida con pochissimo lavoro.

Poiché `.FOR` è indicizzata dalla riga della mappa, la sfumatura appartiene al luogo: segue la camera da sola. Tile,
nemici e oggetti condividono questi colori, quindi un nemico che salta cambia colore. L'eroe è fatto di sprite hardware
con altri colori, quindi non viene mai sfumato.

## La luna prende i suoi colori dal cielo

La luna è fatta di due sprite. A ogni riga, i suoi tre colori sono letti un po' più in basso nella lista del cielo. Così
sembra il cielo con la sfumatura spostata verso il basso: si fonde con il cielo intorno.

<img src="/shots/original-1-1.png" alt="Il primo livello: nuvole e montagne sotto un cielo che sfuma dal viola al rosa">

## I numeri

| Fatto | Valore |
|---|---|
| Righe dello schermo | 208 (192 nel mondo 2) |
| Colore di un registro | 12 bit, 4 per canale |
| Voci di `.BCK` | 352 (528 nella cavalcata) |
| Voci eseguite prima della prima riga | 32 di `.FOR` e 32 di `.BCK` |
| Livelli senza alcuna lista | Mondo 2: le sue tile hanno una palette fissa |

::: tip Nel remake
Le stesse liste sono trasformate in una palette per riga, nei file del tema di ogni livello. Per le viste più alte
l'ultimo colore viene ripetuto.
:::
