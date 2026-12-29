# AirLyrics+ user guide

[English](USER_GUIDE.md) · [Español](USER_GUIDE.es.md) · [日本語](USER_GUIDE.ja.md) · [한국어](USER_GUIDE.ko.md) · [Français](USER_GUIDE.fr.md) · [Deutsch](USER_GUIDE.de.md) · [Italiano](USER_GUIDE.it.md) · [Русский](USER_GUIDE.ru.md) · [简体中文](USER_GUIDE.zh-CN.md) · [繁體中文](USER_GUIDE.zh-TW.md)

## First launch

1. In **Settings > System**, turn on **Notification access** and **Overlay**.
2. Play a song and choose its player in **Media**.
3. Open **Floating**, choose **Card** or **Floating** at the top, and tap **Show**.

If Android says that a setting is restricted, open the information page of the app, tap the three-dot menu, and allow restricted settings.

The player stays selected for the next time. If the list in **Media** is empty, start the music and check **Notification access**.

## The card

- **Tap it** to pause, change song, seek, and reach the quick settings.
- **Swipe up** to put it away and **down** to bring it back. For this, **Drag it with your finger** has to be off.
- **Move it** by turning on **Drag it with your finger** in **Floating > Position**. **Reset position** puts it back.
- **Lyrics display** has the romaji, the translation, the voices, and the names of the singers.
- **Animation** and **Appearance** have the effects, the size, the background, the opacity, the single line, and hiding in the silences.

## The lock screen

In **Floating > Lock screen**, choose one of the two:

- **Player**: the lyrics go in the title of the system player and, on Samsung phones, in the Now Bar.
- **Card**: the full karaoke. It needs the accessibility permission of AirLyrics+. If your bank app complains about it, use **Player**.

With the floating window, this option is in **Floating > Display control**.

## The floating window

- **Content**: original, translation, or both, and in which order.
- **Word-by-word lyrics**: the animation of the words, the romaji, and the voices.
- **Highlight effects**, **Font**, and **Window layout**: color, glow, your own fonts, size, and rotation.
- **Preset**: saves the current style. Touch and hold one of your own to delete it.
- **Click-through**: touches go to the app below. To move the window again, tap **Adjustment mode** in the notification.

## In both modes

- **Lyrics offset**: moves the lyrics forward or back for the current song.
- **Auto-hide**: hides the lyrics when the music is paused.
- **Display scope**: shows them only over the apps you choose. It needs Android 10 or later and **Usage access**.

## Lyrics

In **Settings > Lyrics**, choose the sources and drag them into the order you prefer. The ⚙️ next to **Lyrics sources** opens the options of the search:

- **Prefer romaji and a translation into my language**: puts together the lyrics of one source with the romaji and the translation of others.
- **If there is none in my language, use English**: appears when the one above is on, unless the app is in English.
- **Use the recommended order**: puts the sources back in the order that works best.
- **Latest search**: shows what each source answered for the song.

The first time a song plays, everything can take around half a minute to come together.

**GitHub lyrics archive** loads songs curated and translated into Spanish before the other sources. **Apple Music account** is needed for the lyrics of Apple Music, with a subscription.

### Search by hand

1. In **Settings > Lyrics > Current song lyrics**, tap **Search lyrics**.
2. Correct the title or the artist if needed, choose the sources, and search.
3. Open a result to see it and tap **Apply lyrics**.

For the NetEase source, **Try word-synced search** looks for word-by-word versions in NetEase, KuGou, and QQ Music.

## Your own files

- **Import:** **Settings > Lyrics > Import lyrics for current song**. See the [lyrics formats](LYRICS_FORMAT.md).
- **Folder:** uninstalling the app deletes its default folder. To keep the lyrics, choose another one in **Local lyrics folder > Choose lyrics save folder**.
- **Edit:** open a saved song. **Edit all** changes the whole text and **Timeline** goes line by line.
- **Several at once:** in **Recent local lyrics > View all**, touch and hold a song and select the others. **Export** makes a ZIP. After editing its files, **Import and replace** puts them back. Do not delete the `airlyrics-key` tags, since they say which song each file belongs to.

## Updates

The app checks for new versions about once a day. In **Settings > About**, tap the version number, then **Update**. When it finishes downloading, tap **Install** and confirm in Android.

## If something fails

- **No lyrics on screen:** choose the player in **Media**, check **Overlay** in **Settings > System**, and tap **Show** in **Floating**.
- **They are hidden at times:** check **Auto-hide** and **Display scope**. If it keeps happening, set the battery use of AirLyrics+ to unrestricted in the Android settings.
- **The lyrics are for another song or have no translation:** look at **Latest search** and try searching by hand.
- **They are early or late:** use **Lyrics offset**.

For anything else, open an [issue](https://github.com/synakuno/AirLyrics-Plus/issues).
