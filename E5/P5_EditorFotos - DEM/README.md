# Ejercicio E5 · Editor de fotos

Sesión 5 · Unidad 3 (PMDM).

Editor de imágenes en Android con carga eficiente en memoria (`inSampleSize`), ajustes en tiempo real mediante `ColorMatrix` (escala de grises, brillo y contraste), rotación geométrica con `Matrix`, comparativa de compresión (JPEG, PNG y WebP) y exportación a la galería del sistema con `MediaStore`.

## Funcionalidades implementadas

### Nivel 1 · Elegir y pasar a gris
- **Selector de fotos del sistema:** Mediante `ActivityResultContracts.PickVisualMedia` (`ImageOnly.INSTANCE`), el usuario puede elegir imágenes de su galería sin necesidad de solicitar permisos de almacenamiento en tiempo de ejecución.
- **Carga reducida en memoria:** Se realiza una decodificación en dos pasadas (`inJustDecodeBounds = true` para leer dimensiones sin reservar memoria y cálculo de `inSampleSize` en potencia de 2) para que el lado mayor quede por debajo de `1080 px`, registrando en `Logcat` el factor `inSampleSize` aplicado.
- **Escala de grises:** Interruptor (`SwitchMaterial`) que aplica `setSaturation(0f)` sobre la matriz de color.

### Nivel 2 · Brillo, contraste y rotar
- **Brillo y contraste en tiempo real:** Dos barras deslizantes (`SeekBar`) que modifican el brillo (`-100` a `100`) y el contraste (`0.5` a `2.0`) combinándolos con la escala de grises en una única matriz `ColorMatrix` de 4×5 (`t = (1 - c) * 128 + b` y `postConcat`).
- **Rotación:** Botón para girar la imagen `90°` de forma acumulativa utilizando `Matrix` y `postRotate(90f)`.

### Reto · Comparar formatos y guardar en la galería
- **Barra de calidad y comparativa:** `SeekBar` de calidad (`5%` a `100%`) y botón **Comparar** que comprime el `Bitmap` actual en **JPEG**, **PNG** y **WebP** (`WEBP_LOSSY` desde Android 11), midiendo el tamaño resultante en KB y el tiempo de codificación en milisegundos.
- **Guardado en galería (`MediaStore`):** En Android 10 (API 29) o superior, el botón **Guardar** inserta la imagen editada directamente en la carpeta pública `Pictures/UD3` mediante `MediaStore` sin requerir permisos de escritura.

## Tabla comparativa de formatos

Resultados obtenidos sobre la imagen de prueba (`paisaje.jpg`, resolución `1600 × 1066 px`, calidad configurada al **80%**):

| Formato | Compresión | Calidad aplicada | Tamaño resultante | Tiempo de codificación |
| :--- | :--- | :---: | :---: | :---: |
| **JPEG** | Con pérdida (*lossy*) | 80% | **38 KB** | **15 ms** |
| **PNG** | Sin pérdida (*lossless*) | Ignorada (100%) | **160 KB** | **79 ms** |
| **WebP** | Con pérdida (`WEBP_LOSSY`) | 80% | **12 KB** | **90 ms** |

### ¿Qué formato usarías para una galería de fotos y cuál para un icono con transparencia? ¿Por qué?

- **Para una galería de fotos: WebP (`WEBP_LOSSY`) o JPEG.**  
  Las fotografías contienen millones de transiciones suaves de color donde una compresión con pérdida reduce drásticamente el peso sin que el ojo humano aprecie degradación. Como demuestra la tabla, **WebP** logra el menor tamaño (**12 KB** frente a 38 KB de JPEG y 160 KB de PNG) manteniendo una calidad visual equivalente, lo que ahorra almacenamiento y ancho de banda; **JPEG** es la alternativa universal más rápida de codificar (**15 ms**).
- **Para un icono con transparencia: PNG (o WebP sin pérdida).**  
  **JPEG no soporta canal alfa (transparencia)**. **PNG** utiliza compresión sin pérdida (*lossless*) y conserva el canal alfa íntegro, manteniendo bordes nítidos, colores planos exactos y fondos totalmente transparentes sin artefactos de compresión.

## Qué remarcar

- Un `Bitmap` en formato `ARGB_8888` ocupa **4 bytes por píxel** (una foto de 12 MP consume unos 48 MB en RAM); decodificarla escalada con `inSampleSize` evita errores `OutOfMemoryError`.
- `PNG` ignora el parámetro `quality` de `Bitmap.compress()` al ser siempre sin pérdida.
- La imagen `paisaje.jpg` incluida en `res/drawable-nodpi` es de uso libre para esta práctica.

## Captura de pantalla

![Ejecución del editor de fotos E5](captura.png)

## Fuentes oficiales

- [Android Developers · Cargar mapas de bits grandes de forma eficiente](https://android.com)
- [Android Developers · Selector de fotos (Photo Picker)](https://android.com)
- [Android Developers · ColorMatrix (referencia)](https://android.com)
- [Android Developers · Bitmap.CompressFormat (referencia)](https://android.com)
- [Android Developers · Acceder a archivos multimedia (MediaStore)](https://android.com)
- [Android Developers · Formatos multimedia admitidos](https://android.com)
