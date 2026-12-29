# Formatos de letra

[English](LYRICS_FORMAT.md) · [Español](LYRICS_FORMAT.es.md) · [日本語](LYRICS_FORMAT.ja.md) · [한국어](LYRICS_FORMAT.ko.md) · [Français](LYRICS_FORMAT.fr.md) · [Deutsch](LYRICS_FORMAT.de.md) · [Italiano](LYRICS_FORMAT.it.md) · [Русский](LYRICS_FORMAT.ru.md) · [简体中文](LYRICS_FORMAT.zh-CN.md) · [繁體中文](LYRICS_FORMAT.zh-TW.md)

AirLyrics+ importa archivos `.lrc`, `.ttml` y `.txt`. Para tener voces y romaji, lo mejor es un TTML sincronizado por palabras.

| Archivo | Qué permite |
| --- | --- |
| `.txt` | Texto sin tiempos. Se puede guardar y editar, pero no mostrar flotando |
| `.lrc` | Líneas o palabras con tiempos, y traducción |
| `.ttml` | Lo mismo, más cantantes, coros y romaji |

## LRC por líneas

Un tiempo por línea, como `[mm:ss.xx]`: minutos, segundos y centésimas.

```lrc
[00:12.34]This is a lyric line
[00:15.60]This is the next lyric line
```

## Traducción

En la misma línea, con ` / ` entre las dos, o en otra línea con el mismo tiempo. La primera es la original.

```lrc
[00:12.34]大好きだって / I love you
```

```lrc
[00:12.34]大好きだって
[00:12.34]I love you
```

## LRC palabra por palabra

El tiempo de la línea y después uno por cada palabra. El último indica cuándo termina la palabra final. La traducción va en otra línea.

```lrc
[00:12.34]<00:12.34>大<00:12.60>好き<00:12.95>だって<00:13.60>
[00:12.34]I love you
```

También sirve el LRC literal de LDDC, que solo usa corchetes.

## TTML palabra por palabra

Este ejemplo tiene dos cantantes, un coro, romaji y traducción:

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

- **Cantantes:** `ttm:agent` en la cabecera, con su nombre si lo hay. Con `type="group"`, la línea es de todos y va en el centro.
- **Coros:** `ttm:role="x-bg"` dentro de la línea.
- **Romaji:** `ttm:role="x-roman"`. **Traducción:** `ttm:role="x-translation"`.
- **Apple Music:** también se leen la traducción y el romaji de la cabecera, unidos a cada línea por su `itunes:key`.
- **Tiempos:** `12.34s`, `00:12.340` o `00:00:12.340`, contados desde el principio de la canción. Cada línea necesita `begin` y además `end` o `dur`.

Al importar, hay que elegir **Letras palabra por palabra** si todas las líneas tienen sus palabras con tiempos. Si no, **Letras**, que conserva solo las líneas.

## Otros formatos

SRT, ASS, QRC, KRC y YRC hay que convertirlos antes a uno de los anteriores.

Todas las variantes y reglas están en la [referencia completa](LYRICS_REFERENCE.md), en inglés.
