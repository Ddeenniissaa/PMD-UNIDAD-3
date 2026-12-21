package es.prometeo.pmdm.ud3.p2;

import android.animation.ObjectAnimator;
import android.animation.ValueAnimator;
import android.media.AudioAttributes;
import android.media.MediaPlayer;
import android.net.Uri;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.util.Log;
import android.view.View;
import android.view.animation.LinearInterpolator;
import android.widget.SeekBar;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

import es.prometeo.pmdm.ud3.p2.databinding.ActivityMainBinding;

public class MainActivity extends AppCompatActivity {

    private static final String TAG = "E2";
    private static final String KEY_INDICE = "indice_actual";

    private enum Estado { INACTIVO, PREPARANDO, PREPARADO, REPRODUCIENDO, PAUSADO, COMPLETADO, ERROR }

    // Clase modelo para cada pista de la lista
    private static class Pista {
        final String titulo;
        final int resId;

        Pista(String titulo, int resId) {
            this.titulo = titulo;
            this.resId = resId;
        }
    }

    private ActivityMainBinding binding;
    private MediaPlayer player;
    private ObjectAnimator giro;
    private final Handler handler = new Handler(Looper.getMainLooper());
    private Estado estado = Estado.INACTIVO;

    private final List<Pista> listaPistas = new ArrayList<>();
    private int indiceActual = 0;
    private boolean autoReproducir = false;

    private void setEstado(Estado nuevo) {
        estado = nuevo;
        binding.txtEstado.setText(getString(R.string.estado, nuevo.name()));
        Log.d(TAG, "Estado › " + nuevo);
    }

    private final Runnable actualizador = new Runnable() {
        @Override
        public void run() {
            if (player != null && estado == Estado.REPRODUCIENDO) {
                binding.seek.setProgress(player.getCurrentPosition());
                binding.txtTiempo.setText(tiempo(player.getCurrentPosition(), player.getDuration()));
            }
            handler.postDelayed(this, 200);
        }
    };

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityMainBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        listaPistas.add(new Pista("Pista 1", R.raw.pista1));
        listaPistas.add(new Pista("Pista 2", R.raw.pista1));
        listaPistas.add(new Pista("Pista dañada", R.raw.pista_rota));
        listaPistas.add(new Pista("Pista 3", R.raw.pista1));


        // RETO: Recuperar la pista actual tras girar la pantalla
        if (savedInstanceState != null) {
            indiceActual = savedInstanceState.getInt(KEY_INDICE, 0);
        }

        giro = ObjectAnimator.ofFloat(binding.imgDisco, View.ROTATION, 0f, 360f);
        giro.setDuration(4000);
        giro.setRepeatCount(ValueAnimator.INFINITE);
        giro.setInterpolator(new LinearInterpolator());

        binding.btnPlayPausa.setOnClickListener(v -> {
            switch (estado) {
                case PREPARADO:
                case PAUSADO:
                case COMPLETADO:
                    reproducir();
                    break;
                case REPRODUCIENDO:
                    pausar();
                    break;
                default:
                    Toast.makeText(this, getString(R.string.no_disponible, estado.name()), Toast.LENGTH_SHORT).show();
            }
        });

        // NIVEL 2: Navegación circular Anterior / Siguiente
        binding.btnAnterior.setOnClickListener(v -> anteriorPista(estado == Estado.REPRODUCIENDO));
        binding.btnSiguiente.setOnClickListener(v -> siguientePista(estado == Estado.REPRODUCIENDO));

        // NIVEL 1: Mover barra con el dedo
        binding.seek.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override
            public void onProgressChanged(SeekBar sb, int progress, boolean fromUser) {
                if (fromUser && player != null) {
                    player.seekTo(progress);
                    binding.txtTiempo.setText(tiempo(progress, player.getDuration()));
                }
            }
            @Override public void onStartTrackingTouch(SeekBar sb) {}
            @Override public void onStopTrackingTouch(SeekBar sb) {}
        });

        cargarPistaActual(false);
    }

    private void anteriorPista(boolean iniciarAlPreparar) {
        indiceActual = (indiceActual - 1 + listaPistas.size()) % listaPistas.size();
        cargarPistaActual(iniciarAlPreparar);
    }

    private void siguientePista(boolean iniciarAlPreparar) {
        indiceActual = (indiceActual + 1) % listaPistas.size();
        cargarPistaActual(iniciarAlPreparar);
    }

    private void cargarPistaActual(boolean iniciarAlPreparar) {
        autoReproducir = iniciarAlPreparar;
        Pista actual = listaPistas.get(indiceActual);

        // Mostrar "2/4 · Pista 2"
        binding.txtPista.setText(String.format(Locale.getDefault(), "%d/%d · %s",
                indiceActual + 1, listaPistas.size(), actual.titulo));

        preparar(actual.resId);
    }

    private void preparar(int resId) {
        liberar();
        Uri uri = Uri.parse("android.resource://" + getPackageName() + "/" + resId);
        player = new MediaPlayer();
        player.setAudioAttributes(new AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_MEDIA)
                .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                .build());

        player.setOnPreparedListener(mp -> {
            setEstado(Estado.PREPARADO);
            binding.seek.setMax(mp.getDuration());
            binding.seek.setProgress(0);
            binding.txtTiempo.setText(tiempo(0, mp.getDuration()));

            // Si venimos de pasar pista automáticamente o pulsando Siguiente mientras sonaba
            if (autoReproducir) {
                reproducir();
            }
        });

        // NIVEL 2: Al terminar una pista, empieza sola la siguiente
        player.setOnCompletionListener(mp -> {
            setEstado(Estado.COMPLETADO);
            giro.pause();
            siguientePista(true);
        });

        // RETO: Si la pista está dañada, avisa y salta a la siguiente sin cerrarse
        player.setOnErrorListener((mp, what, extra) -> {
            setEstado(Estado.ERROR);
            giro.pause();
            Log.e(TAG, "Error en pista " + listaPistas.get(indiceActual).titulo + ": what=" + what + " extra=" + extra);
            Toast.makeText(this, "Error al reproducir " + listaPistas.get(indiceActual).titulo + ". Saltando...", Toast.LENGTH_SHORT).show();
            siguientePista(true);
            return true; // true = error gestionado (evita que se dispare onCompletion)
        });

        try {
            player.setDataSource(this, uri);
            setEstado(Estado.PREPARANDO);
            player.prepareAsync();
        } catch (IOException e) {
            setEstado(Estado.ERROR);
            Log.e(TAG, "No se pudo abrir la pista", e);
        }
    }

    private void reproducir() {
        player.start();
        setEstado(Estado.REPRODUCIENDO);
        binding.btnPlayPausa.setText(R.string.pausa);
        if (giro.isStarted()) giro.resume(); else giro.start();
    }

    private void pausar() {
        player.pause();
        setEstado(Estado.PAUSADO);
        binding.btnPlayPausa.setText(R.string.play);
        giro.pause();
    }

    private void liberar() {
        if (player != null) {
            player.release();
            player = null;
        }
        giro.cancel();
        binding.imgDisco.setRotation(0f);
        binding.btnPlayPausa.setText(R.string.play);
        setEstado(Estado.INACTIVO);
    }

    private static String mmss(int ms) {
        return String.format(Locale.getDefault(), "%d:%02d", ms / 60000, ms / 1000 % 60);
    }

    private static String tiempo(int actualMs, int totalMs) {
        return mmss(actualMs) + " / " + mmss(totalMs);
    }

    // RETO: Guardar índice al girar pantalla
    @Override
    protected void onSaveInstanceState(@NonNull Bundle outState) {
        super.onSaveInstanceState(outState);
        outState.putInt(KEY_INDICE, indiceActual);
    }

    @Override
    protected void onStart() {
        super.onStart();
        handler.post(actualizador);
    }

    @Override
    protected void onStop() {
        super.onStop();
        handler.removeCallbacks(actualizador);
        if (estado == Estado.REPRODUCIENDO) pausar();
    }

    @Override
    protected void onDestroy() {
        liberar();
        super.onDestroy();
    }
}
