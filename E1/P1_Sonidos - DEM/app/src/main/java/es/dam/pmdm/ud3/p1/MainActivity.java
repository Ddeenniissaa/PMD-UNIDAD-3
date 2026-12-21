package es.dam.pmdm.ud3.p1;

import android.media.AudioAttributes;
import android.media.MediaPlayer;
import android.media.SoundPool;
import android.os.Bundle;
import android.util.Log;
import android.widget.SeekBar;

import androidx.appcompat.app.AppCompatActivity;

import java.util.Locale;

import es.dam.pmdm.ud3.p1.databinding.ActivityMainBinding;

public class MainActivity extends AppCompatActivity {

    private static final String TAG = "E1";

    private ActivityMainBinding binding;

    // ---- SoundPool (efectos) ----
    private SoundPool soundPool;
    private int idBeep, idBoing, idTambor;
    private int efectosListos = 0;
    private float velocidadEfectos = 1.0f;

    // ---- MediaPlayer (música) ----
    private MediaPlayer musica;
    private float volumenMusica = 1.0f;
    private boolean silenciado = false;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityMainBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        // Botones de efectos (SoundPool)
        binding.btnBeep.setOnClickListener(v -> reproducirEfecto(idBeep));
        binding.btnBoing.setOnClickListener(v -> reproducirEfecto(idBoing));
        binding.btnTambor.setOnClickListener(v -> reproducirEfecto(idTambor));

        // RETO: SeekBar de velocidad (0.5x a 2.0x)
        binding.seekVelocidad.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override
            public void onProgressChanged(SeekBar seekBar, int progress, boolean fromUser) {
                velocidadEfectos = 0.5f + (progress / 100f);
                binding.txtVelocidad.setText(String.format(Locale.getDefault(), "Velocidad efectos: %.1fx", velocidadEfectos));
            }
            @Override public void onStartTrackingTouch(SeekBar seekBar) {}
            @Override public void onStopTrackingTouch(SeekBar seekBar) {}
        });

        // NIVEL 2: Botón único Play / Pausa
        binding.btnPlayPause.setOnClickListener(v -> {
            if (musica == null) {
                musica = MediaPlayer.create(this, R.raw.pista2);
                musica.setLooping(true); // Música en bucle
                aplicarVolumenMusica();
            }

            if (musica.isPlaying()) {
                musica.pause();
                binding.btnPlayPause.setText("PLAY");
                mostrarMusica("en pausa");
            } else {
                musica.start();
                binding.btnPlayPause.setText("PAUSA");
                mostrarMusica("sonando en bucle");
            }
        });

        // NIVEL 2: SeekBar de volumen (0 a 100%)
        binding.seekVolumen.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override
            public void onProgressChanged(SeekBar seekBar, int progress, boolean fromUser) {
                volumenMusica = progress / 100f;
                binding.txtVolumen.setText("Volumen música: " + progress + "%");
                aplicarVolumenMusica();
            }
            @Override public void onStartTrackingTouch(SeekBar seekBar) {}
            @Override public void onStopTrackingTouch(SeekBar seekBar) {}
        });

        // RETO: Interruptor Silencio
        binding.switchSilencio.setOnCheckedChangeListener((buttonView, isChecked) -> {
            silenciado = isChecked;
            aplicarVolumenMusica();
            Log.d(TAG, "Silencio: " + silenciado);
        });
    }

    @Override
    protected void onStart() {
        super.onStart();
        Log.d(TAG, "onStart › Creando SoundPool y cargando efectos");

        efectosListos = 0;
        binding.txtEfectos.setText(getString(R.string.efectos_cargando));

        AudioAttributes atributos = new AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_GAME)
                .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                .build();

        soundPool = new SoundPool.Builder()
                .setMaxStreams(4)
                .setAudioAttributes(atributos)
                .build();

        soundPool.setOnLoadCompleteListener((pool, sampleId, status) -> {
            if (status == 0) {
                efectosListos++;
                binding.txtEfectos.setText(getString(R.string.efectos_listos, efectosListos));
                Log.d(TAG, "Efecto " + sampleId + " listo (" + efectosListos + "/3)");
            }
        });

        idBeep = soundPool.load(this, R.raw.efecto_beep, 1);
        idBoing = soundPool.load(this, R.raw.efecto_boing, 1);
        idTambor = soundPool.load(this, R.raw.efecto_tambor, 1);
    }

    @Override
    protected void onStop() {
        super.onStop();
        Log.d(TAG, "onStop › Liberando SoundPool y MediaPlayer");

        // Liberar SoundPool
        if (soundPool != null) {
            soundPool.release();
            soundPool = null;
        }

        // Liberar MediaPlayer
        if (musica != null) {
            musica.release();
            musica = null;
            binding.btnPlayPause.setText("PLAY");
            mostrarMusica("parada");
        }
    }

    private void reproducirEfecto(int idSonido) {
        if (soundPool != null) {
            float vol = silenciado ? 0f : 1f;
            soundPool.play(idSonido, vol, vol, 1, 0, velocidadEfectos);
        }
    }

    private void aplicarVolumenMusica() {
        if (musica != null) {
            float vol = silenciado ? 0f : volumenMusica;
            musica.setVolume(vol, vol);
        }
    }

    private void mostrarMusica(String estado) {
        binding.txtMusica.setText(getString(R.string.musica_estado, estado));
        Log.d(TAG, "Música › " + estado);
    }
}
