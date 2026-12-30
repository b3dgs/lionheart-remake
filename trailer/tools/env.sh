# Common settings of the trailer tools: sourced by the other scripts.
# TRAILER is the parent of this folder and REPO the checkout that holds it. Both can be set from outside.
HERE=$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)
TRAILER=${TRAILER:-$(dirname "$HERE")}
REPO=${REPO:-$(dirname "$TRAILER")}
CLASSPATH_FILE=$TRAILER/logs/game.cp
