package com.example.ranmagotchi.ui;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.example.ranmagotchi.R;
import com.example.ranmagotchi.modelo.Articulo;
import com.example.ranmagotchi.modelo.CatalogoTienda;
import com.example.ranmagotchi.modelo.Partida;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.tabs.TabLayout;

/** Tienda (precios, compra con validación de saldo) e inventario (usar / equipar). */
public class TiendaFragment extends BaseFragment {
    private LinearLayout contenedor;
    private TabLayout pestanas;
    private String firma = "";

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inf, @Nullable ViewGroup c, @Nullable Bundle b) {
        View v = inf.inflate(R.layout.fragment_lista, c, false);
        contenedor = v.findViewById(R.id.contenedor);
        pestanas = v.findViewById(R.id.pestanas);
        pestanas.setVisibility(View.VISIBLE);
        pestanas.addTab(pestanas.newTab().setText("🛒 Tienda"));
        pestanas.addTab(pestanas.newTab().setText("🎒 Inventario"));
        pestanas.addOnTabSelectedListener(new TabLayout.OnTabSelectedListener() {
            @Override
            public void onTabSelected(TabLayout.Tab tab) {
                firma = "";
                refrescar();
            }

            @Override
            public void onTabUnselected(TabLayout.Tab tab) {
            }

            @Override
            public void onTabReselected(TabLayout.Tab tab) {
            }
        });
        return v;
    }

    private boolean enInventario() {
        return pestanas.getSelectedTabPosition() == 1;
    }

    @Override
    protected void refrescar() {
        Partida p = partida();
        String nueva = pestanas.getSelectedTabPosition() + "|" + p.personaje.monedas + "|" + p.personaje.nivel
                + "|" + p.inventario.todo() + "|" + p.decoracion;
        if (nueva.equals(firma)) return; // evita reconstruir la lista cada segundo
        firma = nueva;
        contenedor.removeAllViews();
        TextView saldo = titulo("Saldo: " + p.personaje.monedas + " 🪙");
        contenedor.addView(saldo);
        if (enInventario()) construirInventario(p);
        else construirTienda(p);
    }

    private TextView titulo(String t) {
        TextView tv = new TextView(requireContext());
        tv.setText(t);
        tv.setTextAppearance(R.style.SubtituloRetro);
        tv.setPadding(4, 16, 4, 8);
        return tv;
    }

    private void construirTienda(Partida p) {
        for (Articulo.Tipo tipo : Articulo.Tipo.values()) {
            contenedor.addView(titulo(tipo == Articulo.Tipo.COMIDA ? "🍜 Comida"
                    : tipo == Articulo.Tipo.CUIDADO ? "🧴 Cuidado" : "🏮 Decoración (se equipa en la habitación)"));
            for (Articulo a : CatalogoTienda.porTipo(tipo)) {
                boolean bloqueado = p.personaje.nivel < a.nivelRequerido;
                boolean yaTiene = a.tipo == Articulo.Tipo.DECORACION && p.inventario.posee(a.id);
                String meta = "Precio: " + a.precio + " 🪙";
                if (a.esConsumible()) meta += " · Tienes: " + p.inventario.cantidad(a.id);
                else meta += " · Posición: " + a.ranura.nombre;
                if (bloqueado) meta += " · 🔒 Nivel " + a.nivelRequerido;
                String desc = a.descripcion + (a.esConsumible() && !CatalogoTienda.JABON.equals(a.id)
                        ? "\n" + DialogosCuidado.efectos(a) : "");
                agregar(a, desc, meta, yaTiene ? "Comprada ✓" : bloqueado ? "🔒 Bloqueado" : "Comprar",
                        !yaTiene, v -> resultado(p.comprar(a.id)));
            }
        }
    }

    private void construirInventario(Partida p) {
        boolean vacio = true;
        for (Articulo.Tipo tipo : Articulo.Tipo.values()) {
            for (Articulo a : p.inventario.poseidosDeTipo(tipo)) {
                vacio = false;
                String meta;
                String boton;
                View.OnClickListener accion;
                if (tipo == Articulo.Tipo.DECORACION) {
                    boolean equipado = p.estaEquipado(a.id);
                    meta = "Posición: " + a.ranura.nombre + (equipado ? " · Equipada ✓" : " · Guardada");
                    boton = equipado ? "Retirar" : "Equipar";
                    accion = v -> resultado(equipado ? p.retirar(a.ranura) : p.equipar(a.id));
                } else {
                    meta = "Cantidad: " + p.inventario.cantidad(a.id);
                    if (tipo == Articulo.Tipo.COMIDA) {
                        boton = "Dar de comer";
                        accion = v -> resultado(p.alimentar(a.id, System.currentTimeMillis()));
                    } else if (CatalogoTienda.JABON.equals(a.id)) {
                        boton = "Bañar";
                        accion = v -> DialogosCuidado.banar(requireActivity(), null);
                    } else {
                        boton = "Usar";
                        accion = v -> resultado(p.curar(a.id, System.currentTimeMillis()));
                    }
                }
                agregar(a, a.descripcion, meta, boton, true, accion);
            }
        }
        if (vacio) {
            TextView tv = new TextView(requireContext());
            tv.setText("Tu inventario está vacío. Compra artículos en la pestaña Tienda.");
            contenedor.addView(tv);
        }
    }

    private void agregar(Articulo a, String desc, String meta, String textoBoton, boolean habilitado,
                         View.OnClickListener accion) {
        View item = getLayoutInflater().inflate(R.layout.item_articulo, contenedor, false);
        ((TextView) item.findViewById(R.id.tvEmoji)).setText(a.emoji);
        ((TextView) item.findViewById(R.id.tvNombre)).setText(a.nombre);
        ((TextView) item.findViewById(R.id.tvDescripcion)).setText(desc);
        ((TextView) item.findViewById(R.id.tvMeta)).setText(meta);
        MaterialButton b = item.findViewById(R.id.btnAccion);
        b.setText(textoBoton);
        boolean bloqueado = textoBoton.startsWith("🔒");
        b.setEnabled(habilitado && !bloqueado);
        BotonRetro.aplicar(b, bloqueado ? BotonRetro.GRIS
                : textoBoton.startsWith("Comprada") ? BotonRetro.VERDE
                : textoBoton.equals("Comprar") ? BotonRetro.VERDE
                : textoBoton.equals("Retirar") ? BotonRetro.ROJO
                : textoBoton.equals("Equipar") ? BotonRetro.MORADO
                : textoBoton.equals("Dar de comer") ? BotonRetro.NARANJA
                : BotonRetro.AZUL);
        b.setOnClickListener(accion);
        contenedor.addView(item);
    }
}
