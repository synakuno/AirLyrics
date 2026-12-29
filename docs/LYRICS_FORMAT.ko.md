# 가사 형식

[English](LYRICS_FORMAT.md) · [Español](LYRICS_FORMAT.es.md) · [日本語](LYRICS_FORMAT.ja.md) · [한국어](LYRICS_FORMAT.ko.md) · [Français](LYRICS_FORMAT.fr.md) · [Deutsch](LYRICS_FORMAT.de.md) · [Italiano](LYRICS_FORMAT.it.md) · [Русский](LYRICS_FORMAT.ru.md) · [简体中文](LYRICS_FORMAT.zh-CN.md) · [繁體中文](LYRICS_FORMAT.zh-TW.md)

> 이 번역은 원어민의 검토를 받지 않았습니다. 내용이 다르면 [영어판](LYRICS_FORMAT.md)을 기준으로 합니다. 잘못된 부분을 알려 주시면 감사하겠습니다.

AirLyrics+는 `.lrc`, `.ttml`, `.txt` 파일을 가져올 수 있습니다. 보컬 구분과 로마자까지 쓰려면 단어별로 싱크를 맞춘 TTML이 가장 좋습니다.

| 파일 | 가능한 것 |
| --- | --- |
| `.txt` | 시간 정보가 없는 텍스트. 저장하고 편집할 수 있지만 화면에 띄울 수는 없습니다 |
| `.lrc` | 줄 또는 단어별 시간과 번역 |
| `.ttml` | 위 내용에 더해 가수, 코러스, 로마자 |

## 줄 단위 LRC

한 줄에 시간 하나를 `[mm:ss.xx]`(분, 초, 100분의 1초) 형식으로 씁니다.

```lrc
[00:12.34]This is a lyric line
[00:15.60]This is the next lyric line
```

## 번역

같은 줄에 ` / `로 나누어 쓰거나 같은 시간의 다른 줄에 씁니다. 먼저 쓴 쪽이 원문입니다.

```lrc
[00:12.34]大好きだって / I love you
```

```lrc
[00:12.34]大好きだって
[00:12.34]I love you
```

## 단어별 LRC

줄의 시간을 쓰고 단어마다 시간을 붙입니다. 마지막 시간은 마지막 단어가 끝나는 때입니다. 번역은 다른 줄에 씁니다.

```lrc
[00:12.34]<00:12.34>大<00:12.60>好き<00:12.95>だって<00:13.60>
[00:12.34]I love you
```

대괄호만 사용하는 LDDC의 축자 LRC도 사용할 수 있습니다.

## 단어별 TTML

가수 두 명, 코러스, 로마자, 번역이 들어 있는 예시입니다.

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

- **가수:** 헤더의 `ttm:agent`. 이름이 있으면 함께 읽습니다. `type="group"`인 줄은 모두가 부르는 부분으로 가운데에 표시됩니다.
- **코러스:** 줄 안의 `ttm:role="x-bg"`.
- **로마자:** `ttm:role="x-roman"`. **번역:** `ttm:role="x-translation"`.
- **Apple Music:** 헤더에 있는 번역과 로마자도 `itunes:key`로 각 줄과 연결해 읽습니다.
- **시간:** `12.34s`, `00:12.340`, `00:00:12.340` 형식이며 곡의 처음부터 셉니다. 줄마다 `begin`과 함께 `end` 또는 `dur`가 필요합니다.

가져올 때 모든 줄에 단어별 시간이 있으면 **단어별 가사** 항목을, 그렇지 않으면 줄만 남기는 **가사** 항목을 고르세요.

## 다른 형식

SRT, ASS, QRC, KRC, YRC는 먼저 위 형식 중 하나로 변환해야 합니다.

모든 형식과 규칙은 [전체 참고 문서](LYRICS_REFERENCE.md)(영어)에 있습니다.
