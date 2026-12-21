# Demo P1 · Sonidos: SoundPool y MediaPlayer

Sesión 1 (lunes 30/11).

Aplicación desarrollada en **Java** para **Android** (Módulo PMDM · 2º DAM) que implementa tres efectos cortos con **SoundPool** y una pista de música con **MediaPlayer** (play, pausa y stop).

## Cómo probarlo

1. Abrir la carpeta en Android Studio (`File › Open`) y ejecutar **app** (compatible con Gradle 8.9 y JDK 17 / 21).
2. Pulsar los tres efectos varias veces seguidas (`BEEP`, `BOING`, `TAMBOR`): se solapan (máx. 4 a la vez).
3. `Play › Pausa › Play` continúa desde el punto donde se detuvo; `Stop › Play` empieza desde el principio.

## Qué remarcar

- **SoundPool** carga los audios decodificados en memoria (hasta 1 MB por muestra) y suena al instante con baja latencia: ideal para efectos de menos de unos segundos.
- **MediaPlayer** va leyendo y decodificando el archivo en streaming: ideal para música y pistas largas sin saturar la memoria RAM.
- **Carga asíncrona:** La carga de `SoundPool` no bloquea el hilo principal; `setOnLoadCompleteListener` avisa cuando cada efecto está listo para reproducirse.
- **Atributos de audio:** Configurado mediante `AudioAttributes` con `USAGE_GAME` y `CONTENT_TYPE_SONIFICATION` para que el sistema gestione el volumen y el enrutamiento adecuados.
- **Ciclo de vida y liberación de memoria:**
    - `onStop()` pausa automáticamente la música si la app pasa a segundo plano.
    - `release()` en `onDestroy()` (y al pulsar *Stop* en `MediaPlayer`): el audio usa recursos nativos y decodificadores de hardware que el recolector de basura de Java no libera por sí solo.
- **Depuración:** Logcat con el filtro `tag:P1` muestra cada paso de carga, cambio de estado y finalización.

## ¿Qué hace `setMaxStreams()` en `SoundPool`?

El método `setMaxStreams(int maxStreams)` define el número máximo de flujos de audio (sonidos) simultáneos que puede reproducir una instancia de `SoundPool` al mismo tiempo.

- **Solapamiento:** Al establecer un valor mayor que 1 (por ejemplo, `4`), si el usuario pulsa un botón repetidamente o varios botones a la vez, los sonidos se mezclan y suenan superpuestos sin interrumpirse.
- **Gestión de límites:** Si se supera el límite configurado (por ejemplo, intentar reproducir un 5.º sonido cuando el máximo es 4), Android detiene automáticamente el flujo activo de menor prioridad (y, a igualdad de prioridad, el más antiguo) para dar paso al nuevo.

## Estructura del proyecto

```text
app/src/main/
├── java/es/dam/pmdm/ud3/p1/
│   └── MainActivity.java        # Lógica de SoundPool, MediaPlayer y ciclo de vida
├── res/
│   ├── layout/
│   │   └── activity_main.xml    # Interfaz con LinearLayout y ViewBinding
│   └── raw/                     # Recursos de audio (efecto_beep, efecto_boing, efecto_tambor, pista1)
└── AndroidManifest.xml          # Configuración de la actividad principal
```

## Fuentes oficiales

- [Android Developers · MediaPlayer overview](https://developer.android.com/media/platform/mediaplayer)
- [Android Developers · SoundPool (referencia)](https://developer.android.com/reference/android/media/SoundPool)
- [Android Developers · AudioAttributes (referencia)](https://developer.android.com/reference/android/media/AudioAttributes)
- [Android Developers · Formatos multimedia admitidos](https://developer.android.com/media/platform/supported-formats)



