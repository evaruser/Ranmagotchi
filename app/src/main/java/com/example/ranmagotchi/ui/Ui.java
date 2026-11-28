package com.example.ranmagotchi.ui;

import android.app.Activity;
import android.graphics.Color;
import android.view.Gravity;
import android.view.View;
import android.widget.FrameLayout;
import android.widget.TextView;

import com.example.ranmagotchi.R;
import com.example.ranmagotchi.datos.RepositorioJuego;
import com.example.ranmagotchi.modelo.Partida;
import com.example.ranmagotchi.modelo.Resultado;
import com.example.ranmagotchi.util.Sonidos;
import com.google.android.material.snackbar.Snackbar;

/** Retroalimentación común: mensaje, sonido, guardado y aviso a las pantallas. */
public final class Ui {
    private Ui() {
    }

    public static void resultado(Activity a, Resultado r) {
        resultado(a, r, true);
    }

    /** Aplica la retroalimentación y devuelve el texto completo (mensaje + efectos + eventos). */
    public static String resultado(Activity a, Resultado r, boolean conSnackbar) {
        StringBuilder texto = new StringBuilder(r.mensaje);
        if (!r.efectos.isEmpty()) texto.append('\n').append(r.efectos);
        Partida actual = Partida.actual();
        if (actual != null) {
            // Junta los eventos que provocó la acción (misión cumplida, subir de nivel...).
            for (String e : actual.consumirEventos()) texto.append('\n').append(e);
        }
        if (conSnackbar) snack(a, texto.toString(), !r.exito);
        if (!r.exito) {
            Sonidos.error(a);
        } else if (r.subioNivel) {
            Sonidos.nivel(a);
        } else {
            Sonidos.exito(a);
        }
        Partida p = Partida.actual();
        if (r.exito && p != null) {
            RepositorioJuego.get(a).guardar(p);
            p.notificar();
        }
        return texto.toString();
    }

    public static void snack(Activity a, String texto, boolean error) {
        View raiz = a.findViewById(android.R.id.content);
        Snackbar s = Snackbar.make(raiz, texto, error ? Snackbar.LENGTH_LONG : 3500);
        if (error) s.setBackgroundTint(a.getColor(R.color.rojo_oscuro));
        TextView tv = s.getView().findViewById(com.google.android.material.R.id.snackbar_text);
        if (tv != null) tv.setMaxLines(5);
        if (a instanceof BaseActivity && ((BaseActivity) a).anclaSnackbar() != null) {
            s.setAnchorView(((BaseActivity) a).anclaSnackbar());
        }
        s.show();
    }

    /** Texto que sube y se desvanece sobre la habitación (p. ej. "+30🍗"). */
    public static void flotante(FrameLayout capa, String texto) {
        if (capa == null || texto == null || texto.isEmpty()) return;
        TextView tv = new TextView(capa.getContext());
        tv.setText(texto);
        tv.setTextSize(18);
        tv.setTextColor(Color.WHITE);
        tv.setShadowLayer(6, 0, 0, Color.BLACK);
        tv.setTypeface(android.graphics.Typeface.DEFAULT_BOLD);
        FrameLayout.LayoutParams lp = new FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.WRAP_CONTENT, FrameLayout.LayoutParams.WRAP_CONTENT,
                Gravity.CENTER);
        capa.addView(tv, lp);
        tv.animate().translationY(-180).alpha(0f).setDuration(1600)
                .withEndAction(() -> capa.removeView(tv)).start();
    }
}
