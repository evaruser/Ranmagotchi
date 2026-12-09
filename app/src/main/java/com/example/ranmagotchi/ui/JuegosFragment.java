package com.example.ranmagotchi.ui;

import android.content.Intent;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.example.ranmagotchi.R;
import com.example.ranmagotchi.modelo.Evolucion;
import com.example.ranmagotchi.modelo.Minijuego;
import com.example.ranmagotchi.modelo.Necesidades;
import com.example.ranmagotchi.modelo.Partida;
import com.example.ranmagotchi.modelo.RecordMinijuego;

/** Selección de los minijuegos con sus récords. */
public class JuegosFragment extends BaseFragment {
    private TextView tvEnergia, tvMemoria, tvAtrapa, tvRestaurante;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inf, @Nullable ViewGroup c, @Nullable Bundle b) {
        View v = inf.inflate(R.layout.fragment_juegos, c, false);
        tvEnergia = v.findViewById(R.id.tvEnergia);
        tvMemoria = v.findViewById(R.id.tvMemoriaInfo);
        tvAtrapa = v.findViewById(R.id.tvAtrapaInfo);
        tvRestaurante = v.findViewById(R.id.tvRestauranteInfo);
        v.findViewById(R.id.btnRestaurante).setOnClickListener(x ->
                startActivity(new Intent(requireContext(), RestauranteActivity.class)));
        v.findViewById(R.id.btnMemoria).setOnClickListener(x ->
                startActivity(new Intent(requireContext(), MemoriaActivity.class)));
        v.findViewById(R.id.btnAtrapa).setOnClickListener(x ->
                startActivity(new Intent(requireContext(), AtrapaRamenActivity.class)));
        return v;
    }

    @Override
    protected void refrescar() {
        Partida p = partida();
        String bono = Evolucion.factorMonedasMinijuego(p.personaje) > 1 ? "\n⚔️ Bono Guerrera: +50% monedas" : "";
        tvEnergia.setText("Energía actual: " + Necesidades.entero(p.personaje.necesidades.energia)
                + " ⚡ · Ganas monedas y XP según tu puntaje." + bono);
        tvMemoria.setText(info(p, Minijuego.MEMORIA));
        tvAtrapa.setText(info(p, Minijuego.ATRAPA_RAMEN));
        tvRestaurante.setText(info(p, Minijuego.RESTAURANTE));
    }

    private String info(Partida p, Minijuego j) {
        RecordMinijuego r = p.record(j);
        return j.instrucciones + "\n\nCuesta " + j.costoEnergia + " ⚡ · Récord: " + r.mejorPuntaje
                + " · Victorias: " + r.victorias + " · Partidas: " + r.partidas;
    }
}
