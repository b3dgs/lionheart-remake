# Editor
The engine editor with the extensions of this game: a development tool, never shipped.
No launcher, Android or jpackage input depends on it. Keep only the registration and the tools of the editor here:
the resource root, actions, trait factories, formats, marks, start levels, the checks of a stage and the playtest hook
of the game, plus the headless tools of the brush (`BrushMeasure`, `DuskStage`, `StageChecks`) and of the line tool
(`LineBrush`, `LineCut`, `LineEdges`, `LineMeasure`), of the themes (`theme.ThemeTool`), of the random blocks (`RandomBlocks`), of the stages that meet (`MeetStages`,
`SeamChecks`) and of the routes (`ReachCheck`), never called by the game ([docs/editor.md](../docs/editor.md)).
The tools of the window are in `ground`, `object` and `checkpoint`, the theme editor in `scenery`, the fields they share in `form`:
a new kind of object needs its entry in `object/kinds.json`, a new setting of a theme its field in `scenery`.
The launcher is `SwingLauncher` of `lionengine-editor-swing`, as the agent pack's task
"Give a game its editor launcher" shows. Build `editor/target/lionheart-remake-editor.jar` with
`mvn -q -DskipTests package`, then run `java -jar editor/target/lionheart-remake-editor.jar` from the root:
with a display and no argument (or data folders) it opens the editor window, else it runs
a command (`validate`, `serve`, `playtest`, `render`, `help`...) and exits with its code.
The root .mcp.json serves the game data to agents with `serve`: save, then show the diff.
Keep a test that validates every data file and one per playtest script.
