---
title: Effetti sonori come strumenti
description: Gli effetti sono strumenti della musica del livello, suonati su una voce, con priorità.
---

<!-- Sources: docs/reference/specs/audio.md, docs/reference/formats/mus.md -->

# Effetti sonori come strumenti

## Che cosa senti

La musica non si ferma mai quando salti, colpisci o vieni colpito. Gli effetti suonano come parte dello stesso mondo.

<img src="/shots/original-1-3.png" alt="Un livello il cui modulo musicale contiene anche i suoi effetti sonori">

## Come faceva la macchina

Non esiste un file sonoro separato. Un effetto è una **nota suonata con uno strumento della musica del livello**. Una
tabella indica, per ogni effetto, lo strumento, la nota, un tempo di blocco e una priorità. L'effetto viene suonato
sulla quarta voce del chip.

| Regola | Che cosa succede |
|---|---|
| Priorità | Un nuovo effetto sostituisce quello in corso se la sua priorità è uguale o superiore, o se il tempo di blocco è finito |
| La musica | Non fa partire le sue note su quella voce per un po': il tempo di blocco diviso 6, in righe |
| Ritorno | La musica riprende la voce alla sua nota successiva con uno strumento |

I primi 14 effetti sono comuni a tutti i mondi, ma il loro strumento ha un altro numero nella musica di ogni mondo.

| Priorità | Effetti |
|---|---|
| 5 | L'eroe è colpito, l'eroe muore, catapulta |
| 4 | Piccola esplosione |
| 3 | Contatore dei cristalli |
| 2 | Pozioni |
| 1 | Colpi e salti dei nemici, alcuni effetti dei mondi |
| 0 | Il resto |

## I numeri

| Dato | Valore |
|---|---|
| Righe della tabella degli effetti | 74 |
| Frequenza del clock musicale | 49,53 tick al secondo, non 50 |
| Durata dei sample | Da 40 ms a 1,57 s |
| Voci usate dagli effetti | 1 |

Un effetto non ha un sample: è uno strumento sintetico, un'onda corta e arrotondata. Produce toni vicini a 3100, 259 o
518 Hz.

::: tip Nel remake
La musica è quella dei moduli originali, riprodotta dal loro stesso programma di riproduzione. Gli effetti mantengono le
priorità originali.
:::
