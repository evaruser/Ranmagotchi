package com.example.ranmagotchi.modelo;

import androidx.room.Embedded;
import androidx.room.Entity;
import androidx.room.Index;
import androidx.room.PrimaryKey;

/**
 * Identidad, etapa, estadísticas y contadores del personaje.
 * Es también la tabla "personaje" de Room (una partida por usuario).
 */
@Entity(tableName = "personaje", indices = {@Index(value = "usuarioId", unique = true)})
public class Personaje {
    @PrimaryKey(autoGenerate = true)
    public long id;
    public long usuarioId;
    public String nombre = "Shampoo";
    public String temperamento = Temperamento.JUGUETONA.name();
    public String etapa = Etapa.CRIA.name();

    @Embedded
    public Necesidades necesidades = new Necesidades();

    /** Hora real (ms) del último cálculo de deterioro. */
    public long ultimaActualizacion;
    public int monedas;
    public int xp;
    public int nivel = 1;

    // Estados temporales (hora real en ms)
    public boolean dormida;
    public long dormidaHasta;
    public long formaHumanaHasta;
    public long repartoHasta;

    // Tiempos de espera (hora real en ms en que se usó por última vez)
    public long ultimoJugar;
    public long ultimoEntrenar;
    public long ultimoBano;

    // Historial de hábitos (decide la evolución)
    public int vecesAlimentar;
    public int vecesJugar;
    public int vecesBanar;
    public int vecesCurar;
    public int vecesEntrenar;
    public int vecesRepartos;
    public int minijuegosJugados;
    public int minijuegosGanados;
    public int decoracionesCompradas;
    /** Integral del bienestar promedio en el tiempo (promedio × horas). */
    public double sumaBienestar;
    public double horasRegistradas;

    public long creadoEn;
    public long evolucionadoEn;

    public Etapa getEtapa() {
        return Etapa.desde(etapa);
    }

    public Temperamento getTemperamento() {
        return Temperamento.desde(temperamento);
    }

    public boolean estaRepartiendo(long ahora) {
        return repartoHasta > ahora;
    }

    public boolean esHumana(long ahora) {
        return formaHumanaHasta > ahora;
    }

    public double promedioBienestarHistorico() {
        if (horasRegistradas <= 0.01) return necesidades.promedio();
        return sumaBienestar / horasRegistradas;
    }
}
