# Lyrics format reference

> This is the full list of what AirLyrics+ accepts. For a short explanation with examples, see [Lyrics formats](LYRICS_FORMAT.md). Most of it comes from the original [AirLyrics](https://github.com/AirLyrics/AirLyrics).

## Files and Import Options

| File contents | Lyrics option | Word-by-word lyrics option |
| --- | --- | --- |
| Plain text (TXT) | Supported; no floating display | Not supported |
| Plain LRC, including translations | Supported | Not sufficient on its own; plain lines at matching timestamps can translate word-timed lines |
| Word-timed LRC with line and word tags | Word tags are not interpreted; use the word-by-word option | Supported |
| Line-timed TTML | Supported | Not supported |
| Word-timed TTML | Supported, flattened to lines | Supported |
| Mixed line- and word-timed TTML | Supported | Not supported; every valid lyric line needs word timing |
| AirLyrics word-timing JSON | Not supported | Compatible; see the structure below |

Use `.txt` for untimed text, `.lrc` for LRC, and `.ttml` for TTML. When the filename and type are inconclusive, the app tries to detect the contents. It does not convert unrelated formats automatically.

## LRC Timestamps and Variants

The same time forms work inside word tags `<…>`:

| Timestamp example | Meaning |
| --- | --- |
| `[00:12]` | 12 seconds, no fraction |
| `[00:12.3]`, `[00:12:3]` | 12.3 seconds, one fractional digit |
| `[00:12.34]`, `[00:12:34]` | 12.34 seconds, two fractional digits |
| `[00:12.345]`, `[00:12:345]` | 12.345 seconds, three fractional digits |
| `[1:02.34]` | Minutes may also use one digit |

Use one or two digits for minutes and two digits for seconds, with seconds below 60. Use up to
three fractional digits. The third field gives a fraction of a second, so `[00:00:58]` means
**0.58 seconds**. Use minutes and seconds for LRC timestamps.

Plain LRC also supports these forms:

| Form | Example and handling |
| --- | --- |
| Multiple timestamps | `[00:12.34][00:15.60]Repeated lyric`: shown at both times |
| Compact lines | `[00:12.34]First line[00:15.60]Second line`: split at the timestamps |
| Translation on separate lines | At the same timestamp, the first line is the original and later distinct text becomes translation |
| Inline translation | `[00:12.34]Original / Translation`: ASCII `/` requires whitespace on both sides |
| Full-width separator | `[00:12.34]Original／Translation`: spaces around `／` are optional |
| Multiple translations | `[00:12.34]Original / Translation one / Translation two` |
| Translation only | `[00:12.34]/ Translation`: whitespace is required after `/` |
| Empty lyric line | `[00:12.34]`: preserved as an empty timed line in plain lyrics |
| Metadata | Separate tags such as `[ar:Artist]`, `[ti:Title]`, `[al:Album]` and `[by:Creator]` are retained |

AirLyrics retains `[offset:…]` as metadata. Use **Lyrics offset** in the app to shift timing. A
credit line such as `Lyrics: A / B` stays together. Include at least one timed line with lyric text, and give every nonempty lyric line a timestamp.

Additional word-timed LRC rules:

- Enhanced LRC needs a line tag `[…]` and word tags `<…>`; verbatim LRC uses square tags throughout and ends with a timestamp. Word times must not precede the line start or run backwards.
- Put each original line on its own row; do not duplicate a word-timed passage with multiple line tags. Put translations on separate plain LRC rows with the same line timestamp.
- Keep spaces between words in the text, for example `<00:12.34>I <00:12.60>love <00:12.95>you`.
- An empty trailing tag sets the preceding word’s end time. Consecutive end/start tags preserve pauses. Without an end tag, the next line start or a 400 ms fallback is used.

## TTML Timing and Structure

| Time form | Examples |
| --- | --- |
| Hours, minutes, seconds | `01:02:03`, `01:02:03.004` |
| Minutes, seconds | `02:03`, `02:03.45` |
| Seconds only | `95`, `95.5` |
| Seconds with `s` | `12s`, `12.34s`, `12.3456s` |

The first three forms allow up to three fractional digits. Values ending in `s` may have more digits and are rounded to milliseconds. Clock minutes and seconds must be below 60. Units `ms`, `m`, `h`, frames (`f`), ticks (`t`) and frame-based clocks are not supported.

- Use a `<tt>` root with one `<body>`. Every lyric `<p>` needs `begin` and either `end` or `dur`. When both are present, `end` takes precedence. If `<body dur="…">` is set, lines must end within that duration.
- Timed word `<span>` elements also need `begin` and `end` or `dur`, within their parent line's range. Nonempty segments must end after they start.
- Times are measured from the start of the song; parent `begin` values are not added. Timing on a `<div>` alone is not inherited by its `<p>` elements.
- Namespace prefixes are supported. `itunes:timing="Line"` ignores word timing; `Word` or an omitted declaration allows timed `<span>` elements.
- `<br/>` becomes a space. Formatting elements retain their text, not their styling.

## TTML Translation Forms

Place **inline translations** inside the lyric line using `ttm:role="x-translation"`:

```xml
<tt xmlns="http://www.w3.org/ns/ttml"
    xmlns:ttm="http://www.w3.org/ns/ttml#metadata">
  <body>
    <p begin="12s" end="15s">Hello<span ttm:role="x-translation">你好</span></p>
  </body>
</tt>
```

**Apple Music head translations** link `text for` to the lyric line's `itunes:key`:

```xml
<tt xmlns="http://www.w3.org/ns/ttml"
    xmlns:itunes="http://itunes.apple.com/lyric-ttml-extensions">
  <head>
    <metadata>
      <iTunesMetadata xmlns="http://music.apple.com/lyric-ttml-internal">
        <translations>
          <translation type="subtitle" xml:lang="zh-Hans">
            <text for="L1">你好</text>
          </translation>
        </translations>
      </iTunesMetadata>
    </metadata>
  </head>
  <body>
    <p begin="12s" end="15s" itunes:key="L1">Hello</p>
  </body>
</tt>
```

Inline and head translations can be combined, with duplicate text removed. Ruby readings are ignored. DTDs, external entities, nested `<p>` elements and nested timed `<span>` elements are not supported.

## TTML Singers, Backing Vocals, and Romaji

These are used when the file is imported as word-by-word lyrics:

- `<ttm:agent xml:id="…">` in the header declares a singer. Its `<ttm:name>` is the name shown, and `type="group"` marks lines sung by everyone. Each `<p>` points to its singer with `ttm:agent`.
- `ttm:role="x-bg"` on a `<span>` inside a line is a backing vocal. It becomes the second voice, with its own word timing.
- `ttm:role="x-roman"` on a `<span>` inside a line is its romaji.
- Romaji in the header is read from a `<transliteration>` whose `xml:lang` ends in `-Latn`, with a `<text for="…">` for each line, linked by `itunes:key`. Its timed `<span>` elements say when each piece is sung.

## AirLyrics Word-Timing JSON (Compatibility Format)

Use **Word-by-word lyrics** to import JSON in this compatibility format. For new files, use LRC or TTML.

```json
[
  {
    "startMs": 12000,
    "endMs": 15000,
    "text": "Hello world",
    "tokens": [
      {"text": "Hello ", "startMs": 12000, "endMs": 13000},
      {"text": "world", "startMs": 13000, "endMs": 15000}
    ]
  }
]
```

Use milliseconds for timing. Each line needs nonempty `text`, valid start and end times, and at least
one valid segment in `tokens`. A line may include a `background` boolean.

You can also wrap the array in `{"metadata": ["[ar:Artist]"], "lines": [...]}`. Put the line array in
`lines` and omit `metadata` if you have none. JSON from another tool must use this structure.

## Formats Requiring Conversion

Convert SRT, ASS, QRC, KRC, YRC, and other unsupported files, including encrypted or compressed
lyrics, to one of the formats above. Convert the contents and use the corresponding extension. For
TTML, use the timing and structure described in this document.

## Saved Lyrics

- Each song keeps one editable type of lyrics. To change it from the import screen, remove the existing lyrics first, or use **Import and replace** in **Saved lyrics**.
- After importing word-by-word lyrics, the app generates a plain LRC and keeps it in sync. To change or remove it, edit or delete the word-by-word version.
- Editable lyrics are stored separately from the source file. Styling is not kept.
