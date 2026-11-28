package com.example.ranmagotchi.util;

import android.Manifest;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.graphics.BitmapFactory;
import android.os.Build;

import androidx.core.app.NotificationCompat;
import androidx.core.app.NotificationManagerCompat;
import androidx.core.content.ContextCompat;
import androidx.work.Data;
import androidx.work.ExistingWorkPolicy;
import androidx.work.OneTimeWorkRequest;
import androidx.work.WorkManager;

import com.example.ranmagotchi.R;
import com.example.ranmagotchi.datos.Preferencias;
import com.example.ranmagotchi.modelo.Necesidades;
import com.example.ranmagotchi.modelo.Partida;
import com.example.ranmagotchi.modelo.Personaje;
import com.example.ranmagotchi.modelo.ReglasTiempo;
import com.example.ranmagotchi.ui.LoginActivity;

import java.util.concurrent.TimeUnit;

/**
 * Alertas locales. Al salir de la app se programan con WorkManager:
 *  1) Necesidad crítica (alimentación o higiene llegarán a 20).
 *  2) Fin del descanso (hora en que despertará).
 *  3) Reparto de ramen terminado.
 * Respeta el permiso POST_NOTIFICATIONS de Android 13+ y el ajuste del jugador.
 */
public final class Notificador {
    public static final String CANAL = "alertas_mascota";
    private static final String TAG = "alertas";
    private static final double UMBRAL_CRITICO = 20;

    private Notificador() {
    }

    public static void crearCanal(Context c) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            NotificationChannel canal = new NotificationChannel(CANAL, c.getString(R.string.canal_alertas),
                    NotificationManager.IMPORTANCE_DEFAULT);
            canal.setDescription(c.getString(R.string.canal_alertas_desc));
            c.getSystemService(NotificationManager.class).createNotificationChannel(canal);
        }
    }

    public static boolean tienePermiso(Context c) {
        if (Build.VERSION.SDK_INT >= 33
                && ContextCompat.checkSelfPermission(c, Manifest.permission.POST_NOTIFICATIONS)
                != PackageManager.PERMISSION_GRANTED) {
            return false;
        }
        return NotificationManagerCompat.from(c).areNotificationsEnabled();
    }

    public static void mostrar(Context c, int id, String titulo, String texto) {
        if (!Preferencias.notificaciones(c) || !tienePermiso(c)) return;
        Intent abrir = new Intent(c, LoginActivity.class).setFlags(Intent.FLAG_ACTIVITY_NEW_TASK
                | Intent.FLAG_ACTIVITY_CLEAR_TOP);
        PendingIntent pi = PendingIntent.getActivity(c, id, abrir,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
        NotificationCompat.Builder b = new NotificationCompat.Builder(c, CANAL)
                .setSmallIcon(R.drawable.ic_notificacion)
                .setLargeIcon(BitmapFactory.decodeResource(c.getResources(), R.drawable.shampoo_base))
                .setColor(ContextCompat.getColor(c, R.color.rojo))
                .setContentTitle(titulo)
                .setContentText(texto)
                .setStyle(new NotificationCompat.BigTextStyle().bigText(texto))
                .setContentIntent(pi)
                .setAutoCancel(true);
        try {
            NotificationManagerCompat.from(c).notify(id, b.build());
        } catch (SecurityException ignored) {
            // Permiso revocado: no se muestra.
        }
    }

    public static void cancelarProgramadas(Context c) {
        WorkManager.getInstance(c).cancelAllWorkByTag(TAG);
    }

    /** Programa las alertas según el estado actual (se llama al salir de la app). */
    public static void programar(Context c, Partida partida) {
        cancelarProgramadas(c);
        if (partida == null || !Preferencias.notificaciones(c)) return;
        Personaje p = partida.personaje;
        Necesidades n = p.necesidades;
        long ahora = System.currentTimeMillis();
        double msHora = ReglasTiempo.msPorHora(partida.multiplicador);

        // 1) Necesidad crítica
        double hAlim = (n.alimentacion - UMBRAL_CRITICO) / Math.max(0.01, ReglasTiempo.tasaAlimentacion(p));
        double hHig = (n.higiene - UMBRAL_CRITICO) / Math.max(0.01, ReglasTiempo.tasaHigiene(p));
        boolean esHambre = hAlim <= hHig;
        double horas = Math.max(0, Math.min(hAlim, hHig));
        long retraso = horas <= 0 ? TimeUnit.MINUTES.toMillis(20) : (long) (horas * msHora);
        retraso = Math.max(retraso, TimeUnit.SECONDS.toMillis(30));
        programarUna(c, "necesidad", 1, retraso,
                esHambre ? "¡" + p.nombre + " tiene hambre!" : "¡" + p.nombre + " está muy sucia!",
                esHambre ? "Su alimentación llegó a nivel crítico. Dale de comer antes de que se enferme."
                        : "Su higiene llegó a nivel crítico. Un baño la pondrá feliz.");

        // 2) Fin del descanso
        if (p.dormida && p.dormidaHasta > ahora) {
            programarUna(c, "descanso", 2, p.dormidaHasta - ahora,
                    "☀️ " + p.nombre + " despertó", "Terminó su descanso. ¡Ya tiene energía para jugar!");
        }
        // 3) Reparto terminado
        if (p.repartoHasta > ahora) {
            programarUna(c, "reparto", 3, p.repartoHasta - ahora,
                    "🛵 Reparto terminado", p.nombre + " regresó del Neko-Hanten con sus monedas.");
        }
    }

    private static void programarUna(Context c, String nombre, int id, long retrasoMs, String titulo, String texto) {
        Data datos = new Data.Builder()
                .putInt(AlertaWorker.ID, id)
                .putString(AlertaWorker.TITULO, titulo)
                .putString(AlertaWorker.TEXTO, texto)
                .build();
        OneTimeWorkRequest req = new OneTimeWorkRequest.Builder(AlertaWorker.class)
                .setInitialDelay(retrasoMs, TimeUnit.MILLISECONDS)
                .setInputData(datos)
                .addTag(TAG)
                .build();
        WorkManager.getInstance(c).enqueueUniqueWork("alerta_" + nombre, ExistingWorkPolicy.REPLACE, req);
    }
}
