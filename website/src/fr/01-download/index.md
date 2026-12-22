---
title: Téléchargements
description: Les paquets du remake, comment le compiler à partir des sources, et les commandes.
---

<!-- Sources: docs/release-notes.md, README.md -->

# Téléchargements

::: warning La version 2.0.0 n'est pas encore publiée
La version 2.0.0 est une version candidate. Le propriétaire ne l'a pas publiée. D'ici là, la
[page des versions](https://github.com/b3dgs/lionheart-remake/releases) contient les versions du remake précédent,
jusqu'à la 1.3.0. Ce site ne propose aucun fichier.
:::

<img src="/shots/remake-title.png" alt="Le menu principal du remake, avec le logo de l'original">

## Paquets

La compilation longue du dépôt produit les paquets, sous forme d'artefacts de ses exécutions.

| Paquet | Contenu |
|---|---|
| Windows | L'application avec son propre environnement d'exécution Java |
| Linux | L'application avec son propre environnement d'exécution Java |
| Android | Un APK de débogage pour les tests, et un bundle de version non signé (Android 8 et plus) |

La version publiée, quand elle existera, sera sur la [page des versions](https://github.com/b3dgs/lionheart-remake/releases).

## Compiler à partir des sources

Il vous faut un JDK 21 ou 25 et Maven 3.9. Lancez ces commandes depuis le dépôt. La première installe LionEngine à
partir de la révision que le dépôt fixe.

```sh
bash scripts/install-engine.sh
mvn clean verify
java -jar desktop/target/lionheart-remake.jar
```

Ajoutez `--original` pour obtenir l'affichage original : 320 x 240 dans une fenêtre, le jeu en 280 x 208, 50 images par
seconde.

### Android

Il vous faut l'Android SDK Platform 37.2, les Build Tools 36.0.0 et platform-tools, ainsi qu'un appareil ou un
émulateur avec l'API 26 ou plus.

```sh
./android/gradlew -p android assembleDebug lintDebug
adb install -r android/build/outputs/apk/debug/lionheart-remake-debug.apk
adb shell am start -n com.b3dgs.lionheart/.android.GameActivity
```

Sous Windows, utilisez `android/gradlew.bat`.

## Commandes

| Action | Clavier | Manette (Android) | Tactile |
|---|---|---|---|
| Se déplacer, s'agenouiller, grimper | Flèches | Croix | Pavé à gauche |
| Saut | Space, ou Up avec l'option « 1 bouton » | A | Bouton |
| Épée | Left Control | X | Bouton |
| Pause | P | Start | |
| Retour au menu | Escape | Back | |
| Capture d'écran | F12 | | |

Vous réglez les touches du premier joueur dans le menu du lanceur (Options, Commandes, Touches). Les options sont
conservées dans `options.json`, dans votre dossier de données utilisateur (`~/.local/share/lionheart-remake/` sous
Linux, `%APPDATA%\lionheart-remake\` sous Windows).
