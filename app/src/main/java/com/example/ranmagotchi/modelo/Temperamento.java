package com.example.ranmagotchi.modelo;

/** Configuración inicial elegida al crear la partida. Modifica las tasas de tiempo. */
public enum Temperamento {
    JUGUETONA("Juguetona", "La felicidad baja 20% más lento, pero se cansa 10% más rápido."),
    DISCIPLINADA("Disciplinada", "Entrenar da +20% de experiencia."),
    GLOTONA("Glotona", "Empieza con 2 ramen extra, pero le da hambre 25% más rápido.");

    public final String nombre;
    public final String descripcion;

    Temperamento(String nombre, String descripcion) {
        this.nombre = nombre;
        this.descripcion = descripcion;
    }

    public static Temperamento desde(String s) {
        try {
            return Temperamento.valueOf(s);
        } catch (Exception e) {
            return JUGUETONA;
        }
    }
}
