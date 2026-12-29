# Arquitectura de AirLyrics+

[English](ARCHITECTURE.md) · [Español](ARCHITECTURE.es.md) · [简体中文](ARCHITECTURE.zh-CN.md)

La app está escrita en Kotlin y llama por JNI a un núcleo en Rust, que busca, lee y compara las letras. Está en [`lyrics-core`](../lyrics-core/).

Las órdenes para compilar y comprobar están en la [guía para colaborar](CONTRIBUTING.es.md#antes-de-enviar-un-pr).

## Partes de la app

| Paquete | De qué se encarga |
| --- | --- |
| `app` | Unir las piezas, ciclo de vida, ViewModels y acciones del usuario |
| `ui` | Páginas, componentes e interfaces para la pantalla |
| `media` | Sesiones de reproducción, elección del reproductor y estado de la música |
| `lyrics` | Búsqueda, importación, lectura y almacenamiento de letras, archivo de GitHub y mezcla de fuentes |
| `apple` | Sesión de Apple Music |
| `floating` | Servicio en primer plano, ventana flotante, tarjeta y pantalla de bloqueo |
| `settings` / `displayscope` | Ajustes guardados / reglas para mostrar la letra solo en ciertas apps |
| `core` / `design` / `feedback` / `i18n` | Modelos comunes, diseño, avisos e idiomas |

## Qué pasa cuando suena una canción

```text
App de música → media → Interfaz / FloatingLyricsService
                          → LyricsRepository → Almacenamiento / JNI → Fuentes en Rust
                          → FloatingLyricsRenderer → Ventana flotante
                          → LyricsCardView → Tarjeta, sobre las apps o en la pantalla de bloqueo
                          → LyricsNowBar → Reproductor del sistema y Now Bar
```

El servicio sigue al reproductor elegido. Se descartan los datos y resultados que ya no corresponden a la canción, y una búsqueda a mano va antes que las automáticas.

Al importar, editar o borrar una letra, `LyricsChangedBroadcast` avisa a la interfaz y al servicio para que se actualicen.

El actualizador, en `app/update/`, busca en GitHub versiones estables con etiqueta `v<versión>` y verifica su `AirLyrics-Plus-v<versión>.apk` antes de pasarlo al instalador de Android.

## Qué añade AirLyrics+

| Parte | Dónde está |
| --- | --- |
| Tarjeta de letra: dibujo, ventana y carátula | `floating/LyricsCardView.kt`, `LyricsCardBlock.kt`, `LyricsCardWindow.kt`, `LyricsCardArtwork.kt` |
| Tarjeta en la pantalla de bloqueo, con un servicio de accesibilidad | `floating/LyricsLockScreenService.kt`, `SystemPaneNames.kt` |
| Letra en el reproductor del sistema y la Now Bar | `floating/LyricsNowBar.kt` |
| Archivo de letras de GitHub | `lyrics/archive/` |
| Juntar letra, romaji y traducción de varias fuentes | `lyrics/LyricsCombiner.kt`, `ReadingAids.kt`, `WordTimingUpgrade.kt` |
| Romaji escrito en el móvil | `lyrics/AutomaticRomaji.kt`, `lyrics-core/src/romaji.rs` |
| Colocar el romaji sobre sus sílabas | `lyrics/display/RomajiParts.kt` |
| Reconocer títulos por cómo suenan y por otros nombres | `lyrics-core/src/phonetic.rs`, `aliases.rs`, `apple.rs` |
| El resultado que se ve en **Última búsqueda** | `lyrics/LyricsSearchReport.kt` |

## Límites entre paquetes

Cada paquete solo puede usar los que le permite `scripts/architecture/policy.json`. La tabla completa se genera sola y está en la [versión inglesa](ARCHITECTURE.md#package-boundaries).

`scripts/check_architecture_boundaries.sh` comprueba que se cumple. Necesita JDK 17 y Python 3.10 o superior. Al añadir un paquete o permitir una dependencia, hay que explicar el motivo en ese archivo y ejecutar el script con `--update-docs`.

## Estado y almacenamiento

- `MainActivity` crea `MainGraph`, que une las piezas. `MainViewModel` guarda el estado de la interfaz.
- `LyricsStorage` gestiona las letras en el almacenamiento de la app o en la carpeta elegida. Escribe de una en una, actualiza a la vez los tiempos por palabras y el LRC, e intenta deshacer los cambios si algo falla.
- Que la letra esté activada se guarda aparte de que se vea. Una pausa o una regla de visualización pueden esconderla sin desactivarla.
- `settings/store/` lee y escribe los ajustes. Los textos están en los recursos de Android, y `assets/` tiene los textos largos y el historial de versiones.

## Fuentes de letras

- **Orden y puntuación:** las letras importadas a mano van primero. Cómo se compara cada resultado con la canción se explica en la [referencia de coincidencias](lyrics-matching.md), en inglés.
- **Búsqueda a mano por palabras:** usa los catálogos de NetEase, KuGou y QQ Music. El [protocolo](../lyrics-core/MANUAL_WORD_LYRICS.md) está en inglés.
- **Spicy Lyrics:** las versiones de AirLyrics+ no incluyen su clave, así que esa fuente no está disponible. El código se conserva por si alguien compila la app con una clave propia, que nunca debe subirse al repositorio.
