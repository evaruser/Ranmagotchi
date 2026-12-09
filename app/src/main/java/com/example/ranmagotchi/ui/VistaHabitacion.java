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

    /**
     * Forma humana (agua caliente): oculta a la gata 3D y muestra a Shampoo humana de pie en el cuarto.
     * Aparece con un "puf" de vapor y se balancea suavemente mientras dure.
     */
    public static void mostrarHumana(View raiz, com.example.ranmagotchi.vista3d.Mascota3DView mascota,
                                     boolean humana, boolean repartiendo) {
        android.widget.ImageView img = raiz.findViewById(R.id.imgHumana);
        View respaldo = raiz.findViewById(R.id.imgRespaldo);
        if (img == null) return;
        boolean ver = humana && !repartiendo;
        mascota.setOculta(repartiendo || humana);
        if (respaldo != null) respaldo.setAlpha(repartiendo || humana ? 0f : 1f);
        boolean visible = img.getVisibility() == View.VISIBLE;
        if (ver == visible) return;
        if (ver) {
            img.setVisibility(View.VISIBLE);
            img.setPivotY(img.getLayoutParams().height);
            img.setAlpha(0f);
            img.setScaleX(0.6f);
            img.setScaleY(0.6f);
            img.animate().alpha(1f).scaleX(1f).scaleY(1f).setDuration(450)
                    .setInterpolator(new android.view.animation.OvershootInterpolator(1.8f))
                    .withEndAction(() -> balanceo(img)).start();
            View efectos = raiz.findViewById(R.id.capaEfectos);
            if (efectos instanceof android.widget.FrameLayout) Ui.flotante((android.widget.FrameLayout) efectos, "♨️💨");
        } else {
            Object an = img.getTag(R.id.boton_pulso);
            if (an instanceof android.animation.Animator) ((android.animation.Animator) an).cancel();
            img.setTag(R.id.boton_pulso, null);
            img.animate().cancel();
            img.setVisibility(View.GONE);
            img.setRotation(0f);
        }
    }

    private static void balanceo(View img) {
        android.animation.ObjectAnimator a = android.animation.ObjectAnimator.ofFloat(img, View.ROTATION, -1.5f, 1.5f);
        a.setDuration(1800);
        a.setRepeatCount(android.animation.ValueAnimator.INFINITE);
        a.setRepeatMode(android.animation.ValueAnimator.REVERSE);
        a.setInterpolator(new android.view.animation.AccelerateDecelerateInterpolator());
        a.start();
        img.setTag(R.id.boton_pulso, a);
    }

    /** "mm:ss" restante de la forma humana. */
    public static String restante(long ms) {
        long s = Math.max(0, ms) / 1000 + 1;
        return String.format(java.util.Locale.US, "%d:%02d", s / 60, s % 60);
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
