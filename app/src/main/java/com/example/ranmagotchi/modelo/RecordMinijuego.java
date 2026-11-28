package com.example.ranmagotchi.modelo;

import androidx.annotation.NonNull;
import androidx.room.Entity;

/** Mejor puntaje, victorias y partidas jugadas de cada minijuego. */
@Entity(tableName = "record_minijuego", primaryKeys = {"personajeId", "juegoId"})
public class RecordMinijuego {
    public long personajeId;
    @NonNull
    public String juegoId = "";
    public int mejorPuntaje;
    public int victorias;
    public int partidas;
}
