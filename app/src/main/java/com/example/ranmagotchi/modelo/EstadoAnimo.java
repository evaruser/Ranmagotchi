package com.example.ranmagotchi.modelo;

/**
 * Estados visualmente diferenciables. Se calculan por reglas a partir de las
 * estadísticas (nunca por un botón), en este orden de prioridad.
 */
public enum EstadoAnimo {
    REPARTIENDO("Repartiendo", "🛵", 0xFF6D4C41),
    DORMIDA("Dormida", "💤", 0xFF3949AB),
    ENFERMA("Enferma", "🤒", 0xFF558B2F),
    HAMBRIENTA("Hambrienta", "🍽️", 0xFFEF6C00),
    SUCIA("Sucia", "🦨", 0xFF8D6E63),
    CANSADA("Cansada", "🥱", 0xFF7E57C2),
    TRISTE("Triste", "😿", 0xFF1E88E5),
    FELIZ("Feliz", "😸", 0xFFD81B60),
    NORMAL("Normal", "🐱", 0xFF757575);

    public final String etiqueta;
    public final String emoji;
    public final int color;

    EstadoAnimo(String etiqueta, String emoji, int color) {
        this.etiqueta = etiqueta;
        this.emoji = emoji;
        this.color = color;
    }

    public static EstadoAnimo calcular(Personaje p, long ahora) {
        Necesidades n = p.necesidades;
        if (p.estaRepartiendo(ahora)) return REPARTIENDO;
        if (p.dormida) return DORMIDA;
        if (n.salud < 35) return ENFERMA;
        if (n.alimentacion < 25) return HAMBRIENTA;
        if (n.higiene < 25) return SUCIA;
        if (n.energia < 20) return CANSADA;
        if (n.felicidad < 35) return TRISTE;
        if (n.felicidad >= 75 && n.promedio() >= 65) return FELIZ;
        return NORMAL;
    }

    /** Mensaje contextual que explica la reacción del personaje. */
    public String mensaje(Personaje p, long ahora) {
        Necesidades n = p.necesidades;
        String nombre = p.nombre;
        switch (this) {
            case REPARTIENDO:
                long s = Math.max(0, (p.repartoHasta - ahora) / 1000);
                return nombre + " está repartiendo ramen en bicicleta. Vuelve en " + s + " s.";
            case DORMIDA:
                return nombre + " duerme profundamente (energía " + Necesidades.entero(n.energia)
                        + "). Despertará sola al recuperarse.";
            case ENFERMA:
                return nombre + " se siente mal (salud " + Necesidades.entero(n.salud)
                        + "). Necesita medicina y que atiendas sus necesidades.";
            case HAMBRIENTA:
                return "¡Nǐ hǎo! " + nombre + " tiene mucha hambre (" + Necesidades.entero(n.alimentacion)
                        + "). Si no come, su salud empezará a bajar.";
            case SUCIA:
                return nombre + " está sucia (higiene " + Necesidades.entero(n.higiene)
                        + "). Un baño con agua caliente la hará humana un rato.";
            case CANSADA:
                return nombre + " está agotada (energía " + Necesidades.entero(n.energia)
                        + "). No podrá entrenar ni jugar hasta descansar.";
            case TRISTE:
                return nombre + " está triste (felicidad " + Necesidades.entero(n.felicidad)
                        + "). Juega con ella o decora su habitación.";
            case FELIZ:
                return nombre + " está feliz y llena de energía. ¡Buen momento para entrenar!";
            default:
                return nombre + " te mira con curiosidad. Revisa sus necesidades.";
        }
    }
}
