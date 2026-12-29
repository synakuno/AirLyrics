# 歌詞の形式

[English](LYRICS_FORMAT.md) · [Español](LYRICS_FORMAT.es.md) · [日本語](LYRICS_FORMAT.ja.md) · [한국어](LYRICS_FORMAT.ko.md) · [Français](LYRICS_FORMAT.fr.md) · [Deutsch](LYRICS_FORMAT.de.md) · [Italiano](LYRICS_FORMAT.it.md) · [Русский](LYRICS_FORMAT.ru.md) · [简体中文](LYRICS_FORMAT.zh-CN.md) · [繁體中文](LYRICS_FORMAT.zh-TW.md)

> この翻訳はネイティブスピーカーの確認を受けていません。内容に違いがある場合は[英語版](LYRICS_FORMAT.md)が優先されます。誤りの指摘も歓迎します。

AirLyrics+ では `.lrc`、`.ttml`、`.txt` ファイルをインポートできます。ボーカルの分け方やローマ字も使うなら、単語単位で同期した TTML が最適です。

| ファイル | できること |
| --- | --- |
| `.txt` | 時間情報のないテキスト。保存と編集はできますが、フローティング表示はできません |
| `.lrc` | 行または単語ごとの時間情報と翻訳 |
| `.ttml` | 上記に加えて、歌手、バックボーカル、ローマ字 |

## 行単位の LRC

1 行に 1 つの時間を `[mm:ss.xx]`（分、秒、100 分の 1 秒）の形で書きます。

```lrc
[00:12.34]This is a lyric line
[00:15.60]This is the next lyric line
```

## 翻訳

同じ行に ` / ` で区切って書くか、同じ時間の別の行に書きます。先に書いたほうが原文になります。

```lrc
[00:12.34]大好きだって / I love you
```

```lrc
[00:12.34]大好きだって
[00:12.34]I love you
```

## 単語単位の LRC

行の時間のあとに、単語ごとの時間を書きます。最後の時間は、最後の単語が終わるタイミングです。翻訳は別の行に書きます。

```lrc
[00:12.34]<00:12.34>大<00:12.60>好き<00:12.95>だって<00:13.60>
[00:12.34]I love you
```

角かっこだけを使う LDDC の逐字 LRC も読み込めます。

## 単語単位の TTML

歌手 2 人、バックボーカル、ローマ字、翻訳を含む例です。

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

- **歌手：** ヘッダーの `ttm:agent`。名前があれば表示されます。`type="group"` の行は全員のパートとして中央に表示されます。
- **バックボーカル：** 行の中の `ttm:role="x-bg"`。
- **ローマ字：** `ttm:role="x-roman"`。**翻訳：** `ttm:role="x-translation"`。
- **Apple Music：** ヘッダーにある翻訳とローマ字も、`itunes:key` で各行と結び付けて読み込みます。
- **時間：** `12.34s`、`00:12.340`、`00:00:12.340` の形で、曲の先頭から数えます。各行には `begin` と、`end` または `dur` が必要です。

インポートするときは、すべての行に単語の時間があれば**単語同期歌詞**を、なければ行だけを残す**歌詞**を選びます。

## そのほかの形式

SRT、ASS、QRC、KRC、YRC は、先に上のいずれかの形式に変換してください。

すべての書き方と規則は[詳しいリファレンス](LYRICS_REFERENCE.md)（英語）にあります。
