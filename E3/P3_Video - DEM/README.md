# E3 · Reproductor de vídeo con Media3 ExoPlayer

Sesión 3 (09/12) · Carpeta de entrega: `UD3/E3`.

Reproductor multimedia con lista de reproducción (vídeo local en `res/raw` y vídeo remoto por HTTPS), subtítulos WebVTT, gestión de errores con reintento y conservación del estado de reproducción en el ciclo de vida y al girar la pantalla.

## Funcionalidades implementadas

### Nivel 1 y Nivel 2 · Reproducción y lista
- **Vista y reproductor:** `PlayerView` vinculado a una instancia de `ExoPlayer`, con controles integrados, indicador de carga (`show_buffering`) y capa de subtítulos.
- **Lista de reproducción (`setMediaItems`):** Combina un vídeo local (`android.resource://.../raw/video_prueba`) y un vídeo remoto (`BigBuckBunny_320x180.mp4` por HTTPS).
- **Navegación:** Botones **Anterior** y **Siguiente** conectados a `seekToPreviousMediaItem()` y `seekToNextMediaItem()`.
- **Estados en español (`Player.Listener`):** Actualiza la interfaz en tiempo real según el estado del reproductor (`Sin preparar`, `Cargando...`, `Listo`, `Terminado`).

### Retos · Subtítulos, reintentar y girar
- **Subtítulos WebVTT (`subtitulos.vtt`):** Integrados en el vídeo local mediante `MediaItem.SubtitleConfiguration` con tipo `MimeTypes.TEXT_VTT`, idioma `"es"` y selección por defecto (`C.SELECTION_FLAG_DEFAULT`), configurando `noCompress.add("vtt")` en `build.gradle.kts`.
- **Gestión de errores y botón Reintentar:** En `onPlayerError` se traduce `error.errorCode` a un mensaje comprensible (como *"Sin conexión a internet"*) y se muestra el botón **Reintentar**, que vuelve a llamar a `player.prepare()` tras pasar a estado `IDLE`.
- **Ciclo de vida y rotación de pantalla:** El reproductor se crea en `onStart()` y se libera en `onStop()` (`player.release()`). Además, `onSaveInstanceState` guarda el índice, el milisegundo exacto y el estado de reproducción para continuar en el mismo punto al girar el dispositivo.

## Qué remarcar

- `PlayerView` separa la interfaz visual del motor `ExoPlayer` y gestiona automáticamente los controles y la renderización de subtítulos.
- Flujo de estados: `IDLE` › `BUFFERING` › `READY` › `ENDED`. Tras un error el reproductor vuelve a `IDLE`, por lo que reintentar consiste en invocar `prepare()`.
- Prueba de red: al activar el modo avión y pasar al vídeo remoto se captura `ERROR_CODE_IO_NETWORK_CONNECTION_FAILED` y aparece el botón **Reintentar**.

## Fuentes oficiales

- [Android Developers · Media3 ExoPlayer: primeros pasos](https://developer.android.com/media/media3/exoplayer/hello-world "Android Developers Media3 ExoPlayer getting started")
- [Android Developers · Media3 ExoPlayer: eventos del reproductor](https://developer.android.com/media/media3/exoplayer/listening-to-player-events "Android Developers Media3 ExoPlayer player events")
- [Android Developers · Media3 ExoPlayer: listas de reproducción](https://developer.android.com/media/media3/exoplayer/playlists "Android Developers Media3 ExoPlayer playlists")
- [Android Developers · Media3 ExoPlayer: formatos admitidos](https://developer.android.com/media/media3/exoplayer/supported-formats "Android Developers Media3 ExoPlayer supported formats")
- [Android Developers · Versiones de Media3](https://developer.android.com/jetpack/androidx/releases/media3 "Android Developers Media3 releases")
