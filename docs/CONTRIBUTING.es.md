# Colaborar en AirLyrics+

[English](https://github.com/synakuno/AirLyrics-Plus/blob/main/docs/CONTRIBUTING.md) · [Español](https://github.com/synakuno/AirLyrics-Plus/blob/main/docs/CONTRIBUTING.es.md) · [日本語](https://github.com/synakuno/AirLyrics-Plus/blob/main/docs/CONTRIBUTING.ja.md) · [한국어](https://github.com/synakuno/AirLyrics-Plus/blob/main/docs/CONTRIBUTING.ko.md) · [Français](https://github.com/synakuno/AirLyrics-Plus/blob/main/docs/CONTRIBUTING.fr.md) · [Deutsch](https://github.com/synakuno/AirLyrics-Plus/blob/main/docs/CONTRIBUTING.de.md) · [Italiano](https://github.com/synakuno/AirLyrics-Plus/blob/main/docs/CONTRIBUTING.it.md) · [Русский](https://github.com/synakuno/AirLyrics-Plus/blob/main/docs/CONTRIBUTING.ru.md) · [简体中文](https://github.com/synakuno/AirLyrics-Plus/blob/main/docs/CONTRIBUTING.zh-CN.md) · [繁體中文](https://github.com/synakuno/AirLyrics-Plus/blob/main/docs/CONTRIBUTING.zh-TW.md)

AirLyrics+ es una edición no oficial de [AirLyrics](https://github.com/AirLyrics/AirLyrics). Es un proyecto personal, mantenido según el tiempo disponible. Los avisos de fallos, las ideas y las correcciones son bienvenidos, en español o en inglés.

## Dónde escribir

| Sobre | Dónde |
| --- | --- |
| Un fallo o una idea para AirLyrics+ | [Issues de este repositorio](https://github.com/synakuno/AirLyrics-Plus/issues) |
| Un error en una letra del archivo de GitHub | [Issues de ttml-archive-es](https://github.com/synakuno/ttml-archive-es/issues) |
| Un fallo que también ocurre en la app original | [Issues de AirLyrics](https://github.com/AirLyrics/AirLyrics/issues), después de comprobarlo en ella |

Los fallos de esta edición no deben enviarse al proyecto original. Si ya hay un aviso sobre lo mismo, conviene añadir ahí los datos nuevos.

## Qué incluir

- **Fallos:** la versión de AirLyrics+, el modelo del móvil, la versión de Android, los pasos, qué se esperaba y qué ocurrió. Una captura o un vídeo corto ayudan.
- **Problemas con una letra:** además, la canción, el artista, la app de música y el momento. En **Ajustes > Letras > ⚙️ > Última búsqueda** se ve qué ha respondido cada fuente.
- **Ideas:** cuándo se usaría y cómo debería funcionar.
- **Traducciones de la app o de esta guía:** el idioma, la pantalla o el documento y el texto que hay que corregir. El japonés, el coreano, el francés, el alemán, el italiano y el ruso no los ha revisado ningún nativo, así que son los que más lo necesitan.

No se deben adjuntar contraseñas, códigos de acceso ni letras completas con derechos de autor.

<a name="antes-de-enviar-un-pr"></a>

## Antes de enviar un pull request

Si el cambio es grande, conviene abrir antes un issue para hablarlo. Los cambios que no sean propios de esta edición pueden encajar mejor en el AirLyrics original.

Hay que revisar todos los cambios y comprobar que funcionan, también el código generado con IA. Los textos nuevos de la app necesitan su versión en cada uno de sus idiomas.

Las comprobaciones de Gradle usan JDK 17:

```bash
./gradlew :app:testDebugUnitTest -Pairlyrics.skipRustBuild=true
bash scripts/check_android_lint.sh
bash scripts/check_localization.sh
bash scripts/check_architecture_boundaries.sh
```

Si se toca la búsqueda de letras, escrita en Rust:

```bash
cd lyrics-core
cargo fmt --check
cargo clippy --all-targets
cargo test
```

Para la lectura de letras, el almacenamiento, la importación o los permisos, hay también [pruebas en un dispositivo](https://github.com/synakuno/AirLyrics-Plus/blob/main/docs/instrumentation-tests.md), explicadas en inglés. Debe ser uno cuyos datos de AirLyrics+ se puedan borrar.

## Agradecimientos

Esta edición parte del trabajo de AndSi-327 y de todas las personas que han colaborado en AirLyrics. Estas traducciones vienen de ahí:

| Idioma | Autor |
| --- | --- |
| Chino tradicional (Taiwán, `zh-TW`) | [bingxyz](https://github.com/bingxyz) |
| Español (`es`) | [NokiaXP](https://github.com/NokiaXP) |
