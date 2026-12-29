# Форматы текстов

[English](LYRICS_FORMAT.md) · [Español](LYRICS_FORMAT.es.md) · [日本語](LYRICS_FORMAT.ja.md) · [한국어](LYRICS_FORMAT.ko.md) · [Français](LYRICS_FORMAT.fr.md) · [Deutsch](LYRICS_FORMAT.de.md) · [Italiano](LYRICS_FORMAT.it.md) · [Русский](LYRICS_FORMAT.ru.md) · [简体中文](LYRICS_FORMAT.zh-CN.md) · [繁體中文](LYRICS_FORMAT.zh-TW.md)

> Этот перевод не проверял носитель языка. При расхождениях верной считается [английская версия](LYRICS_FORMAT.md). Исправления приветствуются.

AirLyrics+ импортирует файлы `.lrc`, `.ttml` и `.txt`. Для голосов и ромадзи лучше всего подходит TTML с пословной синхронизацией.

| Файл | Возможности |
| --- | --- |
| `.txt` | Текст без времени. Его можно сохранить и править, но нельзя показать поверх экрана |
| `.lrc` | Строки или слова с временем и перевод |
| `.ttml` | То же самое, а также исполнители, бэк-вокал и ромадзи |

## LRC по строкам

Одна метка времени на строку в виде `[mm:ss.xx]`: минуты, секунды и сотые доли.

```lrc
[00:12.34]This is a lyric line
[00:15.60]This is the next lyric line
```

## Перевод

В той же строке через ` / ` или в отдельной строке с тем же временем. Первым идёт оригинал.

```lrc
[00:12.34]大好きだって / I love you
```

```lrc
[00:12.34]大好きだって
[00:12.34]I love you
```

## Пословный LRC

Сначала время строки, затем время каждого слова. Последняя метка указывает, когда заканчивается последнее слово. Перевод пишется в отдельной строке.

```lrc
[00:12.34]<00:12.34>大<00:12.60>好き<00:12.95>だって<00:13.60>
[00:12.34]I love you
```

Подходит и дословный LRC из LDDC, где используются только квадратные скобки.

## Пословный TTML

В этом примере есть два исполнителя, бэк-вокал, ромадзи и перевод:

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

- **Исполнители:** `ttm:agent` в заголовке, с именем, если оно указано. При `type="group"` строку поют все, и она располагается по центру.
- **Бэк-вокал:** `ttm:role="x-bg"` внутри строки.
- **Ромадзи:** `ttm:role="x-roman"`. **Перевод:** `ttm:role="x-translation"`.
- **Apple Music:** перевод и ромадзи из заголовка тоже читаются и связываются со строками по `itunes:key`.
- **Время:** `12.34s`, `00:12.340` или `00:00:12.340` от начала песни. В каждой строке нужны `begin` и `end` либо `dur`.

При импорте выберите **Пословный текст**, если во всех строках у слов есть время. Если нет, выберите **Тексты**: тогда сохранятся только строки.

## Другие форматы

SRT, ASS, QRC, KRC и YRC нужно сначала преобразовать в один из форматов выше.

Все варианты и правила описаны в [полном справочнике](LYRICS_REFERENCE.md) на английском.
