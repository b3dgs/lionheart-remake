---
layout: home
title: Il gioco
description: Lionheart, il gioco Amiga del 1993, e il suo remake.
hero:
  name: Lionheart Remake
  text: Il gioco Amiga del 1993, rifatto
  tagline: Un remake su LionEngine 11, per Windows, Linux e Android, con un'immagine il più possibile vicina all'originale.
  image:
    src: /shots/original-1-1.png
    alt: L'inizio del primo livello, ricostruito dai dati dell'originale
  actions:
    - theme: brand
      text: Download
      link: /it/01-download/
    - theme: alt
      text: Come funziona l'originale
      link: /it/04-original/
features:
  - title: La storia completa
    details: 14 livelli in 8 mondi, cinque scontri con i boss, il livello segreto, entrambi i finali, l'intro e l'extro.
  - title: Tre viste
    details: Una vista base di 320 x 240 o una larga fino a 426 x 240, e l'originale 280 x 208 con l'opzione "Gioco originale".
  - title: Aperto alle modifiche
    details: Testi, immagini, suoni, livelli, temi e mondi sono semplici file in cartelle, letti e controllati dall'editor del gioco.
---

<!-- Sources: README.md, docs/release-notes.md, docs/requirements.md -->

## Che cos'è Lionheart

Lionheart è stato realizzato da Thalion Software e pubblicato nel 1993 per Amiga. I suoi autori, come li nomina il gioco
nel finale:

| Autore | Ruolo |
|---|---|
| Erwin Kloibhofer | Programmazione generale |
| Michael Bittner | Programmazione aggiuntiva, intro, extro, scroller 3D, idee |
| Henk Nieborg | Grafica, animazioni, idee |
| Erik Simon | Concept, game design, alcuni colori |
| Matthias Steinwachs | Composizione, musica, effetti sonori |
| Matthias Moerstedt | Patch della routine audio |
| Jurie Horneman | Scrittura della storia, idee |
| Dieter Rottermund | Illustrazione di copertina |

Test e aiuto: Manfred Trenz, Karsten Koeper, Matthias Rieke, Frans Beumer, Marcel Vloetgraven, Wolfgang Breyha e
Reinhardt Franz.

## Che cos'è il remake

Il remake è scritto da Byron 3D Games Studio su [LionEngine](https://github.com/b3dgs/lionengine) 11, in Java 21, sotto
la GNU General Public License 3. Permette di giocare tutta la storia, e il gameplay segue l'originale. Il codice è nel
[repository](https://github.com/b3dgs/lionheart-remake).

<img src="/shots/remake-launcher.png" alt="Il menu del launcher del remake: modalità, scenario, difficoltà, start, opzioni">

| Difficoltà | Che cos'è |
|---|---|
| Principiante | Nuova. Un cuore in più e un tentativo in più rispetto a Normale, colpi due volte più forti |
| Normale, Hard, Lionhard | Come nell'originale, con i loro livelli |

| Vista | Dimensione | Nota |
|---|---|---|
| Originale | 280 x 208, su uno schermo di 320 x 240 in finestra | Con l'opzione "Gioco originale": il gioco come su Amiga |
| 4:3 | 320 x 240 | |
| Larga | Alta 240, larga fino a 426 | Larga quanto il tuo schermo, con bordi neri oltre quel limite |

L'opzione "Gioco originale" fa del remake il gioco originale in tutto: la sua vista, le sue regole e i suoi tempi, lo
sfarfallio del cielo e delle onde su uno schermo a 50 Hz, il volo a 25 immagini al secondo nessun effetto dinamico
nei filmati e nessuna atmosfera nei mondi. Senza di essa scegli 4:3 o Larga.

Puoi giocare in sei lingue: inglese, francese, tedesco, spagnolo, portoghese e italiano.

<img src="/shots/remake-1-1-side-by-side.png" alt="L'inizio del primo livello: l'originale a sinistra, il remake a destra">

## Che cosa cambia, di proposito

| Modifica | Nel remake |
|---|---|
| Bug dell'originale | 13 sono corretti, 4 sono mantenuti (le tile rotte restano rotte dopo una morte, un colpo ricevuto in parata fa partire un contrattacco, una piattaforma galleggiante affonda senza limite, il primo boss conclude il suo attacco dopo essere stato ucciso) |
| Ripartenza | Dal checkpoint più avanzato, non dall'ultimo toccato |
| Immagine dell'eroe | Mostrata subito, senza il ritardo di due step |
| Sfarfallio | Assente in modo predefinito: si mostra la media di tutto ciò che si alterna, i colori del cielo e le onde dell'acqua e della lava. L'opzione "Gioco originale" ripristina l'originale su uno schermo a 50 Hz |
| Esplosioni e detriti | Gli effetti di un Amiga veloce ovunque, e un arco di fuoco con il doppio degli elementi |
| Extra | Un menu di launcher, l'opzione "Gioco originale", una difficoltà Principiante, un salto assistito, le modalità Speedrun, Battaglia, Versus, Cooperativa e Rete, effetti dinamici nei filmati e un'atmosfera dei mondi |

::: tip Che cosa non è ancora fatto
Una storia salvata non si può riprendere dopo essere usciti dal gioco, e alcuni testi
dell'intro e dei titoli di coda sono solo in inglese.
:::
