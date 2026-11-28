package com.example.ranmagotchi.modelo;

/** Progresión de 5 niveles por experiencia y lo que desbloquea cada uno. */
public final class Nivel {
    /** XP mínima para estar en el nivel (índice 0 = nivel 1). */
    public static final int[] UMBRALES = {0, 60, 150, 280, 450};
    public static final int MAXIMO = UMBRALES.length;
    public static final int NIVEL_REPARTO = 2;
    public static final int NIVEL_EVOLUCION = 5;

    private Nivel() {
    }

    public static int nivelPara(int xp) {
        int nivel = 1;
        for (int i = 0; i < UMBRALES.length; i++) {
            if (xp >= UMBRALES[i]) nivel = i + 1;
        }
        return nivel;
    }

    /** XP necesaria para el siguiente nivel, o -1 si ya es el máximo. */
    public static int xpSiguiente(int nivel) {
        if (nivel >= MAXIMO) return -1;
        return UMBRALES[nivel];
    }

    public static int xpActualBase(int nivel) {
        return UMBRALES[Math.max(0, Math.min(nivel, MAXIMO) - 1)];
    }

    /** Texto de lo que se desbloquea al alcanzar cada nivel. */
    public static String desbloqueos(int nivel) {
        switch (nivel) {
            case 1:
                return "Cuidados básicos, tienda y minijuegos";
            case 2:
                return "Mecánica «Reparto de ramen» y Reloj de pared";
            case 3:
                return "Nikuman (comida) y Pecera";
            case 4:
                return "Hierbas de Cologne (cuidado) y Muñecas hina";
            case 5:
                return "¡Evolución! (la ruta depende de cómo la cuidaste)";
            default:
                return "";
        }
    }
}
