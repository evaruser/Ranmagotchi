package com.example.ranmagotchi.modelo;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Cantidades de cada artículo que posee el jugador. */
public class Inventario {
    private final Map<String, Integer> cantidades = new LinkedHashMap<>();

    public int cantidad(String articuloId) {
        Integer c = cantidades.get(articuloId);
        return c == null ? 0 : c;
    }

    public boolean posee(String articuloId) {
        return cantidad(articuloId) > 0;
    }

    public void agregar(String articuloId, int n) {
        if (n <= 0) return;
        cantidades.put(articuloId, cantidad(articuloId) + n);
    }

    /** Resta una unidad. Devuelve false si no había. */
    public boolean consumir(String articuloId) {
        int c = cantidad(articuloId);
        if (c <= 0) return false;
        if (c == 1) cantidades.remove(articuloId);
        else cantidades.put(articuloId, c - 1);
        return true;
    }

    /** Fija la cantidad (usado al cargar de la base de datos). */
    public void establecer(String articuloId, int n) {
        if (n <= 0) cantidades.remove(articuloId);
        else cantidades.put(articuloId, n);
    }

    public Map<String, Integer> todo() {
        return new LinkedHashMap<>(cantidades);
    }

    /** Artículos poseídos de un tipo, en el orden del catálogo. */
    public List<Articulo> poseidosDeTipo(Articulo.Tipo tipo) {
        List<Articulo> lista = new ArrayList<>();
        for (Articulo a : CatalogoTienda.porTipo(tipo)) if (posee(a.id)) lista.add(a);
        return lista;
    }
}
