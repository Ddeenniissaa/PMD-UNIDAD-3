package es.prometeo.pmdm.ud3.p5;

import android.content.ContentValues;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Canvas;
import android.graphics.ColorMatrix;
import android.graphics.ColorMatrixColorFilter;
import android.graphics.Matrix;
import android.graphics.Paint;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.Environment;
import android.os.SystemClock;
import android.provider.MediaStore;
import android.util.Log;
import android.widget.SeekBar;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.PickVisualMediaRequest;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AppCompatActivity;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

import es.prometeo.pmdm.ud3.p5.databinding.ActivityMainBinding;

public class MainActivity extends AppCompatActivity {

    private static final String TAG = "E5";

    private ActivityMainBinding binding;
    private Bitmap baseRotada; // Imagen original con las rotaciones aplicadas
    private Bitmap actual;     // Imagen final tras aplicar brillo, contraste y gris

    private float brillo = 0f;     // Rango: -100 a 100
    private float contraste = 1f;  // Rango: 0.5 a 2.0
    private boolean gris = false;
    private int calidad = 80;      // Rango: 5 a 100

    private final ActivityResultLauncher<PickVisualMediaRequest> elegirFoto =
            registerForActivityResult(new ActivityResultContracts.PickVisualMedia(), uri -> {
                if (uri != null) cargarDesdeUri(uri);
                else Log.d(TAG, "No se eligió ninguna foto");
            });

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityMainBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        // Cargar imagen inicial de ejemplo
        cargarNuevaImagen(BitmapFactory.decodeResource(getResources(), R.drawable.paisaje));

        // Nivel 1: Botón Elegir foto
        binding.btnElegir.setOnClickListener(v -> elegirFoto.launch(
                new PickVisualMediaRequest.Builder()
                        .setMediaType(ActivityResultContracts.PickVisualMedia.ImageOnly.INSTANCE)
                        .build()));

        // Nivel 1: Interruptor Escala de grises
        binding.switchGris.setOnCheckedChangeListener((buttonView, isChecked) -> {
            gris = isChecked;
            aplicarAjustes();
        });

        // Nivel 2: SeekBar Brillo (progress 0..200 -> -100..100)
        binding.seekBrillo.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override
            public void onProgressChanged(SeekBar seekBar, int progress, boolean fromUser) {
                brillo = progress - 100f;
                binding.txtBrillo.setText(getString(R.string.brillo, (int) brillo));
                aplicarAjustes();
            }

            @Override
            public void onStartTrackingTouch(SeekBar seekBar) {
            }

            @Override
            public void onStopTrackingTouch(SeekBar seekBar) {
            }
        });

        // Nivel 2: SeekBar Contraste (progress 0..150 -> 0.5..2.0)
        binding.seekContraste.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override
            public void onProgressChanged(SeekBar seekBar, int progress, boolean fromUser) {
                contraste = 0.5f + (progress / 100f);
                binding.txtContraste.setText(getString(R.string.contraste, contraste));
                aplicarAjustes();
            }

            @Override
            public void onStartTrackingTouch(SeekBar seekBar) {
            }

            @Override
            public void onStopTrackingTouch(SeekBar seekBar) {
            }
        });

        // Nivel 2: Botón Rotar 90°
        binding.btnRotar.setOnClickListener(v -> {
            if (baseRotada == null) return;
            baseRotada = rotar(baseRotada, 90f);
            aplicarAjustes();
        });

        // Reto: SeekBar Calidad (progress 0..95 -> 5..100)
        binding.seekCalidad.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override
            public void onProgressChanged(SeekBar seekBar, int progress, boolean fromUser) {
                calidad = progress + 5;
                binding.txtCalidad.setText(getString(R.string.calidad, calidad));
            }

            @Override
            public void onStartTrackingTouch(SeekBar seekBar) {
            }

            @Override
            public void onStopTrackingTouch(SeekBar seekBar) {
            }
        });

        // Reto: Botón Comparar formatos
        binding.btnComparar.setOnClickListener(v -> {
            if (actual != null) exportar(actual);
        });

        // Reto: Botón Guardar en galería (Pictures/UD3)
        binding.btnGuardar.setOnClickListener(v -> {
            if (actual != null) guardarEnGaleria(actual);
        });
    }

    // ---- Nivel 1: Cargar sin agotar memoria (< 1080 px) ----
    private void cargarDesdeUri(Uri uri) {
        BitmapFactory.Options opciones = new BitmapFactory.Options();
        opciones.inJustDecodeBounds = true;
        try (InputStream in = getContentResolver().openInputStream(uri)) {
            BitmapFactory.decodeStream(in, null, opciones);
        } catch (IOException e) {
            Log.e(TAG, "No se pudo leer la foto", e);
            return;
        }

        int sampleSize = muestreo(opciones.outWidth, opciones.outHeight, 1080);
        Log.d(TAG, "Original: " + opciones.outWidth + "x" + opciones.outHeight + " | inSampleSize usado: " + sampleSize);

        opciones.inSampleSize = sampleSize;
        opciones.inJustDecodeBounds = false;
        try (InputStream in = getContentResolver().openInputStream(uri)) {
            Bitmap bmp = BitmapFactory.decodeStream(in, null, opciones);
            if (bmp != null) {
                cargarNuevaImagen(bmp);
            }
        } catch (IOException e) {
            Log.e(TAG, "No se pudo decodificar la foto", e);
        }
    }

    /**
     * Potencia de 2 que deja el lado mayor estrictamente por debajo de max píxeles.
     */
    private static int muestreo(int ancho, int alto, int max) {
        int n = 1;
        while (Math.max(ancho, alto) / n >= max) {
            n *= 2;
        }
        return n;
    }

    private void cargarNuevaImagen(Bitmap bmp) {
        baseRotada = bmp;
        aplicarAjustes();
    }

    // ---- Nivel 1 & 2: Brillo, contraste y gris en una sola matriz ----
    private void aplicarAjustes() {
        if (baseRotada == null) return;

        float c = contraste;
        float b = brillo;
        float t = (1f - c) * 128f + b;

        ColorMatrix m = new ColorMatrix(new float[]{
                c, 0f, 0f, 0f, t,
                0f, c, 0f, 0f, t,
                0f, 0f, c, 0f, t,
                0f, 0f, 0f, 1f, 0f
        });

        if (gris) {
            ColorMatrix g = new ColorMatrix();
            g.setSaturation(0f);
            m.postConcat(g);
        }

        Bitmap salida = Bitmap.createBitmap(baseRotada.getWidth(), baseRotada.getHeight(), Bitmap.Config.ARGB_8888);
        Paint pincel = new Paint();
        pincel.setColorFilter(new ColorMatrixColorFilter(m));
        new Canvas(salida).drawBitmap(baseRotada, 0f, 0f, pincel);

        actual = salida;
        binding.img.setImageBitmap(actual);
        binding.txtInfo.setText(getString(R.string.info, actual.getWidth(), actual.getHeight(), actual.getByteCount() / 1024));
    }

    private static Bitmap rotar(Bitmap src, float grados) {
        Matrix m = new Matrix();
        m.postRotate(grados);
        return Bitmap.createBitmap(src, 0, 0, src.getWidth(), src.getHeight(), m, true);
    }

    // ---- Reto: Comparar JPEG, PNG y WebP con la calidad seleccionada ----
    @SuppressWarnings("deprecation")
    private void exportar(Bitmap bmp) {
        Bitmap.CompressFormat webp = Build.VERSION.SDK_INT >= Build.VERSION_CODES.R
                ? Bitmap.CompressFormat.WEBP_LOSSY : Bitmap.CompressFormat.WEBP;
        Bitmap.CompressFormat[] formatos = {Bitmap.CompressFormat.JPEG, Bitmap.CompressFormat.PNG, webp};
        String[] extensiones = {"jpg", "png", "webp"};
        int[] calidades = {calidad, 100, calidad};

        File carpeta = getExternalFilesDir(Environment.DIRECTORY_PICTURES);
        StringBuilder informe = new StringBuilder("Calidad " + calidad + "% (" + bmp.getWidth() + "x" + bmp.getHeight() + "):\n");

        for (int i = 0; i < formatos.length; i++) {
            File archivo = new File(carpeta, "export." + extensiones[i]);
            long t0 = SystemClock.elapsedRealtime();
            try (FileOutputStream out = new FileOutputStream(archivo)) {
                bmp.compress(formatos[i], calidades[i], out);
            } catch (IOException e) {
                Log.e(TAG, "No se pudo exportar " + extensiones[i], e);
                continue;
            }
            long ms = SystemClock.elapsedRealtime() - t0;
            informe.append("· ").append(extensiones[i].toUpperCase()).append(": ")
                    .append(archivo.length() / 1024).append(" KB en ").append(ms).append(" ms\n");
        }
        binding.txtInfo.setText(informe.toString().trim());
        Log.d(TAG, informe.toString());
    }

    // ---- Reto: Guardar en galería (Pictures/UD3) con MediaStore en Android 10+ ----
    private void guardarEnGaleria(Bitmap bmp) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) {
            Toast.makeText(this, R.string.solo_android_10, Toast.LENGTH_SHORT).show();
            return;
        }

        String nombre = "UD3_" + new SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(new Date()) + ".jpg";
        ContentValues values = new ContentValues();
        values.put(MediaStore.MediaColumns.DISPLAY_NAME, nombre);
        values.put(MediaStore.MediaColumns.MIME_TYPE, "image/jpeg");
        values.put(MediaStore.Images.Media.RELATIVE_PATH, Environment.DIRECTORY_PICTURES + "/UD3");
        Uri uri = getContentResolver().insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values);
        if (uri == null) {
            Toast.makeText(this, R.string.error_guardar, Toast.LENGTH_SHORT).show();
            return;
        }
        try (OutputStream out = getContentResolver().openOutputStream(uri)) {
            if (out != null) {
                bmp.compress(Bitmap.CompressFormat.JPEG, calidad, out);
                Toast.makeText(this, R.string.guardada_galeria, Toast.LENGTH_SHORT).show();
                Log.d(TAG, "Guardada en galería: " + uri);
            }
        } catch (IOException e) {
            Log.e(TAG, "Error al guardar en MediaStore", e);
            Toast.makeText(this, R.string.error_guardar, Toast.LENGTH_SHORT).show();
        }
    }
}