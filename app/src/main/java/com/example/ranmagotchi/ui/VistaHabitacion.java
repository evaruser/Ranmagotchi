package com.example.ranmagotchi.ui;

import android.view.View;
import android.widget.TextView;

import com.example.ranmagotchi.R;
import com.example.ranmagotchi.modelo.Articulo;
import com.example.ranmagotchi.modelo.Articulo.Ranura;
import com.example.ranmagotchi.modelo.CatalogoTienda;
import com.example.ranmagotchi.modelo.Partida;

/** Dibuja las decoraciones equipadas en sus posiciones definidas de la habitación. */
public final class VistaHabitacion {
    private VistaHabitacion() {
    }

    public static int idDe(Ranura r) {
        switch (r) {
            case TECHO:
                return R.id.ranuraTecho;
            case PARED:
                return R.id.ranuraPared;
            case PISO_IZQ:
                return R.id.ranuraPisoIzq;
            default:
                return R.id.ranuraPisoDer;
        }
    }

    public static void pintar(View raiz, Partida p, boolean editable) {
        for (Ranura r : Ranura.values()) {
            TextView tv = raiz.findViewById(idDe(r));
            if (tv == null) continue;
            String id = p.decoracion.get(r.name());
            Articulo a = id == null ? null : CatalogoTienda.get(id);
            tv.setText(a != null ? a.emoji : (editable ? "＋" : ""));
            tv.setAlpha(a != null ? 1f : 0.5f);
            tv.setBackgroundResource(editable ? R.drawable.fondo_ranura : 0);
            tv.setContentDescription(r.nombre + ": " + (a != null ? a.nombre : "vacío"));
        }
    }
}
