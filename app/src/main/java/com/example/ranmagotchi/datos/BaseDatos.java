package com.example.ranmagotchi.datos;

import android.content.Context;

import androidx.room.Database;
import androidx.room.Room;
import androidx.room.RoomDatabase;

import com.example.ranmagotchi.modelo.Personaje;
import com.example.ranmagotchi.modelo.ProgresoMision;
import com.example.ranmagotchi.modelo.RecordMinijuego;

/** Base de datos local Room (SQLite). */
@Database(entities = {Usuario.class, Personaje.class, ArticuloInventario.class,
        DecoracionEquipada.class, ProgresoMision.class, RecordMinijuego.class},
        version = 1, exportSchema = false)
public abstract class BaseDatos extends RoomDatabase {
    private static volatile BaseDatos instancia;

    public abstract JuegoDao dao();

    public static BaseDatos get(Context context) {
        if (instancia == null) {
            synchronized (BaseDatos.class) {
                if (instancia == null) {
                    instancia = Room.databaseBuilder(context.getApplicationContext(),
                            BaseDatos.class, "ranmagotchi.db").build();
                }
            }
        }
        return instancia;
    }
}
