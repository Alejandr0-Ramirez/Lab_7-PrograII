package Player;

import javazoom.jl.player.advanced.AdvancedPlayer;
import javazoom.jl.player.advanced.PlaybackEvent;
import javazoom.jl.player.advanced.PlaybackListener;
import javax.sound.sampled.*;
import java.io.*;

public class AudioPlayer {

    public enum Estado { DETENIDO, REPRODUCIENDO, PAUSADO }

    private Estado estado = Estado.DETENIDO;

    private AdvancedPlayer mp3Player;
    private Thread         mp3Thread;
    private FileInputStream mp3Stream;
    private long            mp3BytesTotal;
    private long            mp3BytesPausa;
    private boolean         esMp3;
    private String          rutaActual;
    private long mp3DuracionSegundos;
    private long mp3InicioMs;           
    private long mp3SegundosPausados;
    private Clip clip;
    private long posicionPausa;

    private Runnable alTerminar;
    public void setAlTerminar(Runnable r) { this.alTerminar = r; }
    
    public boolean cargar(String ruta) {
        detener();
        rutaActual = ruta;
        esMp3 = ruta.toLowerCase().endsWith(".mp3");
        if (esMp3) {
            return cargarMp3(ruta, 0);
        } else {
            return cargarWav(ruta);
        }
    }

    private boolean cargarMp3(String ruta, long saltarBytes) {
        try {
            File archivo = new File(ruta);
            mp3BytesTotal = archivo.length();
            mp3Stream = new FileInputStream(archivo);
            if (saltarBytes > 0) mp3Stream.skip(saltarBytes);
            mp3BytesPausa = saltarBytes;
            
            mp3DuracionSegundos = (mp3BytesTotal * 8) / (128 * 1000);

            mp3Player = new AdvancedPlayer(mp3Stream);
            mp3Player.setPlayBackListener(new PlaybackListener() {
                @Override
                public void playbackFinished(PlaybackEvent e) {
                    if (estado == Estado.REPRODUCIENDO) {
                        estado = Estado.DETENIDO;
                        if (alTerminar != null) alTerminar.run();
                    }
                }
            });
            return true;
        } catch (Exception e) {
            System.err.println("Error cargando MP3: " + e.getMessage());
            return false;
        }
    }

    private boolean cargarWav(String ruta) {
        try {
            File archivo = new File(ruta);
            AudioInputStream stream = AudioSystem.getAudioInputStream(archivo);
            AudioFormat base = stream.getFormat();
            AudioFormat decoded = new AudioFormat(
                AudioFormat.Encoding.PCM_SIGNED,
                base.getSampleRate(), 16,
                base.getChannels(), base.getChannels() * 2,
                base.getSampleRate(), false
            );
            clip = AudioSystem.getClip();
            clip.open(AudioSystem.getAudioInputStream(decoded, stream));
            posicionPausa = 0;
            return true;
        } catch (Exception e) {
            System.err.println("Error cargando WAV: " + e.getMessage());
            return false;
        }
    }
    
    public void play() {
        if (esMp3) {
            mp3InicioMs = System.currentTimeMillis();
            playMp3();
        } else {
            playWav();
        }
        estado = Estado.REPRODUCIENDO;
    }

    private void playMp3() {
        mp3Thread = new Thread(() -> {
            try { mp3Player.play(); }
            catch (Exception e) {}
        });
        mp3Thread.setDaemon(true);
        mp3Thread.start();
    }

    private void playWav() {
        if (clip == null) return;
        clip.setMicrosecondPosition(estado == Estado.PAUSADO ? posicionPausa : 0);
        clip.start();
    }
    
    public void pause() {
        if (estado != Estado.REPRODUCIENDO) return;
        if (esMp3) {
            mp3SegundosPausados += (System.currentTimeMillis() - mp3InicioMs) / 1000;
            try {
                if (mp3Stream != null)
                    mp3BytesPausa = mp3BytesTotal - mp3Stream.available();
            } catch (IOException e) {}
            pararMp3();
        } else {
            if (clip != null) {
                posicionPausa = clip.getMicrosecondPosition();
                clip.stop();
            }
        }
        estado = Estado.PAUSADO;
    }
    
    public void reanudar(String ruta) {
        if (estado != Estado.PAUSADO) return;
        if (esMp3) {
            cargarMp3(ruta, mp3BytesPausa);
            mp3InicioMs = System.currentTimeMillis();
            playMp3();
            estado = Estado.REPRODUCIENDO;
        } else {
            playWav();
            estado = Estado.REPRODUCIENDO;
        }
    }
    
    public void detener() {
        if (esMp3) {
            pararMp3();
        } else {
            if (clip != null) {
                clip.stop();
                clip.close();
                clip = null;
            }
        }
        estado = Estado.DETENIDO;
        posicionPausa = 0;
        mp3BytesPausa = 0;
        mp3SegundosPausados = 0;
        mp3InicioMs = 0;
    }

    private void pararMp3() {
        if (mp3Player != null) { mp3Player.close(); mp3Player = null; }
        if (mp3Thread  != null) { mp3Thread.interrupt(); mp3Thread = null; }
        try { if (mp3Stream != null) { mp3Stream.close(); mp3Stream = null; } }
        catch (IOException e) { /* ignorar */ }
    }
    
    public Estado  getEstado()  { return estado; }
    public boolean esMp3()      { return esMp3; }
    public String  getRutaActual() { return rutaActual; }
    
    public long getPosicionSegundosMp3() {
        if (!esMp3) return 0;
        long transcurridos = (System.currentTimeMillis() - mp3InicioMs) / 1000;
        return mp3SegundosPausados + transcurridos;
    }
    
    public long getDuracionSegundosMp3() {
        return mp3DuracionSegundos;
    }
    
    public long getDuracion() { return clip != null ? clip.getMicrosecondLength() : 0; }
    public long getPosicion() { return clip != null ? clip.getMicrosecondPosition() : 0; }

    public static String formatearTiempo(long segundos) {
        return String.format("%02d:%02d", segundos / 60, segundos % 60);
    }

    public static String formatearTiempoMicros(long micros) {
        long seg = micros / 1_000_000;
        return String.format("%02d:%02d", seg / 60, seg % 60);
    }
}