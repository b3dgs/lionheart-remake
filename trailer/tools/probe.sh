#!/bin/bash
# probe.sh <log.csv> <WxH> [key=value ...]  -> the log of a stage played by its playtest, without any picture (fast)
# Columns: step, x, y, hp, lives, actors, boss, ended, restarts, pose of the hero, effects asked in the step.
set -e
. "$(dirname "$0")/env.sh"
LOG=$1; SIZE=$2; shift 2
cd "$REPO"
java -Xmx3g -Djava.awt.headless=true -cp "$HERE/classes:game/target/classes:game/target/test-classes:$(cat "$CLASSPATH_FILE")" \
  com.b3dgs.lionheart.scene.Rec size=$SIZE fps=50 probe=1 out=/dev/null log="$LOG" "$@" 2> >(grep -v "Picked up" >&2)
