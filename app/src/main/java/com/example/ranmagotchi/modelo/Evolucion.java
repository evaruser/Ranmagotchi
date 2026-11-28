package com.example.ranmagotchi.modelo;

/**
 * Regla medible de evolución y ventajas de cada ruta.
 *
 * Disciplina D = entrenamientos×2 + minijuegos ganados×2 + repartos
 * Cuidado    C = alimentar + bañar + curar + jugar + 10 (si el bienestar promedio histórico ≥ 70)
 * Si D > C  → Guerrera Amazona; en otro caso → Gata del Neko-Hanten.
 */
public final class Evolucion {
    public static final String REGLA =
            "Al llegar a nivel " + Nivel.NIVEL_EVOLUCION + " se comparan dos puntajes:\n"
                    + "• Disciplina = entrenamientos×2 + minijuegos ganados×2 + repartos\n"
                    + "• Cuidado = alimentar + bañar + curar + jugar + 10 si el bienestar promedio histórico es ≥ 70\n"
                    + "Si Disciplina > Cuidado → Guerrera Amazona. Si no → Gata del Neko-Hanten.";

    private Evolucion() {
    }

    public static int puntosDisciplina(Personaje p) {
        return p.vecesEntrenar * 2 + p.minijuegosGanados * 2 + p.vecesRepartos;
    }

    public static int puntosCuidado(Personaje p) {
        int bono = p.promedioBienestarHistorico() >= 70 ? 10 : 0;
        return p.vecesAlimentar + p.vecesBanar + p.vecesCurar + p.vecesJugar + bono;
    }

    public static Etapa decidirRuta(Personaje p) {
        return puntosDisciplina(p) > puntosCuidado(p) ? Etapa.GUERRERA : Etapa.NEKO_HANTEN;
    }

    public static boolean puedeEvolucionar(Personaje p) {
        return p.getEtapa() == Etapa.CRIA && p.nivel >= Nivel.NIVEL_EVOLUCION;
    }

    // ---- Ventajas por etapa ----
    public static double factorDecaimiento(Personaje p) {
        return p.getEtapa() == Etapa.NEKO_HANTEN ? 0.75 : 1.0;
    }

    public static double factorComida(Personaje p) {
        return p.getEtapa() == Etapa.NEKO_HANTEN ? 1.2 : 1.0;
    }

    public static double factorMonedasReparto(Personaje p) {
        return p.getEtapa() == Etapa.NEKO_HANTEN ? 1.5 : 1.0;
    }

    public static double factorMonedasMinijuego(Personaje p) {
        return p.getEtapa() == Etapa.GUERRERA ? 1.5 : 1.0;
    }

    public static double factorEnergiaEntreno(Personaje p) {
        return p.getEtapa() == Etapa.GUERRERA ? 0.7 : 1.0;
    }
}
