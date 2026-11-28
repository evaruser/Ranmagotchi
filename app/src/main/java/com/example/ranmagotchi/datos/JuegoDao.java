package com.example.ranmagotchi.datos;

import androidx.room.Dao;
import androidx.room.Insert;
import androidx.room.OnConflictStrategy;
import androidx.room.Query;

import com.example.ranmagotchi.modelo.Personaje;
import com.example.ranmagotchi.modelo.ProgresoMision;
import com.example.ranmagotchi.modelo.RecordMinijuego;

import java.util.List;

/** Acceso a todas las tablas de la partida. */
@Dao
public interface JuegoDao {
    // Usuarios
    @Insert(onConflict = OnConflictStrategy.ABORT)
    long insertarUsuario(Usuario u);

    @Query("SELECT * FROM usuario WHERE nombreUsuario = :nombre LIMIT 1")
    Usuario buscarUsuario(String nombre);

    // Personaje
    @Query("SELECT * FROM personaje WHERE usuarioId = :usuarioId LIMIT 1")
    Personaje personajeDe(long usuarioId);

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    long guardarPersonaje(Personaje p);

    @Query("DELETE FROM personaje WHERE id = :id")
    void borrarPersonaje(long id);

    // Inventario
    @Query("SELECT * FROM inventario WHERE personajeId = :pid")
    List<ArticuloInventario> inventario(long pid);

    @Query("DELETE FROM inventario WHERE personajeId = :pid")
    void borrarInventario(long pid);

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    void guardarInventario(List<ArticuloInventario> filas);

    // Decoración
    @Query("SELECT * FROM decoracion WHERE personajeId = :pid")
    List<DecoracionEquipada> decoracion(long pid);

    @Query("DELETE FROM decoracion WHERE personajeId = :pid")
    void borrarDecoracion(long pid);

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    void guardarDecoracion(List<DecoracionEquipada> filas);

    // Misiones
    @Query("SELECT * FROM progreso_mision WHERE personajeId = :pid")
    List<ProgresoMision> misiones(long pid);

    @Query("DELETE FROM progreso_mision WHERE personajeId = :pid")
    void borrarMisiones(long pid);

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    void guardarMisiones(List<ProgresoMision> filas);

    // Récords
    @Query("SELECT * FROM record_minijuego WHERE personajeId = :pid")
    List<RecordMinijuego> records(long pid);

    @Query("DELETE FROM record_minijuego WHERE personajeId = :pid")
    void borrarRecords(long pid);

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    void guardarRecords(List<RecordMinijuego> filas);
}
