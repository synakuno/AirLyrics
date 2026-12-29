# Lyrics formats

[English](LYRICS_FORMAT.md) · [Español](LYRICS_FORMAT.es.md) · [日本語](LYRICS_FORMAT.ja.md) · [한국어](LYRICS_FORMAT.ko.md) · [Français](LYRICS_FORMAT.fr.md) · [Deutsch](LYRICS_FORMAT.de.md) · [Italiano](LYRICS_FORMAT.it.md) · [Русский](LYRICS_FORMAT.ru.md) · [简体中文](LYRICS_FORMAT.zh-CN.md) · [繁體中文](LYRICS_FORMAT.zh-TW.md)

AirLyrics+ imports `.lrc`, `.ttml`, and `.txt` files. For voices and romaji, use word-synced TTML.

| File | What it allows |
| --- | --- |
| `.txt` | Text without times. It can be saved and edited, but not shown floating |
| `.lrc` | Lines or words with times, and translation |
| `.ttml` | The same, plus singers, backing vocals, and romaji |

## LRC by lines

One time per line, as `[mm:ss.xx]`: minutes, seconds, and hundredths.

```lrc
[00:12.34]This is a lyric line
[00:15.60]This is the next lyric line
```

## Translation

On the same line, with ` / ` between the two, or on another line with the same time. The first one is the original.

```lrc
[00:12.34]大好きだって / I love you
```

```lrc
[00:12.34]大好きだって
[00:12.34]I love you
```

## Word-by-word LRC

The time of the line and then one for each word. The last one says when the final word ends. The translation goes on another line.

```lrc
[00:12.34]<00:12.34>大<00:12.60>好き<00:12.95>だって<00:13.60>
[00:12.34]I love you
```

The verbatim LRC of LDDC, which only uses square brackets, works too.

## Word-by-word TTML

This example has two singers, a backing vocal, romaji, and a translation:

```xml
<tt xmlns="http://www.w3.org/ns/ttml" xmlns:ttm="http://www.w3.org/ns/ttml#metadata" xml:lang="ja">
  <head>
    <metadata>
      <ttm:agent type="person" xml:id="v1"><ttm:name>Aoi</ttm:name></ttm:agent>
      <ttm:agent type="person" xml:id="v2"><ttm:name>Ren</ttm:name></ttm:agent>
      <ttm:agent type="group" xml:id="v1000"/>
    </metadata>
  </head>
  <body>
    <div>
      <p begin="12.340s" end="15.600s" ttm:agent="v1"><span begin="12.340s" end="13.100s">まだ</span><span begin="13.100s" end="14.200s">ここで</span><span ttm:role="x-bg"><span begin="14.300s" end="15.600s">(ずっと)</span></span><span ttm:role="x-roman">mada koko de</span><span ttm:role="x-translation" xml:lang="en">Still here</span></p>
    </div>
  </body>
</tt>
```

- **Singers:** `ttm:agent` in the header, with the name if there is one. With `type="group"`, the line is for everyone and goes in the center.
- **Backing vocals:** `ttm:role="x-bg"` inside the line.
- **Romaji:** `ttm:role="x-roman"`. **Translation:** `ttm:role="x-translation"`.
- **Apple Music:** translations and romaji in the header are read too, joined to each line by its `itunes:key`.
- **Times:** `12.34s`, `00:12.340`, or `00:00:12.340`, counted from the start of the song. Each line needs `begin` and either `end` or `dur`.

When importing, choose **Word-by-word lyrics** if every line has its words with times. If not, choose **Lyrics**, which keeps only the lines.

## Other formats

SRT, ASS, QRC, KRC, and YRC have to be converted first to one of the above.

All the variants and rules are in the [complete reference](LYRICS_REFERENCE.md).
