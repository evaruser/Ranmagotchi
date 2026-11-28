package com.example.ranmagotchi.ui;

import android.os.Bundle;
import android.view.View;
import android.widget.TextView;

import androidx.activity.OnBackPressedCallback;

import com.example.ranmagotchi.R;
import com.example.ranmagotchi.datos.RepositorioJuego;
import com.example.ranmagotchi.modelo.Minijuego;
import com.example.ranmagotchi.modelo.Partida;
import com.example.ranmagotchi.modelo.RecordMinijuego;
import com.example.ranmagotchi.modelo.Resultado;
import com.example.ranmagotchi.util.Sonidos;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;

/**
 * Flujo común de los minijuegos: instrucciones → validar acceso (energía) → jugar →
 * resultado con premio proporcional → repetir o salir.
 */
public abstract class MinijuegoActivity extends BaseActivity {
    protected TextView tvMarcador;
    protected View panel;
    protected boolean jugando = false;

    protected abstract Minijuego juego();

    protected abstract int layout();

    /** Prepara y arranca una ronda nueva. */
    protected abstract void empezarRonda();

    /** Detiene la ronda en curso (al salir). */
    protected abstract void detenerRonda();

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(layout());
        titulo(juego().emoji + " " + juego().nombre);
        tvMarcador = findViewById(R.id.tvMarcador);
        panel = findViewById(R.id.panelInstrucciones);
        ((TextView) findViewById(R.id.tvInstrucciones)).setText(juego().instrucciones);
        findViewById(R.id.btnComenzar).setOnClickListener(v -> intentarIniciar());
        getOnBackPressedDispatcher().addCallback(this, new OnBackPressedCallback(true) {
            @Override
            public void handleOnBackPressed() {
                if (!jugando) {
                    finish();
                    return;
                }
                new MaterialAlertDialogBuilder(MinijuegoActivity.this)
                        .setTitle("¿Abandonar?")
                        .setMessage("La energía ya se gastó y la ronda contará como derrota sin premio.")
                        .setNegativeButton("Seguir jugando", null)
                        .setPositiveButton("Salir", (d, w) -> {
                            detenerRonda();
                            jugando = false;
                            finish();
                        }).show();
            }
        });
        CargadorPartida.asegurar(this, this::mostrarInstrucciones);
    }

    protected void mostrarInstrucciones() {
        Partida p = Partida.actual();
        RecordMinijuego r = p.record(juego());
        ((TextView) findViewById(R.id.tvRecord)).setText("Cuesta " + juego().costoEnergia + " ⚡ (tienes "
                + (int) p.personaje.necesidades.energia + ")\nRécord: " + r.mejorPuntaje + " · Victorias: " + r.victorias);
        panel.setVisibility(View.VISIBLE);
        tvMarcador.setText("Pulsa «Comenzar»");
    }

    private void intentarIniciar() {
        Partida p = Partida.actual();
        if (p == null) return;
        p.actualizar(System.currentTimeMillis());
        Resultado r = p.iniciarMinijuego(juego(), System.currentTimeMillis());
        if (!r.exito) {
            Ui.resultado(this, r);
            return;
        }
        RepositorioJuego.get(this).guardar(p);
        Sonidos.exito(this);
        panel.setVisibility(View.GONE);
        jugando = true;
        empezarRonda();
    }

    /** Llamado por la subclase al terminar la ronda. */
    protected void terminar(int puntaje, boolean gano) {
        if (!jugando) return;
        jugando = false;
        Partida p = Partida.actual();
        if (p == null) return;
        Resultado r = p.terminarMinijuego(juego(), puntaje, gano, System.currentTimeMillis());
        RepositorioJuego.get(this).guardar(p);
        p.notificar();
        StringBuilder sb = new StringBuilder(r.mensaje);
        for (String e : p.consumirEventos()) sb.append("\n").append(e);
        if (gano) Sonidos.premio(this);
        else Sonidos.error(this);
        if (isFinishing()) return;
        new MaterialAlertDialogBuilder(this)
                .setTitle(gano ? "🏆 ¡Victoria!" : "💧 Derrota")
                .setMessage(sb.toString())
                .setCancelable(false)
                .setNegativeButton("Salir", (d, w) -> finish())
                .setPositiveButton("Repetir", (d, w) -> mostrarInstrucciones())
                .show();
    }

    @Override
    protected void onDestroy() {
        detenerRonda();
        super.onDestroy();
    }
}
