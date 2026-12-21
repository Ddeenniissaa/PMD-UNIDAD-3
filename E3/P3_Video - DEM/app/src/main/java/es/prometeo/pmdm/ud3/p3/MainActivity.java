package es.prometeo.pmdm.ud3.p3;

import android.net.Uri;
import android.os.Bundle;
import android.util.Log;
import android.view.View;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;
import androidx.media3.common.C;
import androidx.media3.common.MediaItem;
import androidx.media3.common.MediaMetadata;
import androidx.media3.common.MimeTypes;
import androidx.media3.common.PlaybackException;
import androidx.media3.common.Player;
import androidx.media3.exoplayer.ExoPlayer;

import java.util.Arrays;
import java.util.Collections;

import es.prometeo.pmdm.ud3.p3.databinding.ActivityMainBinding;

public class MainActivity extends AppCompatActivity {

    private static final String TAG = "P3";
    private static final String URL_RED = "https://storage.googleapis.com/exoplayer-test-media-0/BigBuckBunny_320x180.mp4";


    private ActivityMainBinding binding;
    private ExoPlayer player;

    private int indice = 0;
    private long posicion = 0L;
    private boolean reproducirAlVolver = true;

    private final Player.Listener escucha = new Player.Listener() {
        @Override
        public void onPlaybackStateChanged(int playbackState) {
            String nombre;
            switch (playbackState) {
                case Player.STATE_IDLE: nombre = "Sin preparar"; break;
                case Player.STATE_BUFFERING: nombre = "Cargando..."; break;
                case Player.STATE_READY:
                    nombre = "Listo";
                    binding.btnReintentar.setVisibility(View.GONE);
                    break;
                case Player.STATE_ENDED: nombre = "Terminado"; break;
                default: nombre = "?";
            }
            binding.txtEstado.setText(getString(R.string.estado, nombre));
            Log.d(TAG, "Estado › " + nombre);
        }

        @Override
        public void onIsPlayingChanged(boolean isPlaying) {
            Log.d(TAG, "¿Reproduciendo? " + isPlaying);
        }

        @Override
        public void onMediaItemTransition(@Nullable MediaItem mediaItem, int reason) {
            binding.txtTitulo.setText(mediaItem != null ? mediaItem.mediaMetadata.title : "");
            binding.btnReintentar.setVisibility(View.GONE);
        }

        @Override
        public void onPlayerError(@NonNull PlaybackException error) {
            String mensaje;
            if (error.errorCode == PlaybackException.ERROR_CODE_IO_NETWORK_CONNECTION_FAILED
                    || error.errorCode == PlaybackException.ERROR_CODE_IO_NETWORK_CONNECTION_TIMEOUT) {
                mensaje = "Sin conexión a internet";
            } else if (error.errorCode == PlaybackException.ERROR_CODE_IO_BAD_HTTP_STATUS
                    || error.errorCode == PlaybackException.ERROR_CODE_IO_FILE_NOT_FOUND) {
                mensaje = "Vídeo no encontrado en el servidor";
            } else {
                mensaje = "Error de reproducción (" + error.getErrorCodeName() + ")";
            }

            binding.txtEstado.setText(getString(R.string.error, mensaje));
            binding.btnReintentar.setVisibility(View.VISIBLE);
            Log.e(TAG, "Error: " + mensaje, error);
        }
    };

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityMainBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        if (savedInstanceState != null) {
            indice = savedInstanceState.getInt("indice", 0);
            posicion = savedInstanceState.getLong("posicion", 0L);
            reproducirAlVolver = savedInstanceState.getBoolean("reproducir", true);
        }

        binding.btnAnterior.setOnClickListener(v -> {
            if (player != null && player.hasPreviousMediaItem()) {
                player.seekToPreviousMediaItem();
            }
        });

        binding.btnSiguiente.setOnClickListener(v -> {
            if (player != null && player.hasNextMediaItem()) {
                player.seekToNextMediaItem();
            }
        });

        binding.btnReintentar.setOnClickListener(v -> {
            if (player != null) {
                binding.btnReintentar.setVisibility(View.GONE);
                player.prepare();
            }
        });
    }

    @Override
    protected void onStart() {
        super.onStart();
        iniciarReproductor();
    }

    @Override
    protected void onStop() {
        super.onStop();
        liberarReproductor();
    }

    @Override
    protected void onSaveInstanceState(@NonNull Bundle outState) {
        super.onSaveInstanceState(outState);
        if (player != null) {
            indice = player.getCurrentMediaItemIndex();
            posicion = player.getCurrentPosition();
            reproducirAlVolver = player.getPlayWhenReady();
        }
        outState.putInt("indice", indice);
        outState.putLong("posicion", posicion);
        outState.putBoolean("reproducir", reproducirAlVolver);
    }

    private void iniciarReproductor() {
        Uri uriSubtitulos = Uri.parse("android.resource://" + getPackageName() + "/" + R.raw.subtitulos);
        MediaItem.SubtitleConfiguration subs = new MediaItem.SubtitleConfiguration.Builder(uriSubtitulos)
                .setMimeType(MimeTypes.TEXT_VTT)
                .setLanguage("es")
                .setSelectionFlags(C.SELECTION_FLAG_DEFAULT)
                .build();

        MediaItem local = new MediaItem.Builder()
                .setUri("android.resource://" + getPackageName() + "/" + R.raw.video_prueba)
                .setSubtitleConfigurations(Collections.singletonList(subs))
                .setMediaMetadata(new MediaMetadata.Builder().setTitle("Vídeo local · res/raw (MP4 H.264 + AAC)").build())
                .build();

        MediaItem red = new MediaItem.Builder()
                .setUri(URL_RED)
                .setMediaMetadata(new MediaMetadata.Builder().setTitle("Vídeo en red · progresivo por HTTPS").build())
                .build();

        player = new ExoPlayer.Builder(this).build();
        binding.playerView.setPlayer(player);
        player.addListener(escucha);
        player.setMediaItems(Arrays.asList(local, red), indice, posicion);
        player.setPlayWhenReady(reproducirAlVolver);
        player.prepare();
    }

    private void liberarReproductor() {
        if (player != null) {
            indice = player.getCurrentMediaItemIndex();
            posicion = player.getCurrentPosition();
            reproducirAlVolver = player.getPlayWhenReady();
            player.removeListener(escucha);
            player.release();
            player = null;
        }
        binding.playerView.setPlayer(null);
    }
}