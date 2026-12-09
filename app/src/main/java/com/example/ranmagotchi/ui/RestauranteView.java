package com.example.ranmagotchi.ui;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.graphics.Shader;
import android.util.AttributeSet;
import android.view.MotionEvent;
import android.view.View;

import com.example.ranmagotchi.modelo.ReglasRestaurante;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Random;

/**
 * Lienzo del minijuego "Servicio del Neko-Hanten": los clientes se sientan, piden un plato
 * y el jugador lo arrastra desde la bandeja inferior. Las reglas numéricas están en
 * {@link ReglasRestaurante}; aquí sólo vive la animación, el dibujo y el arrastre.
 */
public class RestauranteView extends View {

    public interface Oyente {
        void onMarcador(int atendidos, int puntos, int vidas);

        void onServido(boolean correcto);

        void onClientePerdido();

        void onFin(int puntos, int atendidos);
    }

    private enum Fase { LLEGANDO, ESPERANDO, FELIZ, ENOJADO }

    private static class Cliente {
        int asiento, plato;
        String cara;
        float paciencia, restante;
        float t;            // tiempo en la fase actual
        float temblor;      // segundos de sacudida por plato equivocado
        Fase fase = Fase.LLEGANDO;
    }

    private static class Flotante {
        float x, y, t;
        String texto;
        int color;
    }

    /** Clientes: gente del barrio y algunos conocidos de Nerima (Genma panda, Mousse pato, P-chan). */
    private static final String[] CARAS = {"🧑", "👩", "👨", "👧", "👦", "👵", "👴", "🐼", "🦆", "🐷"};

    private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint emoji = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint texto = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Random azar = new Random();
    private final List<Cliente> clientes = new ArrayList<>();
    private final List<Flotante> flotantes = new ArrayList<>();
    private final RectF r = new RectF();
    private final Path cola = new Path();

    private Oyente oyente;
    private boolean corriendo = false;
    private int atendidos, puntos, perdidos;
    private long ultimo;
    private float proximaLlegada;
    private float tiempo;

    // Arrastre
    private int arrastrando = -1;
    private float dedoX, dedoY;

    public RestauranteView(Context c, AttributeSet a) {
        super(c, a);
        emoji.setTextAlign(Paint.Align.CENTER);
        texto.setTextAlign(Paint.Align.CENTER);
        texto.setFakeBoldText(true);
    }

    public void setOyente(Oyente o) {
        oyente = o;
    }

    public void iniciar() {
        clientes.clear();
        flotantes.clear();
        atendidos = puntos = perdidos = 0;
        tiempo = 0;
        proximaLlegada = 0.4f;
        arrastrando = -1;
        ultimo = System.nanoTime();
        corriendo = true;
        avisar();
        postInvalidateOnAnimation();
    }

    public void detener() {
        corriendo = false;
    }

    private float dp(float v) {
        return v * getResources().getDisplayMetrics().density;
    }

    // ---------- Geometría ----------

    private float asientoX(int i) {
        return getWidth() * (1 + 2 * (i % 3)) / 6f;
    }

    private float asientoY(int i) {
        return getHeight() * (i < 3 ? 0.27f : 0.53f);
    }

    private float bandejaY() {
        return getHeight() - dp(62);
    }

    private float platoX(int i, int n) {
        return getWidth() * (i + 0.5f) / n;
    }

    // ---------- Lógica ----------

    private void avisar() {
        if (oyente != null) oyente.onMarcador(atendidos, puntos, ReglasRestaurante.VIDAS - perdidos);
    }

    private void llegaCliente() {
        boolean[] ocupado = new boolean[ReglasRestaurante.ASIENTOS];
        for (Cliente c : clientes) ocupado[c.asiento] = true;
        List<Integer> libres = new ArrayList<>();
        for (int i = 0; i < ocupado.length; i++) if (!ocupado[i]) libres.add(i);
        if (libres.isEmpty()) return;
        Cliente c = new Cliente();
        c.asiento = libres.get(azar.nextInt(libres.size()));
        c.cara = CARAS[azar.nextInt(CARAS.length)];
        c.plato = azar.nextInt(ReglasRestaurante.platosDisponibles(atendidos));
        c.paciencia = c.restante = ReglasRestaurante.paciencia(atendidos);
        clientes.add(c);
    }

    private int esperando() {
        int n = 0;
        for (Cliente c : clientes) if (c.fase == Fase.LLEGANDO || c.fase == Fase.ESPERANDO) n++;
        return n;
    }

    private void actualizar(float dt) {
        tiempo += dt;
        proximaLlegada -= dt;
        if (proximaLlegada <= 0) {
            if (esperando() < ReglasRestaurante.clientesSimultaneos(atendidos)) llegaCliente();
            proximaLlegada = ReglasRestaurante.intervaloLlegada(atendidos) * (0.8f + azar.nextFloat() * 0.4f);
        }
        Iterator<Cliente> it = clientes.iterator();
        while (it.hasNext()) {
            Cliente c = it.next();
            c.t += dt;
            c.temblor = Math.max(0, c.temblor - dt);
            switch (c.fase) {
                case LLEGANDO:
                    if (c.t > 0.35f) {
                        c.fase = Fase.ESPERANDO;
                        c.t = 0;
                    }
                    break;
                case ESPERANDO:
                    c.restante -= dt;
                    if (c.restante <= 0) {
                        c.fase = Fase.ENOJADO;
                        c.t = 0;
                        perdidos++;
                        flotante(asientoX(c.asiento), asientoY(c.asiento) - dp(40), "💢 ¡Me voy!", Color.rgb(198, 40, 40));
                        if (oyente != null) oyente.onClientePerdido();
                        avisar();
                    }
                    break;
                default:
                    if (c.t > 0.6f) it.remove();
                    break;
            }
        }
        Iterator<Flotante> f = flotantes.iterator();
        while (f.hasNext()) {
            Flotante x = f.next();
            x.t += dt;
            x.y -= dp(40) * dt;
            if (x.t > 1.1f) f.remove();
        }
        if (perdidos >= ReglasRestaurante.VIDAS) {
            corriendo = false;
            arrastrando = -1;
            if (oyente != null) oyente.onFin(puntos, atendidos);
        }
    }

    private void flotante(float x, float y, String t, int color) {
        // Si ya hay un texto en ese lugar, el nuevo se apila encima para que no se encimen.
        for (Flotante o : flotantes) {
            if (Math.abs(o.x - x) < dp(80) && Math.abs(o.y - y) < dp(18)) y = o.y - dp(22);
        }
        Flotante f = new Flotante();
        f.x = x;
        f.y = y;
        f.texto = t;
        f.color = color;
        flotantes.add(f);
    }

    /** Suelta el plato sobre el cliente más cercano al dedo (si lo hay). */
    private void soltar(float x, float y) {
        Cliente objetivo = null;
        float mejor = dp(70);
        for (Cliente c : clientes) {
            if (c.fase != Fase.ESPERANDO) continue;
            float d = (float) Math.hypot(x - asientoX(c.asiento), y - (asientoY(c.asiento) - dp(10)));
            if (d < mejor) {
                mejor = d;
                objetivo = c;
            }
        }
        if (objetivo == null) return;
        float cx = asientoX(objetivo.asiento), cy = asientoY(objetivo.asiento);
        if (objetivo.plato == arrastrando) {
            int pts = ReglasRestaurante.puntosOrden(objetivo.restante / objetivo.paciencia);
            puntos += pts;
            atendidos++;
            objetivo.fase = Fase.FELIZ;
            objetivo.t = 0;
            flotante(cx, cy - dp(44), "😋 +" + pts, Color.rgb(46, 125, 50));
            if (ReglasRestaurante.platosDisponibles(atendidos) > ReglasRestaurante.platosDisponibles(atendidos - 1)) {
                flotante(getWidth() / 2f, bandejaY() - dp(60), "¡Nuevo plato en el menú!", Color.rgb(230, 81, 0));
            }
            if (oyente != null) oyente.onServido(true);
        } else {
            objetivo.restante -= ReglasRestaurante.castigoPlatoEquivocado(objetivo.paciencia);
            objetivo.temblor = 0.4f;
            flotante(cx, cy - dp(44), "¡Eso no lo pedí!", Color.rgb(198, 40, 40));
            if (oyente != null) oyente.onServido(false);
        }
        avisar();
    }

    @Override
    public boolean onTouchEvent(MotionEvent e) {
        if (!corriendo) return false;
        dedoX = e.getX();
        dedoY = e.getY();
        switch (e.getActionMasked()) {
            case MotionEvent.ACTION_DOWN:
                arrastrando = -1;
                if (dedoY > bandejaY() - dp(40)) {
                    int n = ReglasRestaurante.platosDisponibles(atendidos);
                    int i = (int) (dedoX / (getWidth() / (float) n));
                    if (i >= 0 && i < n) arrastrando = i;
                }
                return true;
            case MotionEvent.ACTION_UP:
                if (arrastrando >= 0) soltar(dedoX, dedoY);
                arrastrando = -1;
                performClick();
                return true;
            case MotionEvent.ACTION_CANCEL:
                arrastrando = -1;
                return true;
            default:
                return true;
        }
    }

    @Override
    public boolean performClick() {
        return super.performClick();
    }

    // ---------- Dibujo ----------

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        long ahora = System.nanoTime();
        float dt = Math.min(0.05f, (ahora - ultimo) / 1e9f);
        ultimo = ahora;
        if (corriendo) actualizar(dt);

        int w = getWidth(), h = getHeight();
        dibujarLocal(canvas, w, h);
        for (Cliente c : clientes) dibujarCliente(canvas, c);
        dibujarBandeja(canvas, w);
        for (Flotante f : flotantes) {
            texto.setTextSize(dp(17));
            texto.setColor(f.color);
            texto.setAlpha((int) (255 * Math.max(0, 1 - f.t / 1.1f)));
            texto.setShadowLayer(dp(3), 0, 0, Color.WHITE);
            canvas.drawText(f.texto, f.x, f.y, texto);
            texto.setAlpha(255);
        }
        if (arrastrando >= 0) {
            emoji.setTextSize(dp(46));
            p.setColor(Color.argb(60, 0, 0, 0));
            canvas.drawCircle(dedoX + dp(4), dedoY + dp(6), dp(26), p);
            canvas.drawText(ReglasRestaurante.PLATOS[arrastrando], dedoX, dedoY + dp(16), emoji);
        }
        if (corriendo) postInvalidateOnAnimation();
    }

    private void dibujarLocal(Canvas c, int w, int h) {
        // Pared crema con franja roja, piso de madera
        p.setShader(new LinearGradient(0, 0, 0, h, Color.rgb(255, 243, 214), Color.rgb(250, 224, 178), Shader.TileMode.CLAMP));
        c.drawRect(0, 0, w, h, p);
        p.setShader(null);
        p.setColor(Color.rgb(183, 28, 28));
        c.drawRect(0, 0, w, dp(46), p);
        p.setColor(Color.rgb(249, 168, 37));
        c.drawRect(0, dp(46), w, dp(50), p);
        texto.setColor(Color.rgb(255, 224, 130));
        texto.setTextSize(dp(20));
        texto.setShadowLayer(0, 0, 0, 0);
        c.drawText("猫飯店  Neko-Hanten", w / 2f, dp(31), texto);
        emoji.setTextSize(dp(26));
        c.drawText("🏮", dp(22), dp(78), emoji);
        c.drawText("🏮", w - dp(22), dp(78), emoji);
        // Piso
        float piso = getHeight() * 0.66f;
        p.setColor(Color.rgb(205, 146, 92));
        c.drawRect(0, piso, w, h, p);
        p.setColor(Color.rgb(185, 124, 68));
        for (float y = piso + dp(16); y < h; y += dp(20)) c.drawRect(0, y, w, y + dp(1.5f), p);
        // Mesas
        for (int i = 0; i < ReglasRestaurante.ASIENTOS; i++) {
            float x = asientoX(i), y = asientoY(i);
            p.setColor(Color.argb(40, 0, 0, 0));
            c.drawOval(x - dp(44), y + dp(36), x + dp(44), y + dp(46), p);
            p.setColor(Color.rgb(141, 85, 52));
            r.set(x - dp(42), y + dp(14), x + dp(42), y + dp(26));
            c.drawRoundRect(r, dp(5), dp(5), p);
            p.setColor(Color.rgb(109, 62, 35));
            c.drawRect(x - dp(3), y + dp(26), x + dp(3), y + dp(40), p);
        }
    }

    private void dibujarCliente(Canvas c, Cliente k) {
        float x = asientoX(k.asiento), y = asientoY(k.asiento);
        float escala = 1f, alfa = 1f, dx = 0;
        if (k.fase == Fase.LLEGANDO) escala = 0.4f + 0.6f * Math.min(1, k.t / 0.35f);
        if (k.fase == Fase.FELIZ || k.fase == Fase.ENOJADO) {
            alfa = Math.max(0, 1 - k.t / 0.6f);
            dx = (k.fase == Fase.FELIZ ? 1 : -1) * dp(60) * k.t;
        }
        float ratio = k.paciencia > 0 ? Math.max(0, k.restante / k.paciencia) : 0;
        if (k.temblor > 0 || (k.fase == Fase.ESPERANDO && ratio < 0.25f)) {
            dx += (float) Math.sin(tiempo * 60) * dp(3);
        }
        x += dx;
        String cara = k.fase == Fase.FELIZ ? "😋" : k.fase == Fase.ENOJADO ? "😡" : k.cara;
        emoji.setTextSize(dp(44) * escala);
        emoji.setAlpha((int) (255 * alfa));
        c.drawText(cara, x, y + dp(12), emoji);
        if (k.fase == Fase.ESPERANDO && ratio < 0.35f) {
            emoji.setTextSize(dp(18));
            c.drawText("💢", x + dp(22), y - dp(18), emoji);
        }
        emoji.setAlpha(255);
        if (k.fase != Fase.ESPERANDO && k.fase != Fase.LLEGANDO) return;

        // Globo con el pedido
        float by = y - dp(60);
        p.setColor(Color.WHITE);
        r.set(x - dp(26), by - dp(22), x + dp(26), by + dp(20));
        c.drawRoundRect(r, dp(14), dp(14), p);
        cola.reset();
        cola.moveTo(x - dp(7), by + dp(18));
        cola.lineTo(x + dp(7), by + dp(18));
        cola.lineTo(x, by + dp(28));
        cola.close();
        c.drawPath(cola, p);
        p.setStyle(Paint.Style.STROKE);
        p.setStrokeWidth(dp(1.5f));
        p.setColor(Color.rgb(62, 39, 35));
        c.drawRoundRect(r, dp(14), dp(14), p);
        p.setStyle(Paint.Style.FILL);
        emoji.setTextSize(dp(26) * escala);
        c.drawText(ReglasRestaurante.PLATOS[k.plato], x, by + dp(9), emoji);

        // Barra de paciencia (verde → amarillo → rojo)
        float bw = dp(64);
        p.setColor(Color.argb(70, 0, 0, 0));
        r.set(x - bw / 2, y + dp(30), x + bw / 2, y + dp(37));
        c.drawRoundRect(r, dp(4), dp(4), p);
        p.setColor(Color.HSVToColor(new float[]{120 * ratio, 0.85f, 0.85f}));
        r.set(x - bw / 2, y + dp(30), x - bw / 2 + bw * ratio, y + dp(37));
        c.drawRoundRect(r, dp(4), dp(4), p);
    }

    private void dibujarBandeja(Canvas c, int w) {
        float y = bandejaY();
        p.setShader(new LinearGradient(0, y - dp(40), 0, y + dp(50), Color.rgb(161, 98, 54), Color.rgb(112, 64, 33), Shader.TileMode.CLAMP));
        r.set(dp(6), y - dp(40), w - dp(6), y + dp(54));
        c.drawRoundRect(r, dp(16), dp(16), p);
        p.setShader(null);
        int n = ReglasRestaurante.platosDisponibles(atendidos);
        for (int i = 0; i < n; i++) {
            float x = platoX(i, n);
            p.setColor(Color.rgb(255, 248, 225));
            c.drawCircle(x, y, dp(30), p);
            p.setStyle(Paint.Style.STROKE);
            p.setStrokeWidth(dp(2.5f));
            p.setColor(Color.rgb(198, 40, 40));
            c.drawCircle(x, y, dp(30), p);
            p.setStyle(Paint.Style.FILL);
            emoji.setTextSize(dp(34));
            emoji.setAlpha(i == arrastrando ? 90 : 255);
            c.drawText(ReglasRestaurante.PLATOS[i], x, y + dp(12), emoji);
            emoji.setAlpha(255);
            texto.setTextSize(dp(11));
            texto.setColor(Color.rgb(255, 236, 179));
            texto.setShadowLayer(0, 0, 0, 0);
            c.drawText(ReglasRestaurante.NOMBRES[i], x, y + dp(46), texto);
        }
    }
}
