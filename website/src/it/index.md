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
    details: L'originale 280 x 208, una vista base di 320 x 240 e una vista larga fino a 426 x 240.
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

Il remake è scritto da Byron 3D Games Studio su [LionEngine](https://github.com/b3dgs/lionengine) 11, in Java 21,
sotto la GNU General Public License 3. Permette di giocare la storia completa, e il gameplay segue l'originale. Il codice è nel
[repository](https://github.com/b3dgs/lionheart-remake).

<img src="/shots/remake-launcher.png" alt="Il menu del launcher del remake: modalità, scenario, difficoltà, start, opzioni">

| Difficoltà | Che cos'è |
|---|---|
| Principiante | Nuova. Un cuore in più e un tentativo in più di Normale, colpi due volte più forti |
| Normale, Hard, Lionhard | Come nell'originale, con i loro livelli |

| Vista | Dimensione | Nota |
|---|---|---|
| Originale | 280 x 208, su uno schermo di 320 x 240 in finestra | Come su Amiga |
| Base | 320 x 240 | |
| Larga | Alta 240, larga fino a 426 | Larga quanto il tuo schermo, poi bordi neri |

Puoi giocare in sei lingue: inglese, francese, tedesco, spagnolo, portoghese e italiano.

<img src="/shots/remake-1-1-side-by-side.png" alt="L'inizio del primo livello: l'originale a sinistra, il remake a destra">

## Che cosa cambia, di proposito

| Modifica | Nel remake |
|---|---|
| Bug dell'originale | 13 sono corretti, 4 sono mantenuti (le tile rotte restano rotte dopo una morte, essere colpiti in parata fa partire il contrattacco, una piattaforma galleggiante affonda senza limite, il primo boss conclude il suo attacco dopo essere stato ucciso) |
| Ripartenza | Dal checkpoint più lontano, non dall'ultimo toccato |
| Immagine dell'eroe | Mostrata subito, senza il ritardo di due passi |
| Sfarfallio | Assente in modo predefinito: i due colori del cielo e le due onde sono mediati. Un'opzione ripristina l'originale |
| Esplosioni e detriti | Gli effetti di un Amiga veloce ovunque, e un arco di fuoco con il doppio delle parti |
| Extra | Un menu del launcher, una difficoltà per principianti, un salto assistito, una modalità speedrun ed effetti dinamici nell'intro |

::: tip Che cosa non è ancora fatto
Nessun gamepad su desktop, una storia salvata non si può riprendere dopo aver lasciato il gioco, e alcuni testi dell'intro
e dei crediti sono solo in inglese.
:::
