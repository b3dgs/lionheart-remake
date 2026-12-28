---
marp: true
theme: lionheart
size: 16:9
paginate: true
lang: fr
title: Comment le remake de Lionheart a été fait
description: Comment un jeu Amiga de 1993 a été fait, et comment il a été refait à partir de ses propres règles
footer: Le jeu
---

<!-- _class: lead -->
<!-- _paginate: false -->

![w:560 Le premier niveau de l'original](../website/src/public/shots/original-1-1.png)

# Comment le remake de Lionheart a été fait

Un jeu Amiga de 1993, refait à partir de ses propres règles

<!--
[0:00 - 25 s]
Bonjour. Je vais vous parler d'un seul jeu, fait deux fois. La première en 1993, sur Amiga, par une petite équipe chez Thalion.
La seconde en décembre 2026, en Java, pour les ordinateurs et les téléphones d'aujourd'hui.
Je vais vous montrer comment chacun des deux a été fait, et ce qui s'est mal passé en chemin.
-->

---

# Lionheart, Thalion, 1993

| Auteur | Rôle |
|---|---|
| Erwin Kloibhofer | Programmation générale |
| Michael Bittner | Programmation additionnelle, intro, extro, scroller 3D |
| Henk Nieborg | Graphismes, animations |
| Erik Simon | Concept, game design, quelques couleurs |
| Matthias Steinwachs | Musique, effets sonores |
| Matthias Moerstedt | Patch de la routine sonore |
| Jurie Horneman | Écriture de l'histoire |
| Dieter Rottermund | Illustration de couverture |

<!--
[0:25 - 1 min]
Lionheart a été créé par Thalion Software et publié en 1993 sur Amiga. Vous jouez Valdyn, qui traverse un marais, une grotte aux araignées,
une tour, un volcan, puis chevauche, vole sur un dragon, et finit dans une citadelle volante.
Voici les gens qui l'ont fait, tels que le jeu les nomme à la fin. Deux noms pour la programmation, un pour l'essentiel
des graphismes, un pour la musique. La fin remercie aussi sept personnes pour les tests et l'aide.
Gardez ce tableau en tête pendant toute la présentation. Chaque image, chaque niveau, chaque son, chaque musique dont je vais vous parler
est leur travail. Ce que nous avons refait, c'est le programme, et ce programme suit les règles qu'ils ont choisies.
Le remake montre ces noms lui aussi : cinq dans l'intro, et tous dans le générique.
-->

---

# Ce dont je vais vous parler

1. Comment l'original a été fait : quelques astuces de la machine
2. Pourquoi un nouveau remake, après un premier
3. Comment le nouveau a été fait : **ce qui a marché, et ce qui n'a pas marché**
4. Ce qu'il ajoute, et ce qui reste à faire

> Le code est nouveau. Les règles du jeu ne le sont pas.

<!--
[1:25 - 40 s]
Il y a quatre parties. D'abord, environ six minutes sur l'original : la machine, et cinq astuces que j'aime bien.
Puis un court passage sur le premier remake, et sur la raison de tout recommencer.
La partie la plus longue est la méthode : comment on passe d'un vieux jeu à un nouveau programme qui se joue pareil, et comment on sait que c'est le cas.
Je vous montrerai aussi deux erreurs sérieuses que nous avons trouvées tard, parce qu'elles nous ont appris plus que le reste.
Et à la fin, ce que le remake ajoute, et ce qui manque.
-->

---

<!-- footer: 1. Comment l'original a été fait -->

# La machine : un Amiga 500

| Ce qui aide le programme | Ce que le jeu en fait |
|---|---|
| **Le copper**, un petit coprocesseur | Change des réglages pendant que l'écran se dessine |
| **Le blitter**, un copieur de graphismes | Dessine les tiles, les ennemis et les objets |
| **Les sprites**, posés sur l'image | Le héros, les vagues, la lune, les cœurs |
| **Quatre voix sonores** | La musique, et les effets à l'intérieur |

50 images par seconde. Une couche de l'image a le plus souvent 8 ou 16 couleurs.

<!--
[2:05 - 45 s]
Lionheart tournait sur un Amiga 500. L'écran affiche cinquante images par seconde, et une couche de l'image a huit ou seize couleurs, le plus souvent.
C'est peu pour un ciel, un marais et ses monstres.
Mais le programme n'est pas seul. Un petit coprocesseur, le copper, suit le dessin de l'écran et change des réglages en chemin, ligne après ligne.
Le blitter copie des graphismes. Les sprites se posent sur l'image sans y toucher. Et le son a quatre voix.
Les trois prochaines astuces viennent du copper.
-->

---

# Une image, cinq choses superposées

<div class="shot">

![w:560 Le premier niveau](../website/src/public/shots/original-1-1.png)

<svg width="560" height="416" viewBox="0 0 560 416">
<g font-size="25">
<rect x="0" y="0" width="560" height="72" fill="#1c2c3e" stroke="#88bbee"/><text x="20" y="45">Le héros et le panneau : des sprites</text>
<rect x="0" y="86" width="560" height="72" fill="#332619" stroke="#bb7744"/><text x="20" y="131">Tiles, ennemis, objets : 1re couche</text>
<rect x="0" y="172" width="560" height="72" fill="#332619" stroke="#bb7744"/><text x="20" y="217">Nuages, montagnes, marais : 2e couche</text>
<rect x="0" y="258" width="560" height="72" fill="#1c2c3e" stroke="#88bbee"/><text x="20" y="303">La lune : deux sprites</text>
<rect x="0" y="344" width="560" height="72" fill="#3b1c30" stroke="#ffee99"/><text x="20" y="389">Le ciel : une seule couleur, la numéro 0</text>
</g>
</svg>
</div>

<!--
[2:50 - 50 s]
Voici le premier niveau, et ce qui le compose, de l'avant vers l'arrière.
Devant, le héros et le panneau avec les cœurs : ce sont des sprites. Puis une première couche, avec les tiles, les ennemis et les objets.
Puis une seconde, avec les nuages, les montagnes et le marais. La lune est faite de deux sprites, derrière les deux couches.
Et tout au fond, le ciel. Regardez-le : il passe du violet au rose. Et pourtant, pour la machine, c'est une seule couleur, la numéro zéro,
celle que l'on voit là où rien n'est dessiné. Nous allons voir comment dans deux diapos.
-->

---

# De quoi est fait un niveau

<div class="shot">

![w:560 La première grotte](../website/src/public/shots/original-2-1.png)

<div>

- Une **carte** de tiles de 16 x 16 pixels
- Le **sol**, case par case : plat, ou en pente de 30, 45 et 60 degrés
- Les **objets**, et la place de chacun
- Les couches de l'arrière-plan
- Les **listes de couleurs**, ligne par ligne
- La musique, **avec les effets sonores**

</div>
</div>

<!--
[3:40 - 40 s]
Un niveau est un petit ensemble de fichiers. Une carte de tiles, seize pixels sur seize, trois octets par case. La plus longue carte fait
presque neuf cents tiles de large. Le sol, avec trois sortes de pentes. Les ennemis et les objets, avec leur place. L'arrière-plan.
Et deux choses moins habituelles : des listes de couleurs, et une musique qui contient aussi les effets sonores.
Les difficultés les plus hautes ont leurs propres cartes. Retenez bien ce point, il reviendra plus tard.
-->

---

# Astuce 1 : des couleurs par ligne

<div class="shot">

![w:560 Un château sous un ciel qui passe du jaune au rose](../website/src/public/shots/original-3-2.png)

<div>

- Le copper attend une ligne, puis écrit **une nouvelle couleur**
- Trois listes : le ciel, les tiles, l'arrière-plan
- Une entrée change **une seule couleur**
- La liste des tiles suit la carte : la teinte appartient au lieu

> Le héros est fait de sprites : il garde ses couleurs.

</div>
</div>

<!--
[4:20 - 1 min]
Le ciel, donc. Le copper attend une ligne de l'écran, écrit une nouvelle valeur dans la couleur numéro zéro, attend la ligne suivante, et ainsi de suite.
Une seule couleur pour la machine, un dégradé complet pour votre œil.
Le jeu fait la même chose avec les tiles et avec l'arrière-plan, à partir de deux autres listes. Et voici ce qui est malin : une entrée de la liste
ne change qu'une seule couleur. La liste fait le tour des couleurs, une par ligne, et une couleur reste en place tant que rien ne la change. Deux lignes
voisines sont donc presque pareilles, et le dégradé est doux, pour très peu de travail.
La liste des tiles suit la ligne de la carte, pas celle de l'écran. La pierre change de ton quand vous montez dans la tour, où que soit la caméra.
Un ennemi qui saute change de couleur. Le héros, non : il est fait de sprites, avec d'autres couleurs.
-->

---

# Astuce 2 : un sol en profondeur, une seule image

<div class="shot">

![w:560 Un sol de lave vu en profondeur sous des montagnes rouges](../website/src/public/shots/original-4-1.png)

<div>

Une image de 640 pixels de large et 96 lignes de haut. **Chaque ligne défile à sa vitesse.**

| Ligne | Avance, pour 1 pixel de la carte |
|---|---|
| La plus lointaine | 0,31 pixel |
| La plus proche | 1,06 pixel |

> L'œil lit la vitesse comme de la profondeur.

</div>
</div>

<!--
[5:20 - 50 s]
La deuxième astuce, c'est le sol : ici de la lave, un marais dans le premier monde. Quand vous marchez, il bouge comme un vrai plan qui va jusqu'à l'horizon.
On pourrait croire qu'il y a une image par position, ou une sorte de 3D. Il n'y a ni l'une ni l'autre.
Il y a une seule image plate, haute de quatre-vingt-seize lignes. Pour chaque ligne, le copper règle le scroll. La plus lointaine avance d'un tiers
de pixel quand la carte avance d'un pixel. La plus proche, d'un peu plus d'un pixel. Entre les deux, la vitesse augmente toujours de la même valeur.
Cela coûte un nombre par ligne, et aucune mémoire supplémentaire pour l'image.
-->

---

# Astuce 3 : une image sur deux

<div class="wide">

![w:640 Le héros à moitié sous l'eau, dans le remake](../docs/pictures/play-1-1/1-1-water-320x240-x3.png)

<div>

- 50 images par seconde : ce qui est dessiné **une fois sur deux** paraît à moitié là
- Les vagues : dessinées, puis non. L'eau paraît transparente
- Le ciel : deux listes en alternance. L'œil voit **leur moyenne**
- Sous la surface, les lignes glissent par groupes de 8

</div>
</div>

<!--
[6:10 - 50 s]
La troisième astuce se sert de votre œil. L'écran affiche cinquante images par seconde. Si vous dessinez les vagues dans une image et pas dans la
suivante, vous les voyez à moitié transparentes. La machine n'a rien mélangé, c'est votre œil qui l'a fait.
Même chose pour le ciel de cinq niveaux. Il y a deux listes de couleurs, chacune son tour. Vous voyez la moyenne des deux, une couleur que la machine ne sait pas
faire toute seule.
Sous la surface, les lignes sont aussi poussées vers la droite, par groupes de huit, et ce décalage remonte : c'est l'ondulation.
Cette image vient du remake. Un écran moderne ne tourne pas à cinquante, alors par défaut nous dessinons la moyenne nous-mêmes, sans scintillement.
-->

---

# Astuce 4 : les effets sonores sont des notes

<div class="shot">

![w:560 Le troisième niveau du marais](../website/src/public/shots/original-1-3.png)

<div>

- Pas de fichier de sons : un effet est **une note**, jouée avec un instrument de la musique
- Une voix sur quatre
- Une priorité, et un temps pendant lequel la voix est gardée

| Priorité | Effet |
|---|---|
| 5 | Le héros est touché |
| 2 | Une potion |

</div>
</div>

<!--
[7:00 - 40 s]
La quatrième astuce est pour les oreilles. Il n'y a pas de fichier d'effets sonores. Un effet est une note, jouée avec un instrument qui se trouve dans la musique
du niveau. Une table donne l'instrument, la note et une priorité. Tous les effets se partagent une seule voix, la quatrième.
Quand un coup arrive, il prend la voix, puis la musique la reprend à sa note suivante.
La musique ne s'arrête jamais, et les effets sonnent comme s'ils faisaient partie du même monde.
-->

---

# Astuce 5 : deux steps pour une image

![w:1128 Le vol sur le dragon : l'original à gauche, le remake à droite](../website/src/public/shots/remake-6-1-side-by-side.png)

**25 images** par seconde, mais **50 steps** de jeu. À gauche, l'original.

<!--
[7:40 - 30 s]
La dernière est une affaire de compte. Pendant le vol sur le dragon, le jeu dessine une image, puis attend deux rafraîchissements de l'écran.
Il fait donc avancer le héros et les ennemis deux fois pour chaque image.
Vous voyez vingt-cinq images par seconde, mais les vitesses et les durées ne changent pas.
-->

---

<!-- footer: 2. Pourquoi un nouveau remake -->

# Un premier remake : 2021 à 2023

| Version | Date | Notes de release |
|---|---|---|
| 1.0.0 | 30/06/2021 | « Original game 99.9% cloned » |
| 1.1.0 | 03/10/2021 | 13 corrections |
| 1.2.0 | 29/01/2022 | 26 corrections |
| 1.3.0 | 12/05/2023 | 27 corrections |

Une chaîne « un peu trop courte », le délai et la hauteur d'un geyser, la force d'un coup « trop faible »

> Une longueur, un délai, une force : par rapport à quoi ?

<!--
[8:10 - 1 min]
Il existait déjà un remake. Sa première version est sortie en juin 2021, et sa note de release dit : jeu original cloné à quatre-vingt-dix-neuf virgule neuf pour cent.
Les trois releases suivantes listent soixante-six corrections. Certaines sont des bugs ordinaires. Mais regardez celles qui sont à l'écran :
une chaîne un peu trop courte, un délai, une hauteur, une force trop faible. Ce sont des nombres de l'original qui n'étaient pas justes,
corrigés un par un, release après release.
Ce remake fonctionne, et il a beaucoup ajouté. Le point faible est ailleurs : son dépôt ne contient aucun document avec les nombres de l'original.
Quand une longueur ou un délai est corrigé, rien d'écrit ne dit donc si la nouvelle valeur est la bonne.
Et sans cela, on ne peut pas répondre à la question toute simple : qu'est-ce qui est vraiment pareil ?
-->

---

# La décision : la référence, c'est l'original

<svg width="1160" height="330" viewBox="0 0 1160 330">
<defs><marker id="arrow" viewBox="0 0 10 10" refX="9" refY="5" markerWidth="7" markerHeight="7" orient="auto"><path d="M0 0L10 5L0 10z" fill="#ffee99"/></marker></defs>
<g stroke="#bb7744" stroke-width="2" fill="#332619">
<rect x="0" y="20" width="180" height="290"/><rect x="245" y="20" width="190" height="120"/><rect x="245" y="190" width="190" height="120"/><rect x="500" y="20" width="190" height="120"/><rect x="500" y="190" width="190" height="120"/><rect x="755" y="20" width="180" height="120"/><rect x="755" y="190" width="180" height="120"/>
</g>
<rect x="1000" y="20" width="160" height="290" fill="#1c2c3e" stroke="#88bbee" stroke-width="2"/>
<g stroke="#ffee99" stroke-width="3" marker-end="url(#arrow)">
<path d="M182 80H241"/><path d="M182 250H241"/><path d="M437 80H496"/><path d="M437 250H496"/><path d="M692 80H751"/><path d="M692 250H751"/><path d="M937 80H996"/><path d="M937 250H996"/>
</g>
<g font-size="25" text-anchor="middle">
<text x="90" y="157">Le jeu</text><text x="90" y="189">de 1993</text>
<text x="340" y="74">Analyse,</text><text x="340" y="106">privée</text>
<text x="595" y="74">Specs :</text><text x="595" y="106">les règles</text>
<text x="845" y="74">Code</text><text x="845" y="106">et tests</text>
<text x="340" y="244">Fichiers</text><text x="340" y="276">décodés</text>
<text x="595" y="244">Convertisseurs</text><text x="595" y="276">en Java</text>
<text x="845" y="244">Fichiers</text><text x="845" y="276">simples</text>
<text x="1080" y="157">Le</text><text x="1080" y="189">remake</text>
</g>
</svg>

- 17 décembre 2026 : on repart d'un projet vide
- Le premier remake n'est **jamais** une référence pour le code
- Même gameplay, image aussi proche que possible, pas au bit près

<!--
[9:10 - 1 min 15]
Le 17 décembre 2026, tout est donc reparti d'un projet vide, avec une décision : la référence est le jeu original, et lui seul.
L'ancien remake reste sur sa branche, et son code n'est jamais une référence.
Nous n'en prenons que ce que l'original n'a pas, comme les traductions, et ce qui a été repris est noté dans une liste.
Ce dessin résume toute la méthode. Il y a deux chemins. En haut, le comportement : l'original est analysé, les règles sont écrites
avec des mots et des nombres, et le code et les tests s'écrivent à partir de ces mots. En bas, la matière : les fichiers décodés de l'original passent par
des convertisseurs, qui écrivent des fichiers simples que le jeu sait lire.
Les deux chemins se rejoignent dans le remake. Et notez la dernière ligne : le but est le même gameplay, et une image aussi proche que possible. Pas une copie au bit près,
personne ne l'a demandé. Le jeu que je vous montre a été écrit entre ce jour-là et le 22 décembre.
-->

---

<!-- footer: 3. Comment le remake a été fait -->

# D'abord, écrire ce que fait l'original

<div class="cols">
<div>

- **14 documents** sur le comportement, d'autres sur les formats de fichiers
- Des règles, des nombres, un ordre, les cas limites
- Les bugs tels quels, sans les réparer
- « Non établi » : personne ne sait, et **le document le dit**

> Un document contre lequel on peut tester.

</div>
<div>

**Le saut, d'après le document sur le héros**

| « Haut » maintenu | Point le plus haut |
|---|---|
| 1 step | 20,3 pixels |
| 5 steps | 38,4 pixels |
| 12 steps | 60,8 pixels |
| 23 steps, ou plus | 70,3 pixels |

Un step dure 1/50 de seconde.

</div>
</div>

<!--
[10:25 - 1 min 05]
Première étape de la méthode : avant tout code, écrire ce que fait l'original. Il y a quatorze documents sur le comportement : le héros, ses combats,
les collisions, la caméra, les boss, le son, l'intro. D'autres décrivent les formats de fichiers.
On y trouve des règles, des nombres, l'ordre des choses, et les cas limites. En voici un petit morceau : le saut. Vous maintenez haut pendant un step, le héros
monte de vingt pixels. Vous le maintenez vingt-trois steps ou plus, il monte de soixante-dix, et jamais davantage. Avec un tableau comme celui-là,
plus besoin de sentir si le saut est bon. On peut le vérifier.
Deux règles d'écriture comptent. Les bugs de l'original sont décrits tels quels ; ce que nous en faisons se décide ailleurs.
Et quand l'analyse n'a pas trouvé la réponse, le document dit « non établi ». C'est précieux : le lecteur sait qu'il doit choisir, et qu'il doit le dire.
-->

---

# Une ligne que l'on ne franchit pas

<div class="cols">
<div>

## Privé

- L'analyse du programme
- Ses listings, et tout renvoi vers eux

</div>
<div>

## Public

- Les règles, **avec nos propres mots**
- Les nombres du jeu
- Les fichiers décodés, avec leurs auteurs

</div>
</div>

- Le code s'écrit à partir des documents, **jamais du programme de 1993**
- La revue a trouvé **105 endroits** où un commentaire renvoyait encore à la source privée : retirés

<!--
[11:30 - 45 s]
Il y a une ligne que nous ne franchissons pas. L'analyse du programme original reste dans un dépôt privé. Ce qui en sort est généré sous forme de documents :
nos propres mots, aucune ligne de la source d'origine.
La personne, ou l'agent, qui écrit le code lit ces documents et rien d'autre.
L'avons-nous respectée parfaitement ? Non. Les documents portent des renvois vers les listings privés, et certains avaient été recopiés dans des commentaires
de notre code : pas du code, seulement des renvois. La revue en a compté cent cinq, et les a retirés. Pour le site et pour cette présentation,
un script les refuse désormais.
-->

---

# Les fichiers sont convertis, jamais retouchés

- Niveaux, images, couleurs, sons, textes : **environ 1 100 fichiers** écrits par des convertisseurs
- Même entrée, mêmes octets : une vérification peut comparer

```text
java -jar convert/target/lionheart-remake-convert.jar all --check
```

- Un fichier modifié à la main **fait échouer le build**
- Un fichier faux ? On corrige le convertisseur, ou on écrit un override à côté

> Une correction faite une fois vaut pour tous les niveaux.

<!--
[12:15 - 55 s]
Deuxième chemin : la matière. Le remake ne lit pas les fichiers de l'Amiga. Des convertisseurs les lisent et écrivent des fichiers simples : niveaux, images,
listes de couleurs, sons, textes. Le 22 décembre, cela faisait environ onze cents fichiers, et chaque nouveau monde en ajoute.
Une règle tient le tout : un fichier converti ne se modifie jamais à la main. Le convertisseur écrit toujours les mêmes octets, alors le build convertit de nouveau
et compare. Si quelqu'un déplace une seule tile à la main, le build échoue.
Cela paraît strict, mais pensez à l'inverse. Vous corrigez un fichier à la main, deux jours plus tard quelqu'un relance le convertisseur pour une autre raison,
et votre correction disparaît, en silence. Ici, si quelque chose doit être différent, c'est écrit dans un fichier séparé, juste à côté, et tout le monde le voit.
-->

---

# Le moteur : LionEngine 11

- Le remake est construit sur **une révision précise** du moteur
- Elle vient avec un **agent pack** : tâches, exemples, signatures de cette révision
- Ce qui manque va **d'abord dans le moteur**, jamais caché dans le jeu

| Demandé par le jeu | Maintenant dans le moteur |
|---|---|
| Dessiner les objets dans l'éditeur de niveaux | Oui, issue #1397 |
| Un menu plus fin que la partie | Oui, issue #1399 |
| La musique au rythme de l'Amiga | Oui, issue #1401 |

<!--
[13:10 - 1 min]
Le remake tourne sur LionEngine, version 11, un moteur Java pour les jeux 2D. Les deux projets vivent côte à côte, il faut donc une règle pour la frontière entre eux.
Le jeu désigne une révision précise du moteur, et il en change volontairement, jamais par surprise. Avec chaque révision vient ce que nous appelons l'agent pack :
la liste des tâches, les exemples et les signatures. Si quelque chose n'y est pas, cela n'existe pas, et personne n'a à deviner.
Et quand le jeu a besoin de quelque chose que le moteur n'a pas, il ne le contourne pas. Il ouvre une issue, avec de quoi reproduire le problème. Par exemple, la musique de l'original
ne tourne pas à cinquante ticks par seconde, mais à quarante-neuf et demi. Le moteur ne savait pas jouer à un tel rythme. Maintenant il sait, et le prochain jeu en profite.
-->

---

# Quelques règles du code

| Règle | Pourquoi |
|---|---|
| 50 steps par seconde pour le jeu, n'importe quelle fréquence pour le dessin | Le rythme de 1993, fluide sur un écran moderne |
| Aucun nom de monde dans le code | **Un monde est un dossier** |
| Pas de héros global | Plusieurs joueurs, plus tard |
| Le hasard vient d'une seed | Mêmes entrées, même partie |
| Une seule classe convertit les unités | Des pixels là-bas, des mètres ici |

> La quatrième rend tout le reste testable.

<!--
[14:10 - 1 min 05]
Le code a peu de règles, mais elles sont strictes. Le jeu avance de cinquante steps par seconde, comme en 1993. Le dessin tourne à la fréquence de votre écran et ne fait que
remplir entre deux steps. Le rythme est donc celui de l'Amiga, et c'est fluide à cent quarante-quatre hertz.
Aucun nom de monde dans le code. Un monde est un dossier de fichiers : son aspect, ses ennemis, ses règles à lui. Pour ajouter un monde, on ajoute un dossier.
Soyons honnêtes : la revue a encore trouvé huit endroits où le code demandait « est-ce le monde six ? ». Ils ont disparu.
Pas de héros global, parce que nous voulons un jour plusieurs joueurs.
Et le hasard vient d'une seed. Cela ressemble à un détail, et cela porte tout le reste : avec les mêmes entrées, vous obtenez exactement la même partie, à chaque fois,
sur chaque machine. Une partie peut donc être enregistrée, et devenir un test.
-->

---

# Une règle, un test, sans fenêtre

| Dans l'original | Dans le remake | Son test |
|---|---|---|
| « Haut » maintenu 12 steps : 60,8 pixels | Pareil | Saute, mesure |
| 100 cristaux perdus quand on a déjà 8 cœurs | Une vie de plus | Ramasse le dernier cristal |
| Le sol dangereux blesse 16 pixels trop tôt | 4 au plus | Tombe dessus |

- **Plus de 1 300 tests** le 22 décembre 2026, 93 % du code couvert
- Bugs de l'original : **13 corrigés, 4 gardés**, chacun par une décision

<!--
[15:15 - 45 s]
Les tests, maintenant. Chaque règle a le sien, qui tourne sans fenêtre, avec les nombres des documents. Le test maintient haut pendant douze steps et mesure la hauteur.
Il y en a plus de mille trois cents.
Les bugs de l'original ont leur propre tableau. Treize sont corrigés, comme les cent cristaux que vous perdiez quand vous aviez déjà huit cœurs. Quatre sont gardés, parce qu'ils
font partie du jeu : une tile cassée reste cassée quand vous mourez, par exemple. Chacun a été une décision, et elle est écrite.
-->

---

# Playtests : une recherche joue le vrai héros

<div class="shot">

![w:560 Le boss du quatrième monde](../docs/pictures/4-e/boss-stand.png)

<div>

- Tenir des touches **12 steps**, regarder, garder les meilleurs essais, continuer
- Une vie perdue arrête un essai
- Là où elle échoue : guidée par **un enregistrement de l'original**, joué sur émulateur
- Le parcours est gardé, et **rejoué à chaque build**
- 17 parcours : les 14 niveaux et trois parties de boss

</div>
</div>

<!--
[16:00 - 1 min 25]
Mais mille petits tests ne vous disent pas qu'un niveau peut être terminé. Pour cela, il faut que quelqu'un le joue. Nous avons donc écrit une recherche qui joue.
Elle commence au début du niveau, avec le vrai héros, les vrais ennemis, sans fenêtre. Elle essaie douze façons de tenir les touches, pendant douze steps, environ un quart
de seconde. Elle garde les meilleurs essais, ceux qui se rapprochent du prochain checkpoint, et elle repart de là. Un essai qui perd une vie est jeté.
Seule, elle va loin, puis elle se bloque : elle ne comprend pas qu'il faut attendre une plateforme, ou accepter de perdre un cœur. Alors je me suis enregistré en train de jouer
à l'original dans un émulateur, et la recherche s'est servie de mon parcours comme guide. Le boss que vous voyez ici est battu par un parcours de ce genre.
Le résultat est une liste de touches. Le build la rejoue à chaque fois : dix-sept parcours, pour les quatorze niveaux et trois parties de boss. Si quelqu'un change le saut d'un pixel,
l'un d'eux tombe dans un trou, et nous le savons le jour même.
-->

---

# Toute l'histoire, du menu à la fin

| Test | Ce qu'il fait | Difficultés |
|---|---|---|
| **La marche** | Chaque écran dans l'ordre. Le héros est posé à la sortie, chaque boss est frappé jusqu'à sa chute | Les quatre |
| **La partie** | Les parcours enregistrés, l'un après l'autre, avec les vies et les cœurs qui suivent | Normale |

- La partie : **127 078 steps, 42 minutes** de jeu, aucune vie perdue, en **moins d'une minute**
- Le niveau secret et les deux fins sont compris

<!--
[17:25 - 50 s]
Ensuite, nous avons tout enchaîné. Deux tests traversent toute l'histoire avec les vrais écrans : le menu, l'introduction, les images de chargement, les niveaux, la fin.
Le premier marche. Il ne joue pas les niveaux : il pose le héros à la sortie, et il vérifie l'ordre, les vies, les sauvegardes, les fins, dans les quatre difficultés.
Le second joue. Les parcours enregistrés se suivent, avec les cœurs et les vies qui passent d'un niveau au suivant. Cela fait environ quarante-deux minutes de jeu, et la machine met
moins d'une minute.
Regardez la dernière colonne. Les niveaux difficiles sont traversés, mais pas joués jusqu'au bout. C'est un manque connu.
-->

---

# Comparé à l'original, image par image

<div class="full">

![w:1280 Le héros retrouve son dragon dans l'intro : l'original à gauche, le remake à droite](../docs/pictures/intro/frame-05075-side-by-side.png)

</div>

- **12 débuts de niveau** : au plus 0,5 % des pixels peuvent différer, c'est testé
- **52 frames** de l'intro comparées, sur les mêmes points de la musique

<!--
[18:15 - 50 s]
Et l'image ? À gauche l'original, à droite le remake, au même moment de l'introduction. Si vous ne voyez pas de différence, tant mieux : c'est le but.
Pour douze niveaux, un test dessine le premier écran et le compare, pixel par pixel, avec l'écran reconstruit à partir des données de l'original. Il accepte un demi pour cent de différence. Pour l'introduction, cinquante-deux frames ont été comparées, et les scènes changent sur les mêmes points de la musique. Les ennemis ne se comparent pas ainsi :
pour eux, nous avons pris les nombres des documents, les enregistrements, et nos yeux.
-->

---

# Le travail, découpé en lots

```text
R4 : les acteurs visent les pieds du héros
Modèle : Opus. Effort : élevé. Dépend de : R3.
Fichiers modifiables : actor/, leurs tests, playtests/, docs/levels.md
Accepté quand : un test par famille, avec un héros de 48 pixels ;
                chaque playtest termine son niveau.
```

- Un lot, **un agent**, une copie du dépôt
- Deux lots menés ensemble ne partagent jamais un fichier
- La mémoire est **le dépôt**, pas une conversation
- Un choix que personne n'a fait s'écrit **« à définir »**

<!--
[19:05 - 1 min 15]
Qui a écrit le code ? Des agents, et je veux vous montrer comment, parce que la vitesse vient de là. Le travail est découpé en lots. En voici un vrai, raccourci et traduit.
Il dit quoi faire, quel modèle le fait, quels fichiers il peut toucher, et à quoi on voit que c'est fini.
Un agent prend un lot, dans sa propre copie du dépôt. Plusieurs peuvent travailler en même temps, tant qu'ils ne partagent pas un fichier, et un script
le vérifie avant le départ. Les premières fondations, niveaux, images, musique, textes, ont été faites ainsi en une demi-journée.
Un agent oublie tout quand sa session se termine. Rien d'important ne reste donc dans une conversation : les règles, l'état de chaque lot et les questions ouvertes sont des fichiers
du dépôt.
Et la dernière ligne est la plus utile. Un agent trouvera toujours une réponse, même quand personne n'a décidé. Il doit donc prendre la plus simple, et l'écrire
comme « à définir ». Je lis cette liste, et je décide.
-->

---

# Ce que chaque changement doit passer

<div class="cols">
<div>

## Build court, à chaque changement

- Compile, ordinateur et Android
- Style du code
- Tous les tests, playtests compris
- Fichiers convertis comparés
- Analyse de la qualité

</div>
<div>

## Build long, chaque jour de changement

- Windows et Linux, deux versions de Java
- Le jeu dans une vraie fenêtre
- Un émulateur Android
- Les paquets à télécharger

</div>
</div>

> Tout est vert : le changement d'un agent se merge seul. Tout autre m'attend.

<!--
[20:20 - 40 s]
Chaque changement passe par la même porte. Un build court, sur un seul système : ça compile, le style est vérifié, tous les tests tournent, les fichiers convertis
sont comparés, et une analyse regarde la qualité. Un build long ajoute Windows, une vraie fenêtre, un émulateur Android, et fabrique les paquets. Il tourne
une fois par jour quand quelque chose a changé, ou quand un changement touche aux plateformes.
Puis, si tout est vert, le changement d'un agent se merge tout seul. Je n'appuie plus sur un bouton. Le changement de quelqu'un d'autre
ne se merge jamais seul : il m'attend.
-->

---

# Le propriétaire joue, et juge

<div class="shot">

![w:560 Le premier boss au-dessus de l'eau, que l'original retire](../docs/pictures/1-e/boss-trunk.png)

<div>

Ce qu'a donné une partie du premier niveau :

- Ramasser un cristal **ne faisait aucun son**
- 23 effets à la mauvaise hauteur
- « Les explosions ont 3 variantes. » **L'original en a 4**

Ce que seule une personne décide :

- Le premier boss garde son eau, que l'original retire

</div>
</div>

<!--
[21:00 - 1 min 10]
Vient ensuite la partie qu'aucune machine ne fait. Je suis le propriétaire du projet, alors je joue.
Le 19 décembre, j'ai joué le premier niveau. Je ramasse un cristal : aucun son. Les cristaux n'ont pas un son enregistré, mais une petite onde
de synthèse, et nous l'avions laissée muette. Aucun test ne l'avait demandée. Vingt-trois autres effets n'avaient pas la bonne hauteur.
Cela marche aussi dans l'autre sens. J'ai dit : une explosion a trois variantes, je m'en souviens très bien. Nous avons regardé dans les documents : il y en a quatre. Ma mémoire avait tort,
et la référence avait raison. C'est exactement pour cela qu'il en faut une.
Et certaines choses ne sont ni justes ni fausses, ce sont des choix. Quand le premier boss arrive, l'original retire l'eau. Nous pensons que c'était pour soulager la machine.
Le remake a le temps, alors l'eau reste, comme vous le voyez ici. C'est une différence avec l'original, elle est voulue, et elle est écrite comme telle.
-->

---

# La revue intégrée : tout relire

<div class="cols">
<div>

## Trois questions

1. Chaque exigence est-elle **dans le code, et testée** ?
2. Le code suit-il ses propres règles ?
3. L'histoire se joue-t-elle du début à la fin ?

</div>
<div>

## 81 points vérifiés, avant corrections

| État | Points |
|---|---|
| Faits | 41 |
| Partiels | 34 |
| Absents, ou incertains | 6 |

</div>
</div>

> Une phrase dans un document n'est jamais une preuve.

<!--
[22:10 - 50 s]
Quand tous les niveaux étaient là, et tous les builds au vert, nous nous sommes arrêtés et nous avons relu tout le jeu. C'est ce que nous appelons la revue intégrée.
Pour chaque chose demandée, une seule question : montrez-moi le code, et montrez-moi le test. Une phrase dans nos propres documents ne comptait pas comme preuve.
Voici le résultat, avant les corrections. Quatre-vingt-un points, quarante et un faits. La moitié des points n'étaient donc pas complètement faits, ou pas prouvés, dans un projet où
tout était au vert. Certains étaient prévus pour plus tard, mais d'autres étaient de vraies erreurs. Je vais vous en montrer deux.
-->

---

# Erreur 1 : les niveaux difficiles n'étaient pas joués

| Ce qui existait | État |
|---|---|
| Les cartes difficiles, converties | Justes |
| Le fichier qui liste les différences | Juste, et testé |
| **Un lecteur de ce fichier dans le jeu** | **Personne ne l'avait écrit** |

- Dans **6 niveaux**, « Difficile » jouait le niveau normal
- Rien que dans le niveau 1-2 : **352 cases et 30 objets** perdus
- Un test nommé « difficile » passait : il jouait le niveau normal, lui aussi

> Chaque lot était fini. Le trou était entre deux lots.

<!--
[23:00 - 55 s]
Vous vous souvenez que les difficultés les plus hautes ont leurs propres cartes ? Pour cinq niveaux, le convertisseur écrit un niveau difficile complet. Pour six autres, les deux cartes
sont si proches qu'il n'écrit que les différences.
Le convertisseur était juste. Le fichier était juste, un test le vérifiait. Et rien dans le jeu ne le lisait. Dans six niveaux, si vous choisissiez Difficile, vous jouiez donc le niveau normal,
avec moins d'ennemis que prévu, et sans aucun message.
Pire, un test portait le mot « difficile » dans son nom, et il passait. Il chargeait lui aussi le niveau normal.
Chaque lot avait fait sa part. L'espace entre les deux n'appartenait à personne. Maintenant, un test traverse l'histoire dans les quatre difficultés, et vérifie quel niveau est vraiment là.
-->

---

# Erreur 2 : tous visaient 24 pixels trop haut

<div class="cols">
<svg width="560" height="410" viewBox="0 0 560 410">
<defs><marker id="blue" viewBox="0 0 10 10" refX="9" refY="5" markerWidth="7" markerHeight="7" orient="auto"><path d="M0 0L10 5L0 10z" fill="#88bbee"/></marker><marker id="gold" viewBox="0 0 10 10" refX="9" refY="5" markerWidth="7" markerHeight="7" orient="auto"><path d="M0 0L10 5L0 10z" fill="#ffee99"/></marker></defs>
<path d="M0 370H560" stroke="#bb7744" stroke-width="4"/>
<rect x="370" y="40" width="130" height="328" fill="#332619" stroke="#f2ece0" stroke-width="2"/>
<rect x="20" y="180" width="70" height="50" fill="#bb7744"/>
<path d="M95 205H362" stroke="#88bbee" stroke-width="4" stroke-dasharray="12 8" marker-end="url(#blue)"/>
<path d="M95 215L362 362" stroke="#ffee99" stroke-width="4" marker-end="url(#gold)"/>
<path d="M370 204H500" stroke="#88bbee" stroke-width="2"/>
<g font-size="24"><text x="435" y="130" text-anchor="middle">Le héros</text><text x="435" y="160" text-anchor="middle">48 pixels</text><text x="118" y="188">avant : son milieu</text><text x="86" y="346">après : ses pieds</text><text x="55" y="168" text-anchor="middle">tir</text></g>
</svg>
<div>

- Dans les documents, la place du héros est **la ligne de ses pieds**
- Dans notre code, c'était le milieu du corps
- Le commentaire disait « ses pieds »
- Le héros des tests **n'avait pas de taille** : pieds et milieu au même endroit

**12 des 17 parcours** ont dû être cherchés de nouveau

</div>
</div>

<!--
[23:55 - 1 min 05]
La seconde est ma préférée. Dans l'original, quand un canon vise le héros, il se sert de la ligne de ses pieds. Dans notre code, la position du héros est le milieu de son corps,
vingt-quatre pixels plus haut. Dix groupes d'ennemis prenaient cette position. Tous leurs tirs, toutes leurs distances étaient donc vingt-quatre pixels trop haut.
Pourquoi aucun test ne l'a-t-il vu ? Parce que le héros des tests était un simple point, sans taille. Ses pieds et son milieu étaient au même endroit. Tous les tests
passaient donc, avec le bon nombre, pour une mauvaise raison. Le commentaire au-dessus de la fonction disait même « la ligne de ses pieds ».
La correction tient en un seul endroit. Mais elle a changé le jeu : les tirs n'allaient plus là où ils allaient. Douze des dix-sept parcours enregistrés
n'arrivaient plus au bout, et il a fallu les chercher de nouveau. C'était bon signe, d'une certaine façon : les parcours remarquent quand le jeu change.
-->

---

# Ce que ces erreurs ont en commun

| Écrit et testé, mais... | Dans le jeu |
|---|---|
| Les étincelles du laser | Rien ne les créait |
| « Plus aucun mal après une victoire » | La lave et l'eau tuaient encore |
| Les checkpoints du vol | 8 sur 15 ne comptaient pas |
| « Continuer garde le niveau » | Le niveau était rechargé |

> Une pièce qui passe son test ne fait pas encore partie du jeu.

**Ce que nous avons changé :** des tests qui partent du menu, et une revue qui demande des preuves

<!--
[25:00 - 50 s]
Il y en avait d'autres. Les étincelles du laser étaient écrites, testées, et rien dans le jeu ne les créait. Après une victoire sur un boss, le héros est protégé ; mais seulement
contre les ennemis : il pouvait encore mourir dans la lave. Pendant le vol, huit checkpoints sur quinze ne comptaient jamais.
C'est toujours la même erreur. Une pièce est juste, son test est juste, et la pièce n'est pas branchée, ou pas comme le vrai jeu s'en sert.
Si vous ne gardez qu'une chose de cette présentation : les agents, et les gens, savent très bien finir la pièce qu'on leur donne. Il faut que quelqu'un soit responsable de l'ensemble.
Testez à partir du menu, et demandez des preuves.
-->

---

<!-- footer: 4. Ce qu'il ajoute, ce qui reste -->

# Ce que le remake ajoute

<div class="cols">
<div>

- **Trois vues** : Originale, 4:3 et Large
- Un menu de launcher, **six langues**
- La difficulté Débutant, un saut assisté
- Un niveau d'Entraînement, un mode Speedrun
- Lumière, poussière et vent dans l'intro, en option

</div>
<div class="smooth">

![w:560 Le menu du launcher](../docs/pictures/launcher/home-fr.png)

</div>
</div>

Chaque ajout a son document, **à part des règles de l'original**.

<!--
[25:50 - 45 s]
Dernière partie : ce que le remake ajoute, là où l'original ne fait rien. Vous pouvez jouer à la taille de l'Amiga, 280 pixels sur 208, ou aussi large que votre écran. Il y a un menu de launcher avec toutes les options,
en six langues. Il y a une difficulté Débutant, un niveau d'Entraînement, et un mode contre la montre.
L'introduction peut avoir de la lumière, de la poussière et du vent. C'est désactivé par défaut.
Tout cela est décrit à part des règles de l'original. Vous savez donc toujours de quel jeu vient une règle, de celui de 1993 ou du nôtre.
-->

---

# Des niveaux aléatoires, avec une preuve

<div class="crop">

![w:1600 Quatre des blocs découpés dans le marais](../docs/pictures/random/blocks.png)

</div>

- **27 blocs** pris dans le marais, 10 à 14 par niveau, selon un numéro
- Un parcours par bloc, trouvé par la recherche avec le vrai héros
- **1 000 niveaux joués jusqu'au bout**, aucun cœur perdu, en 28 secondes

<!--
[26:35 - 45 s]
Il y a aussi des niveaux aléatoires. Nous avons découpé vingt-sept blocs dans les cartes du marais, et un numéro en choisit dix à quatorze. Le même numéro donne toujours le même niveau.
La question difficile, avec des niveaux aléatoires, c'est : peut-on les finir ? Ici, nous n'espérons pas, nous jouons. La recherche a trouvé un parcours pour chaque bloc. Mettez les blocs bout à bout,
mettez les parcours bout à bout, et le vrai héros traverse le niveau. Nous l'avons fait pour les mille premiers numéros : tous arrivent à la sortie, sans perdre un seul cœur, en vingt-huit secondes.
-->

---

# Un éditeur et un site

<div class="wide">

![w:640 Un nouveau petit niveau au crépuscule](../docs/pictures/brush/dusk-start.png)

<div>

- Un éditeur pour les niveaux et les thèmes ; l'image est **un nouveau niveau** fait avec lui
- Son pinceau apprend le sol dans les cartes : tout est rempli sur une carte connue, **17 à 27 % de cases vides** sur une nouvelle
- Un site : le jeu, comment le modder, comment fonctionne l'original

</div>
</div>

<!--
[27:20 - 30 s]
Il y a un éditeur, pour changer les niveaux ou en faire de nouveaux. Ce niveau au crépuscule a été fait avec. Son pinceau apprend dans les cartes de l'original, et il n'est pas parfait :
sur une carte qu'il ne connaît pas, il laisse environ une case sur cinq à remplir à la main.
Et il y a un site, en six langues, qui raconte les astuces de l'original avec plus de détails.
-->

---

# Ce qui reste à faire

| Pas encore là, le 22 décembre 2026 | |
|---|---|
| Les niveaux difficiles | Traversés, pas joués jusqu'au bout par un parcours |
| La manette sur ordinateur | Marche seulement sur Android |
| Une histoire sauvegardée | Écrite, mais aucun écran ne la reprend |
| Underworld, un monde du premier remake | Construit, trois niveaux et son boss ; pas encore joué par une personne |
| Plusieurs joueurs, réseau | Questions tranchées, rien de construit |

La version 2.0.0 est une **release candidate** : la release attend qu'une personne la joue en entier.

<!--
[27:50 - 35 s]
Que manque-t-il ? Les niveaux difficiles n'ont pas de parcours enregistré. Il n'y a pas de manette sur ordinateur. La progression est sauvegardée, mais aucun écran ne permet de la reprendre.
Un monde du premier remake est construit, avec son boss, mais personne n'y a encore joué ; les modes à plusieurs joueurs sont décrits, mais pas construits.
C'est une release candidate. Tous les builds sont au vert, et vous savez maintenant ce que cela vaut. La release attend donc que j'aie joué tout le jeu.
-->

---

<!-- _class: lead -->
<!-- _paginate: false -->

![w:280 Le héros sur son dragon, face au dragon de métal](../docs/pictures/6-e/dragon.png)

# Merci

| | |
|---|---|
| Le jeu et ses documents | [github.com/b3dgs/lionheart-remake](https://github.com/b3dgs/lionheart-remake) |
| Le site | [b3dgs.github.io/lionheart-remake](https://b3dgs.github.io/lionheart-remake/) |
| Le moteur | [github.com/b3dgs/lionengine](https://github.com/b3dgs/lionengine) |

<!--
[28:25 - 15 s]
Tout ce que je vous ai montré est public : le jeu, ses documents, le site et le moteur. Merci à l'équipe de Thalion, et merci de votre écoute.
Je réponds volontiers à vos questions.
-->
