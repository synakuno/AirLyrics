<div align="center">

<img src="docs/plus/banner.png" width="900" alt="AirLyrics+. Your music's lyrics, above any app. La letra de tu música, encima de cualquier app." />

**Karaoke lyrics floating on your Android phone, for whatever is playing.**  
*Letras en karaoke flotando en el móvil, para lo que esté sonando.*

![Android](https://img.shields.io/badge/Android-8.0%2B-2ea44f?style=flat-square)
[![Version](https://img.shields.io/github/v/release/synakuno/AirLyrics-Plus?style=flat-square&label=Version&color=f587a9)](https://github.com/synakuno/AirLyrics-Plus/releases/latest)
![Languages](https://img.shields.io/badge/Languages-10-7c3aed?style=flat-square)
![License](https://img.shields.io/badge/License-MIT-0969da?style=flat-square)

[🇬🇧 English](#english) · [🇪🇸 Español](#espanol) · [⬇️ Download / Descargar](https://github.com/synakuno/AirLyrics-Plus/releases/latest)

<sub>The songs, lyrics, and artists in the pictures are entirely fictional. · Las canciones, letras y artistas de las imágenes son ficticios.</sub>

</div>

---
<a name="english"></a>

## 🇬🇧 English

AirLyrics+ shows the lyrics of the song that is playing in a card above your other apps, and on the lock screen too. It is an improved port, with extra features, of [Lyric Island](https://github.com/synakuno/lyric-island), a BetterLyrics plugin for Windows, built on top of [AirLyrics](https://github.com/AirLyrics/AirLyrics) for Android.

> ⚠️ **Unofficial modification.** It is not made or endorsed by the author of AirLyrics, nor affiliated with BetterLyrics, Apple, Samsung, or any lyrics service. Please report problems with this edition [here](https://github.com/synakuno/AirLyrics-Plus/issues), not to the original project.

**Contents:** [New in 2.5.0](#new) · [The two modes](#modes) · [AirLyrics or AirLyrics+?](#compare) · [Features](#features) · [Pictures](#pictures) · [Compatibility](#compatibility) · [Installation](#installation) · [Usage](#usage) · [`.ttml` lyrics](#ttml) · [Limitations](#limitations) · [Privacy](#privacy) · [Bugs and suggestions](#bugs) · [Building](#building) · [Credits](#credits)

<a name="new"></a>

### 🆕 New in 2.5.0

<table>
<tr>
<td width="50%" valign="top">

**🈂️ Romaji by syllables**<br />
Each one goes over the characters it stands for, and appears and lights up as it is sung. Japanese songs without romaji get it on the phone.

</td>
<td width="50%" valign="top">

**🧩 The best of each source**<br />
The words of one, with the romaji and the translation of others, in the same lyrics.

</td>
</tr>
<tr>
<td valign="top">

**🌐 Translation into your language**<br />
Also from Apple Music. If nobody has it, a switch accepts the English one.

</td>
<td valign="top">

**🎯 More songs found**<br />
By how their name sounds and by their English name, with three more sources to look in.

</td>
</tr>
</table>

Everything that has changed is in the [notes of the release](https://github.com/synakuno/AirLyrics-Plus/releases/latest).

<a name="modes"></a>

### 🪟 The two modes

There are two ways to see the lyrics, and you can switch between them at the top of the **Floating** page.

#### Card

<div align="center">

<img src="docs/plus/demo-card-en.gif" width="560" alt="The card: words appear as they are sung, two voices overlap, a tap opens the controls, and a swipe puts it away" />

</div>

The mode that comes from Lyric Island. Words appear as they are sung, the second voice has its own place below, a tap opens the playback controls, and a swipe up puts it away. Its colors come from the cover art.

#### Classic

<div align="center">

<img src="docs/plus/demo-classic-en.gif" width="560" alt="The classic floating window in two different styles, with romaji and a color for each singer" />

</div>

The floating window of the original AirLyrics, with **everything it already had**: fonts, colors, background, rotation, blur, presets, and the Spicy, Pop-in, and other animations. The GIF shows two of its many possible styles. AirLyrics+ improves it with:

- **Romaji** below the line, in three sizes, that lights up as it is sung.
- **Voices:** each singer has a color, a side, and a name, and what everyone sings goes in the center.
- **Lock screen:** lyrics in the system player and the Samsung Now Bar, or in the full karaoke card.
- **More lyrics:** AMLL TTML DB, lrc.red, Better Lyrics, LiriQo, and the GitHub archive, and saved lyrics that move up to word by word when such a version appears.
- **No unwanted translations:** the Chinese ones that some sources add on their own are removed.
- **Quick switch** to the card, with a button at the top of its page.

#### Which one to choose

| | Card | Classic |
| :--- | :---: | :---: |
| Word-by-word karaoke | ✅ | ✅ |
| Romaji and translation | ✅ | ✅ |
| Side, color, and name for each singer | ✅ | ✅ |
| Lyrics on the lock screen | ✅ | ✅ |
| Overlapping second voice below, in a smaller size | ✅ | — |
| Playback controls and seeking | ✅ | — |
| Mini mode and swipe to put it away | ✅ | — |
| Hiding in the silences of the song | ✅ | — |
| Background from the cover art | ✅ | — |
| Custom fonts, colors, and presets | — | ✅ |
| Rotation and background blur | — | ✅ |
| Spicy, Pop-in, and other animations | — | ✅ |

<a name="compare"></a>

### ⚖️ AirLyrics or AirLyrics+?

Both are free, open source, and have no ads. They install side by side, so you can try them together.

<table>
<tr>
<th width="50%">AirLyrics<br /><sub>The original, by AndSi-327</sub></th>
<th width="50%">AirLyrics+<br /><sub>This edition, by synakuno</sub></th>
</tr>
<tr>
<td align="center"><b>Free</b></td>
<td align="center"><b>Free</b></td>
</tr>
<tr>
<td valign="top">

For a floating lyrics window that you can style down to the last detail.

- ✅ Customizable floating window
- ✅ Word-by-word highlighting
- ✅ Six online lyrics sources
- ✅ LRC, TTML, and TXT files
- ✅ Lyrics and timing editor
- ✅ 4 languages

</td>
<td valign="top">

For karaoke with voices, romaji, and lyrics on the lock screen.

**Everything in AirLyrics\*, plus:**

- ✨ Lyrics card with playback controls
- ✨ Lock screen and Samsung Now Bar
- ✨ Duets, backing vocals, and singer names
- ✨ Romaji by syllables, automatic if there is none
- ✨ An improved classic mode
- ✨ Five more places to find lyrics
- ✨ Lyrics, romaji, and translation from several sources put together
- ✨ 10 languages

</td>
</tr>
<tr>
<td align="center"><a href="https://github.com/AirLyrics/AirLyrics/releases">Get AirLyrics</a></td>
<td align="center"><a href="https://github.com/synakuno/AirLyrics-Plus/releases/latest"><b>Get AirLyrics+</b></a></td>
</tr>
</table>

<sub>\* Except the Spicy Lyrics source, which needs a key that this edition does not have.</sub>

<details open>
<summary><b>Full comparison</b></summary>

<table>
<tr><th></th><th>AirLyrics 1.2.12</th><th>AirLyrics+ 2.5.0</th></tr>
<tr><th colspan="3" align="left">🪟 Display</th></tr>
<tr><td>Floating window with fonts, colors, rotation, blur, and presets</td><td align="center">✅</td><td align="center">✅</td></tr>
<tr><td>Lyrics card with the album cover as background</td><td align="center">—</td><td align="center">✅</td></tr>
<tr><td>Playback controls and seeking on the lyrics</td><td align="center">—</td><td align="center">✅</td></tr>
<tr><td>Mini mode and swipe to put away</td><td align="center">—</td><td align="center">✅</td></tr>
<tr><td>Hide when paused, or show only over chosen apps</td><td align="center">✅</td><td align="center">✅</td></tr>
<tr><td>Hide during silences within the song</td><td align="center">—</td><td align="center">✅</td></tr>
<tr><th colspan="3" align="left">🔒 Lock screen</th></tr>
<tr><td>Lyrics in the title of the system player</td><td align="center">—</td><td align="center">✅</td></tr>
<tr><td>Lyrics in the Now Bar (Samsung)</td><td align="center">—</td><td align="center">✅</td></tr>
<tr><td>Full karaoke card</td><td align="center">—</td><td align="center">✅</td></tr>
<tr><th colspan="3" align="left">🎤 Karaoke</th></tr>
<tr><td>Word-by-word highlighting</td><td align="center">✅</td><td align="center">✅</td></tr>
<tr><td>Spicy, Pop-in, and other animations in the floating window</td><td align="center">✅</td><td align="center">✅</td></tr>
<tr><td>Words that appear as they are sung, rise, and glow on long notes in the card</td><td align="center">—</td><td align="center">✅</td></tr>
<tr><td>Romaji by syllables, that lights up as it is sung</td><td align="center">—</td><td align="center">✅</td></tr>
<tr><td>Automatic romaji for Japanese songs without it</td><td align="center">—</td><td align="center">✅</td></tr>
<tr><td>Romaji from <code>.ttml</code> files, in both modes</td><td align="center">—</td><td align="center">✅</td></tr>
<tr><td>Side, color, and name for each singer, in both modes</td><td align="center">—</td><td align="center">✅</td></tr>
<tr><td>Second voice below, in a smaller size, in the card</td><td align="center">—</td><td align="center">✅</td></tr>
<tr><th colspan="3" align="left">🔎 Lyrics</th></tr>
<tr><td>NetEase, Musixmatch, LRCLIB, and Unison</td><td align="center">✅</td><td align="center">✅</td></tr>
<tr><td>Apple Music, with your subscription</td><td align="center">✅</td><td align="center">✅</td></tr>
<tr><td>Word-synced search in NetEase, QQ Music, and KuGou</td><td align="center">✅</td><td align="center">✅</td></tr>
<tr><td>Spicy Lyrics</td><td align="center">✅</td><td align="center">—</td></tr>
<tr><td>AMLL TTML DB</td><td align="center">—</td><td align="center">✅</td></tr>
<tr><td>lrc.red, Better Lyrics, and LiriQo</td><td align="center">—</td><td align="center">✅</td></tr>
<tr><td>GitHub archive with Spanish translations</td><td align="center">—</td><td align="center">✅</td></tr>
<tr><td>Saved lyrics upgraded when a word-by-word version turns up</td><td align="center">—</td><td align="center">✅</td></tr>
<tr><td>Lyrics, romaji, and translation from different sources put together</td><td align="center">—</td><td align="center">✅</td></tr>
<tr><td>Search by the sound of the name and by its English name</td><td align="center">—</td><td align="center">✅</td></tr>
<tr><td>English translation when there is none in your language</td><td align="center">—</td><td align="center">✅</td></tr>
<tr><td>Remove Chinese translations</td><td align="center">—</td><td align="center">✅</td></tr>
<tr><td>Import, edit, and export lyrics, one by one or in batches</td><td align="center">✅</td><td align="center">✅</td></tr>
<tr><td>Timing offset for each song or player</td><td align="center">✅</td><td align="center">✅</td></tr>
<tr><th colspan="3" align="left">⚙️ General</th></tr>
<tr><td>Languages</td><td align="center">4</td><td align="center">10</td></tr>
<tr><td>Updates from the app</td><td align="center">✅</td><td align="center">✅</td></tr>
<tr><td>Ads, accounts of its own, or analytics</td><td align="center">None</td><td align="center">None</td></tr>
<tr><td>Accessibility permission</td><td align="center">Not used</td><td align="center">Optional, for the lock screen card</td></tr>
<tr><td>License</td><td align="center">MIT</td><td align="center">MIT</td></tr>
</table>

</details>

<a name="features"></a>

### ✨ Features

**🎤 Karaoke**
- Words appear as they are sung, letters rise, and long notes glow. Each effect can be turned off.
- The card hides in the silences and comes back when someone sings.

**👥 Voices and duets**
- Each singer has a side, a color, and a name. Lines sung by everyone go in the center.
- When two voices overlap, the second one appears below, in a smaller size.

**🌐 Romaji and translation**
- The romaji goes over the characters it stands for in the card, and lights up as it is sung.
- If no source has the romaji of a Japanese song, the app writes it on the phone.
- An option prefers lyrics with romaji and a translation into the language of the app, and puts together what each source has. Another one accepts the English translation when there is no other.
- Translations into Chinese that some sources add on their own are removed. You can keep them with a switch.

**🎛️ The card**
- **Tap it** to pause, change song, seek, and reach its quick settings.
- **Swipe up** to put it away and **down** to bring it back.
- Move it, lock it in place, change its size, opacity, and background, or reduce it to a single line.

**🔒 Lock screen**, with two modes:
- **Player:** the title of the system player follows the lyrics as they are sung. On Samsung phones it is also in the Now Bar.
- **Card:** the full karaoke, which steps aside while the notifications are open. It needs the accessibility permission.

**🔎 Lyrics from many places**
- LRCLIB, Musixmatch, NetEase, QQ Music, KuGou, AMLL TTML DB, Unison, and Apple Music with your subscription. lrc.red, Better Lyrics, and LiriQo are there too, and start off.
- Automatic search in the order you choose, or by hand with a preview.
- Your own `.lrc`, `.ttml`, and `.txt` files.

**📚 Lyrics archive**
- The songs in [ttml-archive-es](https://github.com/synakuno/ttml-archive-es), curated and translated into Spanish, load by themselves, go before every other source, and are updated when a correction is published. They also work offline once downloaded.
- On Windows, [Lyric Harbor](https://github.com/synakuno/lyric-harbor) brings this same search and the archive to BetterLyrics.
- On from the start only when the app is in Spanish. In other languages it is a switch in **Settings > Lyrics**.

**🌍 10 languages**
- English, Spanish, Japanese, Korean, French, German, Italian, Russian, and Simplified and Traditional Chinese. The version history is in English and Spanish.

<a name="pictures"></a>

### 📸 Pictures

| Controls | Long note |
| :---: | :---: |
| <img src="docs/plus/controls.png" width="380" alt="Open card with the controls" /> | <img src="docs/plus/glow.png" width="380" alt="A long note glowing" /> |
| **One voice** | **Mini** |
| <img src="docs/plus/card.png" width="380" alt="Card with romaji and translation" /> | <img src="docs/plus/mini.png" width="380" alt="Card with a single line" /> |

| Floating | Lyrics | About |
| :---: | :---: | :---: |
| <img src="docs/plus/floating-en.png" width="250" alt="Floating page" /> | <img src="docs/plus/lyrics-en.png" width="250" alt="Lyrics page" /> | <img src="docs/plus/about-en.png" width="250" alt="About page" /> |

<sub>Pictures drawn by the app itself in its tests, not on a phone. The translations in the cards are in Spanish.</sub>

<a name="compatibility"></a>

### 📱 Compatibility

- **Android 8.0 or later** on a phone with a **64-bit ARM processor**, of any brand.
- It works with music apps that tell Android what is playing, which is most of them.
- It has only been tested on a small group of phones. If something fails on yours, tell us the model and the Android version.
- The Now Bar is exclusive to Samsung. On other phones, that mode shows the lyrics in the normal player.

<a name="installation"></a>

### 📥 Installation

1. Download the `.apk` file from the [latest release](https://github.com/synakuno/AirLyrics-Plus/releases/latest) and open it. Android will ask you to allow installing apps from there.
2. In **Settings > System**, turn on **Notification access** and **Overlay**.
3. Play a song and choose its player in **Media**.
4. In **Floating**, tap **Show**.

**For the card on the lock screen:** in **Floating > Lock screen**, choose **Card** and turn on the accessibility permission of AirLyrics+.

**If Android says a setting is restricted:** open the information page of the app, tap the three-dot menu, and choose **Allow restricted settings**.

New versions can be installed from **Settings > About**. Every release is signed with the same key, whose SHA-256 fingerprint is:

```txt
709eb8721959aef93de8776b9c41c27aedb15d17629ffa703ab1cdb7e478f8fb
```

<a name="usage"></a>

### 🖱️ Where to find things

| I want to… | Go to |
| :--- | :--- |
| Switch between the card and the floating window | **Floating**, at the top |
| Turn on romaji, translation, or voices | **Floating > Lyrics display** |
| Move the card | **Floating > Position**, or tap the card and choose **Move** |
| Choose lyrics sources and their order | **Settings > Lyrics** |
| Go back to the recommended order of the sources | **Settings > Lyrics > ⚙️ > Use the recommended order** |
| Put together romaji and translation from several sources | **Settings > Lyrics > ⚙️ > Prefer romaji and a translation into my language** |
| Accept the English translation if there is no other | The switch that appears below the one before |
| Know what each source answered for the song | **Settings > Lyrics > ⚙️ > Latest search** |
| Sign in to Apple Music | **Settings > Lyrics > Apple Music account** |
| Turn the GitHub lyrics archive on or off | **Settings > Lyrics > GitHub lyrics archive** |
| Remove Chinese translations | **Floating > Lyrics display** |
| Choose what the lock screen shows | **Floating > Lock screen** |
| Look for other lyrics for a song | **Settings > Lyrics > Search lyrics** |
| Import a file | **Settings > Lyrics > Import lyrics for current song** |
| Fix lyrics that are early or late | **Floating > Lyrics offset** |
| See what is new or update | **Settings > About**, on the version number |

The ⚙️ is the one next to **Lyrics sources**. With the floating window, romaji and voices are in **Floating > Word-by-word lyrics**, translation and Chinese translations in **Floating > Content**, and the lock screen in **Floating > Display control**.

The [user guide](docs/USER_GUIDE.md) explains everything step by step, in the ten languages of the app.

<a name="ttml"></a>

### 📝 `.ttml` lyrics

Any synced lyrics work, but word-synced `.ttml` files look best. The app reads:

- **Singers**, from `ttm:agent`, with their names if the file has them.
- **Backing vocals**, marked with `ttm:role="x-bg"`.
- **Romaji and translation**, from `x-roman` and `x-translation`.

Other formats are explained in the [lyrics format guide](docs/LYRICS_FORMAT.md).

<a name="limitations"></a>

### ⚠️ Known limitations

- Voices and translation depend on the lyrics. The app does not generate them.
- Automatic romaji can misread a character, since many have several readings.
- The first time a song plays, the full lyrics can take around half a minute to come together.
- Several sources do not offer an official service for apps like this one, so they may change or stop working.
- The Always On Display shows no card, because Android does not let other apps keep drawing there.
- Some banking apps complain when any accessibility service is on. The permission is only needed for the lock screen card.
- The translations of the app into languages other than Spanish and English have not been reviewed by native speakers, except the ones inherited from AirLyrics. Corrections are welcome.

<a name="privacy"></a>

### 🔐 Privacy

No server, accounts, ads, or analytics. The app only contacts the lyrics services that are turned on, the iTunes catalog and QQ Music to recognize songs under other titles, and GitHub for updates, fonts, and the archive. The accessibility permission is optional and does not read the text on your screen. Details in the [Privacy Policy](PRIVACY.md).

<a name="bugs"></a>

### 🐛 Bugs and suggestions

Open an [Issue](https://github.com/synakuno/AirLyrics-Plus/issues) with your phone model, Android version, and music app. For lyrics problems, add the song and the moment. The [contributing guide](docs/CONTRIBUTING.md) also covers ideas, translations, and code. This is a personal project, maintained as time allows.

<a name="building"></a>

### 🛠️ Building

```bash
git clone https://github.com/synakuno/AirLyrics-Plus.git
cd AirLyrics-Plus
./gradlew assembleDebug
```

You need JDK 17, the Android SDK, NDK `26.3.11579264`, Rust with the `aarch64-linux-android` target, and `cargo-ndk`. The app is written in Kotlin, and the lyrics search in Rust. The [documentation](docs/README.md) explains its architecture.

<a name="credits"></a>

### ❤️ Credits

**The projects this one comes from**

| Project | Author | What it brings |
| :--- | :--- | :--- |
| [AirLyrics](https://github.com/AirLyrics/AirLyrics) | AndSi-327 | The app this edition is built on: the floating window, the search, the editor, and Mochi Cat. Thank you! |
| [Lyric Island](https://github.com/synakuno/lyric-island) | synakuno | The design and behavior of the card, the voices, and the second voice |
| [BetterLyrics](https://github.com/jayfunc/BetterLyrics) | jayfunc | The Windows app that Lyric Island was made for |

**On Windows:** [Lyric Harbor](https://github.com/synakuno/lyric-harbor) is the port of this app's lyrics search, as a BetterLyrics plugin.

**Translations inherited from AirLyrics:** Traditional Chinese by [bingxyz](https://github.com/bingxyz) and Spanish by [NokiaXP](https://github.com/NokiaXP).

**Code and resources**

| Project | Used for | License |
| :--- | :--- | :---: |
| [Lyrics-Helper](https://github.com/ChouChiu/Lyrics-Helper), by ChouChiu, based on Lyricify-Lyrics-Helper by XY Wang and WXRIW | Reading QQ Music lyrics | Apache-2.0 |
| [OpenCC](https://github.com/BYVoid/OpenCC) | Simplified and Traditional Chinese | Apache-2.0 |
| [IPADIC](https://taku910.github.io/mecab/) | Reading Japanese for the automatic romaji | NAIST |
| [Motion Prompt](https://showheyohtaki.github.io/motion-prompt/), by Shohei Ohtaki | Animations in AirLyrics | MIT |
| [LXGW WenKai](https://github.com/lxgw/LxgwWenKai) and [Swei Gothic](https://github.com/max32002/swei-gothic) | Optional fonts | OFL-1.1 |
| [Bricolage Grotesque](https://github.com/ateliertriay/bricolage) | The name in the cover of this page | OFL-1.1 |
| [waylyrics](https://github.com/waylyrics/waylyrics) | Acknowledged by AirLyrics | — |

**Lyrics:** [LRCLIB](https://lrclib.net), lrc.red, Better Lyrics, LiriQo, [AMLL TTML DB](https://github.com/amll-dev/amll-ttml-db), [Unison](https://unison.betterlyrics.org), Musixmatch, NetEase Cloud Music, QQ Music, KuGou, and Apple Music. Thank you to everyone who syncs and shares lyrics.

### 📄 License

[MIT License](LICENSE). It covers the code, not the lyrics: those belong to their owners and come from the services you choose. The names and trademarks mentioned belong to their owners.

---
<a name="espanol"></a>

## 🇪🇸 Español

AirLyrics+ muestra la letra de la canción que suena en una tarjeta por encima de las demás apps, y también en la pantalla de bloqueo. Es un port mejorado, con funciones extra, de [Lyric Island](https://github.com/synakuno/lyric-island), un plugin de BetterLyrics para Windows, hecho a partir de [AirLyrics](https://github.com/AirLyrics/AirLyrics) para Android.

> ⚠️ **Modificación no oficial.** No la ha hecho ni la respalda el autor de AirLyrics, y no está afiliada a BetterLyrics, Apple, Samsung ni a ningún servicio de letras. Los problemas de esta edición se avisan [aquí](https://github.com/synakuno/AirLyrics-Plus/issues), no en el proyecto original.

**Contenido:** [Novedades](#novedades) · [Los dos modos](#modos) · [¿AirLyrics o AirLyrics+?](#comparar) · [Funciones](#funciones) · [Imágenes](#imagenes) · [Compatibilidad](#compatibilidad) · [Instalación](#instalacion) · [Uso](#uso) · [Letras `.ttml`](#letras-ttml) · [Limitaciones](#limitaciones) · [Privacidad](#privacidad) · [Fallos y sugerencias](#fallos) · [Compilar](#compilar) · [Créditos](#creditos)

<a name="novedades"></a>

### 🆕 Novedades de la 2.5.0

<table>
<tr>
<td width="50%" valign="top">

**🈂️ Romaji por sílabas**<br />
Cada una va sobre los caracteres que le tocan, y aparece y se ilumina a medida que se canta. Las canciones japonesas sin romaji lo reciben en el móvil.

</td>
<td width="50%" valign="top">

**🧩 Lo mejor de cada fuente**<br />
La letra de una, con el romaji y la traducción de otras, todo junto.

</td>
</tr>
<tr>
<td valign="top">

**🌐 Traducción al idioma propio**<br />
También desde Apple Music. Si nadie la tiene, un interruptor acepta la inglesa.

</td>
<td valign="top">

**🎯 Más canciones encontradas**<br />
Por cómo suena su nombre y por su nombre en inglés, con tres fuentes más donde buscar.

</td>
</tr>
</table>

Todos los cambios están en las [notas de la versión](https://github.com/synakuno/AirLyrics-Plus/releases/latest).

<a name="modos"></a>

### 🪟 Los dos modos

Hay dos formas de ver la letra, y se cambia de una a otra arriba de la página **Flotante**.

#### Tarjeta

<div align="center">

<img src="docs/plus/demo-card-es.gif" width="560" alt="La tarjeta: las palabras aparecen al cantarse, dos voces se solapan, un toque abre los controles y un gesto la recoge" />

</div>

El modo que viene de Lyric Island. Las palabras aparecen según se cantan, la segunda voz tiene su sitio debajo, un toque abre los controles de reproducción y al deslizar hacia arriba se recoge. Los colores salen de la carátula.

#### Clásico

<div align="center">

<img src="docs/plus/demo-classic-es.gif" width="560" alt="La ventana flotante clásica en dos estilos distintos, con romaji y un color para cada cantante" />

</div>

La ventana flotante del AirLyrics original, con **todo lo que ya tenía**: fuentes, colores, fondo, giro, desenfoque, preajustes y las animaciones Spicy, Pop-in y demás. El GIF enseña dos de los muchos estilos posibles. AirLyrics+ la mejora con:

- **Romaji** debajo de la línea, en tres tamaños, que se ilumina a medida que se canta.
- **Voces:** cada cantante tiene su color, su lado y su nombre, y lo que cantan todos va en el centro.
- **Pantalla de bloqueo:** la letra en el reproductor del sistema y la Now Bar de Samsung, o en la tarjeta de karaoke completa.
- **Más letras:** AMLL TTML DB, lrc.red, Better Lyrics, LiriQo y el archivo de GitHub, y letras guardadas que pasan a palabra por palabra cuando aparece una versión así.
- **Sin traducciones no deseadas:** se quitan las que algunas fuentes añaden en chino por su cuenta.
- **Cambio rápido** a la tarjeta, con un botón arriba de su página.

#### Cuál elegir

| | Tarjeta | Clásico |
| :--- | :---: | :---: |
| Karaoke palabra por palabra | ✅ | ✅ |
| Romaji y traducción | ✅ | ✅ |
| Lado, color y nombre para cada cantante | ✅ | ✅ |
| Letra en la pantalla de bloqueo | ✅ | ✅ |
| Segunda voz solapada debajo, más pequeña | ✅ | — |
| Controles de reproducción y avance | ✅ | — |
| Modo mini y deslizar para recogerla | ✅ | — |
| Ocultarse en los silencios de la canción | ✅ | — |
| Fondo con la carátula | ✅ | — |
| Fuentes, colores y preajustes propios | — | ✅ |
| Giro y desenfoque del fondo | — | ✅ |
| Animaciones Spicy, Pop-in y otras | — | ✅ |

<a name="comparar"></a>

### ⚖️ ¿AirLyrics o AirLyrics+?

Las dos son gratis, de código abierto y sin anuncios. Se instalan una junto a la otra, así que se pueden probar a la vez.

<table>
<tr>
<th width="50%">AirLyrics<br /><sub>La original, de AndSi-327</sub></th>
<th width="50%">AirLyrics+<br /><sub>Esta edición, de synakuno</sub></th>
</tr>
<tr>
<td align="center"><b>Gratis</b></td>
<td align="center"><b>Gratis</b></td>
</tr>
<tr>
<td valign="top">

Para una ventana flotante con la letra, personalizable hasta el último detalle.

- ✅ Ventana flotante personalizable
- ✅ Resaltado palabra por palabra
- ✅ Seis fuentes de letras en línea
- ✅ Archivos LRC, TTML y TXT
- ✅ Editor de letras y tiempos
- ✅ 4 idiomas

</td>
<td valign="top">

Para karaoke con voces, romaji y letra en la pantalla de bloqueo.

**Todo lo de AirLyrics\*, y además:**

- ✨ Tarjeta de letra con controles
- ✨ Pantalla de bloqueo y Now Bar de Samsung
- ✨ Dúos, coros y nombre de cada cantante
- ✨ Romaji por sílabas, automático si no lo hay
- ✨ Modo clásico mejorado
- ✨ Cinco sitios más donde encontrar letras
- ✨ Letra, romaji y traducción de varias fuentes en una sola
- ✨ 10 idiomas

</td>
</tr>
<tr>
<td align="center"><a href="https://github.com/AirLyrics/AirLyrics/releases">Descargar AirLyrics</a></td>
<td align="center"><a href="https://github.com/synakuno/AirLyrics-Plus/releases/latest"><b>Descargar AirLyrics+</b></a></td>
</tr>
</table>

<sub>\* Menos la fuente Spicy Lyrics, que necesita una clave que esta edición no tiene.</sub>

<details open>
<summary><b>Comparación completa</b></summary>

<table>
<tr><th></th><th>AirLyrics 1.2.12</th><th>AirLyrics+ 2.5.0</th></tr>
<tr><th colspan="3" align="left">🪟 Visualización</th></tr>
<tr><td>Ventana flotante con fuentes, colores, giro, desenfoque y preajustes</td><td align="center">✅</td><td align="center">✅</td></tr>
<tr><td>Tarjeta de letra con la carátula de fondo</td><td align="center">—</td><td align="center">✅</td></tr>
<tr><td>Controles de reproducción y avance sobre la letra</td><td align="center">—</td><td align="center">✅</td></tr>
<tr><td>Modo mini y deslizar para recogerla</td><td align="center">—</td><td align="center">✅</td></tr>
<tr><td>Ocultarse en pausa o mostrarse solo en las apps elegidas</td><td align="center">✅</td><td align="center">✅</td></tr>
<tr><td>Ocultarse en los silencios de la canción</td><td align="center">—</td><td align="center">✅</td></tr>
<tr><th colspan="3" align="left">🔒 Pantalla de bloqueo</th></tr>
<tr><td>Letra en el título del reproductor del sistema</td><td align="center">—</td><td align="center">✅</td></tr>
<tr><td>Letra en la Now Bar (Samsung)</td><td align="center">—</td><td align="center">✅</td></tr>
<tr><td>Tarjeta de karaoke completa</td><td align="center">—</td><td align="center">✅</td></tr>
<tr><th colspan="3" align="left">🎤 Karaoke</th></tr>
<tr><td>Resaltado palabra por palabra</td><td align="center">✅</td><td align="center">✅</td></tr>
<tr><td>Animaciones Spicy, Pop-in y otras en la ventana flotante</td><td align="center">✅</td><td align="center">✅</td></tr>
<tr><td>Palabras que aparecen al cantarse, suben y brillan en las notas largas en la tarjeta</td><td align="center">—</td><td align="center">✅</td></tr>
<tr><td>Romaji por sílabas, que se ilumina al cantarse</td><td align="center">—</td><td align="center">✅</td></tr>
<tr><td>Romaji automático para canciones japonesas que no lo tienen</td><td align="center">—</td><td align="center">✅</td></tr>
<tr><td>Romaji de los archivos <code>.ttml</code>, en los dos modos</td><td align="center">—</td><td align="center">✅</td></tr>
<tr><td>Lado, color y nombre para cada cantante, en los dos modos</td><td align="center">—</td><td align="center">✅</td></tr>
<tr><td>Segunda voz debajo, más pequeña, en la tarjeta</td><td align="center">—</td><td align="center">✅</td></tr>
<tr><th colspan="3" align="left">🔎 Letras</th></tr>
<tr><td>NetEase, Musixmatch, LRCLIB y Unison</td><td align="center">✅</td><td align="center">✅</td></tr>
<tr><td>Apple Music, con suscripción</td><td align="center">✅</td><td align="center">✅</td></tr>
<tr><td>Búsqueda palabra por palabra en NetEase, QQ Music y KuGou</td><td align="center">✅</td><td align="center">✅</td></tr>
<tr><td>Spicy Lyrics</td><td align="center">✅</td><td align="center">—</td></tr>
<tr><td>AMLL TTML DB</td><td align="center">—</td><td align="center">✅</td></tr>
<tr><td>lrc.red, Better Lyrics y LiriQo</td><td align="center">—</td><td align="center">✅</td></tr>
<tr><td>Archivo de GitHub con traducciones al castellano</td><td align="center">—</td><td align="center">✅</td></tr>
<tr><td>Mejora de letras guardadas cuando aparece una versión palabra por palabra</td><td align="center">—</td><td align="center">✅</td></tr>
<tr><td>Letra, romaji y traducción de distintas fuentes en una sola</td><td align="center">—</td><td align="center">✅</td></tr>
<tr><td>Búsqueda por cómo suena el nombre y por su nombre en inglés</td><td align="center">—</td><td align="center">✅</td></tr>
<tr><td>Traducción en inglés cuando no la hay en el idioma propio</td><td align="center">—</td><td align="center">✅</td></tr>
<tr><td>Quitar traducciones en chino</td><td align="center">—</td><td align="center">✅</td></tr>
<tr><td>Importar, editar y exportar letras, de una en una o por lotes</td><td align="center">✅</td><td align="center">✅</td></tr>
<tr><td>Desfase para cada canción o reproductor</td><td align="center">✅</td><td align="center">✅</td></tr>
<tr><th colspan="3" align="left">⚙️ General</th></tr>
<tr><td>Idiomas</td><td align="center">4</td><td align="center">10</td></tr>
<tr><td>Actualizaciones desde la app</td><td align="center">✅</td><td align="center">✅</td></tr>
<tr><td>Anuncios, cuentas propias o analíticas</td><td align="center">Nada</td><td align="center">Nada</td></tr>
<tr><td>Permiso de accesibilidad</td><td align="center">No se usa</td><td align="center">Opcional, para la tarjeta de la pantalla de bloqueo</td></tr>
<tr><td>Licencia</td><td align="center">MIT</td><td align="center">MIT</td></tr>
</table>

</details>

<a name="funciones"></a>

### ✨ Funciones

**🎤 Karaoke**
- Las palabras aparecen según se cantan, las letras suben y las notas largas brillan. Cada efecto se puede desactivar.
- La tarjeta se esconde en los silencios y vuelve cuando alguien canta.

**👥 Voces y dúos**
- Cada cantante tiene su lado, su color y su nombre. Lo que cantan todos va en el centro.
- Cuando dos voces se solapan, la segunda sale debajo, más pequeña.

**🌐 Romaji y traducción**
- En la tarjeta, el romaji va sobre los caracteres que le tocan y se ilumina a medida que se canta.
- Si ninguna fuente tiene el romaji de una canción japonesa, la app lo escribe en el móvil.
- Una opción prefiere las letras con romaji y traducción al idioma de la app, y junta lo que tiene cada fuente. Otra acepta la traducción al inglés cuando no hay más.
- Las traducciones al chino que algunas fuentes añaden por su cuenta se quitan. Se pueden conservar con un interruptor.

**🎛️ La tarjeta**
- **Al tocarla** se puede pausar, cambiar de canción, moverse por ella y abrir sus ajustes rápidos.
- **Al deslizar hacia arriba** se recoge y **hacia abajo** vuelve.
- Se puede mover, fijar, cambiar de tamaño, opacidad y fondo, o reducir a una sola línea.

**🔒 Pantalla de bloqueo**, con dos modos:
- **Reproductor:** el título del reproductor del sistema sigue la letra según se canta. En los Samsung sale también en la Now Bar.
- **Tarjeta:** el karaoke completo, que se aparta mientras las notificaciones están abiertas. Necesita el permiso de accesibilidad.

**🔎 Letras de muchos sitios**
- LRCLIB, Musixmatch, NetEase, QQ Music, KuGou, AMLL TTML DB, Unison y Apple Music con suscripción. También están lrc.red, Better Lyrics y LiriQo, que empiezan apagadas.
- Búsqueda automática en el orden elegido, o a mano con vista previa.
- Archivos propios `.lrc`, `.ttml` y `.txt`.

**📚 Archivo de letras**
- Las canciones de [ttml-archive-es](https://github.com/synakuno/ttml-archive-es), revisadas y traducidas al castellano, se cargan solas, van antes que cualquier otra fuente y se actualizan cuando se publica una corrección. Una vez descargadas funcionan sin conexión.
- En Windows, [Lyric Harbor](https://github.com/synakuno/lyric-harbor) lleva esta misma búsqueda y el archivo a BetterLyrics.
- Viene activado solo con la app en español. En los demás idiomas es un interruptor en **Ajustes > Letras**.

**🌍 10 idiomas**
- Español, inglés, japonés, coreano, francés, alemán, italiano, ruso y chino simplificado y tradicional. El historial de versiones está en español y en inglés.

<a name="imagenes"></a>

### 📸 Imágenes

| Controles | Nota larga |
| :---: | :---: |
| <img src="docs/plus/controls.png" width="380" alt="Tarjeta abierta con los controles" /> | <img src="docs/plus/glow.png" width="380" alt="Una nota larga brillando" /> |
| **Una voz** | **Mini** |
| <img src="docs/plus/card.png" width="380" alt="Tarjeta con romaji y traducción" /> | <img src="docs/plus/mini.png" width="380" alt="Tarjeta de una sola línea" /> |

| Flotante | Letras | Acerca de |
| :---: | :---: | :---: |
| <img src="docs/plus/floating-es.png" width="250" alt="Página Flotante" /> | <img src="docs/plus/lyrics-es.png" width="250" alt="Página Letras" /> | <img src="docs/plus/about-es.png" width="250" alt="Página Acerca de" /> |

<sub>Imágenes dibujadas por la propia app en sus pruebas, no en un móvil.</sub>

<a name="compatibilidad"></a>

### 📱 Compatibilidad

- **Android 8.0 o superior** en un móvil con **procesador ARM de 64 bits**, de cualquier marca.
- Funciona con las apps de música que le dicen a Android qué está sonando, que son la mayoría.
- Solo se ha probado en un grupo reducido de equipos. Si algo falla en otro móvil, conviene avisar con el modelo y la versión de Android.
- La Now Bar es exclusiva de Samsung. En otros móviles, ese modo muestra la letra en el reproductor normal.

<a name="instalacion"></a>

### 📥 Instalación

1. Descargar el archivo `.apk` de la [última versión](https://github.com/synakuno/AirLyrics-Plus/releases/latest) y abrirlo. Android pedirá permiso para instalar apps desde ahí.
2. En **Ajustes > Sistema**, activar el **acceso a notificaciones** y la **superposición**.
3. Poner una canción y elegir su reproductor en **Medios**.
4. En **Flotante**, tocar **Mostrar**.

**Para la tarjeta en la pantalla de bloqueo:** en **Flotante > Pantalla de bloqueo**, elegir **Tarjeta** y activar el permiso de accesibilidad de AirLyrics+.

**Si Android dice que un ajuste está restringido:** abrir la información de la app, tocar el menú de tres puntos y elegir **Permitir ajustes restringidos**.

Las versiones nuevas se pueden instalar desde **Ajustes > Acerca de**. Todas van firmadas con la misma clave, cuya huella SHA-256 es:

```txt
709eb8721959aef93de8776b9c41c27aedb15d17629ffa703ab1cdb7e478f8fb
```

<a name="uso"></a>

### 🖱️ Dónde está cada cosa

| Para… | Ir a |
| :--- | :--- |
| Cambiar entre la tarjeta y la ventana flotante | **Flotante**, arriba del todo |
| Activar romaji, traducción o voces | **Flotante > Visualización de letras** |
| Mover la tarjeta | **Flotante > Posición**, o tocar la tarjeta y elegir **Mover** |
| Elegir las fuentes de letras y su orden | **Ajustes > Letras** |
| Volver al orden recomendado de las fuentes | **Ajustes > Letras > ⚙️ > Usar el orden recomendado** |
| Juntar romaji y traducción de varias fuentes | **Ajustes > Letras > ⚙️ > Preferir romaji y traducción a mi idioma** |
| Aceptar la traducción al inglés si no hay otra | El interruptor que aparece debajo del anterior |
| Saber qué ha respondido cada fuente para la canción | **Ajustes > Letras > ⚙️ > Última búsqueda** |
| Iniciar sesión en Apple Music | **Ajustes > Letras > Cuenta de Apple Music** |
| Encender o apagar el archivo de letras de GitHub | **Ajustes > Letras > Archivo de letras de GitHub** |
| Quitar las traducciones en chino | **Flotante > Visualización de letras** |
| Elegir qué se ve en la pantalla de bloqueo | **Flotante > Pantalla de bloqueo** |
| Buscar otra letra para una canción | **Ajustes > Letras > Buscar letras** |
| Importar un archivo | **Ajustes > Letras > Importar letras para la canción actual** |
| Corregir una letra adelantada o atrasada | **Flotante > Desfase de letras** |
| Ver las novedades o actualizar | **Ajustes > Acerca de**, en el número de versión |

La ⚙️ es la que está junto a **Fuentes de letras**. Con la ventana flotante, el romaji y las voces están en **Flotante > Letras palabra por palabra**, la traducción y las traducciones en chino en **Flotante > Contenido**, y la pantalla de bloqueo en **Flotante > Control de visualización**.

La [guía de uso](docs/USER_GUIDE.es.md) lo explica todo paso a paso, en los diez idiomas de la app.

<a name="letras-ttml"></a>

### 📝 Letras `.ttml`

Funciona con cualquier letra sincronizada, pero luce más con archivos `.ttml` sincronizados por palabras. La app lee:

- **Los cantantes**, de `ttm:agent`, con sus nombres si el archivo los trae.
- **Los coros**, marcados con `ttm:role="x-bg"`.
- **El romaji y la traducción**, de `x-roman` y `x-translation`.

Los demás formatos se explican en la [guía de formatos](docs/LYRICS_FORMAT.es.md).

<a name="limitaciones"></a>

### ⚠️ Limitaciones conocidas

- Las voces y la traducción dependen de la letra. La app no las genera.
- El romaji automático puede equivocarse en algún carácter, ya que muchos tienen varias lecturas.
- La primera vez que suena una canción, la letra completa puede tardar alrededor de medio minuto en juntarse.
- Varias fuentes no ofrecen un servicio oficial para apps como esta, así que pueden cambiar o dejar de funcionar.
- En el Always On Display no sale la tarjeta, porque Android no deja que otras apps sigan dibujando ahí.
- Algunas apps de bancos se quejan si hay cualquier servicio de accesibilidad activo. Ese permiso solo hace falta para la tarjeta de la pantalla de bloqueo.
- Las traducciones de la app a idiomas distintos del español y el inglés no las ha revisado ningún nativo, salvo las heredadas de AirLyrics. Las correcciones son bienvenidas.

<a name="privacidad"></a>

### 🔐 Privacidad

Sin servidor, cuentas, publicidad ni analíticas. La app solo contacta con las fuentes de letras activadas, con el catálogo de iTunes y QQ Music para reconocer canciones con otros títulos, y con GitHub para las actualizaciones, las fuentes tipográficas y el archivo. El permiso de accesibilidad es opcional y no lee el texto de la pantalla. Más detalles en la [política de privacidad](PRIVACY.es.md).

<a name="fallos"></a>

### 🐛 Fallos y sugerencias

Se pueden enviar en un [Issue](https://github.com/synakuno/AirLyrics-Plus/issues) con el modelo del móvil, la versión de Android y la app de música. Si el problema es de una letra, conviene añadir la canción y el momento. La [guía para colaborar](docs/CONTRIBUTING.es.md) explica también cómo enviar ideas, traducciones y código. Es un proyecto personal, mantenido según el tiempo disponible.

<a name="compilar"></a>

### 🛠️ Compilar

```bash
git clone https://github.com/synakuno/AirLyrics-Plus.git
cd AirLyrics-Plus
./gradlew assembleDebug
```

Hacen falta JDK 17, el SDK de Android, NDK `26.3.11579264`, Rust con el destino `aarch64-linux-android` y `cargo-ndk`. La app está escrita en Kotlin y la búsqueda de letras en Rust. La [documentación](docs/README.es.md) explica su arquitectura.

<a name="creditos"></a>

### ❤️ Créditos

**Los proyectos de los que sale este**

| Proyecto | Autor | Qué aporta |
| :--- | :--- | :--- |
| [AirLyrics](https://github.com/AirLyrics/AirLyrics) | AndSi-327 | La app de la que parte esta edición: la ventana flotante, la búsqueda, el editor y el Gato Mochi. ¡Gracias! |
| [Lyric Island](https://github.com/synakuno/lyric-island) | synakuno | El diseño y el comportamiento de la tarjeta, las voces y la segunda voz |
| [BetterLyrics](https://github.com/jayfunc/BetterLyrics) | jayfunc | La app de Windows para la que se hizo Lyric Island |

**En Windows:** [Lyric Harbor](https://github.com/synakuno/lyric-harbor) es el port de la búsqueda de letras de esta app, como plugin de BetterLyrics.

**Traducciones heredadas de AirLyrics:** chino tradicional de [bingxyz](https://github.com/bingxyz) y español de [NokiaXP](https://github.com/NokiaXP).

**Código y recursos**

| Proyecto | Para qué se usa | Licencia |
| :--- | :--- | :---: |
| [Lyrics-Helper](https://github.com/ChouChiu/Lyrics-Helper), de ChouChiu, basado en Lyricify-Lyrics-Helper de XY Wang y WXRIW | Leer las letras de QQ Music | Apache-2.0 |
| [OpenCC](https://github.com/BYVoid/OpenCC) | Chino simplificado y tradicional | Apache-2.0 |
| [IPADIC](https://taku910.github.io/mecab/) | Leer el japonés para el romaji automático | NAIST |
| [Motion Prompt](https://showheyohtaki.github.io/motion-prompt/), de Shohei Ohtaki | Animaciones de AirLyrics | MIT |
| [LXGW WenKai](https://github.com/lxgw/LxgwWenKai) y [Swei Gothic](https://github.com/max32002/swei-gothic) | Fuentes tipográficas opcionales | OFL-1.1 |
| [Bricolage Grotesque](https://github.com/ateliertriay/bricolage) | El nombre en la portada de esta página | OFL-1.1 |
| [waylyrics](https://github.com/waylyrics/waylyrics) | Reconocido por AirLyrics | — |

**Letras:** [LRCLIB](https://lrclib.net), lrc.red, Better Lyrics, LiriQo, [AMLL TTML DB](https://github.com/amll-dev/amll-ttml-db), [Unison](https://unison.betterlyrics.org), Musixmatch, NetEase Cloud Music, QQ Music, KuGou y Apple Music. Gracias a todas las personas que sincronizan y comparten letras.

### 📄 Licencia

[Licencia MIT](LICENSE). Cubre el código, no las letras: esas son de sus dueños y vienen de los servicios elegidos. Los nombres y las marcas mencionados pertenecen a sus dueños.
