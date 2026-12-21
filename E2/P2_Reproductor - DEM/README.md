# E2 · Lista de reproducción (`MediaPlayer` como máquina de estados)

Sesión 2 (miércoles 02/12) · Carpeta de entrega: `UD3/E2`.

Aplicación desarrollada en **Java** para **Android** (Módulo PMDM · 2º DAM) que amplía el proyecto base `P2_Reproductor` implementando una lista de reproducción circular tolerante a errores, barra de progreso sincronizada, animación del disco y conservación de estado al girar la pantalla.

---

## ✅ Niveles completados

- [x] **Nivel 1 · Barra de progreso y tiempo:** `SeekBar` sincronizada cada 200 ms mediante `Handler` que permite saltar de posición (`fromUser`) y muestra el tiempo transcurrido/total (`0:12 / 0:20`).
- [x] **Nivel 2 · Lista con anterior y siguiente:** Lista circular de pistas con botones **Anterior** y **Siguiente**, indicador de posición (`1/4 · Título`) y salto automático a la siguiente pista al finalizar (`setOnCompletionListener`).
- [x] **Reto · Una pista dañada no rompe nada:**
    - Inclusión de `pista_rota.mp3` en la lista; al llegar a ella, `setOnErrorListener` muestra un aviso (`Toast`) y salta automáticamente a la siguiente pista sin cerrar la aplicación.
    - Disco animado con `ObjectAnimator` que gira únicamente mientras el audio está en reproducción (`REPRODUCIENDO`).
    - Conservación de la pista actual al girar la pantalla mediante `onSaveInstanceState()`.

---

## 📸 Captura de pantalla

![Captura de la aplicación E2](captura_e2.png)


---

## ❓ Pregunta teórica: ¿Qué pasa si `onError` devuelve `false`?

En `MediaPlayer.OnErrorListener`, el valor de retorno de `onError(MediaPlayer mp, int what, int extra)` indica si la aplicación ha gestionado el error o no:

- **Si devuelve `false`:** Android interpreta que **el error no ha sido gestionado** por el programador. Como consecuencia, el sistema **dispara automáticamente el `OnCompletionListener` (`onCompletion()`)** como si la pista hubiera terminado con éxito.
- **Problema en una lista de reproducción:** Si tienes configurado `onCompletion` para pasar a la siguiente pista (o reiniciar la reproducción), devolver `false` provocará un comportamiento erróneo o un bucle descontrolado al mezclarse la lógica de fin de canción con la de fallo de archivo. Por eso devolvemos **`true`**, indicando que ya hemos tratado el fallo y evitando que se ejecute `onCompletion()`.

---

## 🛠️ Qué remarcar

- **Máquina de estados:** Cada transición (`INACTIVO › PREPARANDO › PREPARADO › REPRODUCIENDO › PAUSADO / COMPLETADO / ERROR`) se muestra en pantalla y en Logcat (`tag:E2`) para evitar llamadas inválidas que lanzarían `IllegalStateException`.
- **Preparación asíncrona (`prepareAsync()`):** Evita bloquear el hilo principal de interfaz mientras se decodifica el recurso.
- **Sincronización de animación:** `giro.pause()` y `giro.resume()` mantienen el movimiento del disco acoplado exactamente al estado del audio.

---

## 📚 Fuentes oficiales

- [Android Developers · MediaPlayer (referencia y diagrama de estados)](https://developer.android.com/reference/android/media/MediaPlayer)
- [Android Developers · MediaPlayer overview](https://developer.android.com/media/platform/mediaplayer)
- [Android Developers · Animación de propiedades](https://developer.android.com/develop/ui/views/animations/prop-animation)
