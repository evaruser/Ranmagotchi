package com.example.ranmagotchi.datos;

import androidx.annotation.NonNull;
import androidx.room.Entity;

/** Fila del inventario: cuántas unidades de un artículo tiene el personaje. */
@Entity(tableName = "inventario", primaryKeys = {"personajeId", "articuloId"})
public class ArticuloInventario {
    public long personajeId;
    @NonNull
    public String articuloId = "";
    public int cantidad;

    public ArticuloInventario() {
    }

    @androidx.room.Ignore
    public ArticuloInventario(long personajeId, @NonNull String articuloId, int cantidad) {
        this.personajeId = personajeId;
        this.articuloId = articuloId;
        this.cantidad = cantidad;
    }
}
