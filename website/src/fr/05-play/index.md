---
title: Jouer dans le navigateur
description: "Lionheart Remake dans une page web : rien à installer."
---

<!-- Sources: README.md, web/src/main/java/com/b3dgs/lionheart/web/Web.java -->

<script setup>
import { withBase } from 'vitepress'
</script>

# Jouer dans le navigateur

Lionheart Remake se joue dans une page web, c'est le même jeu que sur ordinateur ou sur téléphone. Il n'y a rien à installer.

<a class="play-game" :href="withBase('/play/')" target="_self">Jouer à Lionheart Remake</a>

## Bon à savoir

- Le premier chargement prend quelques secondes. Le son démarre à votre première touche, au premier clic ou au premier appui.
- Votre partie et vos options sont gardées par ce navigateur, sur cet appareil. Effacer les données du site les efface aussi.
- Pour le plein écran, utilisez celui de votre navigateur (F11 sur ordinateur).
- Les touches sont celles de la version ordinateur : voir [les commandes](../01-download/index.md).
- La page est essayée avec Chrome. Un autre navigateur récent devrait convenir, mais personne ne l'a encore vérifié.
- Le mode Réseau n'est pas disponible dans une page.
