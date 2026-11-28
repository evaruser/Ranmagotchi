package com.example.ranmagotchi.util;

import android.content.Context;
import android.media.AudioManager;
import android.media.ToneGenerator;

import com.example.ranmagotchi.datos.Preferencias;

/** Retroalimentación sonora estilo "bip" de juguete de los 90 (sin archivos de audio). */
public final class Sonidos {
    private static ToneGenerator tono;

    private Sonidos() {
    }

    private static void tocar(Context c, int tipo, int ms) {
        if (!Preferencias.sonido(c)) return;
        try {
            if (tono == null) tono = new ToneGenerator(AudioManager.STREAM_MUSIC, 70);
            tono.startTone(tipo, ms);
        } catch (RuntimeException ignored) {
            // Algunos dispositivos no permiten crear ToneGenerator: el juego sigue sin sonido.
        }
    }

    public static void exito(Context c) {
        tocar(c, ToneGenerator.TONE_PROP_ACK, 150);
    }

    public static void error(Context c) {
        tocar(c, ToneGenerator.TONE_PROP_NACK, 200);
    }

    public static void premio(Context c) {
        tocar(c, ToneGenerator.TONE_CDMA_CONFIRM, 300);
    }

    public static void nivel(Context c) {
        tocar(c, ToneGenerator.TONE_CDMA_ALERT_CALL_GUARD, 500);
    }

    public static void toque(Context c) {
        tocar(c, ToneGenerator.TONE_PROP_BEEP, 60);
    }
}
