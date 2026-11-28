package com.example.ranmagotchi.datos;

import androidx.annotation.NonNull;
import androidx.room.Entity;

/** Decoración colocada en una posición (ranura) de la habitación. */
@Entity(tableName = "decoracion", primaryKeys = {"personajeId", "ranura"})
public class DecoracionEquipada {
    public long personajeId;
    @NonNull
    public String ranura = "";
    @NonNull
    public String articuloId = "";

    public DecoracionEquipada() {
    }

    @androidx.room.Ignore
    public DecoracionEquipada(long personajeId, @NonNull String ranura, @NonNull String articuloId) {
        this.personajeId = personajeId;
        this.ranura = ranura;
        this.articuloId = articuloId;
    }
}
