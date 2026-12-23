---
title: L'editor
description: Che cosa ti offre l'editor desktop del gioco.
---

<!-- Sources: docs/editor.md -->

# L'editor

L'editor è l'editor desktop di LionEngine con l'estensione del gioco. Compilalo e avvialo dalla radice del repository:

```sh
mvn -q -DskipTests package
java -jar editor/target/lionheart-remake-editor.jar game/src/main/resources
```

Senza una finestra, lo stesso jar esegue comandi: `validate`, `playtest`, `render`, `serve` e `help`.

| Parte | Che cosa fa |
|---|---|
| Formati | Conosce ogni file di dati del gioco: mondo, livello, tema, tipo di attore, posizionamento e altro |
| Marcatori delle celle | Dipinge `rope`, `climbing`, `damaging`, `deadly` e `destructible` |
| Controlli di un livello | Segnala una partenza mancante, un'uscita verso il nulla, coppie di tile mai viste nelle mappe originali |
| Gioco | Esegue da solo qualsiasi file di livello; uno script termina quando il livello finisce dalla sua uscita |
| Pennello | Disegna il terreno, con un assistente che impara dalle mappe |
| Strumento linea | Disegna una linea di terreno come polilinea, con estremità e riempimento appresi dalle mappe |
| Livello dusk | Un breve livello disegnato con il pennello, con un tema del generatore |

Torna a [Come creare mod](./index.md).
