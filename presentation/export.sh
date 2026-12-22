#!/usr/bin/env bash
# Exports every deck of presentation/ (Marp Markdown) to PDF and HTML.
#
# Usage (from anywhere): presentation/export.sh <output-folder>
#
# Needs Node.js (npx) and a Chrome or Chromium browser (CHROME_PATH names one that is not found by itself).
# Writes <output-folder>/presentation/<deck>.pdf (speaker notes as PDF annotations) and <deck>.html (press P for the
# presenter view), and copies the pictures the decks name by a path above their folder (docs/pictures/, the shots of the
# website) to the same relative place: the HTML files show them when the folder is kept whole.
# The decks use the theme of presentation/theme/ (--theme-set) and drawings in SVG (--html). The Marp CLI is pinned here.
set -euo pipefail

MARP_CLI="@marp-team/marp-cli@4.5.1"

if [ "$#" -ne 1 ]; then
  echo "usage: $0 <output-folder>" >&2
  exit 2
fi

root="$(cd "$(dirname "$0")/.." && pwd)"
mkdir -p "$1"
out="$(cd "$1" && pwd)"
mkdir -p "$out/presentation"

cd "$root/presentation"
decks=()
for deck in *.md; do
  # A deck declares "marp: true" in its front-matter; README.md does not.
  if grep -q '^marp: true$' "$deck"; then
    decks+=("$deck")
  fi
done
if [ "${#decks[@]}" -eq 0 ]; then
  echo "no Marp deck in presentation/" >&2
  exit 1
fi

# --no-stdin: the CLI otherwise waits for a deck on a standard input that is not a terminal.
# --no-sandbox: the sandbox of Chrome is not available on the runners of GitHub nor in a container.
marp() {
  npx --yes "$MARP_CLI" --no-stdin --theme-set theme --html --allow-local-files --no-sandbox "$@" < /dev/null
}

for deck in "${decks[@]}"; do
  name="${deck%.md}"
  marp "$deck" --pdf --pdf-notes -o "$out/presentation/$name.pdf"
  marp "$deck" -o "$out/presentation/$name.html"
  test -s "$out/presentation/$name.pdf"
  test -s "$out/presentation/$name.html"
done

# Pictures named as ](../path): copied to <output-folder>/path. One that does not exist stops the export.
grep -oh '](\.\./[^)]*)' "${decks[@]}" | sed -e 's/^](\.\.\///' -e 's/)$//' | sort -u | while read -r file; do
  mkdir -p "$out/$(dirname "$file")"
  cp "$root/$file" "$out/$file"
done

echo "Exported ${#decks[@]} deck(s) to $out/presentation"
