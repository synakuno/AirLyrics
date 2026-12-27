#!/usr/bin/env bash
# Prints the notes of the newest version, in English and then in Spanish, for the page of the release.
set -euo pipefail
cd "$(dirname "$0")/.."

newest() {
  awk '/^v[0-9]+\.[0-9]+\.[0-9]+ - /{ if (seen++) exit; next } seen' "$1" |
    sed -E '/^[^- ].*$/s/^/### /' | sed -e '/./,$!d' | sed -e :a -e '/^\n*$/{$d;N;ba' -e '}'
}

newest app/src/main/assets/edition_changelog.txt
printf '\n\n---\n\n## Español\n\n'
newest app/src/main/assets/edition_changelog_es.txt
printf '\n\n---\n\n'
echo 'Android 8.0 or later on a 64-bit ARM phone. Unofficial modification of [AirLyrics](https://github.com/AirLyrics/AirLyrics) by AndSi-327, under the MIT License.'
