# Datenschutzerklärung von AirLyrics+

[English](PRIVACY.md) · [Español](PRIVACY.es.md) · [日本語](PRIVACY.ja.md) · [한국어](PRIVACY.ko.md) · [Français](PRIVACY.fr.md) · [Deutsch](PRIVACY.de.md) · [Italiano](PRIVACY.it.md) · [Русский](PRIVACY.ru.md) · [简体中文](PRIVACY.zh-CN.md) · [繁體中文](PRIVACY.zh-TW.md)

> Diese Übersetzung wurde nicht von Muttersprachlern geprüft. Bei Abweichungen gilt die [englische Fassung](PRIVACY.md). Korrekturen sind willkommen.

*Letzte Aktualisierung: 28. Dezember 2026*

AirLyrics+ ist eine inoffizielle Abwandlung von [AirLyrics](https://github.com/AirLyrics/AirLyrics). Die App zeigt den synchronisierten Text des laufenden Songs. Diese Erklärung gilt nur für AirLyrics+.

## Kurz gesagt

- Niemand hinter AirLyrics+ erhält Daten aus der App. Es gibt keinen Server, keine Konten, keine Analysen, keine Werbung und keine Absturzberichte.
- Um Songtexte zu finden, wendet sich die App direkt an die aktivierten Dienste. Diese erhalten den Song und, wie jede Website, die IP-Adresse.
- Alles andere bleibt auf dem Handy.

## Berechtigungen

Jede Berechtigung wird nur angefragt, wenn eine Funktion sie braucht.

| Berechtigung | Wofür sie da ist |
| --- | --- |
| Über anderen Apps einblenden | Zeigt den Songtext über anderen Apps |
| Benachrichtigungszugriff | Erkennt Player, Song, Interpret, Album, Position und Steuerung der laufenden Musik. Der Inhalt von Benachrichtigungen wird weder gespeichert noch gesendet |
| Benachrichtigungen | Zeigt die Benachrichtigung, die den Songtext am Laufen hält, und den Text im Player des Sperrbildschirms |
| Bedienungshilfen (optional) | Zeichnet die Songtextkarte über den Sperrbildschirm |
| Zugriff auf Nutzungsdaten (optional) | Prüft, ob die unter Anzeigebereich gewählten Apps sichtbar sind |
| Internet | Sucht Songtexte, lädt ausgewählte Schriften, meldet bei Apple Music an und sucht nach Updates |
| Unbekannte Apps installieren | Bittet Android, ein in der App heruntergeladenes Update zu installieren |

### Die Berechtigung für Bedienungshilfen

Sie ist standardmäßig aus und wird nur für die Karte auf dem Sperrbildschirm gebraucht. Solange die Karte dort verwendet wird, prüft die App anhand interner Namen, welche Teile der Android-Oberfläche sichtbar sind, um die Karte auszublenden, während die Benachrichtigungen geöffnet sind. Sie liest deren Text nicht, sieht keine anderen Apps und keine Eingaben und tippt nichts für dich an. Was sie prüft, wird weder gespeichert noch gesendet.

## Was auf dem Handy bleibt

Einstellungen, der gewählte Player, die Apps unter Anzeigebereich, gespeicherte und zwischengespeicherte Songtexte, importierte Schriften und eine Kopie des Songtextarchivs, falls du es verwendest. Songtexte können auch in einem von dir gewählten Ordner liegen.

Die Android-Sicherung ist für die App ausgeschaltet. Diese Daten verlassen das Handy nur, wenn du sie exportierst, teilst oder den Ordner kopierst.

## Was bei der Suche gesendet wird

Je nach Dienst und Suche kann eine Anfrage Titel, Interpret, Album und Dauer des Songs, den eingegebenen Text oder die Kennung des Songs oder Songtexts bei diesem Dienst enthalten.

| Dienst | Wann er verwendet wird |
| --- | --- |
| LRCLIB, Musixmatch, NetEase Cloud Music, QQ Music, KuGou, Unison | Bei der Suche, wenn sie aktiviert sind |
| AMLL TTML DB (auf GitHub) | Bei der Suche, wenn sie aktiviert ist |
| lrc.red, Better Lyrics, LiriQo | Bei der Suche, wenn sie aktiviert sind. Anfangs ausgeschaltet |
| iTunes-Katalog und QQ Music | Um einen Song unter anderen Titeln zu erkennen |
| Apple Music | Nur nach der Anmeldung |
| Songtextarchiv auf GitHub (`synakuno/ttml-archive-es`) | Nur wenn der Schalter an ist. Das gesamte Archiv wird heruntergeladen und auf dem Handy durchsucht. GitHub erfährt also nicht, welcher Song läuft |

Der Schalter für das Archiv ist anfangs an, wenn die App auf Spanisch läuft, und in anderen Sprachen aus. Solange er an ist, prüft die App beim Abspielen von Songs alle paar Minuten, ob es auf GitHub Änderungen gibt.

lrc.red, Better Lyrics und LiriQo erhalten auf Wunsch dieser Dienste auch Namen und Version der App. Dieser Text ist auf allen Handys gleich und identifiziert niemanden. LiriQo gibt die Suche an andere Songtextdienste weiter, etwa PetitLyrics, Musixmatch oder KuGou.

Diese Ausgabe enthält den Schlüssel für die Quelle Spicy Lyrics nicht. Die Quelle ist daher nicht verfügbar.

Diese Dienste sind unabhängig und haben eigene Datenschutzerklärungen. Mehrere bieten keinen offiziellen Dienst für Apps wie diese an und können sich daher ändern oder ausfallen.

## Apple Music

Die Anmeldung ist freiwillig und findet auf der Seite von Apple statt. Die App sieht dein Passwort nicht. Sie speichert das erhaltene Zugriffstoken und die Region des Stores verschlüsselt auf dem Handy und sendet das Token nur an Apple, um das Konto zu prüfen und Songtexte abzurufen. Beim Abmelden wird beides gelöscht. Cookies der Apple-Seite können in der Webansicht von Android bleiben, bis du die App-Daten löschst.

## Updates und Schriften

Die App sucht etwa einmal am Tag auf GitHub nach neuen Versionen. Der Download beginnt erst, wenn du auf **Aktualisieren** tippst, wird vor der Verwendung geprüft, und Android fragt vor der Installation nach. Die in der App angebotenen Schriften werden von GitHub geladen, wenn du sie auswählst.

## Kinder

Die App richtet sich nicht an Kinder und sammelt von niemandem Daten.

## Änderungen und Kontakt

Änderungen dieser Erklärung werden in dieser Datei veröffentlicht, ihr Verlauf ist öffentlich. Fragen kannst du über [GitHub Issues](https://github.com/synakuno/AirLyrics-Plus/issues) stellen.
