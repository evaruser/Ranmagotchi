package com.example.ranmagotchi.ui;

import android.app.Activity;
import android.content.Intent;

import com.example.ranmagotchi.datos.Preferencias;
import com.example.ranmagotchi.datos.RepositorioJuego;
import com.example.ranmagotchi.modelo.Partida;

/**
 * Garantiza que haya una partida en memoria. Si Android cerró el proceso,
 * la recarga desde Room (aplicando el tiempo transcurrido) antes de continuar.
 */
public final class CargadorPartida {
    private CargadorPartida() {
    }

    public static void asegurar(Activity a, Runnable listo) {
        if (Partida.actual() != null) {
            listo.run();
            return;
        }
        long uid = Preferencias.usuarioId(a);
        if (uid < 0) {
            a.startActivity(new Intent(a, LoginActivity.class).addFlags(Intent.FLAG_ACTIVITY_CLEAR_TASK
                    | Intent.FLAG_ACTIVITY_NEW_TASK));
            a.finish();
            return;
        }
        RepositorioJuego.get(a).cargar(uid, p -> {
            if (a.isFinishing() || a.isDestroyed()) return;
            if (p == null) {
                a.startActivity(new Intent(a, InicioActivity.class).addFlags(Intent.FLAG_ACTIVITY_CLEAR_TASK
                        | Intent.FLAG_ACTIVITY_NEW_TASK));
                a.finish();
                return;
            }
            activar(a, p);
            listo.run();
        });
    }

    /** Deja la partida como actual y aplica el tiempo transcurrido desde que se cerró. */
    public static void activar(Activity a, Partida p) {
        p.multiplicador = Preferencias.multiplicador(a);
        p.actualizar(System.currentTimeMillis());
        Partida.establecer(p);
        RepositorioJuego.get(a).guardar(p);
    }
}
