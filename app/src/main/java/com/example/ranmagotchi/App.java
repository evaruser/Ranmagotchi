package com.example.ranmagotchi;

import android.app.Application;

import com.example.ranmagotchi.util.Notificador;

public class App extends Application {
    @Override
    public void onCreate() {
        super.onCreate();
        Notificador.crearCanal(this);
        com.example.ranmagotchi.datos.Preferencias.revisarPrueba3d(this);
    }
}
