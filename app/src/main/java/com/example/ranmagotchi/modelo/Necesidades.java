package com.example.ranmagotchi.modelo;

/**
 * Los cinco indicadores de bienestar del personaje (0..100).
 * Se guarda "embebida" dentro de la tabla del Personaje (Room @Embedded).
 */
public class Necesidades {
    public static final double MIN = 0;
    public static final double MAX = 100;

    public double alimentacion = 80;
    public double felicidad = 80;
    public double energia = 80;
    public double higiene = 80;
    public double salud = 90;

    /** Ningún indicador puede salir del rango 0..100. */
    public static double limitar(double v) {
        if (Double.isNaN(v)) return MIN;
        return Math.max(MIN, Math.min(MAX, v));
    }

    /** Aplica cambios relativos a los cinco indicadores y los limita. */
    public void cambiar(double dAlimentacion, double dFelicidad, double dEnergia,
                        double dHigiene, double dSalud) {
        alimentacion = limitar(alimentacion + dAlimentacion);
        felicidad = limitar(felicidad + dFelicidad);
        energia = limitar(energia + dEnergia);
        higiene = limitar(higiene + dHigiene);
        salud = limitar(salud + dSalud);
    }

    public void limitarTodo() {
        cambiar(0, 0, 0, 0, 0);
    }

    /** Promedio de bienestar (se usa en estados y en la regla de evolución). */
    public double promedio() {
        return (alimentacion + felicidad + energia + higiene + salud) / 5.0;
    }

    public static int entero(double v) {
        return (int) Math.round(limitar(v));
    }
}
