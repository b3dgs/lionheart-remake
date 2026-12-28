---
title: Play in the browser
description: "Lionheart Remake in a web page: nothing to install."
---

<!-- Sources: README.md, web/src/main/java/com/b3dgs/lionheart/web/Web.java -->

<script setup>
import { withBase } from 'vitepress'
</script>

# Play in the browser

Lionheart Remake runs in a web page, the same game as on a computer or a phone. There is nothing to install.

<a class="play-game" :href="withBase('/play/')" target="_self">Play Lionheart Remake</a>

## Good to know

- The first load takes a few seconds. The sound starts at your first key, click or touch.
- Your game and your options are kept by this browser, on this device. Clearing the data of the site erases them.
- For the full screen, use the one of your browser (F11 on a computer).
- The keys are those of the computer version: see [the controls](../01-download/index.md).
- The page is tried with Chrome. Another recent browser should work, but nobody has checked it yet.
- The Network mode is not available in a page.
