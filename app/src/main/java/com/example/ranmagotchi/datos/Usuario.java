package com.example.ranmagotchi.datos;

import androidx.annotation.NonNull;
import androidx.room.Entity;
import androidx.room.Index;
import androidx.room.PrimaryKey;

/** Cuenta local del jugador (la contraseña se guarda como hash SHA-256 con sal). */
@Entity(tableName = "usuario", indices = {@Index(value = "nombreUsuario", unique = true)})
public class Usuario {
    @PrimaryKey(autoGenerate = true)
    public long id;
    @NonNull
    public String nombreUsuario = "";
    @NonNull
    public String hashContrasena = "";
    @NonNull
    public String sal = "";
    public long creadoEn;
}
