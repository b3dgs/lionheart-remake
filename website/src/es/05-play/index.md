---
title: Jugar en el navegador
description: "Lionheart Remake en una página web: nada que instalar."
---

<!-- Sources: README.md, web/src/main/java/com/b3dgs/lionheart/web/Web.java -->

<script setup>
import { withBase } from 'vitepress'
</script>

# Jugar en el navegador

Lionheart Remake funciona en una página web, es el mismo juego que en el ordenador o en el teléfono. No hay nada que instalar.

<a class="play-game" :href="withBase('/play/')" target="_self">Jugar a Lionheart Remake</a>

## Conviene saber

- La primera carga tarda unos segundos. El sonido empieza con su primera tecla, clic o toque.
- Este navegador guarda su partida y sus opciones en este dispositivo. Borrar los datos del sitio también las borra.
- Para la pantalla completa, use la de su navegador (F11 en un ordenador).
- Las teclas son las de la versión de ordenador: vea [los controles](../01-download/index.md).
- La página está probada con Chrome. Otro navegador reciente debería funcionar, pero nadie lo ha comprobado todavía.
- El modo Red no está disponible en una página.
