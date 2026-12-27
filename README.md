<div align="center">

<img src="docs/plus/logo.png" width="150" alt="AirLyrics+ logo" />

# AirLyrics+

**Karaoke lyrics floating on your Android phone, for whatever is playing.**  
*Letras en karaoke flotando en el móvil, para lo que esté sonando.*

![Android](https://img.shields.io/badge/Android-8.0%2B-2ea44f?style=flat-square)
![Languages](https://img.shields.io/badge/Languages-10-7c3aed?style=flat-square)
![License](https://img.shields.io/badge/License-MIT-0969da?style=flat-square)

[🇬🇧 English](#english) · [🇪🇸 Español](#espanol) · [⬇️ Download / Descargar](https://github.com/synakuno/AirLyrics/releases/latest)

<img src="docs/plus/duet.png" width="560" alt="Card with two voices singing at the same time" />

<sub>The songs, lyrics, and artists in the pictures are entirely fictional. · Las canciones, letras y artistas de las imágenes son ficticios.</sub>

</div>

---
<a name="english"></a>

## 🇬🇧 English

AirLyrics+ shows the lyrics of the song that is playing in a card above your other apps, and on the lock screen too. It is an improved port, with extra features, of [Lyric Island](https://github.com/synakuno/lyric-island), a plugin for BetterLyrics on Windows, built on top of [AirLyrics](https://github.com/AirLyrics/AirLyrics).

> ⚠️ **Unofficial modification.** It is not made or endorsed by the author of AirLyrics, nor affiliated with BetterLyrics, Apple, Samsung, or any lyrics service. Please report problems with this edition [here](https://github.com/synakuno/AirLyrics/issues), not to the original project.

### ✨ Features

- **🎤 Karaoke by syllable:** words appear as they are sung, letters rise, and long notes glow.
- **👥 Voices and duets:** each singer has a side, a color, and a name. Simultaneous voices appear below, in a smaller size.
- **🌐 Romaji and translation** next to the original lyrics, when the lyrics include them.
- **🔒 Lock screen:** the full card, or the lyrics in the title of the system player. On Samsung phones that title is also in the Now Bar.
- **🎛️ Controls on tap:** pause, change song, and seek. Swipe the card up to put it away and down to bring it back.
- **🔎 Many sources:** LRCLIB, Musixmatch, NetEase, QQ Music, KuGou, AMLL TTML DB, Unison, and Apple Music with your subscription. You can also search by hand or import `.lrc` and `.ttml` files.
- **📚 Lyrics archive:** songs from [ttml-archive-es](https://github.com/synakuno/ttml-archive-es), curated and translated into Spanish, load by themselves. On by default only when the app is in Spanish.
- **🌍 10 languages:** English, Spanish, Japanese, Korean, French, German, Italian, Russian, and Simplified and Traditional Chinese.

| Controls | Long note |
| :---: | :---: |
| <img src="docs/plus/controls.png" width="380" alt="Open card with the controls" /> | <img src="docs/plus/glow.png" width="380" alt="A long note glowing" /> |
| **One voice** | **Mini** |
| <img src="docs/plus/card.png" width="380" alt="Card with romaji and translation" /> | <img src="docs/plus/mini.png" width="380" alt="Card with a single line" /> |

| Floating | Lyrics | About |
| :---: | :---: | :---: |
| <img src="docs/plus/floating-en.png" width="250" alt="Floating page" /> | <img src="docs/plus/lyrics-en.png" width="250" alt="Lyrics page" /> | <img src="docs/plus/about-en.png" width="250" alt="About page" /> |

<sub>Pictures drawn by the app itself in its tests, not on a phone. The translations in the cards are in Spanish.</sub>

### 📱 Compatibility

- **Android 8.0 or later** on a phone with a **64-bit ARM processor**, of any brand.
- It has only been tested on a Samsung Galaxy S26 Ultra. If something fails on yours, tell us the model and the Android version.
- The Now Bar is exclusive to Samsung. On other phones, that mode shows the lyrics in the normal player.

### 📥 Installation

1. Download the `.apk` file from the [latest release](https://github.com/synakuno/AirLyrics/releases/latest) and open it. Android will ask you to allow installing apps from there.
2. In **Settings > System**, turn on **Notification access** and **Overlay**.
3. Play a song and choose its player in **Media**.
4. In **Floating**, tap **Show**.

For the card on the lock screen, choose **Card** in **Floating > Lock screen** and turn on the accessibility permission of AirLyrics+. If Android says the setting is restricted, open the information page of the app, tap the three-dot menu, and choose **Allow restricted settings**.

It installs next to the original AirLyrics without touching it. New versions can be installed from **Settings > About**.

### 🔐 Privacy

No server, accounts, ads, or analytics. The app only contacts the lyrics services that are turned on, plus GitHub for updates. The accessibility permission is optional and does not read the text on your screen. Details in the [Privacy Policy](PRIVACY.md).

### 🛠️ Building

```bash
git clone https://github.com/synakuno/AirLyrics.git
cd AirLyrics
./gradlew assembleDebug
```

You need JDK 17, the Android SDK, NDK `26.3.11579264`, Rust with the `aarch64-linux-android` target, and `cargo-ndk`. The [documentation](docs/README.md) comes from the original project and explains the lyrics formats and the architecture.

### 📄 Credits and license

- [AirLyrics](https://github.com/AirLyrics/AirLyrics), by AndSi-327. The app this edition is built on. Thank you!
- [Lyric Island](https://github.com/synakuno/lyric-island), by synakuno. The design and behavior of the card.
- [Lyrics-Helper](https://github.com/ChouChiu/Lyrics-Helper) and [OpenCC](https://github.com/BYVoid/OpenCC), Apache-2.0. Their notices are included in the app.

[MIT License](LICENSE). It covers the code, not the lyrics: those belong to their owners and come from the services you choose.

---
<a name="espanol"></a>

## 🇪🇸 Español

AirLyrics+ muestra la letra de la canción que suena en una tarjeta por encima de las demás apps, y también en la pantalla de bloqueo. Es un port mejorado, con funciones extra, de [Lyric Island](https://github.com/synakuno/lyric-island), un plugin de BetterLyrics para Windows, hecho a partir de [AirLyrics](https://github.com/AirLyrics/AirLyrics).

> ⚠️ **Modificación no oficial.** No la ha hecho ni la respalda el autor de AirLyrics, y no está afiliada a BetterLyrics, Apple, Samsung ni a ningún servicio de letras. Los problemas de esta edición se avisan [aquí](https://github.com/synakuno/AirLyrics/issues), no en el proyecto original.

### ✨ Funciones

- **🎤 Karaoke por sílabas:** las palabras aparecen según se cantan, las letras suben y las notas largas brillan.
- **👥 Voces y dúos:** cada cantante tiene su lado, su color y su nombre. Las voces simultáneas aparecen debajo, más pequeñas.
- **🌐 Romaji y traducción** junto a la letra original, cuando la letra los incluye.
- **🔒 Pantalla de bloqueo:** la tarjeta completa o la letra en el título del reproductor del sistema. En los Samsung, ese título sale también en la Now Bar.
- **🎛️ Controles al tocar:** pausar, cambiar de canción y moverse por ella. Al deslizar hacia arriba la tarjeta se recoge y hacia abajo vuelve.
- **🔎 Muchas fuentes:** LRCLIB, Musixmatch, NetEase, QQ Music, KuGou, AMLL TTML DB, Unison y Apple Music con suscripción. También se puede buscar a mano o importar archivos `.lrc` y `.ttml`.
- **📚 Archivo de letras:** las canciones de [ttml-archive-es](https://github.com/synakuno/ttml-archive-es), revisadas y traducidas al castellano, se cargan solas. Viene activado solo con la app en español.
- **🌍 10 idiomas:** español, inglés, japonés, coreano, francés, alemán, italiano, ruso y chino simplificado y tradicional.

| Controles | Nota larga |
| :---: | :---: |
| <img src="docs/plus/controls.png" width="380" alt="Tarjeta abierta con los controles" /> | <img src="docs/plus/glow.png" width="380" alt="Una nota larga brillando" /> |
| **Una voz** | **Mini** |
| <img src="docs/plus/card.png" width="380" alt="Tarjeta con romaji y traducción" /> | <img src="docs/plus/mini.png" width="380" alt="Tarjeta de una sola línea" /> |

| Flotante | Letras | Acerca de |
| :---: | :---: | :---: |
| <img src="docs/plus/floating-es.png" width="250" alt="Página Flotante" /> | <img src="docs/plus/lyrics-es.png" width="250" alt="Página Letras" /> | <img src="docs/plus/about-es.png" width="250" alt="Página Acerca de" /> |

<sub>Imágenes dibujadas por la propia app en sus pruebas, no en un móvil.</sub>

### 📱 Compatibilidad

- **Android 8.0 o superior** en un móvil con **procesador ARM de 64 bits**, de cualquier marca.
- Solo se ha probado en un Samsung Galaxy S26 Ultra. Si algo falla en otro móvil, conviene avisar con el modelo y la versión de Android.
- La Now Bar es exclusiva de Samsung. En otros móviles, ese modo muestra la letra en el reproductor normal.

### 📥 Instalación

1. Descargar el archivo `.apk` de la [última versión](https://github.com/synakuno/AirLyrics/releases/latest) y abrirlo. Android pedirá permiso para instalar apps desde ahí.
2. En **Ajustes > Sistema**, activar el **acceso a notificaciones** y la **superposición**.
3. Poner una canción y elegir su reproductor en **Medios**.
4. En **Flotante**, tocar **Mostrar**.

Para la tarjeta en la pantalla de bloqueo hay que elegir **Tarjeta** en **Flotante > Pantalla de bloqueo** y activar el permiso de accesibilidad de AirLyrics+. Si Android dice que el ajuste está restringido, se abre la información de la app, se toca el menú de tres puntos y se elige **Permitir ajustes restringidos**.

Se instala junto a AirLyrics original sin tocarla. Las versiones nuevas se pueden instalar desde **Ajustes > Acerca de**.

### 🔐 Privacidad

Sin servidor, cuentas, publicidad ni analíticas. La app solo contacta con las fuentes de letras activadas y con GitHub para las actualizaciones. El permiso de accesibilidad es opcional y no lee el texto de la pantalla. Más detalles en la [política de privacidad](PRIVACY.es.md).

### 📄 Créditos y licencia

- [AirLyrics](https://github.com/AirLyrics/AirLyrics), de AndSi-327. La app de la que parte esta edición. ¡Gracias!
- [Lyric Island](https://github.com/synakuno/lyric-island), de synakuno. El diseño y el comportamiento de la tarjeta.
- [Lyrics-Helper](https://github.com/ChouChiu/Lyrics-Helper) y [OpenCC](https://github.com/BYVoid/OpenCC), Apache-2.0. Sus avisos van incluidos en la app.

[Licencia MIT](LICENSE). Cubre el código, no las letras: esas son de sus dueños y vienen de los servicios elegidos.
