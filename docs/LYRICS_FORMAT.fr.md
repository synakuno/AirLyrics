# Formats de paroles

[English](LYRICS_FORMAT.md) · [Español](LYRICS_FORMAT.es.md) · [日本語](LYRICS_FORMAT.ja.md) · [한국어](LYRICS_FORMAT.ko.md) · [Français](LYRICS_FORMAT.fr.md) · [Deutsch](LYRICS_FORMAT.de.md) · [Italiano](LYRICS_FORMAT.it.md) · [Русский](LYRICS_FORMAT.ru.md) · [简体中文](LYRICS_FORMAT.zh-CN.md) · [繁體中文](LYRICS_FORMAT.zh-TW.md)

> Cette traduction n'a pas été relue par une personne dont c'est la langue maternelle. En cas de différence, la [version anglaise](LYRICS_FORMAT.md) fait foi. Les corrections sont les bienvenues.

AirLyrics+ importe des fichiers `.lrc`, `.ttml` et `.txt`. Pour les voix et le romaji, le mieux est un TTML synchronisé mot à mot.

| Fichier | Ce qu'il permet |
| --- | --- |
| `.txt` | Du texte sans minutage. On peut l'enregistrer et le modifier, mais pas l'afficher en flottant |
| `.lrc` | Des lignes ou des mots minutés, et la traduction |
| `.ttml` | La même chose, plus les chanteurs, les chœurs et le romaji |

## LRC par lignes

Un temps par ligne, sous la forme `[mm:ss.xx]` : minutes, secondes et centièmes.

```lrc
[00:12.34]This is a lyric line
[00:15.60]This is the next lyric line
```

## Traduction

Sur la même ligne, avec ` / ` entre les deux, ou sur une autre ligne avec le même temps. La première est l'originale.

```lrc
[00:12.34]大好きだって / I love you
```

```lrc
[00:12.34]大好きだって
[00:12.34]I love you
```

## LRC mot à mot

Le temps de la ligne, puis un temps pour chaque mot. Le dernier indique la fin du mot final. La traduction va sur une autre ligne.

```lrc
[00:12.34]<00:12.34>大<00:12.60>好き<00:12.95>だって<00:13.60>
[00:12.34]I love you
```

Le LRC littéral de LDDC, qui n'utilise que des crochets, fonctionne aussi.

## TTML mot à mot

Cet exemple contient deux chanteurs, un chœur, du romaji et une traduction :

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

- **Chanteurs :** `ttm:agent` dans l'en-tête, avec le nom s'il existe. Avec `type="group"`, la ligne est chantée par tous et va au centre.
- **Chœurs :** `ttm:role="x-bg"` dans la ligne.
- **Romaji :** `ttm:role="x-roman"`. **Traduction :** `ttm:role="x-translation"`.
- **Apple Music :** la traduction et le romaji de l'en-tête sont lus aussi, reliés à chaque ligne par son `itunes:key`.
- **Temps :** `12.34s`, `00:12.340` ou `00:00:12.340`, comptés depuis le début du morceau. Chaque ligne a besoin de `begin`, et de `end` ou `dur`.

À l'importation, choisissez **Paroles mot à mot** si toutes les lignes ont leurs mots minutés. Sinon, choisissez **Paroles**, qui ne garde que les lignes.

## Autres formats

SRT, ASS, QRC, KRC et YRC doivent d'abord être convertis dans l'un des formats ci-dessus.

Toutes les variantes et les règles sont dans la [référence complète](LYRICS_REFERENCE.md), en anglais.
