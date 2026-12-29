# Ejercicio E4 · Grabadora de notas de voz

Aplicación Android desarrollada en Java para la **Unidad 3 (Multimedia y permisos en tiempo de ejecución)** de Programación Multimedia y de Dispositivos Móviles (PMDM). Permite grabar notas de voz en formato `.m4a`, monitorizar el nivel de entrada del micrófono en tiempo real y reproducir la última grabación realizada.

## Funcionalidades implementadas

### Nivel 1 · Gestión de permisos en tiempo de ejecución
* **Declaración en el manifiesto:** Se incluye `<uses-permission android:name="android.permission.RECORD_AUDIO" />` en `AndroidManifest.xml`.
* **Solicitud contextual:** El permiso no se pide al abrir la aplicación, sino en el momento en que el usuario pulsa el botón **Grabar** mediante `ActivityResultContracts.RequestPermission`.
* **Diálogo explicativo (*Rationale*):** Si el usuario rechazó el permiso previamente, `ActivityCompat.shouldShowRequestPermissionRationale()` devuelve `true` y la app muestra un `AlertDialog` explicando por qué necesita el micrófono antes de volver a lanzar el diálogo del sistema.
* **Degradación elegante:** Si el permiso es denegado, la app no se cierra ni bloquea; informa al usuario en pantalla (`Permiso de micrófono denegado: no se puede grabar`).

### Nivel 2 · Grabación y reproducción de audio
* **Codificación de audio:** Se utiliza `MediaRecorder` configurado con fuente de audio `MIC`, contenedor `MPEG_4` y códec `AAC`, generando archivos con extensión `.m4a`.
* **Almacenamiento específico de la app:** Los audios se guardan mediante `getExternalFilesDir(Environment.DIRECTORY_MUSIC)` con marca de tiempo (`nota_AAAAMMDD_HHMMSS.m4a`). Al ser almacenamiento privado de la aplicación, no requiere permisos de escritura (`WRITE_EXTERNAL_STORAGE`) y se limpia automáticamente al desinstalarla.
* **Interfaz dinámica:** El botón principal alterna su texto entre **Grabar** y **Parar**. Al finalizar la grabación, se muestra el nombre del archivo generado y su tamaño en KB, habilitando el botón **Escuchar la última nota**.
* **Reproducción controlada:** Se emplea `MediaPlayer` para reproducir el último archivo grabado. Al terminar la pista (`OnCompletionListener`), se detiene y libera el reproductor.

### Reto · Monitorización en tiempo real y control de errores
* **Cronómetro y vúmetro (nivel de señal):** Mediante un `Handler` asociado al hilo principal (`Looper.getMainLooper()`), cada **100 ms** se actualiza el contador de tiempo (`0:00`) y una `ProgressBar` horizontal alimentada por `recorder.getMaxAmplitude()` (rango de `0` a `32767`).
* **Protección frente a grabaciones demasiado cortas:** Si se pulsa **Parar** antes de que transcurra 1 segundo, `MediaRecorder.stop()` lanza una `RuntimeException`. La app captura esta excepción, elimina el archivo vacío o corrupto con `delete()` y avisa al usuario (`Grabación demasiado corta`).
* **Gestión del ciclo de vida (`onStop`):** Si la aplicación pasa a segundo plano mientras está grabando o reproduciendo, se detiene la operación en curso y se llama a `release()` tanto en `MediaRecorder` como en `MediaPlayer` para liberar el hardware de audio y evitar fugas de memoria.

## Estructura del proyecto

* `AndroidManifest.xml`: Declaración del permiso `RECORD_AUDIO` y configuración de `MainActivity`.
* `MainActivity.java`: Lógica de permisos, ciclo de vida de `MediaRecorder` y `MediaPlayer`, temporizador con `Handler` y manejo de excepciones.
* `res/layout/activity_main.xml`: Interfaz vertical con cronómetro, barra de amplitud, etiqueta de estado y botones de control (enlazados mediante `ViewBinding`).
* `res/values/strings.xml`: Recursos de texto externalizados para estados, botones y diálogos.

## Pruebas y verificación

1. **Micrófono en el emulador:** En *Extended controls (`...`) > Microphone*, se ha activado la opción *Virtual microphone uses host audio input* para capturar audio real desde el equipo anfitrión.
2. **Inspección de archivos:** Las notas generadas pueden comprobarse en Android Studio desde **View > Tool Windows > Device Explorer** en la ruta:
   ```text
   /sdcard/Android/data/es.prometeo.pmdm.ud3.p4/files/Music/
   ```

## Captura de pantalla

![Ejecución de la grabadora de notas de voz](captura.png)

## Documentación de referencia

* [Android Developers · Solicitar permisos en tiempo de ejecución](https://android.com)
* [Android Developers · Descripción general de MediaRecorder](https://android.com)
* [Android Developers · Descripción general de MediaPlayer](https://android.com)
* [Android Developers · Acceso a archivos específicos de la app](https://android.com)
