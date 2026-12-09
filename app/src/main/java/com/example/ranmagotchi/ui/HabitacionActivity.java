package com.example.ranmagotchi.ui;

import android.os.Bundle;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;

import com.example.ranmagotchi.R;
import com.example.ranmagotchi.modelo.Articulo;
import com.example.ranmagotchi.modelo.Articulo.Ranura;
import com.example.ranmagotchi.modelo.CatalogoTienda;
import com.example.ranmagotchi.modelo.Partida;
import com.example.ranmagotchi.vista3d.Mascota3DView;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.chip.Chip;
import com.google.android.material.chip.ChipGroup;

/** Habitación personalizable: equipar, retirar o cambiar decoraciones en 4 posiciones. */
public class HabitacionActivity extends BaseActivity implements Partida.Observador {
    private LinearLayout contenedor;
    private View raizHabitacion;
    private Mascota3DView mascota;
    private TextView tvExtra;
    private String firma = "";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_habitacion);
        titulo("Mi habitación");
        tvExtra = findViewById(R.id.tvExtra);
        contenedor = findViewById(R.id.contenedorRanuras);
        raizHabitacion = findViewById(R.id.habitacion);
        mascota = findViewById(R.id.mascota3d);
        if (!mascota.disponible()) {
            mascota.setVisibility(View.GONE);
            findViewById(R.id.imgRespaldo).setVisibility(View.VISIBLE);
        }
        CargadorPartida.asegurar(this, () -> {
            Partida.actual().observar(this);
            onPartidaCambio();
        });
    }

    @Override
    protected void onResume() {
        super.onResume();
        mascota.reanudar();
    }

    @Override
    protected void onPause() {
        mascota.pausar();
        super.onPause();
    }

    @Override
    protected void onDestroy() {
        if (Partida.actual() != null) Partida.actual().dejarDeObservar(this);
        super.onDestroy();
    }

    @Override
    public void onPartidaCambio() {
        Partida p = Partida.actual();
        if (p == null) return;
        long ahora = System.currentTimeMillis();
        mascota.setEstado(p.estado(ahora));
        mascota.setEtapa(p.personaje.getEtapa());
        VistaHabitacion.mostrarHumana(findViewById(R.id.habitacion), mascota,
                p.personaje.esHumana(ahora), p.personaje.estaRepartiendo(ahora));
        VistaHabitacion.pintar(raizHabitacion, p, true);
        tvExtra.setText("🪙 " + p.personaje.monedas);
        String nueva = p.inventario.todo() + "|" + p.decoracion;
        if (nueva.equals(firma)) return;
        firma = nueva;
        contenedor.removeAllViews();
        for (Ranura r : Ranura.values()) construirRanura(p, r);
    }

    private void construirRanura(Partida p, Ranura r) {
        View card = getLayoutInflater().inflate(R.layout.item_ranura, contenedor, false);
        String equipadoId = p.decoracion.get(r.name());
        Articulo equipado = equipadoId == null ? null : CatalogoTienda.get(equipadoId);
        ((TextView) card.findViewById(R.id.tvRanura)).setText("📍 " + r.nombre + ": "
                + (equipado != null ? equipado.emoji + " " + equipado.nombre : "vacío"));
        ChipGroup grupo = card.findViewById(R.id.grupoDecoraciones);
        for (Articulo a : CatalogoTienda.decoracionesDe(r)) {
            Chip chip = new Chip(this);
            boolean posee = p.inventario.posee(a.id);
            chip.setText(a.emoji + " " + a.nombre + (posee ? "" : " (no la tienes)"));
            chip.setCheckable(true);
            chip.setChecked(a.id.equals(equipadoId));
            chip.setEnabled(posee);
            chip.setOnClickListener(v -> {
                if (a.id.equals(equipadoId)) {
                    firma = "";
                    onPartidaCambio();
                    return;
                }
                Ui.resultado(this, p.equipar(a.id));
                mascota.reaccionar(com.example.ranmagotchi.modelo.Reaccion.SALTO);
            });
            grupo.addView(chip);
        }
        BotonRetro.estilizarArbol(card);
        MaterialButton retirar = card.findViewById(R.id.btnRetirar);
        retirar.setEnabled(equipado != null);
        retirar.setOnClickListener(v -> Ui.resultado(this, p.retirar(r)));
        contenedor.addView(card);
    }
}
