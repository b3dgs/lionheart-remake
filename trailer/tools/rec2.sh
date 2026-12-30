#!/bin/bash
# rec2.sh <take.mkv> <WxH of the frames written> <fps> [key=value ...]  -> a take by the TakeRecorder of the engine: .mkv lossless, .wav, .tsv of marks;
# The real flow of the game, from the launcher menu to a mode (Rec2.java): options='"mode": "versus"', players=2,
# playtest=, script=<events>, extra=<step:action,...>, window= and outsize= with sharp=1 for the zoom, direct=1 for a stage
# alone, menu= and menuscript= for the launcher menu, ai=versus. Paths must be absolute: the game runs from the repository.
set -e
. "$(dirname "$0")/env.sh"
OUT=$1; SIZE=$2; FPS=$3; shift 3
mkdir -p "$(dirname "$OUT")"
cd "$REPO"
java -Xmx3g -Djava.awt.headless=true -cp "$HERE/classes:game/target/classes:game/target/test-classes:$(cat "$CLASSPATH_FILE")" \
  com.b3dgs.lionheart.scene.Rec2 takesize=$SIZE fps=$FPS take="$OUT" "$@" 2> >(grep -v "Picked up" >&2)
