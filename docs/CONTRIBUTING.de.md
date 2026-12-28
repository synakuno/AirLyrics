# Zu AirLyrics+ beitragen

[English](https://github.com/synakuno/AirLyrics-Plus/blob/main/docs/CONTRIBUTING.md) · [Español](https://github.com/synakuno/AirLyrics-Plus/blob/main/docs/CONTRIBUTING.es.md) · [日本語](https://github.com/synakuno/AirLyrics-Plus/blob/main/docs/CONTRIBUTING.ja.md) · [한국어](https://github.com/synakuno/AirLyrics-Plus/blob/main/docs/CONTRIBUTING.ko.md) · [Français](https://github.com/synakuno/AirLyrics-Plus/blob/main/docs/CONTRIBUTING.fr.md) · [Deutsch](https://github.com/synakuno/AirLyrics-Plus/blob/main/docs/CONTRIBUTING.de.md) · [Italiano](https://github.com/synakuno/AirLyrics-Plus/blob/main/docs/CONTRIBUTING.it.md) · [Русский](https://github.com/synakuno/AirLyrics-Plus/blob/main/docs/CONTRIBUTING.ru.md) · [简体中文](https://github.com/synakuno/AirLyrics-Plus/blob/main/docs/CONTRIBUTING.zh-CN.md) · [繁體中文](https://github.com/synakuno/AirLyrics-Plus/blob/main/docs/CONTRIBUTING.zh-TW.md)

> Diese Übersetzung wurde nicht von Muttersprachlern geprüft. Bei Abweichungen gilt die [englische Fassung](https://github.com/synakuno/AirLyrics-Plus/blob/main/docs/CONTRIBUTING.md). Korrekturen sind willkommen.

AirLyrics+ ist eine inoffizielle Ausgabe von [AirLyrics](https://github.com/AirLyrics/AirLyrics). Es ist ein privates Projekt, das gepflegt wird, soweit es die Zeit erlaubt. Fehlermeldungen, Ideen und Korrekturen sind willkommen, auf Englisch oder Spanisch.

## Wohin damit

| Worum es geht | Wohin |
| --- | --- |
| Ein Problem oder eine Idee zu AirLyrics+ | [Issues in diesem Repository](https://github.com/synakuno/AirLyrics-Plus/issues) |
| Ein Fehler in einem Songtext aus dem GitHub-Archiv | [Issues in ttml-archive-es](https://github.com/synakuno/ttml-archive-es/issues) |
| Ein Problem, das auch in der ursprünglichen App auftritt | [Issues in AirLyrics](https://github.com/AirLyrics/AirLyrics/issues), nachdem du es dort überprüft hast |

Bitte melde Probleme mit dieser Ausgabe nicht beim ursprünglichen Projekt. Wenn es zu deinem Fall schon ein Issue gibt, ergänze dort die neuen Angaben.

## Was hineingehört

- **Fehler:** die Version von AirLyrics+, das Handymodell, die Android-Version, die Schritte, was du erwartet hast und was passiert ist. Ein Screenshot oder eine kurze Aufnahme hilft.
- **Probleme mit Songtexten:** zusätzlich der Song, der Interpret, die Musik-App und die Stelle im Song. Unter **Einstellungen > Songtexte > ⚙️ > Letzte Suche** steht, was jede Quelle geantwortet hat.
- **Ideen:** wann du es verwenden würdest und wie es funktionieren sollte.
- **Übersetzungen der App oder dieser Anleitung:** die Sprache, der Bildschirm oder das Dokument und der Text, der korrigiert werden soll. Japanisch, Koreanisch, Französisch, Deutsch, Italienisch und Russisch wurden nicht von Muttersprachlern geprüft und haben es daher am nötigsten.

Bitte keine Passwörter, Zugriffstoken oder vollständigen, urheberrechtlich geschützten Songtexte anhängen.

<a name="pr"></a>

## Bevor du einen Pull Request einreichst

Eröffne bei einer größeren Änderung zuerst ein Issue, damit wir darüber sprechen können. Änderungen, die nicht nur diese Ausgabe betreffen, passen vielleicht besser zum ursprünglichen AirLyrics.

Sieh dir alle Änderungen selbst an und prüfe, ob sie funktionieren, auch bei KI-generiertem Code. Neue Texte in der App müssen in allen ihren Sprachen vorliegen.

Für die Gradle-Prüfungen wird JDK 17 verwendet:

```bash
./gradlew :app:testDebugUnitTest -Pairlyrics.skipRustBuild=true
bash scripts/check_android_lint.sh
bash scripts/check_localization.sh
bash scripts/check_architecture_boundaries.sh
```

Wenn du die in Rust geschriebene Songtextsuche änderst:

```bash
cd lyrics-core
cargo fmt --check
cargo clippy --all-targets
cargo test
```

Für das Einlesen von Songtexten, Speicher, Import oder Berechtigungen gibt es außerdem [Tests auf einem Gerät](https://github.com/synakuno/AirLyrics-Plus/blob/main/docs/instrumentation-tests.md) (auf Englisch). Verwende eines, dessen AirLyrics+-Daten gelöscht werden dürfen.

## Danke

Diese Ausgabe baut auf der Arbeit von AndSi-327 und allen auf, die zu AirLyrics beigetragen haben. Diese Übersetzungen stammen von dort:

| Sprache | Beitrag von |
| --- | --- |
| Traditionelles Chinesisch (Taiwan, `zh-TW`) | [bingxyz](https://github.com/bingxyz) |
| Spanisch (`es`) | [NokiaXP](https://github.com/NokiaXP) |
