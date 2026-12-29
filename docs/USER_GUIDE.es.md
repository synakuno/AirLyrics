# Guía de uso de AirLyrics+

[English](USER_GUIDE.md) · [Español](USER_GUIDE.es.md) · [日本語](USER_GUIDE.ja.md) · [한국어](USER_GUIDE.ko.md) · [Français](USER_GUIDE.fr.md) · [Deutsch](USER_GUIDE.de.md) · [Italiano](USER_GUIDE.it.md) · [Русский](USER_GUIDE.ru.md) · [简体中文](USER_GUIDE.zh-CN.md) · [繁體中文](USER_GUIDE.zh-TW.md)

## Primer uso

1. En **Ajustes > Sistema**, activar **Acceso a notificaciones** y **Superposición**.
2. Poner una canción y elegir su reproductor en **Medios**.
3. Abrir **Flotante**, elegir arriba **Tarjeta** o **Flotante** y tocar **Mostrar**.

Si Android dice que un ajuste está restringido, hay que abrir la información de la app, tocar el menú de tres puntos y permitir los ajustes restringidos.

El reproductor queda elegido para la próxima vez. Si la lista de **Medios** está vacía, conviene poner música y comprobar **Acceso a notificaciones**.

## La tarjeta

- **Al tocarla** se puede pausar, cambiar de canción, moverse por ella y abrir los ajustes rápidos.
- **Al deslizar hacia arriba** se recoge y **hacia abajo** vuelve. Para eso, **Moverla con el dedo** tiene que estar apagado.
- **Para moverla**, activar **Moverla con el dedo** en **Flotante > Posición**. **Restablecer posición** la devuelve a su sitio.
- **Visualización de letras** tiene el romaji, la traducción, las voces y los nombres de los cantantes.
- **Animación** y **Apariencia** tienen los efectos, el tamaño, el fondo, la opacidad, el modo de una sola línea y ocultarla en los silencios.

## La pantalla de bloqueo

En **Flotante > Pantalla de bloqueo** se elige una de las dos:

- **Reproductor**: la letra va en el título del reproductor del sistema y, en los Samsung, en la Now Bar.
- **Tarjeta**: el karaoke completo. Necesita el permiso de accesibilidad de AirLyrics+. Si la app del banco se queja, es mejor usar **Reproductor**.

Con la ventana flotante, esta opción está en **Flotante > Control de visualización**.

## La ventana flotante

- **Contenido**: original, traducción o las dos, y en qué orden.
- **Letras palabra por palabra**: la animación de las palabras, el romaji y las voces.
- **Efectos de resaltado**, **Fuente** y **Diseño de ventana**: color, brillo, fuentes propias, tamaño y giro.
- **Preajuste**: guarda el estilo actual. Los propios se borran al mantenerlos pulsados.
- **Traspaso de toques**: los toques pasan a la app de debajo. Para volver a mover la ventana, tocar **Modo de ajuste** en la notificación.

## En los dos modos

- **Desfase de letras**: adelanta o atrasa la letra de la canción actual.
- **Ocultar automáticamente**: esconde la letra cuando la música está en pausa.
- **Alcance de visualización**: la muestra solo en las apps elegidas. Necesita Android 10 o superior y **Acceso de uso**.

## Letras

En **Ajustes > Letras** se eligen las fuentes y se arrastran al orden que se prefiera. La ⚙️ de **Fuentes de letras** abre las opciones de la búsqueda:

- **Preferir romaji y traducción a mi idioma**: junta la letra de una fuente con el romaji y la traducción de otras.
- **Si no hay en mi idioma, usar la traducción al inglés**: aparece al encender la anterior, salvo con la app en inglés.
- **Usar el orden recomendado**: devuelve las fuentes al orden que mejor funciona.
- **Última búsqueda**: enseña qué ha respondido cada fuente para la canción.

La primera vez que suena una canción, todo puede tardar alrededor de medio minuto en juntarse.

**Archivo de letras de GitHub** carga canciones revisadas y traducidas al castellano antes que las demás fuentes. **Cuenta de Apple Music** hace falta para las letras de Apple Music, con suscripción.

### Buscar a mano

1. En **Ajustes > Letras > Letras de la canción actual**, tocar **Buscar letras**.
2. Corregir el título o el artista si hace falta, elegir las fuentes y buscar.
3. Abrir un resultado para verlo y tocar **Aplicar letra**.

En la fuente NetEase, **Probar búsqueda por palabra** busca versiones palabra por palabra en NetEase, KuGou y QQ Music.

## Archivos propios

- **Importar:** **Ajustes > Letras > Importar letras para la canción actual**. Ver los [formatos de letra](LYRICS_FORMAT.es.md).
- **Carpeta:** al desinstalar la app se borra su carpeta de serie. Para conservar las letras, hay que elegir otra en **Carpeta de letras locales > Elegir carpeta de guardado de letras**.
- **Editar:** abrir una canción guardada. **Editar todo** cambia todo el texto y **Cronología** va línea por línea.
- **Varias a la vez:** en **Letras locales recientes > Ver todo**, mantener pulsada una canción y marcar las demás. **Exportar** crea un ZIP. Después de editar sus archivos, **Importar y reemplazar** los devuelve a la app. No hay que borrar las etiquetas `airlyrics-key`, porque dicen de qué canción es cada archivo.

## Actualizaciones

La app busca versiones nuevas aproximadamente una vez al día. En **Ajustes > Acerca de**, tocar el número de versión y después **Actualizar**. Al terminar la descarga, tocar **Instalar** y confirmarlo en Android.

## Si algo falla

- **No sale la letra:** elegir el reproductor en **Medios**, comprobar **Superposición** en **Ajustes > Sistema** y tocar **Mostrar** en **Flotante**.
- **Se esconde a ratos:** revisar **Ocultar automáticamente** y **Alcance de visualización**. Si sigue ocurriendo, poner el uso de batería de AirLyrics+ sin restricciones en los ajustes de Android.
- **Sale la letra de otra canción o sin traducción:** mirar **Última búsqueda** y probar a buscar a mano.
- **Va adelantada o atrasada:** usar **Desfase de letras**.

Para lo demás, se puede abrir un [issue](https://github.com/synakuno/AirLyrics-Plus/issues).
