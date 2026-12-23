---
title: Come funziona l'originale
description: I trucchi che hanno reso possibile Lionheart su un Amiga 500.
---

<!-- Sources: docs/reference/README.md, docs/reference/specs/README.md, docs/reference/formats/README.md -->

# Come funziona l'originale

Lionheart girava su un Amiga 500. Queste pagine raccontano come realizzava alcuni dei suoi effetti, in parole semplici.
Sono state scritte a partire dalle descrizioni dell'originale nel repository, che riportano i numeri.

| Pagina | Il trucco |
|---|---|
| [Di che cosa è fatto un livello](./01-stage.md) | I file dietro un livello |
| [Colori per riga](./02-colours.md) | Più colori di quanti ne contiene la palette |
| [La palude 2.5D](./03-marsh.md) | Profondità senza un'immagine per riga |
| [Onde e cielo](./04-waves-and-sky.md) | Un frame su due |
| [Effetti sonori](./05-sound-effects.md) | Effetti suonati come note della musica |
| [Il volo](./06-flight.md) | Due step per immagine |

## Parole usate

| Parola | Significato |
|---|---|
| Frame | Un giro del ciclo principale, 1/50 di secondo (1/25 nel volo) |
| Step | Un'esecuzione dell'eroe e degli oggetti. Sempre 1/50 di secondo |
| Playfield | Un layer grafico che i chip dell'Amiga disegnano in modo autonomo |
| Copper | Un piccolo coprocessore dell'Amiga che cambia le impostazioni mentre lo schermo viene disegnato |
| Bitplane | Un bit del numero di colore di un pixel. 3 bitplane danno 8 colori |

::: tip Le immagini
Le immagini dell'originale in queste pagine sono ricostruite dai dati decodificati, all'inizio di un livello, senza
sprite.
:::
