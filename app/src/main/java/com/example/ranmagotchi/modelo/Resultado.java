package com.example.ranmagotchi.modelo;

/** Resultado de cualquier operación del juego: éxito/error, mensaje y efectos visibles. */
public class Resultado {
    public final boolean exito;
    public final String mensaje;
    public String efectos = "";
    public Reaccion reaccion = Reaccion.NINGUNA;
    public boolean subioNivel = false;

    private Resultado(boolean exito, String mensaje) {
        this.exito = exito;
        this.mensaje = mensaje;
    }

    public static Resultado ok(String mensaje) {
        return new Resultado(true, mensaje);
    }

    public static Resultado error(String mensaje) {
        Resultado r = new Resultado(false, mensaje);
        r.reaccion = Reaccion.NEGAR;
        return r;
    }

    public Resultado conEfectos(String efectos) {
        this.efectos = efectos;
        return this;
    }

    public Resultado conReaccion(Reaccion reaccion) {
        this.reaccion = reaccion;
        return this;
    }
}
