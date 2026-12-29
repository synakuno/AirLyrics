# 歌词格式

[English](LYRICS_FORMAT.md) · [Español](LYRICS_FORMAT.es.md) · [日本語](LYRICS_FORMAT.ja.md) · [한국어](LYRICS_FORMAT.ko.md) · [Français](LYRICS_FORMAT.fr.md) · [Deutsch](LYRICS_FORMAT.de.md) · [Italiano](LYRICS_FORMAT.it.md) · [Русский](LYRICS_FORMAT.ru.md) · [简体中文](LYRICS_FORMAT.zh-CN.md) · [繁體中文](LYRICS_FORMAT.zh-TW.md)

> 本译文未经母语者审校。如有出入，以[英文版](LYRICS_FORMAT.md)为准。欢迎指正。

AirLyrics+ 可以导入 `.lrc`、`.ttml` 和 `.txt` 文件。如需声部和罗马音，推荐使用逐字同步的 TTML。

| 文件 | 支持的内容 |
| --- | --- |
| `.txt` | 没有时间信息的文本，可以保存和编辑，但无法悬浮显示 |
| `.lrc` | 逐行或逐字的时间，以及翻译 |
| `.ttml` | 同上，另外支持歌手、和声与罗马音 |

## 逐行 LRC

每行一个时间，格式为 `[mm:ss.xx]`，即分、秒和百分之一秒。

```lrc
[00:12.34]This is a lyric line
[00:15.60]This is the next lyric line
```

## 翻译

写在同一行并用 ` / ` 隔开，或另起一行并使用相同的时间。写在前面的是原文。

```lrc
[00:12.34]大好きだって / I love you
```

```lrc
[00:12.34]大好きだって
[00:12.34]I love you
```

## 逐字 LRC

先写整行的时间，再为每个字词写一个时间。最后一个时间表示最后一个字词的结束时刻。翻译另起一行。

```lrc
[00:12.34]<00:12.34>大<00:12.60>好き<00:12.95>だって<00:13.60>
[00:12.34]I love you
```

也支持只使用方括号的 LDDC 逐字 LRC。

## 逐字 TTML

下面的示例包含两位歌手、和声、罗马音和翻译：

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

- **歌手：** 头部的 `ttm:agent`，如有名字会一并读取。标有 `type="group"` 的行由所有人演唱，显示在中间。
- **和声：** 行内的 `ttm:role="x-bg"`。
- **罗马音：** `ttm:role="x-roman"`。**翻译：** `ttm:role="x-translation"`。
- **Apple Music：** 头部中的翻译和罗马音也会读取，并通过 `itunes:key` 与各行对应。
- **时间：** 可写作 `12.34s`、`00:12.340` 或 `00:00:12.340`，从歌曲开头算起。每行需要 `begin`，以及 `end` 或 `dur`。

导入时，如果每一行都有逐字时间，请选择**逐字歌词**；否则请选择只保留整行的**歌词**。

## 其他格式

SRT、ASS、QRC、KRC 和 YRC 需要先转换为以上格式之一。

所有写法和规则请参阅[完整参考](LYRICS_REFERENCE.md)（英文）。
