#!/usr/bin/env bash
# SessionStart hook: prepare a cloud session (JDK 21, Maven behind the agent proxy, the pinned engine).
# Does nothing unless CLAUDE_CODE_REMOTE=true. Idempotent and fast when everything is there.
# At most 3 lines of output; the detail goes to a log file under ${TMPDIR:-/tmp}.
set -uo pipefail

[ "${CLAUDE_CODE_REMOTE:-}" = "true" ] || exit 0

root=$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)
log=${TMPDIR:-/tmp}/setup-session.log
: >"$log"

# Major version of a JDK: its release file is read (fast), java -version is the fallback.
jdk_major() {
  local major
  major=$(sed -n 's/^JAVA_VERSION="\([0-9]*\).*/\1/p' "$1/release" 2>/dev/null | head -1)
  [ -n "$major" ] || major=$("$1/bin/java" -version 2>&1 | sed -n 's/.*version "\([0-9]*\).*/\1/p' | head -1)
  echo "$major"
}

# JDK 21 or later: JAVA_HOME when it qualifies, else a JDK 21 of /usr/lib/jvm.
jdk=""
if [ -n "${JAVA_HOME:-}" ] && [ -x "$JAVA_HOME/bin/java" ] && [ "$(jdk_major "$JAVA_HOME")" -ge 21 ] 2>/dev/null; then
  jdk=$JAVA_HOME
else
  for candidate in /usr/lib/jvm/*21*; do
    if [ -x "$candidate/bin/java" ]; then
      jdk=$candidate
      break
    fi
  done
fi
if [ -z "$jdk" ]; then
  echo "setup-session: no JDK 21 found (set JAVA_HOME to a JDK 21 or later)"
  exit 1
fi
if [ "$jdk" != "${JAVA_HOME:-}" ] && [ -n "${CLAUDE_ENV_FILE:-}" ]; then
  echo "export JAVA_HOME=$jdk PATH=$jdk/bin:\$PATH" >>"$CLAUDE_ENV_FILE"
fi
export JAVA_HOME=$jdk PATH=$jdk/bin:$PATH

# Maven behind the agent proxy: ~/.mavenrc copies the current proxy port into ~/.m2/settings.xml at each start.
# Written only when missing; an existing file is never overwritten.
if [ -n "${HTTPS_PROXY:-}" ] && [ ! -f "$HOME/.mavenrc" ]; then
  mkdir -p "$HOME/.m2"
  cat >"$HOME/.mavenrc" <<'RC'
if [ -n "$HTTPS_PROXY" ] && [ -f "$HOME/.m2/settings.xml" ]; then
  MAVEN_PROXY_PORT=${HTTPS_PROXY##*:}; MAVEN_PROXY_PORT=${MAVEN_PROXY_PORT%%/*}
  sed -i "s|<port>[^<]*</port>|<port>$MAVEN_PROXY_PORT</port>|g" "$HOME/.m2/settings.xml"
fi
RC
  if [ ! -f "$HOME/.m2/settings.xml" ]; then
    cat >"$HOME/.m2/settings.xml" <<'XML'
<settings><proxies>
<proxy><id>https</id><active>true</active><protocol>https</protocol><host>127.0.0.1</host><port>1</port></proxy>
<proxy><id>http</id><active>true</active><protocol>http</protocol><host>127.0.0.1</host><port>1</port></proxy>
</proxies></settings>
XML
  fi
  echo "setup-session: Maven proxy configured"
fi

# The pinned engine, installed in the local Maven repository (a no-op when the stamp matches). Maven prints its
# errors on the standard output: a failed install writes it to the log too.
if result=$(bash "$root/scripts/install-engine.sh" 2>>"$log"); then
  echo "setup-session: JDK $(jdk_major "$jdk"), $result"
else
  echo "$result" >>"$log"
  echo "setup-session: engine install failed, see $log"
  exit 1
fi
