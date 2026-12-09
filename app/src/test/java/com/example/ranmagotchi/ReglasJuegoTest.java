package com.example.ranmagotchi;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import com.example.ranmagotchi.modelo.CatalogoTienda;
import com.example.ranmagotchi.modelo.Etapa;
import com.example.ranmagotchi.modelo.Evolucion;
import com.example.ranmagotchi.modelo.GestorMisiones;
import com.example.ranmagotchi.modelo.Minijuego;
import com.example.ranmagotchi.modelo.Partida;
import com.example.ranmagotchi.modelo.ReglasRestaurante;
import com.example.ranmagotchi.modelo.Resultado;
import com.example.ranmagotchi.modelo.Temperamento;

import org.junit.Test;

/** Pruebas de las reglas del juego (se ejecutan sin emulador). */
public class ReglasJuegoTest {
    private static final long HORA = 3_600_000L;
    private static final long T0 = 1_800_000_000_000L;

    private Partida nueva() {
        return Partida.nueva(1, "Shampoo", Temperamento.DISCIPLINADA, T0);
    }

    @Test
    public void casoObligatorio_alimentacion80_bajaAlReabrir() {
        Partida p = nueva();
        p.personaje.necesidades.alimentacion = 80;
        // Se "cierra" la app y se vuelve a abrir 4 horas después: sin pulsar nada.
        p.actualizar(T0 + 4 * HORA);
        assertEquals(60.0, p.personaje.necesidades.alimentacion, 0.01); // 80 - 5/h * 4h
    }

    @Test
    public void modoDemostracion_unMinutoEsUnaHora() {
        Partida p = nueva();
        p.multiplicador = 60;
        p.personaje.necesidades.alimentacion = 80;
        p.actualizar(T0 + 4 * 60_000L);
        assertEquals(60.0, p.personaje.necesidades.alimentacion, 0.01);
    }

    @Test
    public void estadisticasNuncaSalenDeRango() {
        Partida p = nueva();
        p.actualizar(T0 + 24L * 30 * HORA); // un mes sin cuidados (tope 14 días)
        double[] v = {p.personaje.necesidades.alimentacion, p.personaje.necesidades.felicidad,
                p.personaje.necesidades.energia, p.personaje.necesidades.higiene, p.personaje.necesidades.salud};
        for (double x : v) assertTrue(x >= 0 && x <= 100);
        assertEquals(0.0, p.personaje.necesidades.alimentacion, 0.01);
    }

    @Test
    public void compraSinSaldoSeBloquea() {
        Partida p = nueva();
        p.personaje.monedas = 5;
        Resultado r = p.comprar("farol");
        assertFalse(r.exito);
        assertEquals(5, p.personaje.monedas);
        assertFalse(p.inventario.posee("farol"));
    }

    @Test
    public void noSeEquipaLoQueNoSePosee() {
        Partida p = nueva();
        assertFalse(p.equipar("farol").exito);
        p.personaje.monedas = 100;
        assertTrue(p.comprar("farol").exito);
        assertTrue(p.equipar("farol").exito);
        assertTrue(p.inventario.posee("farol")); // equipar no consume
    }

    @Test
    public void alimentarConsumeYModificaDosEstadisticas() {
        Partida p = nueva();
        p.personaje.necesidades.alimentacion = 40;
        double fel = p.personaje.necesidades.felicidad;
        int antes = p.inventario.cantidad(CatalogoTienda.RAMEN);
        assertTrue(p.alimentar(CatalogoTienda.RAMEN, T0).exito);
        assertEquals(antes - 1, p.inventario.cantidad(CatalogoTienda.RAMEN));
        assertEquals(70.0, p.personaje.necesidades.alimentacion, 0.01);
        assertTrue(p.personaje.necesidades.felicidad > fel);
    }

    @Test
    public void recompensaNoSeReclamaDosVeces() {
        Partida p = nueva();
        p.personaje.necesidades.higiene = 10;
        assertTrue(p.banar(false, false, T0).exito);
        int monedas = p.personaje.monedas;
        assertTrue(GestorMisiones.reclamar(p, "d_banar").exito);
        assertEquals(monedas + 15, p.personaje.monedas);
        assertFalse(GestorMisiones.reclamar(p, "d_banar").exito);
        assertEquals(monedas + 15, p.personaje.monedas);
    }

    @Test
    public void misionesDiariasSeRenuevanAlCambiarElDia() {
        Partida p = nueva();
        p.personaje.necesidades.higiene = 10;
        p.banar(false, false, T0);
        assertTrue(p.misiones.get("d_banar").completada);
        p.actualizar(T0 + 25 * HORA);
        assertFalse(p.misiones.get("d_banar").completada);
    }

    @Test
    public void evolucionDependeDelHistorial() {
        Partida a = nueva();
        a.personaje.nivel = 5;
        a.personaje.vecesEntrenar = 10;
        assertEquals(Etapa.GUERRERA, Evolucion.decidirRuta(a.personaje));
        Partida b = nueva();
        b.personaje.nivel = 5;
        b.personaje.vecesAlimentar = 10;
        assertTrue(b.evolucionar(T0).exito);
        assertEquals(Etapa.NEKO_HANTEN, b.personaje.getEtapa());
        assertFalse(b.evolucionar(T0).exito); // sólo una vez
    }

    @Test
    public void repartoTerminaAunqueLaAppEsteCerrada() {
        Partida p = nueva();
        p.personaje.nivel = 2;
        assertTrue(p.iniciarReparto(T0).exito);
        int monedas = p.personaje.monedas;
        p.actualizar(T0 + Partida.DURACION_REPARTO_MS + 1000);
        assertEquals(monedas + Partida.MONEDAS_REPARTO, p.personaje.monedas);
        assertEquals(1, p.personaje.vecesRepartos);
    }

    @Test
    public void restaurante_cadaVezMasDificil() {
        // Al atender más clientes: llegan más seguido, hay más mesas ocupadas y menos paciencia.
        assertTrue(ReglasRestaurante.intervaloLlegada(10) < ReglasRestaurante.intervaloLlegada(0));
        assertTrue(ReglasRestaurante.paciencia(10) < ReglasRestaurante.paciencia(0));
        assertTrue(ReglasRestaurante.clientesSimultaneos(9) > ReglasRestaurante.clientesSimultaneos(0));
        assertEquals(3, ReglasRestaurante.platosDisponibles(0));
        assertEquals(ReglasRestaurante.PLATOS.length, ReglasRestaurante.platosDisponibles(50));
        // Con límites razonables aunque la partida sea muy larga.
        assertEquals(5f, ReglasRestaurante.paciencia(500), 0.001f);
        assertEquals(ReglasRestaurante.ASIENTOS, ReglasRestaurante.clientesSimultaneos(500));
    }

    @Test
    public void restaurante_puntosYPremio() {
        assertEquals(3, ReglasRestaurante.puntosOrden(0.8f));
        assertEquals(2, ReglasRestaurante.puntosOrden(0.2f));
        assertFalse(ReglasRestaurante.gano(ReglasRestaurante.META - 1));
        assertTrue(ReglasRestaurante.gano(ReglasRestaurante.META));
        Partida p = nueva();
        assertTrue(p.iniciarMinijuego(Minijuego.RESTAURANTE, T0).exito);
        int antes = p.personaje.monedas;
        p.terminarMinijuego(Minijuego.RESTAURANTE, 40, true, T0 + 60_000);
        assertTrue(p.personaje.monedas > antes);
        assertEquals(40, p.record(Minijuego.RESTAURANTE).mejorPuntaje);
    }
}
