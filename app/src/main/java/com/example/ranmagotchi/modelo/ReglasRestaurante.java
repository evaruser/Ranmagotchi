package com.example.ranmagotchi.modelo;

/**
 * Reglas puras del minijuego "Servicio del Neko-Hanten" (sin Android, se prueban con JUnit).
 * La dificultad crece con los clientes atendidos: llegan más seguido, hay más mesas ocupadas
 * a la vez, se impacientan antes y piden más variedad de platos.
 */
public final class ReglasRestaurante {
    /** Clientes que se pueden perder antes de terminar la partida. */
    public static final int VIDAS = 3;
    /** Clientes atendidos para que la partida cuente como victoria. */
    public static final int META = 15;
    /** Asientos del restaurante (2 filas × 3). */
    public static final int ASIENTOS = 6;

    /** Platos del menú, en el orden en que se van desbloqueando. */
    public static final String[] PLATOS = {"🍜", "🥟", "🍙", "🍤", "🍵"};
    public static final String[] NOMBRES = {"Ramen", "Nikuman", "Onigiri", "Tempura", "Té"};

    private ReglasRestaurante() {
    }

    /** Segundos que espera un cliente antes de enojarse e irse. */
    public static float paciencia(int atendidos) {
        return Math.max(5f, 10f - atendidos * 0.2f);
    }

    /** Segundos entre la llegada de un cliente y el siguiente. */
    public static float intervaloLlegada(int atendidos) {
        return Math.max(1.1f, 3.4f - atendidos * 0.12f);
    }

    /** Cuántos clientes puede haber sentados a la vez. */
    public static int clientesSimultaneos(int atendidos) {
        return Math.min(ASIENTOS, 2 + atendidos / 3);
    }

    /** Cuántos platos distintos hay en la bandeja. */
    public static int platosDisponibles(int atendidos) {
        return Math.min(PLATOS.length, 3 + atendidos / 5);
    }

    /**
     * Puntos por una orden: 2 base + 1 si se sirvió con más de la mitad de la paciencia
     * (servicio rápido). {@code restante} va de 0 a 1.
     */
    public static int puntosOrden(float restante) {
        return 2 + (restante > 0.5f ? 1 : 0);
    }

    /** Un plato equivocado le quita al cliente un 30 % de su paciencia total. */
    public static float castigoPlatoEquivocado(float pacienciaTotal) {
        return pacienciaTotal * 0.3f;
    }

    public static boolean gano(int atendidos) {
        return atendidos >= META;
    }
}
