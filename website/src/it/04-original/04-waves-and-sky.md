---
title: Onde e cielo, un frame su due
description: Che cosa si alterna a ogni frame, e perché sembrano più colori e acqua trasparente.
---

<!-- Sources: docs/reference/specs/camera-display.md, docs/reference/formats/copper.md, docs/reference/formats/colors.md -->

# Onde e cielo, un frame su due

## Che cosa vedi

Acqua trasparente, con le onde. In alcuni livelli, un cielo con sfumature che la palette non dovrebbe avere.

<img src="/shots/remake-1-1-side-by-side.png" alt="L'acqua in fondo al primo livello: l'originale a sinistra, il remake a destra">

## Come faceva la macchina

Lo schermo mostra 50 frame al secondo. Due cose si alternano, così ciascuna si vede 25 volte al secondo, e il tuo occhio
le fonde.

| Elemento | Un frame | Il frame successivo |
|---|---|---|
| Cielo | Primo colore di ogni riga | Secondo colore di ogni riga |
| Onde | Sprite delle onde disegnati; il secondo playfield è spento dalla cima delle onde in giù | Niente sprite delle onde; il secondo playfield torna |

La media di due colori è un colore che la macchina non può produrre da sola. La media di "onda" e "nessuna onda" sembra
trasparente.

Il cielo si alterna nei livelli 1_1, 3_1, 4_1, 5_1 e 8_1. Un tasto del gioco, I, attiva o disattiva l'alternanza in
qualsiasi livello. La pausa è accettata solo nei frame con le onde, quindi un'immagine in pausa le mostra sempre.

<img src="/shots/original-4-1.png" alt="Quarto mondo, uno dei livelli il cui cielo alterna due liste di colori">

## Sotto la superficie

Alla superficie, il copper lascia le liste di colori. Il colore 0 diventa il colore dell'acqua, e gli altri colori sono
modificati di una quantità per canale: nell'acqua normale, il rosso scende di 5, il blu di 1. Nel mondo 4 il rosso sale
di 10, il verde e il blu scendono di 6, e il secondo playfield scompare.

Anche le righe sott'acqua ondeggiano: ogni gruppo di 8 righe è spostato verso destra da 0 a 6 pixel, e i valori
risalgono verso l'alto. L'eroe è spostato come un unico blocco. Il mondo 4 non ha ondeggiamento.

## I numeri

| Dato | Valore |
|---|---|
| Altezza dell'immagine delle onde | 16 righe |
| Immagini delle onde | 7, cambiate ogni 4 frame (8 nel mondo 4) |
| Salita e discesa dell'acqua | Da 2 a 32 pixel, secondo il mondo |
| Periodo della salita e discesa | 256 frame |

::: tip Nel remake
In modo predefinito, si mostra la media di tutto ciò che si alterna: i colori del cielo, la luce fatta di essi, le onde
dell'acqua e della lava, e il secondo playfield sotto di esse. Quindi non c'è sfarfallio a nessuna frequenza dello
schermo. L'opzione "Gioco originale" ripristina l'alternanza su uno schermo a 50 Hz o a un suo multiplo; a un'altra
frequenza resta la media. Il tasto I continua ad attivare o fermare l'alternanza del cielo.
:::
