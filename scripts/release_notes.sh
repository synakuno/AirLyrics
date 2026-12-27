#!/usr/bin/env bash
# Prints the notes of the newest version, in English and then in Spanish, for the page of the release.
set -euo pipefail
cd "$(dirname "$0")/.."

newest() {
  awk '/^v[0-9]+\.[0-9]+\.[0-9]+ - /{ if (seen++) exit; next } seen' "$1" |
    sed -E '/^[^- ].*$/s/^/### /' | sed -e '/./,$!d' | sed -e :a -e '/^\n*$/{$d;N;ba' -e '}'
}

echo 'Karaoke lyrics in a card above your apps and on the lock screen, with voices, romaji, and translation. See the [README](https://github.com/synakuno/AirLyrics-Plus#readme) for what it does and how to install it.'
echo
newest app/src/main/assets/edition_changelog.txt
printf '\n\n---\n\n## Español\n\n'
echo 'Letras en karaoke en una tarjeta sobre las demás apps y en la pantalla de bloqueo, con voces, romaji y traducción. El [README](https://github.com/synakuno/AirLyrics-Plus#espanol) explica qué hace y cómo se instala.'
echo
newest app/src/main/assets/edition_changelog_es.txt
printf '\n\n---\n\n'
echo 'Android 8.0 or later on a 64-bit ARM phone. Unofficial modification of [AirLyrics](https://github.com/AirLyrics/AirLyrics) by AndSi-327, under the MIT License.'
