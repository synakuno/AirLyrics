# Songtextformate

[English](LYRICS_FORMAT.md) · [Español](LYRICS_FORMAT.es.md) · [日本語](LYRICS_FORMAT.ja.md) · [한국어](LYRICS_FORMAT.ko.md) · [Français](LYRICS_FORMAT.fr.md) · [Deutsch](LYRICS_FORMAT.de.md) · [Italiano](LYRICS_FORMAT.it.md) · [Русский](LYRICS_FORMAT.ru.md) · [简体中文](LYRICS_FORMAT.zh-CN.md) · [繁體中文](LYRICS_FORMAT.zh-TW.md)

> Diese Übersetzung wurde nicht von Muttersprachlern geprüft. Bei Abweichungen gilt die [englische Fassung](LYRICS_FORMAT.md). Korrekturen sind willkommen.

AirLyrics+ importiert `.lrc`-, `.ttml`- und `.txt`-Dateien. Für Stimmen und Romaji eignet sich am besten eine wortweise synchronisierte TTML-Datei.

| Datei | Was damit geht |
| --- | --- |
| `.txt` | Text ohne Zeiten. Er lässt sich speichern und bearbeiten, aber nicht schwebend anzeigen |
| `.lrc` | Zeilen oder Wörter mit Zeiten und Übersetzung |
| `.ttml` | Dasselbe, dazu Singende, Hintergrundgesang und Romaji |

## LRC nach Zeilen

Eine Zeit pro Zeile in der Form `[mm:ss.xx]`: Minuten, Sekunden und Hundertstel.

```lrc
[00:12.34]This is a lyric line
[00:15.60]This is the next lyric line
```

## Übersetzung

In derselben Zeile mit ` / ` dazwischen oder in einer weiteren Zeile mit derselben Zeit. Die erste ist das Original.

```lrc
[00:12.34]大好きだって / I love you
```

```lrc
[00:12.34]大好きだって
[00:12.34]I love you
```

## LRC Wort für Wort

Die Zeit der Zeile und danach eine für jedes Wort. Die letzte gibt an, wann das letzte Wort endet. Die Übersetzung steht in einer eigenen Zeile.

```lrc
[00:12.34]<00:12.34>大<00:12.60>好き<00:12.95>だって<00:13.60>
[00:12.34]I love you
```

Auch das wortgetreue LRC von LDDC, das nur eckige Klammern verwendet, funktioniert.

## TTML Wort für Wort

Dieses Beispiel enthält zwei Singende, Hintergrundgesang, Romaji und eine Übersetzung:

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

- **Singende:** `ttm:agent` im Kopfbereich, mit Namen, falls vorhanden. Bei `type="group"` singen alle, und die Zeile steht in der Mitte.
- **Hintergrundgesang:** `ttm:role="x-bg"` innerhalb der Zeile.
- **Romaji:** `ttm:role="x-roman"`. **Übersetzung:** `ttm:role="x-translation"`.
- **Apple Music:** Übersetzung und Romaji aus dem Kopfbereich werden ebenfalls gelesen und über `itunes:key` der jeweiligen Zeile zugeordnet.
- **Zeiten:** `12.34s`, `00:12.340` oder `00:00:12.340`, gezählt ab Beginn des Songs. Jede Zeile braucht `begin` und dazu `end` oder `dur`.

Wähle beim Import **Songtext Wort für Wort**, wenn in jeder Zeile die Wörter Zeiten haben. Andernfalls nimm **Songtexte**; dabei bleiben nur die Zeilen erhalten.

## Andere Formate

SRT, ASS, QRC, KRC und YRC müssen zuerst in eines der obigen Formate umgewandelt werden.

Alle Varianten und Regeln stehen in der [vollständigen Referenz](LYRICS_REFERENCE.md) auf Englisch.
