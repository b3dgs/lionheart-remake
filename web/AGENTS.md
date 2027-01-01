# Web

Keep the browser launcher here, over the one of the engine. The sources of `game` are compiled by TeaVM: a class of the
JDK it lacks fails `webPage`, and the game then uses another one, with the same behavior on the other platforms.
A page has no thread, no socket and no folder: what needs one stays in the other launchers.
No native library runs in a page: the songs are played by `SongPacker` (source set `tools`) during the build and read by
`SongPackDecoder` (of `game`, which iOS uses too), and the resources are one ZIP file (`PagePackage`).
The memory of the direct buffers is whole from the start (`minDirectBuffersSize` in `build.gradle.kts`): the browser of a phone
may refuse to extend it, which TeaVM does not see. `check-web.py` refuses it too. An error that stops the game is shown on the
page (`Web.watchFailures`).
[website.yml](../.github/workflows/website.yml) puts the page online, at `play/` of the website, from main.
Check a change with `./web/gradlew -p web webPage`, then `python3 -I scripts/check-web.py`, and look at the page.
