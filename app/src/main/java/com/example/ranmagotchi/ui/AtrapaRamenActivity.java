package com.example.ranmagotchi.ui;

import com.example.ranmagotchi.R;
import com.example.ranmagotchi.modelo.Minijuego;
import com.example.ranmagotchi.util.Sonidos;

/** Minijuego 2: reflejos y coordinación (atrapar comida, esquivar agua fría). */
public class AtrapaRamenActivity extends MinijuegoActivity implements AtrapaRamenView.Oyente {
    private AtrapaRamenView vista;

    @Override
    protected Minijuego juego() {
        return Minijuego.ATRAPA_RAMEN;
    }

    @Override
    protected int layout() {
        return R.layout.activity_atrapa;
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
    public void onMarcador(int puntos, int vidas, int segundos) {
        StringBuilder corazones = new StringBuilder();
        for (int i = 0; i < AtrapaRamenView.VIDAS; i++) corazones.append(i < vidas ? "❤️" : "🖤");
        tvMarcador.setText("⏱ " + segundos + " s   ·   Pts " + puntos + "   ·   " + corazones);
    }

    @Override
    public void onAtrapado(boolean bueno) {
        if (bueno) Sonidos.toque(this);
        else Sonidos.error(this);
    }

    @Override
    public void onFin(int puntos, int vidas) {
        terminar(puntos, vidas > 0 && puntos >= AtrapaRamenView.META);
    }
}
