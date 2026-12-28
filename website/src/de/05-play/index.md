---
title: Im Browser spielen
description: "Lionheart Remake auf einer Webseite: nichts zu installieren."
---

<!-- Sources: README.md, web/src/main/java/com/b3dgs/lionheart/web/Web.java -->

<script setup>
import { withBase } from 'vitepress'
</script>

# Im Browser spielen

Lionheart Remake läuft auf einer Webseite, dasselbe Spiel wie auf dem Computer oder dem Handy. Es gibt nichts zu installieren.

<a class="play-game" :href="withBase('/play/')" target="_self">Lionheart Remake spielen</a>

## Gut zu wissen

- Das erste Laden dauert einige Sekunden. Der Ton beginnt mit Ihrem ersten Tastendruck, Klick oder Antippen.
- Ihr Spielstand und Ihre Optionen bleiben in diesem Browser, auf diesem Gerät. Wer die Daten der Website löscht, löscht auch sie.
- Für das Vollbild nutzen Sie das Ihres Browsers (F11 am Computer).
- Die Tasten sind die der Computerversion: siehe [die Steuerung](../01-download/index.md).
- Die Seite ist mit Chrome ausprobiert. Ein anderer aktueller Browser sollte gehen, aber das hat noch niemand geprüft.
- Der Modus Netzwerk ist auf einer Webseite nicht verfügbar.
