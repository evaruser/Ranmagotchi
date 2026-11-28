package com.example.ranmagotchi.ui;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.util.AttributeSet;
import android.view.MotionEvent;
import android.view.View;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Random;

/** Lienzo del minijuego "Atrapa el ramen" con su propio ciclo de animación. */
public class AtrapaRamenView extends View {
    public static final int VIDAS = 3;
    public static final int META = 20;
    public static final int DURACION_S = 40;

    public interface Oyente {
        void onMarcador(int puntos, int vidas, int segundos);

        void onAtrapado(boolean bueno);

        void onFin(int puntos, int vidas);
    }

    private static class Objeto {
        float x, y, v;
        String emoji;
        int valor; // <0 = agua fría
    }

    private final Paint emoji = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint texto = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final List<Objeto> objetos = new ArrayList<>();
    private final Random azar = new Random();
    private Oyente oyente;
    private boolean corriendo = false;
    private float jugadorX = -1;
    private int puntos, vidas;
    private long inicio, ultimo, proximo;
    private long destelloHasta = 0;
    private String aviso = "";

    public AtrapaRamenView(Context c, AttributeSet a) {
        super(c, a);
        emoji.setTextAlign(Paint.Align.CENTER);
        texto.setTextAlign(Paint.Align.CENTER);
        texto.setColor(Color.WHITE);
        texto.setFakeBoldText(true);
        texto.setShadowLayer(6, 0, 0, Color.BLACK);
    }

    public void setOyente(Oyente o) {
        oyente = o;
    }

    public void iniciar() {
        objetos.clear();
        puntos = 0;
        vidas = VIDAS;
        jugadorX = getWidth() / 2f;
        inicio = ultimo = System.nanoTime();
        proximo = inicio;
        aviso = "";
        corriendo = true;
        postInvalidateOnAnimation();
    }

    public void detener() {
        corriendo = false;
    }

    private float dp(float v) {
        return v * getResources().getDisplayMetrics().density;
    }

    @Override
    public boolean onTouchEvent(MotionEvent e) {
        if (!corriendo) return false;
        jugadorX = Math.max(dp(28), Math.min(getWidth() - dp(28), e.getX()));
        if (e.getAction() == MotionEvent.ACTION_UP) performClick();
        return true;
    }

    @Override
    public boolean performClick() {
        return super.performClick();
    }

    private void generar(float t) {
        Objeto o = new Objeto();
        o.x = dp(24) + azar.nextFloat() * (getWidth() - dp(48));
        o.y = -dp(30);
        float dificultad = 1 + t / DURACION_S; // se acelera con el tiempo
        o.v = dp(170 + azar.nextInt(110)) * dificultad;
        int r = azar.nextInt(100);
        if (r < 30 + (int) (t / 2)) {
            o.emoji = "💧";
            o.valor = -1;
        } else if (r < 75) {
            o.emoji = "🍜";
            o.valor = 1;
        } else if (r < 93) {
            o.emoji = "🐟";
            o.valor = 2;
        } else {
            o.emoji = "🥟";
            o.valor = 3;
        }
        objetos.add(o);
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        int w = getWidth(), h = getHeight();
        // Fondo: cielo + calle del Neko-Hanten
        canvas.drawColor(Color.rgb(255, 236, 179));
        Paint suelo = new Paint();
        suelo.setColor(Color.rgb(198, 139, 89));
        canvas.drawRect(0, h - dp(40), w, h, suelo);
        if (System.currentTimeMillis() < destelloHasta) canvas.drawColor(Color.argb(90, 30, 136, 229));

        long ahora = System.nanoTime();
        float dt = Math.min(0.05f, (ahora - ultimo) / 1e9f);
        ultimo = ahora;
        float t = (ahora - inicio) / 1e9f;
        int seg = Math.max(0, DURACION_S - (int) t);
        float yJugador = h - dp(70);
        if (jugadorX < 0) jugadorX = w / 2f;

        if (corriendo) {
            if (ahora >= proximo) {
                generar(t);
                float intervalo = Math.max(0.32f, 0.75f - t * 0.011f);
                proximo = ahora + (long) (intervalo * 1e9);
            }
            Iterator<Objeto> it = objetos.iterator();
            while (it.hasNext()) {
                Objeto o = it.next();
                o.y += o.v * dt;
                boolean choca = Math.abs(o.x - jugadorX) < dp(38) && Math.abs(o.y - yJugador) < dp(30);
                if (choca) {
                    it.remove();
                    if (o.valor < 0) {
                        vidas--;
                        destelloHasta = System.currentTimeMillis() + 300;
                        aviso = "¡Agua fría!";
                    } else {
                        puntos += o.valor;
                        aviso = "+" + o.valor;
                    }
                    if (oyente != null) oyente.onAtrapado(o.valor > 0);
                } else if (o.y > h + dp(30)) {
                    it.remove();
                }
            }
            if (oyente != null) oyente.onMarcador(puntos, vidas, seg);
            if (vidas <= 0 || seg <= 0) {
                corriendo = false;
                if (oyente != null) oyente.onFin(puntos, Math.max(0, vidas));
            }
        }

        emoji.setTextSize(dp(34));
        for (Objeto o : objetos) canvas.drawText(o.emoji, o.x, o.y, emoji);
        emoji.setTextSize(dp(52));
        canvas.drawText("🐱", jugadorX, yJugador + dp(18), emoji);
        texto.setTextSize(dp(20));
        if (!aviso.isEmpty()) canvas.drawText(aviso, jugadorX, yJugador - dp(40), texto);
        if (corriendo) postInvalidateOnAnimation();
    }
}
