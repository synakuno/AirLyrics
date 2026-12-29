# 歌詞格式

[English](LYRICS_FORMAT.md) · [Español](LYRICS_FORMAT.es.md) · [日本語](LYRICS_FORMAT.ja.md) · [한국어](LYRICS_FORMAT.ko.md) · [Français](LYRICS_FORMAT.fr.md) · [Deutsch](LYRICS_FORMAT.de.md) · [Italiano](LYRICS_FORMAT.it.md) · [Русский](LYRICS_FORMAT.ru.md) · [简体中文](LYRICS_FORMAT.zh-CN.md) · [繁體中文](LYRICS_FORMAT.zh-TW.md)

> 本譯文未經母語者審閱。如有出入，以[英文版](LYRICS_FORMAT.md)為準。歡迎指正。

AirLyrics+ 可以匯入 `.lrc`、`.ttml` 和 `.txt` 檔案。如需聲部和羅馬拼音，建議使用逐字同步的 TTML。

| 檔案 | 支援的內容 |
| --- | --- |
| `.txt` | 沒有時間資訊的文字，可以儲存和編輯，但無法懸浮顯示 |
| `.lrc` | 逐行或逐字的時間，以及翻譯 |
| `.ttml` | 同上，另外支援歌手、和聲與羅馬拼音 |

## 逐行 LRC

每行一個時間，格式為 `[mm:ss.xx]`，即分、秒和百分之一秒。

```lrc
[00:12.34]This is a lyric line
[00:15.60]This is the next lyric line
```

## 翻譯

寫在同一行並用 ` / ` 隔開，或另起一行並使用相同的時間。寫在前面的是原文。

```lrc
[00:12.34]大好きだって / I love you
```

```lrc
[00:12.34]大好きだって
[00:12.34]I love you
```

## 逐字 LRC

先寫整行的時間，再為每個字詞寫一個時間。最後一個時間表示最後一個字詞的結束時刻。翻譯另起一行。

```lrc
[00:12.34]<00:12.34>大<00:12.60>好き<00:12.95>だって<00:13.60>
[00:12.34]I love you
```

也支援只使用方括號的 LDDC 逐字 LRC。

## 逐字 TTML

下面的範例包含兩位歌手、和聲、羅馬拼音和翻譯：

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

- **歌手：** 標頭的 `ttm:agent`，如有名稱會一併讀取。標有 `type="group"` 的行由所有人演唱，顯示在中間。
- **和聲：** 行內的 `ttm:role="x-bg"`。
- **羅馬拼音：** `ttm:role="x-roman"`。**翻譯：** `ttm:role="x-translation"`。
- **Apple Music：** 標頭中的翻譯和羅馬拼音也會讀取，並透過 `itunes:key` 與各行對應。
- **時間：** 可寫作 `12.34s`、`00:12.340` 或 `00:00:12.340`，從歌曲開頭算起。每行需要 `begin`，以及 `end` 或 `dur`。

匯入時，如果每一行都有逐字時間，請選擇**逐字歌詞**；否則請選擇只保留整行的**歌詞**。

## 其他格式

SRT、ASS、QRC、KRC 和 YRC 需要先轉換為以上格式之一。

所有寫法和規則請參閱[完整參考](LYRICS_REFERENCE.md)（英文）。
