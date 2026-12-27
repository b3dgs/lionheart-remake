---
title: Come funziona il remake
description: I moduli, uno step della logica, chi possiede cosa, i file di dati e i test.
---

<!-- Sources: docs/game.md, docs/architecture.md, docs/levels.md, README.md -->

# Come funziona il remake

Questa pagina è per te se conosci Java e i giochi, ma non questo codice.

## Le regole del codice

| Regola | Perché conta |
|---|---|
| Una sola logica di 50 step al secondo | Tutte le posizioni, le velocità e i timer stanno nella logica. Il disegno interpola soltanto |
| Nessun nome di mondo, livello o nemico nel codice | Un livello indica nei dati il suo tema, i suoi oggetti e le sue regole |
| Nessun eroe globale | Input per giocatore, una camera per vista, un generatore casuale con seed per mondo |
| I numeri delle spec sono dati o costanti con nome | Puoi risalire a dove viene ciascuno |
| I file convertiti non si modificano mai a mano | Cambia il convertitore, oppure scrivi un override accanto al file |

Una tile misura 16 pixel e 1 metro. Le spec contano in pixel, con l'asse y verso il basso; il motore usa metri, con
l'asse y verso l'alto, e secondi. Una sola classe, `core.Scale`, fa tutte le conversioni.

## I moduli

| Modulo | Contiene | Distribuito |
|---|---|---|
| `game` | Tutta la logica, il disegno e le risorse, indipendenti dalla piattaforma | In entrambi i launcher |
| `desktop` | Il launcher desktop: una finestra OpenGL, o AWT dove OpenGL non è disponibile, tastiera, mouse e gamepad | Sì |
| `android` | La build Gradle di `game` con la sua activity | Sì |
| `editor` | L'editor dei dati, con i playtest | Mai |
| `convert` | I convertitori dai file originali alle risorse | Mai |

## Uno step

A ogni step la scena chiama la simulazione, che fa questo:

1. Legge gli input di ogni giocatore, dai dispositivi o dai frame registrati nei test.
2. Memorizza la posizione di ogni camera.
3. Esegue i sistemi in ordine: eroe, attori, movimento, collisione, contatti, combattimento, pickup, spawn, regole del
   livello. Poi applica le creazioni e le rimozioni.
4. Passa gli eventi dello step (suono, colpo, pickup, fine del livello) ai listener, nell'ordine di invio.
5. Muove ogni camera.

Il disegno gira alla frequenza del tuo schermo. Ogni posizione è disegnata tra il suo valore all'inizio e alla fine
dell'ultimo step. Il disegno non cambia nulla.

## Chi possiede cosa

| Cosa | Regola |
|---|---|
| Stato di una partita | Una `Simulation` e il suo mondo. Nessun campo statico che cambia |
| Casualità | Un generatore casuale con seed per mondo |
| Input | Solo azioni, mai tasti |
| Camere | Una per vista; il livello ne fissa i limiti, l'eroe è il suo bersaglio |
| Eventi | Inviati dai sistemi, letti dal suono, dal pannello e dal livello |

## File di dati

Ogni file di dati è JSON rigoroso, con `format` e `version` per primi. Mondi, livelli, temi, tipi di attore, difficoltà
e storie sono file. I convertitori scrivono gli stessi byte per lo stesso input, così un controllo può dirti che cosa
differisce.

## Decisioni

| Numero | Decisione |
|---|---|
| 1 | Unità e scala |
| 2 | Package, in modo che molti lavori possano procedere senza condividere un file |
| 3 | Le tre viste e i loro bordi |
| 4 | Lo step a 50 al secondo e l'interpolazione |
| 5 | I tipi di attore suddivisi tra i lotti di lavoro |
| 6 | Formati dei dati |
| 7 | Opzioni e salvataggi nella cartella dei dati utente |
| 8 | File convertiti |
| 9 | La build di sviluppo, con una galleria e una vista di debug |

## Test

| Controllo | Che cosa dimostra |
|---|---|
| Test headless | Le regole di gioco, senza una finestra |
| Playtest | Un input registrato gioca un livello fino all'uscita e verifica che cosa accade lungo il percorso |
| Test della storia completa | La storia è percorsa nelle quattro difficoltà, e giocata con percorsi registrati in Normale e Hard |
| Test dello schermo | La prima scena, su un display isolato |
| Controlli dei dati | Nomi, dimensioni, provenienza e schemi degli asset |
| Controllo Android | Installazione, avvio e tocco su un emulatore |

Esegui `mvn clean verify`, e `python3 -I scripts/check-assets.py` per gli asset.
