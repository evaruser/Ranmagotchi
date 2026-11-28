package com.example.ranmagotchi.datos;

import android.util.Base64;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.SecureRandom;

/** Hash de contraseñas (SHA-256 + sal aleatoria). Nunca se guarda la contraseña en texto plano. */
public final class Seguridad {
    private Seguridad() {
    }

    public static String nuevaSal() {
        byte[] sal = new byte[16];
        new SecureRandom().nextBytes(sal);
        return Base64.encodeToString(sal, Base64.NO_WRAP);
    }

    public static String hash(String contrasena, String sal) {
        try {
            MessageDigest md = MessageDigest.getInstance("SHA-256");
            md.update(sal.getBytes(StandardCharsets.UTF_8));
            byte[] h = md.digest(contrasena.getBytes(StandardCharsets.UTF_8));
            StringBuilder sb = new StringBuilder();
            for (byte b : h) sb.append(String.format("%02x", b));
            return sb.toString();
        } catch (Exception e) {
            throw new IllegalStateException(e);
        }
    }
}
