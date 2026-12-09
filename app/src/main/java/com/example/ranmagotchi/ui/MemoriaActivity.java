package com.example.ranmagotchi.ui;

import android.os.CountDownTimer;
import android.os.Handler;
import android.os.Looper;
import android.view.View;
import android.widget.GridLayout;

import com.example.ranmagotchi.R;
import com.example.ranmagotchi.modelo.Minijuego;
import com.example.ranmagotchi.util.Sonidos;
import com.google.android.material.button.MaterialButton;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/** Minijuego 1: memoria por parejas con temporizador. */
public class MemoriaActivity extends MinijuegoActivity {
    private static final String[] FIGURAS = {"🍜", "🐟", "🥟", "🏮", "🔔", "🐱"};
    private static final int SEGUNDOS = 60;
    private static final int FALLOS_GRATIS = 8;
    private static final String REVERSO = "福";

    private GridLayout tablero;
    private final List<String> cartas = new ArrayList<>();
    private final List<MaterialButton> botones = new ArrayList<>();
    private boolean[] resuelta;
    private int primera = -1;
    private boolean bloqueado = false;
    private int pares, fallos, restantes;
    private CountDownTimer timer;
    private final Handler handler = new Handler(Looper.getMainLooper());

    @Override
    protected Minijuego juego() {
        return Minijuego.MEMORIA;
    }

    @Override
    protected int layout() {
        return R.layout.activity_memoria;
    }

    @Override
    protected void empezarRonda() {
        tablero = findViewById(R.id.tablero);
        tablero.removeAllViews();
        tablero.setVisibility(View.VISIBLE);
        cartas.clear();
        botones.clear();
        for (String f : FIGURAS) {
            cartas.add(f);
            cartas.add(f);
        }
        Collections.shuffle(cartas);
        resuelta = new boolean[cartas.size()];
        primera = -1;
        bloqueado = false;
        pares = 0;
        fallos = 0;
        restantes = SEGUNDOS;
        for (int i = 0; i < cartas.size(); i++) {
            MaterialButton b = new MaterialButton(this);
            b.setText(REVERSO);
            b.setTextSize(32);
            b.setTextColor(0xFFFFE082);
            b.setBackgroundResource(R.drawable.fondo_carta);
            b.setBackgroundTintList(null);
            GridLayout.LayoutParams lp = new GridLayout.LayoutParams(
                    GridLayout.spec(GridLayout.UNDEFINED, 1f), GridLayout.spec(GridLayout.UNDEFINED, 1f));
            lp.width = 0;
            lp.height = 0;
            lp.setMargins(8, 8, 8, 8);
            final int idx = i;
            b.setOnClickListener(v -> tocar(idx));
            tablero.addView(b, lp);
            botones.add(b);
        }
        actualizarMarcador();
        timer = new CountDownTimer(SEGUNDOS * 1000L, 1000) {
            @Override
            public void onTick(long ms) {
                restantes = (int) Math.ceil(ms / 1000.0);
                actualizarMarcador();
            }

            @Override
            public void onFinish() {
                restantes = 0;
                actualizarMarcador();
                finalizar(false);
            }
        }.start();
    }

    private void tocar(int i) {
        if (!jugando || bloqueado || resuelta[i] || i == primera) return;
        MaterialButton b = botones.get(i);
        voltear(b, cartas.get(i));
        Sonidos.toque(this);
        if (primera < 0) {
            primera = i;
            return;
        }
        int a = primera;
        primera = -1;
        if (cartas.get(a).equals(cartas.get(i))) {
            resuelta[a] = resuelta[i] = true;
            botones.get(a).setAlpha(0.55f);
            b.setAlpha(0.55f);
            pares++;
            Sonidos.exito(this);
            actualizarMarcador();
            if (pares == FIGURAS.length) finalizar(true);
        } else {
            fallos++;
            bloqueado = true;
            actualizarMarcador();
            handler.postDelayed(() -> {
                voltear(botones.get(a), REVERSO);
                voltear(b, REVERSO);
                bloqueado = false;
            }, 700);
        }
    }

    private int puntaje(boolean gano) {
        int p = pares * 10 - Math.max(0, fallos - FALLOS_GRATIS) + (gano ? restantes : 0);
        return Math.max(0, p);
    }

    private void actualizarMarcador() {
        tvMarcador.setText("⏱ " + restantes + " s   ·   Parejas " + pares + "/" + FIGURAS.length
                + "   ·   Fallos " + fallos + "   ·   Pts " + puntaje(false));
    }

    private void finalizar(boolean gano) {
        if (timer != null) timer.cancel();
        int pts = puntaje(gano);
        handler.postDelayed(() -> {
            tablero.setVisibility(View.GONE);
            terminar(pts, gano);
        }, 500);
    }

    @Override
    protected void detenerRonda() {
        if (timer != null) timer.cancel();
        handler.removeCallbacksAndMessages(null);
    }

    /** Gira la carta como si se diera vuelta: media vuelta, cambia la cara y termina el giro. */
    private void voltear(MaterialButton b, String cara) {
        b.animate().cancel();
        b.setCameraDistance(8000 * getResources().getDisplayMetrics().density);
        b.animate().rotationY(90f).setDuration(110).withEndAction(() -> {
            b.setText(cara);
            b.setRotationY(-90f);
            b.animate().rotationY(0f).setDuration(140)
                    .setInterpolator(new android.view.animation.OvershootInterpolator(2f)).start();
        }).start();
    }
}
