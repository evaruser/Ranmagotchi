package com.example.ranmagotchi.ui;

import android.content.Intent;
import android.os.Bundle;
import android.widget.ImageView;
import android.widget.TextView;

import com.example.ranmagotchi.R;
import com.example.ranmagotchi.datos.Preferencias;
import com.example.ranmagotchi.datos.RepositorioJuego;
import com.example.ranmagotchi.modelo.Partida;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;

/** Pantalla de inicio: continuar, nueva partida o cerrar sesión. */
public class InicioActivity extends BaseActivity {
    private Partida guardada;
    private MaterialButton btnContinuar;
    private TextView tvResumen;
    private ImageView img;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        long uid = Preferencias.usuarioId(this);
        if (uid < 0) {
            startActivity(new Intent(this, LoginActivity.class));
            finish();
            return;
        }
        setContentView(R.layout.activity_inicio);
        ((TextView) findViewById(R.id.tvSaludo)).setText("Hola, " + Preferencias.nombreUsuario(this) + " 👋");
        tvResumen = findViewById(R.id.tvResumen);
        img = findViewById(R.id.imgMascota);
        btnContinuar = findViewById(R.id.btnContinuar);
        btnContinuar.setEnabled(false);
        tvResumen.setText("Buscando partida guardada…");
        btnContinuar.setOnClickListener(v -> continuar());
        findViewById(R.id.btnNueva).setOnClickListener(v -> nueva());
        findViewById(R.id.btnSalir).setOnClickListener(v -> {
            Partida.establecer(null);
            Preferencias.cerrarSesion(this);
            startActivity(new Intent(this, LoginActivity.class));
            finish();
        });
        RepositorioJuego.get(this).cargar(uid, p -> {
            guardada = p;
            if (p == null) {
                tvResumen.setText("No tienes partida guardada. ¡Crea una nueva!");
            } else {
                tvResumen.setText("Partida guardada: " + p.personaje.nombre + " · "
                        + p.personaje.getEtapa().nombre + " · Nivel " + p.personaje.nivel
                        + " · " + p.personaje.monedas + " 🪙");
                img.setImageResource(p.personaje.getEtapa().imagen);
                btnContinuar.setEnabled(true);
                BotonRetro.pulso(btnContinuar, true);
            }
        });
    }

    private void continuar() {
        if (guardada == null) return;
        CargadorPartida.activar(this, guardada);
        startActivity(new Intent(this, MainActivity.class));
        finish();
    }

    private void nueva() {
        if (guardada == null) {
            startActivity(new Intent(this, SeleccionActivity.class));
            return;
        }
        new MaterialAlertDialogBuilder(this)
                .setTitle("¿Empezar de nuevo?")
                .setMessage("Ya tienes a " + guardada.personaje.nombre + " (nivel " + guardada.personaje.nivel
                        + "). Si creas una partida nueva se borrará la actual al confirmar en la siguiente pantalla.")
                .setNegativeButton("Cancelar", null)
                .setPositiveButton("Continuar", (d, w) -> startActivity(new Intent(this, SeleccionActivity.class)))
                .show();
    }
}
