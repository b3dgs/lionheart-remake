# 0002 Packages

Context: the empty project had one package; about twenty batches must work in parallel without sharing a file.

Decision: singular role names under `com.b3dgs.lionheart` (owner's choice): `core`, `input`, `strings`, `sound`, `theme`, `actor`,
`hero`, `fight`, `view`, `panel`, `stage`, `save`, `menu`, `cinematic`, `scene`, `debug`, `gallery`; `convert.*` in the converter module.
Each package lists what it may call in [architecture.md](../architecture.md); `core` depends on the engine only.

Consequences: each module has its own package tree and a `package-info.java` per package. A batch edits only its packages;
a change to `core` goes through the lead. Resources live at the root of the class path (`strings/`, `worlds/`...).
