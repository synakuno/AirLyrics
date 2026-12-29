# Formati dei testi

[English](LYRICS_FORMAT.md) · [Español](LYRICS_FORMAT.es.md) · [日本語](LYRICS_FORMAT.ja.md) · [한국어](LYRICS_FORMAT.ko.md) · [Français](LYRICS_FORMAT.fr.md) · [Deutsch](LYRICS_FORMAT.de.md) · [Italiano](LYRICS_FORMAT.it.md) · [Русский](LYRICS_FORMAT.ru.md) · [简体中文](LYRICS_FORMAT.zh-CN.md) · [繁體中文](LYRICS_FORMAT.zh-TW.md)

> Questa traduzione non è stata rivista da un madrelingua. In caso di differenze fa fede la [versione inglese](LYRICS_FORMAT.md). Le correzioni sono benvenute.

AirLyrics+ importa file `.lrc`, `.ttml` e `.txt`. Per avere voci e romaji, la scelta migliore è un TTML sincronizzato parola per parola.

| File | Cosa permette |
| --- | --- |
| `.txt` | Testo senza tempi. Si può salvare e modificare, ma non mostrare in sovrimpressione |
| `.lrc` | Righe o parole con i tempi, e traduzione |
| `.ttml` | Lo stesso, più cantanti, cori e romaji |

## LRC per righe

Un tempo per riga, nella forma `[mm:ss.xx]`: minuti, secondi e centesimi.

```lrc
[00:12.34]This is a lyric line
[00:15.60]This is the next lyric line
```

## Traduzione

Sulla stessa riga, con ` / ` tra le due, oppure su un'altra riga con lo stesso tempo. La prima è l'originale.

```lrc
[00:12.34]大好きだって / I love you
```

```lrc
[00:12.34]大好きだって
[00:12.34]I love you
```

## LRC parola per parola

Il tempo della riga e poi uno per ogni parola. L'ultimo indica quando finisce la parola finale. La traduzione va su un'altra riga.

```lrc
[00:12.34]<00:12.34>大<00:12.60>好き<00:12.95>だって<00:13.60>
[00:12.34]I love you
```

Funziona anche il LRC letterale di LDDC, che usa solo parentesi quadre.

## TTML parola per parola

Questo esempio ha due cantanti, un coro, il romaji e una traduzione:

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

- **Cantanti:** `ttm:agent` nell'intestazione, con il nome se c'è. Con `type="group"`, la riga è di tutti e va al centro.
- **Cori:** `ttm:role="x-bg"` dentro la riga.
- **Romaji:** `ttm:role="x-roman"`. **Traduzione:** `ttm:role="x-translation"`.
- **Apple Music:** vengono letti anche la traduzione e il romaji dell'intestazione, collegati a ogni riga dal suo `itunes:key`.
- **Tempi:** `12.34s`, `00:12.340` o `00:00:12.340`, contati dall'inizio del brano. Ogni riga ha bisogno di `begin` e di `end` o `dur`.

Durante l'importazione, scegli **Testo parola per parola** se in tutte le righe le parole hanno i tempi. Altrimenti scegli **Testi**, che conserva solo le righe.

## Altri formati

SRT, ASS, QRC, KRC e YRC vanno prima convertiti in uno dei formati qui sopra.

Tutte le varianti e le regole sono nel [riferimento completo](LYRICS_REFERENCE.md), in inglese.
