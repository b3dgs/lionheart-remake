---
title: Come creare mod
description: I file di un livello e i passi per crearne uno.
---

<!-- Sources: docs/modding.md, docs/levels.md, docs/editor.md -->

# Come creare mod

Un livello è una semplice cartella di file di dati. Il gioco la legge e l'editor la controlla. Niente codice:
metti i tuoi file in una cartella `data` accanto al gioco, con i percorsi che hanno sotto `game/src/main/resources/`, e
avvialo. Un file di quella cartella sostituisce quello del gioco, un file nuovo si aggiunge. Su Android la cartella è
`Android/data/com.b3dgs.lionheart/files/data`.

La cartella `worlds/custom/levels/dusk/` sotto `game/src/main/resources/` è un esempio completo. Parti da lì.

## I file di un livello

| File | Formato | Contiene |
|---|---|---|
| `worlds/<world>/levels/<stage>/stage.json` | `lionheart.stage` | Tema, livello, difficoltà, attori, regole (musica, linea dell'eroe) |
| `worlds/<world>/levels/<stage>/level.json` | `lionengine.level` | Il layer delle tile `ground` e il layer degli oggetti `objects`: partenza, checkpoint, uscite |
| `worlds/<world>/levels/<stage>/placement.json` | `lionheart.placement` | Gli oggetti del livello (facoltativo) |
| `worlds/<world>/theme/<theme>.json` | `lionheart.theme` | Cielo, colori delle tile per riga, layer, terreno, acqua, e le immagini accanto |
| `playtests/<name>.json` | `lionengine.playtest` | Input registrato dalla partenza all'uscita, con ciò che ci si aspetta |
| `provenance.json` | `game.provenance` | Autore, fonte, licenza e strumenti di ogni file della cartella |

Un livello indica il suo tileset con una chiave, quindi un nuovo livello può usare le tile di un mondo originale. I
colori vengono allora dal tuo tema. La collisione viene dalla tile: non la disegni mai a mano. I marcatori (`rope`,
`climbing`, `damaging`, `deadly`, `destructible`) si dipingono sopra una cella dove deve essere diversa.

## I passi

1. Copia la cartella del livello dusk, rinominala e cambia le chiavi di `stage.json`.
2. Apri `level.json` nell'[editor](./01-editor.md). Disegna il terreno con il pennello, oppure inserisci blocchi
   ritagliati dalle mappe originali. Correggi a mano le celle rosse. Posiziona la partenza, i checkpoint e l'uscita.
3. Crea il tema: copiane uno dell'originale ed esegui su di esso il generatore, poi cambia il colore che vuoi.
4. Scrivi un playtest che termini il livello, ed eseguilo.
5. Controlla i dati e gli asset.

```sh
java -jar editor/target/lionheart-remake-editor.jar playtest <script> game/src/main/resources
java -jar editor/target/lionheart-remake-editor.jar validate game/src/main/resources
python3 -I scripts/check-assets.py --require-editor
```

Un livello giocato da solo ricomincia quando finisce. Per inserirlo nel gioco, una storia deve indicarlo in
`stories/<story>/story.json`.
