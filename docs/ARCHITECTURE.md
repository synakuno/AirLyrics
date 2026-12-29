# AirLyrics+ architecture

[English](ARCHITECTURE.md) · [Español](ARCHITECTURE.es.md) · [简体中文](ARCHITECTURE.zh-CN.md)

The Kotlin app calls the Rust core through JNI for native lyrics lookup, parsing, and matching. [Rust core](../lyrics-core/)

For Android build and verification commands, see the [contributor guide](CONTRIBUTING.md#before-submitting-a-pr).

## Android responsibilities

| Package | Responsibility |
| --- | --- |
| `app` | Dependency wiring, lifecycle, ViewModels and user operations |
| `ui` | Pages, components and UI-facing interfaces |
| `media` | Media sessions, player selection and playback state |
| `lyrics` | Lyrics lookup, import, parsing and storage, the GitHub archive, and combining sources |
| `apple` | Apple Music session |
| `floating` | Foreground service, floating window, lyrics card, and lock screen |
| `settings` / `displayscope` | Persistent settings / app-based visibility rules |
| `core` / `design` / `feedback` / `i18n` | Shared models, design tokens, feedback contracts and localization |

## Runtime flow

```text
Music app → media → Main UI / FloatingLyricsService
                      → LyricsRepository → Local storage / JNI → Rust providers
                      → FloatingLyricsRenderer → Floating window
                      → LyricsCardView → Card, above apps or on the lock screen
                      → LyricsNowBar → System player and Now Bar
```

The main UI handles user actions. The floating service follows the selected player. AirLyrics drops
stale media snapshots and lookup results, and gives an active manual search priority over automatic
lookups.

After an import, edit, or deletion, `LyricsChangedBroadcast` tells the UI and floating service to
refresh. Dedicated broadcast and command objects define the actions and extras used across components.

The updater in `app/update/` checks stable GitHub releases tagged `v<version>`. It verifies the matching `AirLyrics-Plus-v<version>.apk` before passing it to Android's installer. The About UI receives release details and actions through `AppUpdateUi`.

## What AirLyrics+ adds

| Part | Where |
| --- | --- |
| Lyrics card: drawing, window, and artwork | `floating/LyricsCardView.kt`, `LyricsCardBlock.kt`, `LyricsCardWindow.kt`, `LyricsCardArtwork.kt` |
| Card on the lock screen, through an accessibility service | `floating/LyricsLockScreenService.kt`, `SystemPaneNames.kt` |
| Lyrics in the system player and the Now Bar | `floating/LyricsNowBar.kt` |
| GitHub lyrics archive | `lyrics/archive/` |
| Joining lyrics, romaji, and translation from several sources | `lyrics/LyricsCombiner.kt`, `ReadingAids.kt`, `WordTimingUpgrade.kt` |
| Romaji written on the phone | `lyrics/AutomaticRomaji.kt`, `lyrics-core/src/romaji.rs` |
| Placing the romaji over its syllables | `lyrics/display/RomajiParts.kt` |
| Matching titles by sound and by other names | `lyrics-core/src/phonetic.rs`, `aliases.rs`, `apple.rs` |
| The result shown in **Latest search** | `lyrics/LyricsSearchReport.kt` |

## Package boundaries

`scripts/architecture/policy.json` defines the allowed dependencies in this generated table:

<!-- architecture-policy:start -->
```text
core         -> (none)
design       -> core.model
displayscope -> (none)
feedback     -> (none)
settings     -> core.model, core.prefs, core.color
lyrics       -> core, apple
i18n         -> core.model, core.prefs
i18n.lyrics  -> lyrics.LyricsLookupErrorType, lyrics.LyricsLookupException, lyrics.LyricsSearchReport, lyrics.LyricsSources, lyrics.storage.LyricsStorage
media        -> core.model, core.prefs, i18n.LocalizedServiceContext
ui           -> core.model, core.color, core.text, design, feedback.AirFeedback, i18n, apple
floating     -> core, design, displayscope, feedback, i18n, i18n.lyrics, lyrics, media, settings
app          -> core, design, displayscope, feedback, i18n, i18n.lyrics, lyrics, media, settings, floating, ui, apple
apple        -> (none)
```
<!-- architecture-policy:end -->

The app layer connects features through interfaces defined for the UI.

With JDK 17 and Python 3.10+, run `./scripts/check_architecture_boundaries.sh` to check source, JVM
dependencies, and policy. Use `--source-only` to check source. When you add a package or allow a
dependency, record the reason in the policy and run the script with `--update-docs` to regenerate
both tables. Review reflection, native code, and external library internals separately.

## State and storage

- `MainActivity` creates `MainGraph` to wire dependencies and handle UI effects. `MainViewModel` owns
  UI state, and `SavedStateHandle` preserves operations that can be restored.
- `LyricsStorage` manages lyrics and indexes in app storage or a directory selected through SAF. It
  serializes writes, updates word timing and generated plain LRC together, and attempts rollback if
  a write fails.
- AirLyrics stores the overlay setting separately from current visibility. A pause, locked screen,
  or display scope rule can hide an enabled overlay.
- `settings/store/` reads and writes settings. Android string resources supply UI text, and
  `assets/` holds longer help text and changelogs.

## Lyrics source limits and matching

### Spicy Lyrics

AirLyrics+ releases do not include a key for Spicy Lyrics, so the source is not available in them. The code stays, and a build with its own key can use it. Spicy Lyrics is opt-in and supports line-timed, word-by-word, and plain text lyrics. AirLyrics
keeps the lyrics and edits in app storage for up to 30 days after acquisition and excludes them from
export, file sharing, and backup. AirLyrics displays source and contributor credits. The service rate-limits requests. [Spicy API terms](https://developers.spicylyrics.org/terms)

To enable Spicy Lyrics in a build, set `airlyrics.spicy.clientKey` in an untracked `local.properties`
or user Gradle properties file, or set `AIRLYRICS_SPICY_CLIENT_KEY`. The build accepts a publishable
`sl_pk_` key with client access enabled. Keep real keys out of the repository.

### Manual word-by-word search

NetEase Cloud Music, Kugou, and QQ Music offer a paginated catalogue for manual word-by-word search.
AirLyrics writes the selection only when the user applies it. [Catalogue protocol](../lyrics-core/MANUAL_WORD_LYRICS.md)

### Lyrics matching

Manual imports take priority over cached and online lyrics. Provider priority, scoring and timed and untimed fallbacks are defined in the [matching reference](lyrics-matching.md).
