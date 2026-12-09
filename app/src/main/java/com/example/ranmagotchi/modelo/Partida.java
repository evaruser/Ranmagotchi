package com.example.ranmagotchi.modelo;

import com.example.ranmagotchi.modelo.Articulo.Ranura;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CopyOnWriteArrayList;

/**
 * Partida en curso: personaje + inventario + decoración + misiones + récords.
 * Toda acción valida restricciones, modifica el estado real y devuelve un Resultado.
 * La persistencia la hace RepositorioJuego.
 */
public class Partida {

    public static final long COOLDOWN_JUGAR_MS = 15_000;
    public static final long COOLDOWN_ENTRENAR_MS = 25_000;
    public static final long COOLDOWN_BANO_MS = 45_000;
    public static final long DURACION_REPARTO_MS = 40_000;
    public static final long DURACION_FORMA_HUMANA_MS = 3_600_000; // 1 hora real
    public static final int COSTO_AGUA_CALIENTE = 5;
    public static final int MONEDAS_REPARTO = 25;

    public interface Observador {
        void onPartidaCambio();
    }

    private static Partida actual;

    public static Partida actual() {
        return actual;
    }

    public static void establecer(Partida p) {
        actual = p;
    }

    public final Personaje personaje;
    public final Inventario inventario = new Inventario();
    /** Ranura.name() → id del artículo equipado. */
    public final Map<String, String> decoracion = new LinkedHashMap<>();
    public final Map<String, ProgresoMision> misiones = new LinkedHashMap<>();
    public final Map<String, RecordMinijuego> records = new LinkedHashMap<>();
    /** Multiplicador de velocidad del tiempo (1 = real, 60 = demostración). */
    public int multiplicador = 1;

    private final List<String> eventos = new ArrayList<>();
    private final List<Observador> observadores = new CopyOnWriteArrayList<>();

    public Partida(Personaje personaje) {
        this.personaje = personaje;
    }

    /** Crea una partida nueva con la configuración inicial elegida. */
    public static Partida nueva(long usuarioId, String nombre, Temperamento temperamento, long ahora) {
        Personaje p = new Personaje();
        p.usuarioId = usuarioId;
        p.nombre = nombre;
        p.temperamento = temperamento.name();
        p.etapa = Etapa.CRIA.name();
        p.monedas = 100;
        p.creadoEn = ahora;
        p.ultimaActualizacion = ahora;
        Partida partida = new Partida(p);
        partida.inventario.agregar(CatalogoTienda.RAMEN, temperamento == Temperamento.GLOTONA ? 4 : 2);
        partida.inventario.agregar(CatalogoTienda.PESCADO, 1);
        partida.inventario.agregar(CatalogoTienda.MEDICINA, 1);
        partida.inventario.agregar(CatalogoTienda.JABON, 1);
        GestorMisiones.asegurar(partida, ahora);
        partida.eventos.clear();
        return partida;
    }

    // ------------------------------------------------------------------ observadores / eventos
    public void observar(Observador o) {
        if (!observadores.contains(o)) observadores.add(o);
    }

    public void dejarDeObservar(Observador o) {
        observadores.remove(o);
    }

    public void notificar() {
        for (Observador o : observadores) o.onPartidaCambio();
    }

    public void agregarEvento(String texto) {
        eventos.add(texto);
    }

    public List<String> consumirEventos() {
        List<String> copia = new ArrayList<>(eventos);
        eventos.clear();
        return copia;
    }

    // ------------------------------------------------------------------ tiempo y estado
    /** Aplica el paso del tiempo (también lo transcurrido con la app cerrada). */
    public void actualizar(long ahora) {
        ReglasTiempo.aplicar(this, ahora, multiplicador);
        if (personaje.formaHumanaHasta > 0 && personaje.formaHumanaHasta <= ahora) {
            personaje.formaHumanaHasta = 0;
            agregarEvento("💧 Terminó el efecto del agua caliente: " + personaje.nombre + " volvió a ser gata.");
        }
        GestorMisiones.asegurar(this, ahora);
    }

    public EstadoAnimo estado(long ahora) {
        return EstadoAnimo.calcular(personaje, ahora);
    }

    public String mensajeContextual(long ahora) {
        return estado(ahora).mensaje(personaje, ahora);
    }

    private int bonoHumana(double valor, long ahora) {
        return (int) Math.round(valor * (personaje.esHumana(ahora) ? 1.5 : 1.0));
    }

    /** Restricciones comunes: no puede actuar mientras reparte o duerme. */
    private Resultado bloqueo(long ahora) {
        if (personaje.estaRepartiendo(ahora)) {
            return Resultado.error(personaje.nombre + " está repartiendo ramen. Espera a que vuelva.");
        }
        if (personaje.dormida) {
            return Resultado.error(personaje.nombre + " está dormida. Despiértala primero.");
        }
        return null;
    }

    private Resultado esperar(long ultimo, long cooldown, long ahora, String accion) {
        long resta = ultimo + cooldown - ahora;
        if (ultimo > 0 && resta > 0) {
            return Resultado.error("Debes esperar " + (resta / 1000 + 1) + " s para " + accion + " otra vez.");
        }
        return null;
    }

    private double[] foto() {
        Necesidades n = personaje.necesidades;
        return new double[]{n.alimentacion, n.felicidad, n.energia, n.higiene, n.salud};
    }

    private static final String[] ICONOS = {"🍗", "😊", "⚡", "🫧", "❤️"};

    /** Texto con los cambios reales de las estadísticas (p. ej. "+30🍗 −3🫧"). */
    private String diferencias(double[] antes) {
        double[] despues = foto();
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < 5; i++) {
            int d = (int) Math.round(despues[i] - antes[i]);
            if (d == 0) continue;
            if (sb.length() > 0) sb.append("  ");
            sb.append(d > 0 ? "+" : "−").append(Math.abs(d)).append(ICONOS[i]);
        }
        return sb.toString();
    }

    // ------------------------------------------------------------------ experiencia
    public void darXp(int cantidad, Resultado r) {
        if (cantidad <= 0) return;
        personaje.xp += cantidad;
        int nuevo = Nivel.nivelPara(personaje.xp);
        if (nuevo > personaje.nivel) {
            personaje.nivel = nuevo;
            agregarEvento("⭐ ¡Subiste a nivel " + nuevo + "! Desbloqueado: " + Nivel.desbloqueos(nuevo));
            GestorMisiones.registrar(this, EventoJuego.NIVEL, 0);
            if (r != null) r.subioNivel = true;
        }
    }

    // ------------------------------------------------------------------ las 6 acciones de cuidado
    public Resultado alimentar(String articuloId, long ahora) {
        Articulo a = CatalogoTienda.get(articuloId);
        if (a == null || a.tipo != Articulo.Tipo.COMIDA) return Resultado.error("Elige una comida.");
        Resultado b = bloqueo(ahora);
        if (b != null) return b;
        if (!inventario.posee(articuloId)) {
            return Resultado.error("No tienes " + a.nombre + ". Cómpralo en la tienda.");
        }
        Necesidades n = personaje.necesidades;
        if (n.alimentacion >= 95) return Resultado.error(personaje.nombre + " no tiene hambre ahora.");
        double[] antes = foto();
        inventario.consumir(articuloId);
        double fc = Evolucion.factorComida(personaje);
        n.cambiar(a.dAlim * fc, a.dFel, a.dEne, a.dHig, a.dSal);
        personaje.vecesAlimentar++;
        GestorMisiones.registrar(this, EventoJuego.ALIMENTAR, 1);
        Resultado r = Resultado.ok(personaje.nombre + " comió " + a.nombre + " " + a.emoji + ". ¡Delicioso!");
        r.conEfectos(diferencias(antes)).conReaccion(Reaccion.ASENTIR);
        darXp(bonoHumana(5, ahora), r);
        return r;
    }

    public Resultado jugar(long ahora) {
        Resultado b = bloqueo(ahora);
        if (b != null) return b;
        Resultado e = esperar(personaje.ultimoJugar, COOLDOWN_JUGAR_MS, ahora, "jugar");
        if (e != null) return e;
        Necesidades n = personaje.necesidades;
        if (n.energia < 10) return Resultado.error("Está demasiado cansada para jugar (energía < 10).");
        double[] antes = foto();
        n.cambiar(-5, 15, -10, -6, 0);
        personaje.ultimoJugar = ahora;
        personaje.vecesJugar++;
        Resultado r = Resultado.ok(personaje.nombre + " persiguió una bola de estambre. ¡Nyaa!");
        r.conEfectos(diferencias(antes)).conReaccion(Reaccion.SALTO);
        darXp(bonoHumana(6, ahora), r);
        return r;
    }

    public Resultado dormir(long ahora) {
        if (personaje.estaRepartiendo(ahora)) return bloqueo(ahora);
        if (personaje.dormida) return Resultado.error("Ya está dormida.");
        Necesidades n = personaje.necesidades;
        if (n.energia >= 90) return Resultado.error(personaje.nombre + " no tiene sueño (energía ≥ 90).");
        double horas = (100 - n.energia) / ReglasTiempo.ENE_DORMIDA_H;
        personaje.dormida = true;
        personaje.dormidaHasta = ahora + (long) (horas * ReglasTiempo.msPorHora(multiplicador));
        long min = Math.max(1, (personaje.dormidaHasta - ahora) / 60_000);
        Resultado r = Resultado.ok(personaje.nombre + " se acurrucó a dormir. Despertará en ~" + min + " min.");
        r.conReaccion(Reaccion.ASENTIR);
        darXp(2, r);
        return r;
    }

    public Resultado despertar(long ahora) {
        if (!personaje.dormida) return Resultado.error("No está dormida.");
        personaje.dormida = false;
        personaje.dormidaHasta = 0;
        double[] antes = foto();
        String msg;
        if (personaje.necesidades.energia < 40) {
            personaje.necesidades.cambiar(0, -10, 0, 0, 0);
            msg = personaje.nombre + " despertó de mal humor: no descansó lo suficiente.";
        } else {
            msg = personaje.nombre + " se despertó y se estiró. ¡Lista para el día!";
        }
        return Resultado.ok(msg).conEfectos(diferencias(antes)).conReaccion(Reaccion.SACUDIR);
    }

    /** Mecánica propia 1: Agua de Jusenkyo (fría = gata, caliente = humana). */
    public Resultado banar(boolean aguaCaliente, boolean usarJabon, long ahora) {
        Resultado b = bloqueo(ahora);
        if (b != null) return b;
        Resultado e = esperar(personaje.ultimoBano, COOLDOWN_BANO_MS, ahora, "bañarla");
        if (e != null) return e;
        Necesidades n = personaje.necesidades;
        if (n.higiene >= 95) return Resultado.error("Ya está limpia (higiene ≥ 95).");
        if (aguaCaliente && personaje.monedas < COSTO_AGUA_CALIENTE) {
            return Resultado.error("Calentar el agua cuesta " + COSTO_AGUA_CALIENTE + " 🪙 y no te alcanza.");
        }
        if (usarJabon && !inventario.posee(CatalogoTienda.JABON)) {
            return Resultado.error("No tienes jabón perfumado.");
        }
        double[] antes = foto();
        double hig = 40;
        if (usarJabon) {
            inventario.consumir(CatalogoTienda.JABON);
            hig += 20;
        }
        String msg;
        Reaccion reaccion;
        if (aguaCaliente) {
            personaje.monedas -= COSTO_AGUA_CALIENTE;
            n.cambiar(0, 5, -4, hig, 0);
            personaje.formaHumanaHasta = ahora + DURACION_FORMA_HUMANA_MS;
            msg = "¡Agua caliente! " + personaje.nombre + " recuperó su forma humana por 1 hora: "
                    + "+50% XP y monedas.";
            reaccion = Reaccion.GIRO;
        } else {
            n.cambiar(0, usarJabon ? 0 : -8, -4, hig, 0);
            boolean eraHumana = personaje.esHumana(ahora);
            personaje.formaHumanaHasta = 0;
            msg = eraHumana ? "¡Agua fría! " + personaje.nombre + " volvió a ser gata."
                    : "¡Agua fría! " + personaje.nombre + " se erizó, pero quedó limpia.";
            if (usarJabon) msg += " El jabón perfumado la calmó.";
            reaccion = Reaccion.SACUDIR;
        }
        personaje.ultimoBano = ahora;
        personaje.vecesBanar++;
        GestorMisiones.registrar(this, EventoJuego.BANAR, 1);
        Resultado r = Resultado.ok(msg).conEfectos(diferencias(antes)).conReaccion(reaccion);
        darXp(bonoHumana(5, ahora), r);
        return r;
    }

    public Resultado curar(String articuloId, long ahora) {
        Articulo a = CatalogoTienda.get(articuloId);
        if (a == null || a.tipo != Articulo.Tipo.CUIDADO) return Resultado.error("Elige un artículo de cuidado.");
        if (CatalogoTienda.JABON.equals(articuloId)) {
            return Resultado.error("El jabón se usa en el baño, no para curar.");
        }
        Resultado b = bloqueo(ahora);
        if (b != null) return b;
        if (!inventario.posee(articuloId)) return Resultado.error("No tienes " + a.nombre + ".");
        Necesidades n = personaje.necesidades;
        if (n.salud >= 90) return Resultado.error(personaje.nombre + " está sana (salud ≥ 90).");
        double[] antes = foto();
        inventario.consumir(articuloId);
        n.cambiar(a.dAlim, a.dFel, a.dEne, a.dHig, a.dSal);
        personaje.vecesCurar++;
        Resultado r = Resultado.ok(personaje.nombre + " tomó " + a.nombre + " " + a.emoji
                + (a.dFel < 0 ? ". ¡Puaj, qué amarga!" : ". Se siente mucho mejor."));
        r.conEfectos(diferencias(antes)).conReaccion(Reaccion.SACUDIR);
        darXp(bonoHumana(5, ahora), r);
        return r;
    }

    public int costoEnergiaEntreno() {
        return (int) Math.round(20 * Evolucion.factorEnergiaEntreno(personaje));
    }

    public Resultado entrenar(long ahora) {
        Resultado b = bloqueo(ahora);
        if (b != null) return b;
        Resultado e = esperar(personaje.ultimoEntrenar, COOLDOWN_ENTRENAR_MS, ahora, "entrenar");
        if (e != null) return e;
        Necesidades n = personaje.necesidades;
        int costo = costoEnergiaEntreno();
        if (n.salud < 35) return Resultado.error("Está enferma; primero cúrala.");
        if (n.energia < costo) return Resultado.error("Necesita " + costo + " de energía para entrenar.");
        if (n.alimentacion < 15) return Resultado.error("Tiene demasiada hambre para entrenar.");
        double[] antes = foto();
        n.cambiar(-8, 3, -costo, -10, 4);
        personaje.ultimoEntrenar = ahora;
        personaje.vecesEntrenar++;
        GestorMisiones.registrar(this, EventoJuego.ENTRENAR, 1);
        double xp = 15 * (personaje.getTemperamento() == Temperamento.DISCIPLINADA ? 1.2 : 1.0);
        Resultado r = Resultado.ok(personaje.nombre + " practicó kung-fu amazona. ¡Hiya!");
        r.conEfectos(diferencias(antes)).conReaccion(Reaccion.GIRO);
        darXp(bonoHumana(xp, ahora), r);
        return r;
    }

    /** Mecánica propia 2: Reparto de ramen del Neko-Hanten (trabajo con tiempo real). */
    public Resultado iniciarReparto(long ahora) {
        if (personaje.nivel < Nivel.NIVEL_REPARTO) {
            return Resultado.error("Los repartos se desbloquean en el nivel " + Nivel.NIVEL_REPARTO + ".");
        }
        Resultado b = bloqueo(ahora);
        if (b != null) return b;
        Necesidades n = personaje.necesidades;
        if (n.energia < 25) return Resultado.error("Necesita 25 de energía para pedalear.");
        if (n.alimentacion < 20) return Resultado.error("Tiene demasiada hambre para repartir.");
        if (n.salud < 35) return Resultado.error("Está enferma; no puede salir a repartir.");
        personaje.repartoHasta = ahora + DURACION_REPARTO_MS;
        return Resultado.ok(personaje.nombre + " salió en bicicleta a repartir ramen 🛵 (40 s).")
                .conReaccion(Reaccion.SALTO);
    }

    /** Llamado por ReglasTiempo cuando llega la hora de fin del reparto. */
    void completarReparto() {
        long fin = personaje.repartoHasta;
        personaje.repartoHasta = 0;
        boolean humana = personaje.formaHumanaHasta >= fin;
        double factor = Evolucion.factorMonedasReparto(personaje) * (humana ? 1.5 : 1.0);
        int monedas = (int) Math.round(MONEDAS_REPARTO * factor);
        personaje.necesidades.cambiar(-15, 5, -25, -8, 0);
        personaje.monedas += monedas;
        personaje.vecesRepartos++;
        GestorMisiones.registrar(this, EventoJuego.REPARTO, 1);
        int xp = humana ? 30 : 20;
        agregarEvento("🛵 ¡Reparto completado! +" + monedas + " 🪙  +" + xp + " XP");
        darXp(xp, null);
    }

    // ------------------------------------------------------------------ tienda / inventario / habitación
    public Resultado comprar(String articuloId) {
        Articulo a = CatalogoTienda.get(articuloId);
        if (a == null) return Resultado.error("Artículo desconocido.");
        if (personaje.nivel < a.nivelRequerido) {
            return Resultado.error(a.nombre + " se desbloquea en el nivel " + a.nivelRequerido + ".");
        }
        if (a.tipo == Articulo.Tipo.DECORACION && inventario.posee(a.id)) {
            return Resultado.error("Ya tienes esta decoración.");
        }
        if (personaje.monedas < a.precio) {
            return Resultado.error("Saldo insuficiente: cuesta " + a.precio + " 🪙 y tienes " + personaje.monedas + ".");
        }
        personaje.monedas -= a.precio;
        inventario.agregar(a.id, 1);
        if (a.tipo == Articulo.Tipo.DECORACION) {
            personaje.decoracionesCompradas++;
            GestorMisiones.registrar(this, EventoJuego.COMPRAR_DECORACION, 1);
        }
        return Resultado.ok("Compraste " + a.emoji + " " + a.nombre + " por " + a.precio + " 🪙.")
                .conReaccion(Reaccion.ASENTIR);
    }

    public Resultado equipar(String articuloId) {
        Articulo a = CatalogoTienda.get(articuloId);
        if (a == null || a.tipo != Articulo.Tipo.DECORACION) return Resultado.error("Sólo puedes equipar decoraciones.");
        if (!inventario.posee(articuloId)) return Resultado.error("No puedes equipar algo que no tienes.");
        decoracion.put(a.ranura.name(), a.id);
        return Resultado.ok(a.emoji + " " + a.nombre + " colocado en: " + a.ranura.nombre + ".");
    }

    public Resultado retirar(Ranura ranura) {
        String id = decoracion.remove(ranura.name());
        if (id == null) return Resultado.error("No hay nada en " + ranura.nombre + ".");
        Articulo a = CatalogoTienda.get(id);
        return Resultado.ok("Retiraste " + (a != null ? a.nombre : "la decoración") + " (sigue en tu inventario).");
    }

    public boolean estaEquipado(String articuloId) {
        return decoracion.containsValue(articuloId);
    }

    // ------------------------------------------------------------------ minijuegos
    public RecordMinijuego record(Minijuego j) {
        RecordMinijuego r = records.get(j.name());
        if (r == null) {
            r = new RecordMinijuego();
            r.personajeId = personaje.id;
            r.juegoId = j.name();
            records.put(j.name(), r);
        }
        return r;
    }

    /** Valida el acceso y cobra la energía del minijuego. */
    public Resultado iniciarMinijuego(Minijuego j, long ahora) {
        Resultado b = bloqueo(ahora);
        if (b != null) return b;
        Necesidades n = personaje.necesidades;
        if (n.salud < 25) return Resultado.error("Está demasiado enferma para jugar.");
        if (n.energia < j.costoEnergia) {
            return Resultado.error("Necesita " + j.costoEnergia + " de energía para jugar " + j.nombre + ".");
        }
        n.cambiar(-3, 0, -j.costoEnergia, 0, 0);
        personaje.minijuegosJugados++;
        record(j).partidas++;
        GestorMisiones.registrar(this, EventoJuego.JUGAR_MINIJUEGO, 1);
        return Resultado.ok("¡A jugar! −" + j.costoEnergia + " ⚡");
    }

    /** Registra el resultado y entrega un premio proporcional al puntaje. */
    public Resultado terminarMinijuego(Minijuego j, int puntaje, boolean gano, long ahora) {
        RecordMinijuego rec = record(j);
        boolean nuevoRecord = puntaje > rec.mejorPuntaje;
        if (nuevoRecord) rec.mejorPuntaje = puntaje;
        if (gano) {
            rec.victorias++;
            personaje.minijuegosGanados++;
            GestorMisiones.registrar(this, EventoJuego.GANAR_MINIJUEGO, 1);
        }
        int monedas = (int) Math.round(j.monedasBase(puntaje, gano)
                * Evolucion.factorMonedasMinijuego(personaje) * (personaje.esHumana(ahora) ? 1.5 : 1.0));
        int xp = bonoHumana(j.xpBase(puntaje, gano), ahora);
        personaje.monedas += monedas;
        personaje.necesidades.cambiar(0, gano ? 10 : 3, 0, 0, 0);
        Resultado r = Resultado.ok((gano ? "¡Ganaste! " : "Perdiste… ") + "Puntaje: " + puntaje
                + (nuevoRecord ? "  ¡Nuevo récord!" : "") + "\nPremio: +" + monedas + " 🪙  +" + xp + " XP");
        r.conReaccion(gano ? Reaccion.SALTO : Reaccion.NEGAR);
        darXp(xp, r);
        return r;
    }

    // ------------------------------------------------------------------ evolución
    public Resultado evolucionar(long ahora) {
        if (!Evolucion.puedeEvolucionar(personaje)) return Resultado.error("Aún no puede evolucionar.");
        Etapa ruta = Evolucion.decidirRuta(personaje);
        personaje.etapa = ruta.name();
        personaje.evolucionadoEn = ahora;
        agregarEvento("✨ ¡" + personaje.nombre + " evolucionó a " + ruta.nombre + "!");
        return Resultado.ok(personaje.nombre + " evolucionó a " + ruta.nombre + ". " + ruta.ventaja)
                .conReaccion(Reaccion.EVOLUCION);
    }
}
