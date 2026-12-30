#!/bin/bash
# build.sh: compiles the game with its tests (offline when MAVEN_OFFLINE=1), then the recorders of this folder.
set -e
. "$(dirname "$0")/env.sh"
mkdir -p "$TRAILER/logs" "$HERE/classes"
cd "$REPO"
OFFLINE=${MAVEN_OFFLINE:+-o}
mvn -B -q $OFFLINE -pl game -am test-compile
mvn -B -q $OFFLINE -pl game dependency:build-classpath -Dmdep.outputFile="$CLASSPATH_FILE" -Dmdep.includeScope=test
# The camera of the game with one line changed, for the recorders only: see patch_camera.py.
mkdir -p "$HERE/patched/com/b3dgs/lionheart/view"
python3 "$HERE/patch_camera.py" game/src/main/java/com/b3dgs/lionheart/view/StageCamera.java \
  "$HERE/patched/com/b3dgs/lionheart/view/StageCamera.java"
javac -nowarn -d "$HERE/classes" -cp "game/target/classes:game/target/test-classes:$(cat "$CLASSPATH_FILE")" \
  "$HERE"/java/com/b3dgs/lionheart/scene/*.java "$HERE"/java/com/b3dgs/lionheart/random/*.java \
  "$HERE"/patched/com/b3dgs/lionheart/view/StageCamera.java
echo "recorders compiled to $HERE/classes"
