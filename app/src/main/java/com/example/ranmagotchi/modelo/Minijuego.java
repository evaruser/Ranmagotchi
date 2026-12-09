package com.example.ranmagotchi.modelo;

/** Datos fijos de los minijuegos y su fórmula de premio. */
public enum Minijuego {
    MEMORIA("Memoria de tazones", "🍜", 10,
            "Encuentra las 6 parejas antes de que se acabe el tiempo (60 s). "
                    + "Puntos: 10 por pareja + segundos sobrantes si ganas, −1 por cada fallo después del 8.º."),
    ATRAPA_RAMEN("Atrapa el ramen", "🥢", 15,
            "Mueve a Shampoo con el dedo para atrapar comida durante 40 s. 🍜 = 1, 🐟 = 2, 🥟 = 3. "
                    + "¡Evita el 💧 agua fría! Pierdes con 3 golpes; ganas si sobrevives con 20 puntos o más."),
    RESTAURANTE("Servicio del Neko-Hanten", "🏮", 12,
            "Llegan clientes al restaurante y cada uno pide un plato. Arrastra el plato correcto desde la "
                    + "bandeja hasta el cliente antes de que se acabe su paciencia. Cada vez llegan más y más rápido. "
                    + "Si 3 clientes se van enojados, pierdes; ganas si atiendes a 15 o más. "
                    + "Puntos: 2 por orden, +1 si la sirves rápido.");

    public final String nombre;
    public final String emoji;
    public final int costoEnergia;
    public final String instrucciones;

    Minijuego(String nombre, String emoji, int costoEnergia, String instrucciones) {
        this.nombre = nombre;
        this.emoji = emoji;
        this.costoEnergia = costoEnergia;
        this.instrucciones = instrucciones;
    }

    /** Monedas proporcionales al puntaje (bono si gana). */
    public int monedasBase(int puntaje, boolean gano) {
        int m = Math.max(0, puntaje) / 2;
        return gano ? m + 10 : m;
    }

    /** Experiencia proporcional al puntaje. */
    public int xpBase(int puntaje, boolean gano) {
        int x = Math.max(0, puntaje) / 3;
        return gano ? x + 8 : x + 2;
    }
}
