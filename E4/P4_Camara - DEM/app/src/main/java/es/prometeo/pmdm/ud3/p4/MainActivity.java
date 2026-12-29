package es.prometeo.pmdm.ud3.p4;


import android.Manifest;
import android.content.pm.PackageManager;
import android.media.MediaPlayer;
import android.media.MediaRecorder;
import android.os.Build;
import android.os.Bundle;
import android.os.Environment;
import android.os.Handler;
import android.os.Looper;
import android.util.Log;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.app.ActivityCompat;
import androidx.core.content.ContextCompat;

import java.io.File;
import java.io.IOException;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

import es.prometeo.pmdm.ud3.p4.databinding.ActivityMainBinding;

public class MainActivity extends AppCompatActivity {

    private static final String TAG = "E4";

    private ActivityMainBinding binding;
    private MediaRecorder recorder;
    private MediaPlayer player;
    private File archivoActual;
    private File ultimaNota;

    private boolean grabando = false;
    private long tiempoInicioMs = 0;

    private final Handler handler = new Handler(Looper.getMainLooper());
    private final Runnable actualizarUI = new Runnable() {
        @Override
        public void run() {
            if (grabando && recorder != null) {
                // Actualizar cronómetro
                long transcurrido = System.currentTimeMillis() - tiempoInicioMs;
                int segundosTotales = (int) (transcurrido / 1000);
                binding.txtCronometro.setText(String.format(Locale.getDefault(), "%d:%02d",
                        segundosTotales / 60, segundosTotales % 60));

                // Actualizar nivel de micrófono (0 a 32767)
                int amplitud = recorder.getMaxAmplitude();
                binding.progressNivel.setProgress(amplitud);

                handler.postDelayed(this, 100);
            }
        }
    };

    private final ActivityResultLauncher<String> pedirPermiso =
            registerForActivityResult(new ActivityResultContracts.RequestPermission(), concedido -> {
                Log.d(TAG, "Permiso RECORD_AUDIO concedido: " + concedido);
                if (concedido) {
                    empezarGrabacion();
                } else {
                    binding.txtEstado.setText(R.string.sin_permiso);
                }
            });

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityMainBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        binding.btnGrabar.setOnClickListener(v -> {
            if (!grabando) {
                comprobarPermisoYGrabar();
            } else {
                pararGrabacion();
            }
        });

        binding.btnEscuchar.setOnClickListener(v -> reproducirUltimaNota());
    }

    private void comprobarPermisoYGrabar() {
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.RECORD_AUDIO)
                == PackageManager.PERMISSION_GRANTED) {
            empezarGrabacion();
        } else if (ActivityCompat.shouldShowRequestPermissionRationale(this, Manifest.permission.RECORD_AUDIO)) {
            new AlertDialog.Builder(this)
                    .setTitle(R.string.titulo_rationale)
                    .setMessage(R.string.msg_rationale)
                    .setPositiveButton(R.string.aceptar, (dialog, which) ->
                            pedirPermiso.launch(Manifest.permission.RECORD_AUDIO))
                    .setNegativeButton(R.string.cancelar, (dialog, which) ->
                            binding.txtEstado.setText(R.string.sin_permiso))
                    .show();
        } else {
            pedirPermiso.launch(Manifest.permission.RECORD_AUDIO);
        }
    }

    private void empezarGrabacion() {
        detenerReproduccion();

        File carpeta = getExternalFilesDir(Environment.DIRECTORY_MUSIC);
        String fecha = new SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(new Date());
        archivoActual = new File(carpeta, "nota_" + fecha + ".m4a");

        recorder = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S
                ? new MediaRecorder(this)
                : new MediaRecorder();

        recorder.setAudioSource(MediaRecorder.AudioSource.MIC);
        recorder.setOutputFormat(MediaRecorder.OutputFormat.MPEG_4);
        recorder.setAudioEncoder(MediaRecorder.AudioEncoder.AAC);
        recorder.setOutputFile(archivoActual.getAbsolutePath());

        try {
            recorder.prepare();
            recorder.start();

            grabando = true;
            tiempoInicioMs = System.currentTimeMillis();
            binding.btnGrabar.setText(R.string.parar);
            binding.btnEscuchar.setEnabled(false);
            binding.txtEstado.setText(R.string.grabando);
            handler.post(actualizarUI);

            Log.d(TAG, "Grabando en: " + archivoActual.getAbsolutePath());
        } catch (IOException e) {
            Log.e(TAG, "Error al preparar MediaRecorder", e);
            liberarRecorder();
        }
    }

    private void pararGrabacion() {
        if (!grabando || recorder == null) return;

        grabando = false;
        handler.removeCallbacks(actualizarUI);
        binding.progressNivel.setProgress(0);
        binding.btnGrabar.setText(R.string.grabar);

        try {
            recorder.stop();
            long kb = archivoActual.length() / 1024;
            ultimaNota = archivoActual;
            binding.btnEscuchar.setEnabled(true);
            binding.txtEstado.setText(getString(R.string.nota_guardada, ultimaNota.getName(), kb));
            Log.d(TAG, "Nota guardada: " + ultimaNota.getAbsolutePath() + " (" + kb + " KB)");
        } catch (RuntimeException e) {
            // Ocurre si se pulsa parar antes de 1 segundo
            Log.w(TAG, "Grabación demasiado corta, descartando archivo", e);
            if (archivoActual != null && archivoActual.exists()) {
                archivoActual.delete();
            }
            binding.txtCronometro.setText("0:00");
            binding.txtEstado.setText(R.string.grabacion_corta);
            binding.btnEscuchar.setEnabled(ultimaNota != null && ultimaNota.exists());
        } finally {
            liberarRecorder();
        }
    }

    private void liberarRecorder() {
        if (recorder != null) {
            recorder.release();
            recorder = null;
        }
    }

    private void reproducirUltimaNota() {
        if (ultimaNota == null || !ultimaNota.exists()) {
            Toast.makeText(this, R.string.sin_nota, Toast.LENGTH_SHORT).show();
            return;
        }

        detenerReproduccion();

        try {
            player = new MediaPlayer();
            player.setDataSource(ultimaNota.getAbsolutePath());
            player.prepare();
            player.start();
            binding.txtEstado.setText(R.string.reproduciendo);

            player.setOnCompletionListener(mp -> {
                long kb = ultimaNota.length() / 1024;
                binding.txtEstado.setText(getString(R.string.nota_guardada, ultimaNota.getName(), kb));
                detenerReproduccion();
            });
        } catch (IOException e) {
            Log.e(TAG, "Error al reproducir la nota", e);
            detenerReproduccion();
        }
    }

    private void detenerReproduccion() {
        if (player != null) {
            if (player.isPlaying()) {
                player.stop();
            }
            player.release();
            player = null;
        }
    }

    @Override
    protected void onStop() {
        super.onStop();
        // Si la app pasa a segundo plano mientras graba, se detiene
        if (grabando) {
            pararGrabacion();
        }
        detenerReproduccion();
    }
}

