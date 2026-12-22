---
title: El editor
description: Lo que le ofrece el editor de escritorio del juego.
---

<!-- Sources: docs/editor.md -->

# El editor

El editor es el editor de escritorio de LionEngine con la extensión del juego. Compílelo e inícielo desde la raíz del
repositorio:

```sh
mvn -q -DskipTests package
java -jar editor/target/lionheart-remake-editor.jar game/src/main/resources
```

Sin ventana, el mismo jar ejecuta órdenes: `validate`, `playtest`, `render`, `serve` y `help`.

| Parte | Qué hace |
|---|---|
| Formatos | Conoce todos los archivos de datos del juego: mundo, nivel, tema, tipo de actor, colocación y más |
| Marcas de las celdas | Pinta `rope`, `climbing`, `damaging`, `deadly` y `destructible` |
| Comprobaciones de un nivel | Informa de un inicio ausente, una salida que no lleva a ninguna parte y parejas de baldosas nunca vistas en los mapas originales |
| Jugar | Juega cualquier archivo de nivel por separado; un guion termina cuando el nivel termina por su salida |
| Pincel | Dibuja el suelo, con un asistente que aprende de los mapas |
| Herramienta de línea | Dibuja una línea de suelo como una polilínea, con sus extremos y relleno aprendidos de los mapas |
| Nivel del crepúsculo | Un nivel corto dibujado con el pincel, con un tema del generador |

Volver a [Cómo hacer mods](./index.md).
