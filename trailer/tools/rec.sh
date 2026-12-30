#!/bin/bash
# rec.sh <take.mkv> <WxH> <fps> [key=value ...]  -> a take by the TakeRecorder of the engine: .mkv lossless, .wav, .tsv of marks; at the size of the game
# A stage played alone by its playtest (Rec.java): playtest=stage-1-1.json, options='"dynamicEffects": true', data=<overlay folder>,
# size=, refresh=, to=<last step>, log=<csv>. Paths must be absolute: the game runs from the repository.
set -e
. "$(dirname "$0")/env.sh"
OUT=$1; SIZE=$2; FPS=$3; shift 3
mkdir -p "$(dirname "$OUT")"
cd "$REPO"
java -Xmx3g -Djava.awt.headless=true -cp "$HERE/classes:game/target/classes:game/target/test-classes:$(cat "$CLASSPATH_FILE")" \
  com.b3dgs.lionheart.scene.Rec size=$SIZE fps=$FPS take="$OUT" "$@" 2> >(grep -v "Picked up" >&2)
