package com.example.ranmagotchi.modelo;

import com.example.ranmagotchi.modelo.Articulo.Ranura;
import com.example.ranmagotchi.modelo.Articulo.Tipo;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

/** Catálogo fijo de la tienda: 3 comidas, 3 cuidados y 8 decoraciones. */
public final class CatalogoTienda {
    public static final String RAMEN = "ramen";
    public static final String PESCADO = "pescado";
    public static final String NIKUMAN = "nikuman";
    public static final String MEDICINA = "medicina";
    public static final String JABON = "jabon";
    public static final String HIERBAS = "hierbas";

    public static final List<Articulo> TODOS = Collections.unmodifiableList(Arrays.asList(
            // Comida (alim, fel, ene, hig, salud)
            Articulo.consumible(RAMEN, "Ramen del Neko-Hanten", "🍜", Tipo.COMIDA, 15, 1,
                    "El plato estrella del restaurante.", 30, 8, 0, -3, 0),
            Articulo.consumible(PESCADO, "Pescado fresco", "🐟", Tipo.COMIDA, 10, 1,
                    "A toda gata le encanta.", 22, 5, 0, 0, 6),
            Articulo.consumible(NIKUMAN, "Nikuman", "🥟", Tipo.COMIDA, 25, 3,
                    "Bollo relleno, muy nutritivo.", 35, 12, 5, 0, 0),
            // Cuidado
            Articulo.consumible(MEDICINA, "Medicina", "💊", Tipo.CUIDADO, 25, 1,
                    "Cura malestares. Sabe amarga.", 0, -5, 0, 0, 35),
            Articulo.consumible(JABON, "Jabón perfumado", "🧼", Tipo.CUIDADO, 12, 1,
                    "Se usa en el baño: +20 higiene y evita el enojo por el agua.", 0, 0, 0, 20, 0),
            Articulo.consumible(HIERBAS, "Hierbas de Cologne", "🌿", Tipo.CUIDADO, 45, 4,
                    "Receta secreta de la abuela amazona.", 0, 0, 10, 0, 50),
            // Decoraciones
            Articulo.decoracion("farol", "Farol rojo", "🏮", 40, 1, Ranura.TECHO,
                    "Ilumina la habitación al estilo chino."),
            Articulo.decoracion("furin", "Campanita de viento", "🎐", 35, 1, Ranura.TECHO,
                    "Suena con la brisa del verano."),
            Articulo.decoracion("cuadro", "Cuadro de Jusenkyo", "🖼️", 50, 1, Ranura.PARED,
                    "Recuerdo de los estanques malditos."),
            Articulo.decoracion("reloj", "Reloj de pared", "🕰️", 45, 2, Ranura.PARED,
                    "Para no llegar tarde a los repartos."),
            Articulo.decoracion("bambu", "Bambú de la suerte", "🎍", 40, 1, Ranura.PISO_IZQ,
                    "Trae buena fortuna."),
            Articulo.decoracion("pecera", "Pecera", "🐠", 70, 3, Ranura.PISO_IZQ,
                    "Shampoo puede mirarla por horas."),
            Articulo.decoracion("sillon", "Sillón", "🛋️", 60, 1, Ranura.PISO_DER,
                    "Perfecto para la siesta."),
            Articulo.decoracion("munecas", "Muñecas hina", "🎎", 55, 4, Ranura.PISO_DER,
                    "Elegante adorno tradicional.")
    ));

    private CatalogoTienda() {
    }

    public static Articulo get(String id) {
        for (Articulo a : TODOS) if (a.id.equals(id)) return a;
        return null;
    }

    public static List<Articulo> porTipo(Tipo tipo) {
        List<Articulo> lista = new ArrayList<>();
        for (Articulo a : TODOS) if (a.tipo == tipo) lista.add(a);
        return lista;
    }

    public static List<Articulo> decoracionesDe(Ranura ranura) {
        List<Articulo> lista = new ArrayList<>();
        for (Articulo a : TODOS) if (a.ranura == ranura) lista.add(a);
        return lista;
    }
}
