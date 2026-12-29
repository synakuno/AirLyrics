# Política de privacidad de AirLyrics+

[English](PRIVACY.md) · [Español](PRIVACY.es.md) · [日本語](PRIVACY.ja.md) · [한국어](PRIVACY.ko.md) · [Français](PRIVACY.fr.md) · [Deutsch](PRIVACY.de.md) · [Italiano](PRIVACY.it.md) · [Русский](PRIVACY.ru.md) · [简体中文](PRIVACY.zh-CN.md) · [繁體中文](PRIVACY.zh-TW.md)

*Última actualización: 28 de diciembre de 2026*

AirLyrics+ es una modificación no oficial de [AirLyrics](https://github.com/AirLyrics/AirLyrics). Muestra
la letra sincronizada de la canción que está sonando. Esta política se refiere solo a AirLyrics+.

## En resumen

- Nadie detrás de AirLyrics+ recibe datos de la app. No tiene servidor, cuentas, analíticas, publicidad ni
  informes de errores.
- Para encontrar letras, la app habla directamente con las fuentes que estén activadas. Estas reciben la canción
  y, como cualquier página web, la dirección IP.
- Todo lo demás se queda en el móvil.

## Permisos

Cada permiso se pide solo cuando una función lo necesita.

| Permiso | Para qué sirve |
| --- | --- |
| Mostrar sobre otras apps | Muestra la letra por encima de otras apps |
| Acceso a notificaciones | Detecta el reproductor, la canción, el artista, el álbum, la posición y los controles de la música que suena. El contenido de las notificaciones no se guarda ni se envía |
| Notificaciones | Muestra la notificación que mantiene la letra en marcha y la letra en el reproductor de la pantalla de bloqueo |
| Accesibilidad (opcional) | Dibuja la tarjeta de la letra sobre la pantalla de bloqueo |
| Acceso a datos de uso (opcional) | Comprueba si las apps elegidas en Alcance de visualización están a la vista |
| Internet | Busca letras, descarga las fuentes tipográficas que se elijan, inicia sesión en Apple Music y busca actualizaciones |
| Instalar apps desconocidas | Pide a Android que instale una actualización descargada desde la app |

### El permiso de accesibilidad

Está desactivado de serie y solo hace falta para la tarjeta de la pantalla de bloqueo. Mientras la tarjeta se usa
ahí, la app comprueba qué partes de la interfaz de Android están a la vista, por su nombre interno, para esconder la
tarjeta mientras las notificaciones están abiertas. No lee su texto, no mira otras apps, no ve lo que se
escribe y no pulsa nada. Lo que comprueba no se guarda ni se envía.

## Qué se queda en el móvil

Los ajustes, el reproductor elegido, las apps de Alcance de visualización, las letras guardadas y en caché, las
fuentes tipográficas importadas y una copia del archivo de letras si se usa. Las letras también pueden estar en una carpeta
elegida por el usuario.

La copia de seguridad de Android está desactivada para la app. Estos datos salen del móvil solo si el usuario los
exporta, los comparte o copia la carpeta.

## Qué se envía al buscar letras

Según la fuente y la búsqueda, una petición puede incluir el título, el artista, el álbum y la duración de la
canción, el texto escrito en la búsqueda o el identificador de la canción o de la letra en ese servicio.

| Servicio | Cuándo se usa |
| --- | --- |
| LRCLIB, Musixmatch, NetEase Cloud Music, QQ Music, KuGou, Unison | Al buscar con ellos activados |
| AMLL TTML DB (alojado en GitHub) | Al buscar con él activado |
| lrc.red, Better Lyrics, LiriQo | Al buscar con ellos activados. Empiezan apagados |
| Catálogo de iTunes y QQ Music | Para reconocer una canción con otros títulos |
| Apple Music | Solo después de iniciar sesión |
| Archivo de letras de GitHub (`synakuno/ttml-archive-es`) | Solo con su interruptor encendido. Se descarga el archivo entero y se busca en el móvil, así que GitHub no sabe qué canción suena |

El interruptor del archivo empieza encendido con la app en español y apagado en los demás idiomas. Mientras está
encendido, la app comprueba cada pocos minutos si hay cambios en GitHub a medida que suenan canciones.

lrc.red, Better Lyrics y LiriQo reciben también el nombre y la versión de la app, como piden esos servicios. Ese
texto es igual en todos los móviles y no identifica a nadie. LiriQo traslada la búsqueda a otros servicios de
letras, como PetitLyrics, Musixmatch o KuGou.

Esta edición no incluye la clave que necesita la fuente Spicy Lyrics, así que no está disponible.

Estos servicios son independientes y tienen sus propias políticas de privacidad. Varios no ofrecen un servicio
oficial para apps como esta, así que pueden cambiar o dejar de funcionar.

## Apple Music

Iniciar sesión es opcional y se hace en la página de Apple. La app no ve la contraseña. Guarda cifrados en
el móvil el código de acceso resultante y la región de la tienda, y envía ese código solo a Apple para comprobar la
cuenta y pedir letras. Al cerrar sesión se borran los dos. Las cookies de la página de Apple pueden quedar en el visor
web de Android hasta que se borren los datos de la app.

## Actualizaciones y fuentes tipográficas

La app busca versiones nuevas en GitHub aproximadamente una vez al día. La descarga empieza solo al tocar
**Actualizar**, se verifica antes de usarla y Android pregunta antes de instalarla. Las fuentes que ofrece la app se
descargan de GitHub cuando se eligen.

## Menores

La app no está dirigida a menores y no recopila datos de nadie.

## Cambios y contacto

Los cambios de esta política se publican en este archivo y su historial es público. Las preguntas se pueden enviar por
[GitHub Issues](https://github.com/synakuno/AirLyrics-Plus/issues).
