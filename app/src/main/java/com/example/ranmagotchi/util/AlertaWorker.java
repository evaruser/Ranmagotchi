package com.example.ranmagotchi.util;

import android.content.Context;

import androidx.annotation.NonNull;
import androidx.work.Worker;
import androidx.work.WorkerParameters;

/** Tarea programada (WorkManager) que muestra una alerta local. */
public class AlertaWorker extends Worker {
    public static final String TITULO = "titulo";
    public static final String TEXTO = "texto";
    public static final String ID = "id";

    public AlertaWorker(@NonNull Context context, @NonNull WorkerParameters params) {
        super(context, params);
    }

    @NonNull
    @Override
    public Result doWork() {
        Notificador.mostrar(getApplicationContext(),
                getInputData().getInt(ID, 1),
                getInputData().getString(TITULO),
                getInputData().getString(TEXTO));
        return Result.success();
    }
}
