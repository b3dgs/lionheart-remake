---
title: La palude 2.5D senza un'immagine per riga
description: Un suolo in prospettiva fatto da una sola immagine, con ogni riga mossa alla propria velocità.
---

<!-- Sources: docs/reference/formats/copper.md, docs/reference/formats/plf.md, docs/requirements.md -->

# La palude 2.5D senza un'immagine per riga

## Che cosa vedi

Sotto le montagne, una palude o un lago di lava si estende in lontananza. Quando cammini, la parte vicina si muove
veloce e la parte lontana si muove appena. Sembra un suolo visto in prospettiva.

<img src="/shots/original-4-1.png" alt="Quarto mondo: un suolo di lava visto in prospettiva sotto montagne rosse">

## Come faceva la macchina

C'è una sola immagine piatta della palude o della lava, larga 640 pixel e alta 96 righe. Non si crea un'immagine per
ogni riga di profondità. L'effetto nasce dallo scrolling di **ogni riga di quell'immagine, ciascuna con il proprio
valore**.

1. Si ricava una distanza dalla posizione della camera, che ricomincia dopo 128.
2. Ogni riga ha un fattore. Va da 161 per la riga più lontana a 541 per la più vicina, a passi di 4.
3. La distanza è moltiplicata per il fattore della riga.
4. Il copper imposta lo scroll di quella riga prima che venga disegnata.

Il risultato: una riga si muove del suo fattore diviso 512, per ogni pixel di cui si muove la camera.

| Riga | Fattore | Pixel percorsi per pixel della mappa |
|---|---|---|
| Più lontana (in alto) | 161 | 0,31 |
| Più vicina (in basso) | 541 | 1,06 |

Su ciascuna riga l'immagine si ripete ogni "fattore diviso 2" pixel, ed è per questo che la distanza può ricominciare
senza un salto visibile.

## Perché funziona

Il tuo occhio interpreta velocità diverse come profondità diverse. La riga più lontana si muove a circa un terzo della
velocità della più vicina. Il costo è un valore di scroll per riga, e nessuna memoria in più per l'immagine.

::: tip Nel remake
Le viste di 240 righe richiedono più palude di quanta ne disegnava l'originale. Il suolo in prospettiva continua con la
stessa progressione. Con l'opzione "Gioco originale" la vista mantiene le 208 righe dell'originale.
:::
