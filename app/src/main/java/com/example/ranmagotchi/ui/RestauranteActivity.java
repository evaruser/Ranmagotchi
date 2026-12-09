package com.example.ranmagotchi.ui;

import com.example.ranmagotchi.R;
import com.example.ranmagotchi.modelo.Minijuego;
import com.example.ranmagotchi.modelo.ReglasRestaurante;
import com.example.ranmagotchi.util.Sonidos;

/** Minijuego 3: atender clientes del Neko-Hanten arrastrando el plato que piden. */
public class RestauranteActivity extends MinijuegoActivity implements RestauranteView.Oyente {
    private RestauranteView vista;

    @Override
    protected Minijuego juego() {
        return Minijuego.RESTAURANTE;
    }

    @Override
    protected int layout() {
        return R.layout.activity_restaurante;
    }

    @Override
    protected void empezarRonda() {
        vista = findViewById(R.id.juego);
        vista.setOyente(this);
        vista.iniciar();
    }

    @Override
    protected void detenerRonda() {
        if (vista != null) vista.detener();
    }

    @Override
    public void onMarcador(int atendidos, int puntos, int vidas) {
        StringBuilder corazones = new StringBuilder();
        for (int i = 0; i < ReglasRestaurante.VIDAS; i++) corazones.append(i < vidas ? "❤️" : "🖤");
        tvMarcador.setText("😋 " + atendidos + "/" + ReglasRestaurante.META + "   ·   Pts " + puntos
                + "   ·   " + corazones);
    }

    @Override
    public void onServido(boolean correcto) {
        if (correcto) Sonidos.toque(this);
        else Sonidos.error(this);
    }

    @Override
    public void onClientePerdido() {
        Sonidos.error(this);
    }

    @Override
    public void onFin(int puntos, int atendidos) {
        terminar(puntos, ReglasRestaurante.gano(atendidos));
    }
}
