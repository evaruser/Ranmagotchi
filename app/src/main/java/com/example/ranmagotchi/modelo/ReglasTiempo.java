package com.example.ranmagotchi.modelo;

/**
 * Reglas de tiempo real. Todas las tasas están en puntos por HORA DE JUEGO.
 * Con el multiplicador ×1 una hora de juego = una hora real; en modo demostración
 * (×60) una hora de juego = un minuto real.
 *
 *  Alimentación  −5/h  (×0.5 dormida, ×1.25 Glotona)
 *  Higiene       −3/h  (×0.5 dormida)
 *  Energía       −4/h despierta (×1.1 Juguetona) | +25/h dormida
 *  Felicidad     −3/h  (−8% por decoración equipada, ×0.8 Juguetona, ×0.5 dormida)
 *                −3/h extra si alimentación < 30 o higiene < 30
 *  Salud         −4/h si alimentación < 20, −3/h si higiene < 20, −2/h si energía < 10,
 *                −2/h si felicidad < 15; si no hay penalizaciones y el promedio ≥ 60: +1.5/h
 *  Neko-Hanten: todos los descensos ×0.75.
 */
public final class ReglasTiempo {
    public static final double ALIM_H = 5, HIG_H = 3, ENE_H = 4, ENE_DORMIDA_H = 25, FEL_H = 3;
    public static final double PASO_HORAS = 1.0 / 6.0; // simula en pasos de 10 min de juego
    public static final double MAX_HORAS = 24 * 14;     // tope: dos semanas de juego

    private ReglasTiempo() {
    }

    /** Ms reales por hora de juego según el multiplicador. */
    public static double msPorHora(int multiplicador) {
        return 3_600_000.0 / Math.max(1, multiplicador);
    }

    /**
     * Aplica el deterioro del tiempo transcurrido desde la última actualización
     * hasta {@code ahora}. Devuelve las horas de juego simuladas.
     */
    public static double aplicar(Partida partida, long ahora, int multiplicador) {
        Personaje p = partida.personaje;
        if (p.ultimaActualizacion <= 0 || ahora < p.ultimaActualizacion) {
            p.ultimaActualizacion = ahora;
            return 0;
        }
        long dtReal = ahora - p.ultimaActualizacion;
        double horas = Math.min(MAX_HORAS, dtReal / msPorHora(multiplicador));
        double msHora = msPorHora(multiplicador);
        double cursorReal = p.ultimaActualizacion;
        double restante = horas;
        while (restante > 1e-9) {
            double h = Math.min(PASO_HORAS, restante);
            cursorReal += h * msHora;
            paso(partida, h);
            // El reparto termina en su hora real aunque la app estuviera cerrada.
            if (p.repartoHasta > 0 && cursorReal >= p.repartoHasta) {
                partida.completarReparto();
            }
            // Despierta sola al recuperarse o al terminar el tiempo de descanso.
            if (p.dormida && (p.necesidades.energia >= 100 || cursorReal >= p.dormidaHasta)) {
                p.dormida = false;
                p.dormidaHasta = 0;
                partida.agregarEvento("☀️ " + p.nombre + " despertó con energía "
                        + Necesidades.entero(p.necesidades.energia) + ".");
            }
            restante -= h;
        }
        p.ultimaActualizacion = ahora;
        return horas;
    }

    /** Un paso de simulación de {@code h} horas de juego. */
    static void paso(Partida partida, double h) {
        Personaje p = partida.personaje;
        Necesidades n = p.necesidades;
        Temperamento t = p.getTemperamento();
        double f = Evolucion.factorDecaimiento(p);
        double sueno = p.dormida ? 0.5 : 1.0;

        double alim = -ALIM_H * f * sueno * (t == Temperamento.GLOTONA ? 1.25 : 1.0);
        double hig = -HIG_H * f * sueno;
        double ene = p.dormida ? ENE_DORMIDA_H
                : -ENE_H * f * (t == Temperamento.JUGUETONA ? 1.1 : 1.0);
        double decor = Math.min(0.4, 0.08 * partida.decoracion.size());
        double fel = -FEL_H * f * sueno * (1 - decor) * (t == Temperamento.JUGUETONA ? 0.8 : 1.0);
        if (n.alimentacion < 30 || n.higiene < 30) fel -= 3 * f;

        double penal = 0;
        if (n.alimentacion < 20) penal += 4;
        if (n.higiene < 20) penal += 3;
        if (n.energia < 10) penal += 2;
        if (n.felicidad < 15) penal += 2;
        double sal = penal > 0 ? -penal * f : (n.promedio() >= 60 ? 1.5 : 0);

        n.cambiar(alim * h, fel * h, ene * h, hig * h, sal * h);
        p.sumaBienestar += n.promedio() * h;
        p.horasRegistradas += h;
    }

    /** Tasa de descenso de alimentación por hora de juego (para predecir alertas). */
    public static double tasaAlimentacion(Personaje p) {
        double sueno = p.dormida ? 0.5 : 1.0;
        return ALIM_H * Evolucion.factorDecaimiento(p) * sueno
                * (p.getTemperamento() == Temperamento.GLOTONA ? 1.25 : 1.0);
    }

    public static double tasaHigiene(Personaje p) {
        return HIG_H * Evolucion.factorDecaimiento(p) * (p.dormida ? 0.5 : 1.0);
    }
}
