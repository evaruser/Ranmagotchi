package com.example.ranmagotchi.ui;

import android.app.Activity;
import android.view.View;
import android.widget.CheckBox;
import android.widget.RadioGroup;

import com.example.ranmagotchi.R;
import com.example.ranmagotchi.modelo.Articulo;
import com.example.ranmagotchi.modelo.CatalogoTienda;
import com.example.ranmagotchi.modelo.Partida;
import com.example.ranmagotchi.modelo.Resultado;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;

import java.util.ArrayList;
import java.util.List;

/** Diálogos para elegir comida, medicina o tipo de agua. */
public final class DialogosCuidado {
    public interface Despues {
        void hecho(Resultado r);
    }

    private DialogosCuidado() {
    }

    public static String efectos(Articulo a) {
        List<String> l = new ArrayList<>();
        agregar(l, a.dAlim, "alimentación");
        agregar(l, a.dFel, "felicidad");
        agregar(l, a.dEne, "energía");
        agregar(l, a.dHig, "higiene");
        agregar(l, a.dSal, "salud");
        return String.join(", ", l);
    }

    private static void agregar(List<String> l, double v, String n) {
        if (v != 0) l.add((v > 0 ? "+" : "") + (int) v + " " + n);
    }

    /** Si hay "después", esa pantalla muestra la respuesta; si no, se usa un Snackbar. */
    private static void entregar(Activity a, Resultado r, Despues d) {
        if (d != null) d.hecho(r);
        else Ui.resultado(a, r);
    }

    public static void alimentar(Activity a, Despues d) {
        Partida p = Partida.actual();
        List<Articulo> lista = p.inventario.poseidosDeTipo(Articulo.Tipo.COMIDA);
        if (lista.isEmpty()) {
            entregar(a, Resultado.error("No tienes comida. Cómprala en la Tienda 🛒."), d);
            return;
        }
        elegir(a, "¿Qué le das de comer?", lista, art -> p.alimentar(art.id, System.currentTimeMillis()), d);
    }

    public static void curar(Activity a, Despues d) {
        Partida p = Partida.actual();
        List<Articulo> lista = new ArrayList<>();
        for (Articulo art : p.inventario.poseidosDeTipo(Articulo.Tipo.CUIDADO)) {
            if (!CatalogoTienda.JABON.equals(art.id)) lista.add(art);
        }
        if (lista.isEmpty()) {
            entregar(a, Resultado.error("No tienes medicinas. Cómpralas en la Tienda 🛒."), d);
            return;
        }
        elegir(a, "¿Con qué la curas?", lista, art -> p.curar(art.id, System.currentTimeMillis()), d);
    }

    private interface Accion {
        Resultado hacer(Articulo a);
    }

    private static void elegir(Activity a, String titulo, List<Articulo> lista, Accion accion, Despues d) {
        Partida p = Partida.actual();
        String[] items = new String[lista.size()];
        for (int i = 0; i < lista.size(); i++) {
            Articulo art = lista.get(i);
            items[i] = art.emoji + " " + art.nombre + " (x" + p.inventario.cantidad(art.id) + ")\n     " + efectos(art);
        }
        new MaterialAlertDialogBuilder(a)
                .setTitle(titulo)
                .setItems(items, (dlg, i) -> entregar(a, accion.hacer(lista.get(i)), d))
                .setNegativeButton("Cancelar", null)
                .show();
    }

    /** Mecánica propia 1: el jugador decide agua fría o caliente. */
    public static void banar(Activity a, Despues d) {
        Partida p = Partida.actual();
        View v = a.getLayoutInflater().inflate(R.layout.dialogo_bano, null);
        CheckBox jabon = v.findViewById(R.id.usarJabon);
        int n = p.inventario.cantidad(CatalogoTienda.JABON);
        jabon.setText("🧼 Usar jabón perfumado (+20 higiene, no se enoja) — tienes " + n);
        jabon.setEnabled(n > 0);
        RadioGroup grupo = v.findViewById(R.id.grupoAgua);
        new MaterialAlertDialogBuilder(a)
                .setTitle("🛁 Hora del baño")
                .setView(v)
                .setNegativeButton("Cancelar", null)
                .setPositiveButton("Bañar", (dlg, w) -> entregar(a, p.banar(
                        grupo.getCheckedRadioButtonId() == R.id.aguaCaliente, jabon.isChecked(),
                        System.currentTimeMillis()), d))
                .show();
    }
}
