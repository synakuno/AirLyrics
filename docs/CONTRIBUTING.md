# Contributing to AirLyrics+

[English](CONTRIBUTING.md) · [Español](CONTRIBUTING.es.md) · [简体中文](CONTRIBUTING.zh-CN.md)

AirLyrics+ is an unofficial edition of [AirLyrics](https://github.com/AirLyrics/AirLyrics). It is a personal
project, maintained as time allows. Bug reports, ideas, and corrections are welcome, in English or Spanish.

## Where to write

| About | Where |
| --- | --- |
| A problem or an idea for AirLyrics+ | [Issues in this repository](https://github.com/synakuno/AirLyrics-Plus/issues) |
| A mistake in the lyrics of the GitHub archive | [Issues in ttml-archive-es](https://github.com/synakuno/ttml-archive-es/issues) |
| A problem that also happens in the original app | [Issues in AirLyrics](https://github.com/AirLyrics/AirLyrics/issues), after checking it there |

Please do not report problems with this edition to the original project. If an issue already covers your case,
add the new details there.

## What to include

- **Bugs:** the version of AirLyrics+, the phone model, the Android version, the steps, what you expected, and
  what happened. A screenshot or a short recording helps.
- **Lyrics problems:** also the song, the artist, the music app, and the moment. The result of
  **Settings > Lyrics > ⚙️ > Latest search** says what each source answered.
- **Ideas:** when you would use it and how it should work.
- **Translations of the app:** the language, the screen, and the text to correct. Japanese, Korean, French,
  German, Italian, and Russian have not been reviewed by native speakers, so they need it the most.

Do not attach passwords, access tokens, or full copyrighted lyrics.

<a name="before-submitting-a-pr"></a>

## Before submitting a pull request

For a large change, open an issue first to talk about it. Changes that are not specific to this edition may fit
better in the original AirLyrics.

Review the whole diff yourself and check that it works, including any AI-generated code. New texts need a version
in every language of the app.

Use JDK 17 for the Gradle checks:

```bash
./gradlew :app:testDebugUnitTest -Pairlyrics.skipRustBuild=true
bash scripts/check_android_lint.sh
bash scripts/check_localization.sh
bash scripts/check_architecture_boundaries.sh
```

If you touch the lyrics search, written in Rust:

```bash
cd lyrics-core
cargo fmt --check
cargo clippy --all-targets
cargo test
```

For lyrics parsing, storage, imports, or permissions, there are also [tests on a device](instrumentation-tests.md).
Use one whose AirLyrics+ data can be deleted.

## Thanks

This edition starts from the work of AndSi-327 and everyone who contributed to AirLyrics. These translations come
from there:

| Language | Contributor |
| --- | --- |
| Traditional Chinese (Taiwan, `zh-TW`) | [bingxyz](https://github.com/bingxyz) |
| Spanish (`es`) | [NokiaXP](https://github.com/NokiaXP) |
