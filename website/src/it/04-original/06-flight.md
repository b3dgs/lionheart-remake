---
title: Doppia velocità nel volo
description: Nel mondo 6, due step del gioco per ogni immagine, 25 immagini al secondo.
---

<!-- Sources: docs/reference/specs/README.md, docs/reference/specs/game-loop.md, docs/reference/specs/hero.md, docs/requirements.md -->

# Doppia velocità nel volo

## Che cosa vedi

In groppa al drago, il gioco sembra comunque rapido. L'immagine, però, cambia meno spesso che negli altri mondi.

<img src="/shots/remake-6-1-side-by-side.png" alt="Il volo sul drago: l'originale a sinistra, il remake a destra">

## Come faceva la macchina

Nel mondo 6, un giro del ciclo principale disegna un'immagine e aspetta due refresh dello schermo. In quel giro, l'eroe
e gli oggetti vengono eseguiti **due volte**.

| | Altri mondi | Mondo 6 |
|---|---|---|
| Refresh dello schermo per immagine | 1 | 2 |
| Step di eroe e oggetti per immagine | 1 | 2 |
| Step al secondo | 50 | 50 |
| Immagini al secondo | 50 | 25 |
| Movimenti della camera al secondo | 50 | 25 |

Quindi velocità e timer non cambiano: una morte dura 38 o 37 frame invece di 75, cioè lo stesso tempo reale. La seconda
esecuzione dell'eroe avviene con lo scrolling forzato disattivato, così non viene spinto due volte.

Quando lo schermo è nero, l'attesa del secondo refresh viene saltata.

<img src="/shots/original-6-1.png" alt="Il cielo all'inizio del volo, con le nuvole">

::: tip Nel remake
Il volo è disegnato alla frequenza del tuo schermo. L'opzione "Gioco originale" ripristina la vecchia frequenza di 25
immagini al secondo.
:::
