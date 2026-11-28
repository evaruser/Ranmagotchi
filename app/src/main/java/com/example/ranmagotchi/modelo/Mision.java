package com.example.ranmagotchi.modelo;

/** Definición fija de una misión (el avance se guarda en ProgresoMision). */
public class Mision {
    public enum Tipo {DIARIA, LOGRO}

    public final String id;
    public final Tipo tipo;
    public final EventoJuego evento;
    public final int meta;
    public final String descripcion;
    public final int monedas;
    public final int xp;

    public Mision(String id, Tipo tipo, EventoJuego evento, int meta, String descripcion,
                  int monedas, int xp) {
        this.id = id;
        this.tipo = tipo;
        this.evento = evento;
        this.meta = meta;
        this.descripcion = descripcion;
        this.monedas = monedas;
        this.xp = xp;
    }
}
