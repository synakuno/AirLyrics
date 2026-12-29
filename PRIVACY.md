# Privacy Policy of AirLyrics+

[English](PRIVACY.md) · [Español](PRIVACY.es.md) · [日本語](PRIVACY.ja.md) · [한국어](PRIVACY.ko.md) · [Français](PRIVACY.fr.md) · [Deutsch](PRIVACY.de.md) · [Italiano](PRIVACY.it.md) · [Русский](PRIVACY.ru.md) · [简体中文](PRIVACY.zh-CN.md) · [繁體中文](PRIVACY.zh-TW.md)

*Last updated: 28 December 2026*

AirLyrics+ is an unofficial modification of [AirLyrics](https://github.com/AirLyrics/AirLyrics). It shows
the synced lyrics of the song that is playing. This policy covers AirLyrics+ only.

## In short

- Nobody behind AirLyrics+ receives any data from the app. It has no server, no accounts, no analytics,
  no ads, and no crash reports.
- To find lyrics, the app talks directly to the lyrics services you leave turned on. They receive the
  song and, like any website, your IP address.
- Everything else stays on your phone.

## Permissions

Each permission is requested only when a feature needs it.

| Permission | What it is for |
| --- | --- |
| Display over other apps | Shows the lyrics above other apps |
| Notification access | Detects the player, song, artist, album, position, and controls of the music that is playing. Notification content is not saved or sent |
| Notifications | Shows the notification that keeps the lyrics running, and the lyrics in the player of the lock screen |
| Accessibility (optional) | Draws the lyrics card over the lock screen |
| Usage access (optional) | Checks whether the apps chosen in Display scope are visible |
| Internet | Searches for lyrics, downloads fonts you choose, signs in to Apple Music, and checks for updates |
| Install unknown apps | Asks Android to install an update you have downloaded from the app |

### The accessibility permission

It is off by default and only needed for the card on the lock screen. While the card is in use there, the app
checks which parts of the Android system interface are visible, by their internal names, to hide the card
while the notifications are open. It does not read their text, does not look at other apps, does not
see what you type, and does not press anything for you. Nothing it sees is saved or sent.

## What stays on your phone

Settings, the player you selected, the apps chosen in Display scope, saved and cached lyrics, imported
fonts, and a copy of the lyrics archive if you use it. Lyrics may also be in a folder you have chosen.

Android backup is turned off for the app. This data leaves the phone only if you export it, share it, or
copy the folder yourself.

## What is sent when searching for lyrics

Depending on the service and the search, a request can include the title, artist, album, and duration of the
song, the text you type, or the identifier of the song or lyrics in that service.

| Service | When it is used |
| --- | --- |
| LRCLIB, Musixmatch, NetEase Cloud Music, QQ Music, KuGou, Unison | When searching with them turned on |
| AMLL TTML DB (hosted on GitHub) | When searching with it turned on |
| lrc.red, Better Lyrics, LiriQo | When searching with them turned on. They start off |
| iTunes catalog and QQ Music | To recognize a song under other titles |
| Apple Music | Only after you sign in |
| Lyrics archive on GitHub (`synakuno/ttml-archive-es`) | Only when its switch is on. The whole archive is downloaded and searched on the phone, so GitHub does not learn which song you are playing |

The archive switch starts on when the app is in Spanish and off in other languages. While on, the app checks
GitHub for changes every few minutes as songs play.

lrc.red, Better Lyrics, and LiriQo also receive the name and version of the app, as those services ask. That
text is the same on every phone and does not identify you. LiriQo passes the search on to other lyrics
services, such as PetitLyrics, Musixmatch, or KuGou.

This edition does not include the key that the Spicy Lyrics source needs, so that source is not available.

These services are independent and have their own privacy policies. Several of them do not offer an official
service for apps like this one, so they may change or stop working.

## Apple Music

Signing in is optional and happens on Apple's own page. The app does not see your password. It
keeps the resulting access token and your store region encrypted on the phone, and sends the token only to
Apple to check your account and request lyrics. Signing out deletes both. Cookies from Apple's page may
remain in Android's web viewer until you clear the app's data.

## Updates and fonts

The app checks GitHub for new versions about once a day. The download starts only when you tap **Update**, is verified
before use, and Android asks you before installing it. Fonts offered in the app are downloaded from
GitHub when you choose them.

## Children

The app is not directed at children and does not collect data from anyone.

## Changes and contact

Changes to this policy are published in this file, and its history is public. Questions can be sent through
[GitHub Issues](https://github.com/synakuno/AirLyrics-Plus/issues).
