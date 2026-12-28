---
title: Jogar no navegador
description: "Lionheart Remake numa página web: nada para instalar."
---

<!-- Sources: README.md, web/src/main/java/com/b3dgs/lionheart/web/Web.java -->

<script setup>
import { withBase } from 'vitepress'
</script>

# Jogar no navegador

Lionheart Remake funciona numa página web, é o mesmo jogo do computador ou do telemóvel. Não há nada para instalar.

<a class="play-game" :href="withBase('/play/')" target="_self">Jogar Lionheart Remake</a>

## Bom saber

- O primeiro carregamento demora alguns segundos. O som começa com a sua primeira tecla, clique ou toque.
- Este navegador guarda o seu jogo e as suas opções neste dispositivo. Apagar os dados do site também os apaga.
- Para o ecrã inteiro, use o do seu navegador (F11 num computador).
- As teclas são as da versão de computador: veja [os controlos](../01-download/index.md).
- A página foi experimentada com o Chrome. Outro navegador recente deve funcionar, mas ninguém o verificou ainda.
- O modo Rede não está disponível numa página.
