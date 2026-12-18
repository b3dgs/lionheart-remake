# 0007 Options and saves

Context: progress is saved at each stage (P2); the owner chose the user data folder and one save per story and difficulty, without slots.

Decision: package `save` writes through the engine `SaveStore` (whole writes, backup copy) over the provider of the launcher: `FileStorageProvider.forUserData("lionheart-remake")`
on the desktop, `ApplicationStorage.forFilesFolder(context)` on Android. `options.json` (`lionheart.options`) and `saves/<story>-<difficulty>.json` (`lionheart.save`),
each versioned with its migration steps (`Migrations`). A missing file gives the defaults; a broken, unknown or newer one its backup, else the defaults, with a
warning. Written only when changed, at each stage end (`Saves.write`, by the stage flow) and when the application goes to the background.

Consequences: the game never names a platform and never stops on a save; tests use the engine `MemoryProvider`. G21 adds the screens.

Owner, 2026-12-18: music and effects from 0 to 1, both full by default.
