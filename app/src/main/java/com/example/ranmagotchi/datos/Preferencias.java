package com.example.ranmagotchi.datos;

import android.content.Context;
import android.content.SharedPreferences;

/** Preferencias simples: sesión, sonido, notificaciones y velocidad del tiempo. */
public final class Preferencias {
    private static final String ARCHIVO = "ranmagotchi_prefs";
    private static final String USUARIO = "usuario_id";
    private static final String NOMBRE_USUARIO = "usuario_nombre";
    private static final String SONIDO = "sonido";
    private static final String NOTIFICACIONES = "notificaciones";
    private static final String MULTIPLICADOR = "multiplicador";
    private static final String PERMISO_PEDIDO = "permiso_pedido";

    private Preferencias() {
    }

    private static SharedPreferences sp(Context c) {
        return c.getApplicationContext().getSharedPreferences(ARCHIVO, Context.MODE_PRIVATE);
    }

    public static long usuarioId(Context c) {
        return sp(c).getLong(USUARIO, -1);
    }

    public static String nombreUsuario(Context c) {
        return sp(c).getString(NOMBRE_USUARIO, "");
    }

    public static void iniciarSesion(Context c, long id, String nombre) {
        sp(c).edit().putLong(USUARIO, id).putString(NOMBRE_USUARIO, nombre).apply();
    }

    public static void cerrarSesion(Context c) {
        sp(c).edit().remove(USUARIO).remove(NOMBRE_USUARIO).apply();
    }

    public static boolean sonido(Context c) {
        return sp(c).getBoolean(SONIDO, true);
    }

    public static void setSonido(Context c, boolean v) {
        sp(c).edit().putBoolean(SONIDO, v).apply();
    }

    public static boolean notificaciones(Context c) {
        return sp(c).getBoolean(NOTIFICACIONES, true);
    }

    public static void setNotificaciones(Context c, boolean v) {
        sp(c).edit().putBoolean(NOTIFICACIONES, v).apply();
    }

    /** 1 = tiempo real, 60 = demostración (1 minuto real = 1 hora de juego). */
    public static int multiplicador(Context c) {
        return sp(c).getInt(MULTIPLICADOR, 1);
    }

    public static void setMultiplicador(Context c, int v) {
        sp(c).edit().putInt(MULTIPLICADOR, v).apply();
    }

    // --- Protección del visor 3D: si el proceso muere mientras se prueba el 3D por
    //     primera vez (p. ej. un GPU cuyo driver no compila los shaders), se desactiva solo.
    private static final String MODELO_3D = "modelo_3d";
    private static final String PRUEBA_3D = "prueba_3d";
    private static final String AVISO_3D = "aviso_3d";

    public static boolean modelo3d(Context c) {
        return sp(c).getBoolean(MODELO_3D, true);
    }

    public static void setModelo3d(Context c, boolean v) {
        sp(c).edit().putBoolean(MODELO_3D, v).putBoolean(AVISO_3D, false).commit();
    }

    public static void marcarPrueba3d(Context c, boolean enCurso) {
        sp(c).edit().putBoolean(PRUEBA_3D, enCurso).commit();
    }

    /** Llamado al iniciar la app: si la prueba anterior no terminó, el 3D provocó el cierre. */
    public static void revisarPrueba3d(Context c) {
        if (sp(c).getBoolean(PRUEBA_3D, false)) {
            sp(c).edit().putBoolean(PRUEBA_3D, false).putBoolean(MODELO_3D, false)
                    .putBoolean(AVISO_3D, true).commit();
        }
    }

    public static boolean aviso3d(Context c) {
        return sp(c).getBoolean(AVISO_3D, false);
    }

    public static boolean permisoPedido(Context c) {
        return sp(c).getBoolean(PERMISO_PEDIDO, false);
    }

    public static void setPermisoPedido(Context c) {
        sp(c).edit().putBoolean(PERMISO_PEDIDO, true).apply();
    }
}
