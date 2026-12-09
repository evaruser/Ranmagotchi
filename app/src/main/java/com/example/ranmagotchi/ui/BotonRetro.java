package com.example.ranmagotchi.ui;

import android.animation.ObjectAnimator;
import android.animation.PropertyValuesHolder;
import android.animation.ValueAnimator;
import android.annotation.SuppressLint;
import android.content.res.ColorStateList;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.LayerDrawable;
import android.graphics.drawable.RippleDrawable;
import android.graphics.drawable.StateListDrawable;
import android.text.SpannableString;
import android.text.Spanned;
import android.text.style.RelativeSizeSpan;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;
import android.view.animation.AccelerateDecelerateInterpolator;
import android.view.animation.DecelerateInterpolator;
import android.view.animation.OvershootInterpolator;

import androidx.core.graphics.ColorUtils;

import com.example.ranmagotchi.R;
import com.google.android.material.button.MaterialButton;

/**
 * Botones "arcade" con relieve: cara con degradado y brillo, borde inferior más oscuro que
 * se hunde al presionar, rebote elástico al soltar y pulso opcional para llamar la atención.
 *
 * En XML basta con poner {@code android:tag="btn:<color>"} en un MaterialButton;
 * {@link #estilizarArbol(View)} (llamado por BaseActivity y BaseFragment) los recorre.
 * Los botones creados o recoloreados en código usan {@link #aplicar(MaterialButton, int)}.
 */
public final class BotonRetro {
    // Paleta de la app (coincide con colors.xml y los colores de las estadísticas).
    public static final int ROJO = 0xFFD32F2F;
    public static final int DORADO = 0xFFFFB300;
    public static final int VERDE = 0xFF43A047;
    public static final int AZUL = 0xFF1E88E5;
    public static final int NARANJA = 0xFFF4511E;
    public static final int ROSA = 0xFFD81B60;
    public static final int MORADO = 0xFF8E24AA;
    public static final int INDIGO = 0xFF5E35B1;
    public static final int TURQUESA = 0xFF00897B;
    public static final int GRIS = 0xFF9E9E9E;
    /** Botón secundario: cara crema con texto y borde rojos. */
    public static final int CREMA = 0xFFFFF3D6;

    private static final String PREFIJO = "btn:";

    private BotonRetro() {
    }

    /** Recorre la jerarquía y da estilo a cada MaterialButton marcado con tag "btn:color". */
    public static void estilizarArbol(View v) {
        if (v instanceof MaterialButton) {
            Object tag = v.getTag();
            if (tag instanceof String && ((String) tag).startsWith(PREFIJO)) {
                String nombre = ((String) tag).substring(PREFIJO.length());
                if ("circulo".equals(nombre)) circulo((MaterialButton) v);
                else aplicar((MaterialButton) v, color(nombre));
            }
        } else if (v instanceof ViewGroup) {
            ViewGroup g = (ViewGroup) v;
            for (int i = 0; i < g.getChildCount(); i++) estilizarArbol(g.getChildAt(i));
        }
    }

    static int color(String nombre) {
        switch (nombre) {
            case "dorado": return DORADO;
            case "verde": return VERDE;
            case "azul": return AZUL;
            case "naranja": return NARANJA;
            case "rosa": return ROSA;
            case "morado": return MORADO;
            case "indigo": return INDIGO;
            case "turquesa": return TURQUESA;
            case "gris": return GRIS;
            case "crema": return CREMA;
            default: return ROJO;
        }
    }

    /** Aplica el estilo con relieve del color dado. Si ya tiene ese color no hace nada. */
    public static void aplicar(MaterialButton b, int color) {
        Object previo = b.getTag(R.id.boton_color);
        if (previo instanceof Integer && (Integer) previo == color) return;
        b.setTag(R.id.boton_color, color);

        float d = b.getResources().getDisplayMetrics().density;
        int labio = Math.round(5 * d);
        float radio = 16 * d;
        boolean claro = ColorUtils.calculateLuminance(color) > 0.42;
        int texto = color == CREMA ? 0xFFB71C1C : claro ? 0xFF3E2723 : Color.WHITE;
        int borde = color == CREMA ? 0xFFC62828 : oscurecer(color, 0.55f);

        int gris = ColorUtils.blendARGB(color, 0xFFBDBDBD, 0.7f);
        StateListDrawable estados = new StateListDrawable();
        estados.addState(new int[]{-android.R.attr.state_enabled},
                capa(gris, oscurecer(gris, 0.75f), radio, labio, false, d));
        estados.addState(new int[]{android.R.attr.state_pressed},
                capa(color, borde, radio, labio, true, d));
        estados.addState(new int[]{}, capa(color, borde, radio, labio, false, d));
        estados.setExitFadeDuration(90);
        Drawable fondo = new RippleDrawable(ColorStateList.valueOf(0x40FFFFFF), estados, null);

        b.setBackgroundTintList(null);
        b.setBackground(fondo);
        b.setStateListAnimator(null);
        b.setInsetTop(0);
        b.setInsetBottom(0);
        b.setMinimumHeight(Math.round(48 * d));
        b.setTypeface(b.getTypeface(), Typeface.BOLD);
        b.setAllCaps(false);
        b.setTextColor(new ColorStateList(
                new int[][]{{-android.R.attr.state_enabled}, {}},
                new int[]{ColorUtils.setAlphaComponent(texto, claro || color == CREMA ? 150 : 210), texto}));
        if (!claro && color != CREMA) b.setShadowLayer(2.5f * d, 0, 1.2f * d, 0x66000000);
        else b.setShadowLayer(0, 0, 0, 0);
        // El texto baja junto con la cara al presionar.
        int base = Math.round(8 * d);
        b.setPadding(Math.max(b.getPaddingLeft(), Math.round(6 * d)), base,
                Math.max(b.getPaddingRight(), Math.round(6 * d)), base + labio);
        android.view.ViewGroup.LayoutParams lp = b.getLayoutParams();
        if (lp instanceof ViewGroup.MarginLayoutParams) {
            ViewGroup.MarginLayoutParams m = (ViewGroup.MarginLayoutParams) lp;
            int sep = Math.round(4 * d);
            if (m.topMargin < sep && m.bottomMargin < sep) {
                m.topMargin = Math.max(m.topMargin, sep);
                m.bottomMargin = Math.max(m.bottomMargin, sep);
                b.setLayoutParams(m);
            }
        }
        rebote(b);
    }

    /** Botón redondo translúcido para íconos de la barra roja (⚙️, ←). */
    public static void circulo(MaterialButton b) {
        float d = b.getResources().getDisplayMetrics().density;
        GradientDrawable c = new GradientDrawable();
        c.setShape(GradientDrawable.OVAL);
        c.setColors(new int[]{0x55FFFFFF, 0x22FFFFFF});
        c.setStroke(Math.round(2 * d), 0xCCFFC107);
        b.setBackgroundTintList(null);
        b.setBackground(new RippleDrawable(ColorStateList.valueOf(0x66FFE082), c, null));
        b.setStateListAnimator(null);
        b.setInsetTop(0);
        b.setInsetBottom(0);
        rebote(b);
    }

    /** Dibuja: labio oscuro abajo + cara con degradado + brillo superior + contorno. */
    private static Drawable capa(int color, int borde, float radio, int labio, boolean presionado, float d) {
        GradientDrawable sombra = redondo(borde, radio);
        GradientDrawable cara = new GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM,
                new int[]{aclarar(color, presionado ? 0.08f : 0.25f), color, oscurecer(color, 0.9f)});
        cara.setCornerRadius(radio);
        cara.setStroke(Math.max(1, Math.round(1.5f * d)), borde);
        GradientDrawable brillo = new GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM,
                new int[]{0x66FFFFFF, 0x00FFFFFF});
        brillo.setCornerRadii(new float[]{radio, radio, radio, radio, radio * 0.5f, radio * 0.5f,
                radio * 0.5f, radio * 0.5f});
        LayerDrawable l = new LayerDrawable(new Drawable[]{sombra, cara, brillo});
        int bajada = presionado ? labio - Math.round(1.5f * d) : 0;
        // Sombra: siempre ocupa todo. Cara: se apoya sobre el labio; al presionar baja.
        l.setLayerInset(0, 0, Math.round(2 * d), 0, 0);
        l.setLayerInset(1, 0, bajada, 0, labio - bajada);
        int m = Math.round(4 * d);
        l.setLayerInset(2, m, bajada + Math.round(2 * d), m, labio - bajada + Math.round(14 * d));
        return l;
    }

    private static GradientDrawable redondo(int color, float radio) {
        GradientDrawable g = new GradientDrawable();
        g.setColor(color);
        g.setCornerRadius(radio);
        return g;
    }

    /** Se encoge al tocar y vuelve con un rebote elástico. No consume el toque. */
    @SuppressLint("ClickableViewAccessibility")
    private static void rebote(View b) {
        b.setOnTouchListener((v, e) -> {
            if (!v.isEnabled()) return false;
            switch (e.getActionMasked()) {
                case MotionEvent.ACTION_DOWN:
                    v.animate().scaleX(0.93f).scaleY(0.93f).setDuration(70)
                            .setInterpolator(new DecelerateInterpolator()).start();
                    break;
                case MotionEvent.ACTION_UP:
                case MotionEvent.ACTION_CANCEL:
                    v.animate().scaleX(1f).scaleY(1f).setDuration(320)
                            .setInterpolator(new OvershootInterpolator(4f)).start();
                    break;
                default:
                    break;
            }
            return false;
        });
    }

    /** Latido suave para el botón principal de una pantalla (o una recompensa lista). */
    public static void pulso(View v, boolean activo) {
        Object a = v.getTag(R.id.boton_pulso);
        if (a instanceof ObjectAnimator) {
            if (activo) return;
            ((ObjectAnimator) a).cancel();
            v.setTag(R.id.boton_pulso, null);
            v.setScaleX(1f);
            v.setScaleY(1f);
            return;
        }
        if (!activo) return;
        ObjectAnimator an = ObjectAnimator.ofPropertyValuesHolder(v,
                PropertyValuesHolder.ofFloat(View.SCALE_X, 1f, 1.05f),
                PropertyValuesHolder.ofFloat(View.SCALE_Y, 1f, 1.05f));
        an.setDuration(700);
        an.setRepeatCount(ValueAnimator.INFINITE);
        an.setRepeatMode(ValueAnimator.REVERSE);
        an.setInterpolator(new AccelerateDecelerateInterpolator());
        an.start();
        v.setTag(R.id.boton_pulso, an);
        v.addOnAttachStateChangeListener(new View.OnAttachStateChangeListener() {
            @Override
            public void onViewAttachedToWindow(View x) {
            }

            @Override
            public void onViewDetachedFromWindow(View x) {
                an.cancel();
            }
        });
    }

    /** Texto de dos líneas "emoji\netiqueta" con el emoji más grande. */
    public static void texto(MaterialButton b, String t) {
        int salto = t.indexOf('\n');
        if (salto <= 0) {
            b.setText(t);
            return;
        }
        SpannableString s = new SpannableString(t);
        s.setSpan(new RelativeSizeSpan(1.7f), 0, salto, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
        b.setText(s);
    }

    /** Aparece desde abajo con rebote, escalonado según el índice (para grillas de botones). */
    public static void entrada(View v, int indice) {
        v.setAlpha(0f);
        v.setTranslationY(40 * v.getResources().getDisplayMetrics().density);
        v.animate().alpha(1f).translationY(0f).setStartDelay(60L * indice).setDuration(380)
                .setInterpolator(new OvershootInterpolator(1.6f)).start();
    }

    private static int oscurecer(int c, float f) {
        return Color.argb(Color.alpha(c), Math.round(Color.red(c) * f), Math.round(Color.green(c) * f),
                Math.round(Color.blue(c) * f));
    }

    private static int aclarar(int c, float f) {
        return ColorUtils.blendARGB(c, Color.WHITE, f);
    }
}
