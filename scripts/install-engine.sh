#!/usr/bin/env bash
# Check out the pinned LionEngine revision and install its modules in the local Maven repository.
#
#   scripts/install-engine.sh [engine-dir]
#
# engine-dir defaults to ../lionengine, next to this repository (the checkout the Android build reads too).
# The revision and the modules are those of scripts/engine.env. The checkout is cloned or fetched when it is
# missing or at another revision. The installation is skipped, in about a second, when the stamp file
# ~/.m2/repository/com/b3dgs/lionengine/.engine-stamp already holds the revision and the module list.
# Set ENGINE_M2 to use another local repository than ~/.m2/repository.
# Prints one line, "engine <revision> installed" or "engine <revision> up to date". Exit code 0 on success,
# 1 when git or Maven fails.
set -euo pipefail

root=$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)
# shellcheck source=engine.env
source "$root/scripts/engine.env"
engine=${1:-$root/../lionengine}
repository=${ENGINE_M2:-$HOME/.m2/repository}
stamp=$repository/com/b3dgs/lionengine/.engine-stamp
wanted="$ENGINE_REF $ENGINE_MODULES"

if [ "$(git -C "$engine" rev-parse HEAD 2>/dev/null || true)" != "$ENGINE_REF" ]; then
  if ! git -C "$engine" rev-parse --git-dir >/dev/null 2>&1; then
    git clone -q -c core.autocrlf=false -c core.longpaths=true --filter=blob:none --no-checkout https://github.com/b3dgs/lionengine.git "$engine"
  fi
  git -C "$engine" cat-file -e "$ENGINE_REF^{commit}" 2>/dev/null || git -C "$engine" fetch -q origin "$ENGINE_REF"
  git -C "$engine" checkout -q --detach "$ENGINE_REF"
fi

if [ -f "$stamp" ] && [ "$(cat "$stamp")" = "$wanted" ]; then
  echo "engine $ENGINE_REF up to date"
  exit 0
fi

modules=()
if [ "$ENGINE_MODULES" != all ]; then
  modules=(-pl "$ENGINE_MODULES" -am)
fi
rm -f "$stamp"
# Only compiled and installed: the tests and the quality checks of the engine are the business of its own build, and
# a check whose plugin is a moving snapshot (radial-encapsulation) would otherwise fail the install of a pinned revision.
mvn -B -ntp -q -f "$engine/pom.xml" install -DskipTests -Dcheckstyle.skip -Dmaven.javadoc.skip \
  -Dmaven.source.skip -Djacoco.skip -Dradial-encapsulation.skip ${modules[@]+"${modules[@]}"}
mkdir -p "$(dirname "$stamp")"
echo "$wanted" > "$stamp"
echo "engine $ENGINE_REF installed"
