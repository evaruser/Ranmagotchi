package com.example.ranmagotchi.modelo;

import com.example.ranmagotchi.R;

/** Forma del personaje: la inicial y las dos evoluciones finales alternativas. */
public enum Etapa {
    CRIA("Gatita", R.drawable.shampoo_base,
            "Forma inicial. Shampoo acaba de caer en el estanque de la gata ahogada.",
            "Sin ventajas todavía. Evoluciona al llegar a nivel " + Nivel.NIVEL_EVOLUCION + "."),
    GUERRERA("Guerrera Amazona", R.drawable.shampoo_warrior,
            "Ruta de disciplina: entrenamientos, minijuegos ganados y repartos.",
            "Gana +50% de monedas en minijuegos y entrenar gasta 30% menos energía."),
    NEKO_HANTEN("Gata del Neko-Hanten", R.drawable.shampoo_chef,
            "Ruta de cuidados: alimentarla, bañarla, curarla y mantener su bienestar alto.",
            "Sus necesidades bajan 25% más lento, la comida rinde +20% y los repartos pagan +50%.");

    public final String nombre;
    public final int imagen;
    public final String descripcion;
    public final String ventaja;

    Etapa(String nombre, int imagen, String descripcion, String ventaja) {
        this.nombre = nombre;
        this.imagen = imagen;
        this.descripcion = descripcion;
        this.ventaja = ventaja;
    }

    public static Etapa desde(String s) {
        try {
            return Etapa.valueOf(s);
        } catch (Exception e) {
            return CRIA;
        }
    }
}
