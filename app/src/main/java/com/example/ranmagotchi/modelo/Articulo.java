package com.example.ranmagotchi.modelo;

/** Objeto comprable de la tienda (definición estática; la cantidad vive en el Inventario). */
public class Articulo {

    public enum Tipo {
        COMIDA("Comida"), CUIDADO("Cuidado"), DECORACION("Decoración");
        public final String nombre;

        Tipo(String nombre) {
            this.nombre = nombre;
        }
    }

    /** Posiciones definidas de la habitación donde se coloca una decoración. */
    public enum Ranura {
        TECHO("Techo"), PARED("Pared"), PISO_IZQ("Piso izquierdo"), PISO_DER("Piso derecho");
        public final String nombre;

        Ranura(String nombre) {
            this.nombre = nombre;
        }
    }

    public final String id;
    public final String nombre;
    public final String emoji;
    public final Tipo tipo;
    public final int precio;
    public final int nivelRequerido;
    public final String descripcion;
    public final Ranura ranura; // sólo decoraciones
    // Efectos al consumir: alimentación, felicidad, energía, higiene, salud
    public final double dAlim, dFel, dEne, dHig, dSal;

    private Articulo(String id, String nombre, String emoji, Tipo tipo, int precio, int nivelRequerido,
                     String descripcion, Ranura ranura,
                     double dAlim, double dFel, double dEne, double dHig, double dSal) {
        this.id = id;
        this.nombre = nombre;
        this.emoji = emoji;
        this.tipo = tipo;
        this.precio = precio;
        this.nivelRequerido = nivelRequerido;
        this.descripcion = descripcion;
        this.ranura = ranura;
        this.dAlim = dAlim;
        this.dFel = dFel;
        this.dEne = dEne;
        this.dHig = dHig;
        this.dSal = dSal;
    }

    public static Articulo consumible(String id, String nombre, String emoji, Tipo tipo, int precio,
                                      int nivel, String descripcion,
                                      double dAlim, double dFel, double dEne, double dHig, double dSal) {
        return new Articulo(id, nombre, emoji, tipo, precio, nivel, descripcion, null,
                dAlim, dFel, dEne, dHig, dSal);
    }

    public static Articulo decoracion(String id, String nombre, String emoji, int precio, int nivel,
                                      Ranura ranura, String descripcion) {
        return new Articulo(id, nombre, emoji, Tipo.DECORACION, precio, nivel, descripcion, ranura,
                0, 0, 0, 0, 0);
    }

    public boolean esConsumible() {
        return tipo != Tipo.DECORACION;
    }
}
