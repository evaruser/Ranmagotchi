package com.example.ranmagotchi.modelo;

import java.text.SimpleDateFormat;
import java.util.Arrays;
import java.util.Collections;
import java.util.Date;
import java.util.List;
import java.util.Locale;

/** Misiones: 4 diarias (se renuevan al cambiar el día) y 4 logros permanentes. */
public final class GestorMisiones {

    public static final List<Mision> DEFINICIONES = Collections.unmodifiableList(Arrays.asList(
            new Mision("d_alimentar", Mision.Tipo.DIARIA, EventoJuego.ALIMENTAR, 3,
                    "Alimenta a tu mascota 3 veces", 20, 15),
            new Mision("d_minijuegos", Mision.Tipo.DIARIA, EventoJuego.JUGAR_MINIJUEGO, 2,
                    "Juega 2 minijuegos", 25, 20),
            new Mision("d_banar", Mision.Tipo.DIARIA, EventoJuego.BANAR, 1,
                    "Báñala 1 vez", 15, 10),
            new Mision("d_entrenar", Mision.Tipo.DIARIA, EventoJuego.ENTRENAR, 2,
                    "Entrena 2 veces", 20, 15),
            new Mision("l_nivel4", Mision.Tipo.LOGRO, EventoJuego.NIVEL, 4,
                    "Alcanza el nivel 4", 80, 0),
            new Mision("l_ganar5", Mision.Tipo.LOGRO, EventoJuego.GANAR_MINIJUEGO, 5,
                    "Gana 5 minijuegos", 60, 30),
            new Mision("l_decor3", Mision.Tipo.LOGRO, EventoJuego.COMPRAR_DECORACION, 3,
                    "Compra 3 decoraciones", 50, 20),
            new Mision("l_reparto3", Mision.Tipo.LOGRO, EventoJuego.REPARTO, 3,
                    "Completa 3 repartos de ramen", 70, 30)
    ));

    private GestorMisiones() {
    }

    public static Mision get(String id) {
        for (Mision m : DEFINICIONES) if (m.id.equals(id)) return m;
        return null;
    }

    public static String hoy(long ahora) {
        return new SimpleDateFormat("yyyy-MM-dd", Locale.US).format(new Date(ahora));
    }

    /** Crea los registros que falten y renueva las diarias si cambió el día. */
    public static void asegurar(Partida partida, long ahora) {
        String hoy = hoy(ahora);
        for (Mision m : DEFINICIONES) {
            ProgresoMision pm = partida.misiones.get(m.id);
            if (pm == null) {
                pm = new ProgresoMision();
                pm.personajeId = partida.personaje.id;
                pm.misionId = m.id;
                pm.periodo = m.tipo == Mision.Tipo.DIARIA ? hoy : "";
                partida.misiones.put(m.id, pm);
            } else if (m.tipo == Mision.Tipo.DIARIA && !hoy.equals(pm.periodo)) {
                pm.periodo = hoy;
                pm.progreso = 0;
                pm.completada = false;
                pm.reclamada = false;
            }
        }
        // El logro de nivel refleja el nivel actual.
        registrar(partida, EventoJuego.NIVEL, 0);
    }

    /** Suma avance a las misiones que escuchan este evento. */
    public static void registrar(Partida partida, EventoJuego evento, int cantidad) {
        for (Mision m : DEFINICIONES) {
            if (m.evento != evento) continue;
            ProgresoMision pm = partida.misiones.get(m.id);
            if (pm == null || pm.completada) continue;
            if (evento == EventoJuego.NIVEL) {
                pm.progreso = Math.min(m.meta, partida.personaje.nivel);
            } else {
                pm.progreso = Math.min(m.meta, pm.progreso + cantidad);
            }
            if (pm.progreso >= m.meta) {
                pm.completada = true;
                partida.agregarEvento("🎯 Misión completada: " + m.descripcion + ". ¡Reclama tu premio!");
            }
        }
    }

    /** Entrega la recompensa una sola vez por cumplimiento. */
    public static Resultado reclamar(Partida partida, String misionId) {
        Mision m = get(misionId);
        ProgresoMision pm = partida.misiones.get(misionId);
        if (m == null || pm == null) return Resultado.error("Misión desconocida.");
        if (!pm.completada) return Resultado.error("Aún no completas esta misión.");
        if (pm.reclamada) return Resultado.error("Ya reclamaste esta recompensa.");
        pm.reclamada = true;
        partida.personaje.monedas += m.monedas;
        Resultado r = Resultado.ok("Recompensa reclamada: +" + m.monedas + " 🪙"
                + (m.xp > 0 ? "  +" + m.xp + " XP" : ""));
        if (m.xp > 0) partida.darXp(m.xp, r);
        return r.conReaccion(Reaccion.SALTO);
    }
}
