package com.example.ranmagotchi.modelo;

import androidx.annotation.NonNull;
import androidx.room.Entity;

/** Avance persistente de una misión para un personaje. */
@Entity(tableName = "progreso_mision", primaryKeys = {"personajeId", "misionId"})
public class ProgresoMision {
    public long personajeId;
    @NonNull
    public String misionId = "";
    public int progreso;
    public boolean completada;
    /** Evita reclamar dos veces la misma recompensa. */
    public boolean reclamada;
    /** Día (aaaa-mm-dd) al que pertenece una misión diaria. Vacío en logros. */
    @NonNull
    public String periodo = "";
}
