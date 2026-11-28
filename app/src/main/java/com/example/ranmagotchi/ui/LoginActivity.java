package com.example.ranmagotchi.ui;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;

import com.example.ranmagotchi.R;
import com.example.ranmagotchi.datos.Preferencias;
import com.example.ranmagotchi.datos.RepositorioJuego;
import com.example.ranmagotchi.datos.Usuario;
import com.example.ranmagotchi.util.Sonidos;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.textfield.TextInputEditText;
import com.google.android.material.textfield.TextInputLayout;

/** Inicio de sesión local (obligatorio para guardar el avance). */
public class LoginActivity extends BaseActivity {
    private TextInputLayout capaUsuario, capaContrasena;
    private TextInputEditText editUsuario, editContrasena;
    private View progreso;
    private MaterialButton btnEntrar, btnRegistrar;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if (Preferencias.usuarioId(this) >= 0) {
            irAInicio();
            return;
        }
        setContentView(R.layout.activity_login);
        capaUsuario = findViewById(R.id.capaUsuario);
        capaContrasena = findViewById(R.id.capaContrasena);
        editUsuario = findViewById(R.id.editUsuario);
        editContrasena = findViewById(R.id.editContrasena);
        progreso = findViewById(R.id.progreso);
        btnEntrar = findViewById(R.id.btnEntrar);
        btnRegistrar = findViewById(R.id.btnRegistrar);
        btnEntrar.setOnClickListener(v -> enviar(false));
        btnRegistrar.setOnClickListener(v -> enviar(true));
    }

    private void enviar(boolean registrar) {
        String usuario = texto(editUsuario).trim().toLowerCase();
        String contrasena = texto(editContrasena);
        capaUsuario.setError(null);
        capaContrasena.setError(null);
        boolean valido = true;
        if (!usuario.matches("[a-z0-9_]{3,20}")) {
            capaUsuario.setError("3 a 20 caracteres: letras, números o _");
            valido = false;
        }
        if (contrasena.length() < 4) {
            capaContrasena.setError("Mínimo 4 caracteres");
            valido = false;
        }
        if (!valido) {
            Sonidos.error(this);
            return;
        }
        cargando(true);
        RepositorioJuego repo = RepositorioJuego.get(this);
        if (registrar) repo.registrar(usuario, contrasena, this::entrar, this::fallo);
        else repo.iniciarSesion(usuario, contrasena, this::entrar, this::fallo);
    }

    private void entrar(Usuario u) {
        Preferencias.iniciarSesion(this, u.id, u.nombreUsuario);
        Sonidos.exito(this);
        irAInicio();
    }

    private void fallo(String mensaje) {
        cargando(false);
        Ui.snack(this, mensaje, true);
        Sonidos.error(this);
    }

    private void cargando(boolean si) {
        progreso.setVisibility(si ? View.VISIBLE : View.GONE);
        btnEntrar.setEnabled(!si);
        btnRegistrar.setEnabled(!si);
    }

    private void irAInicio() {
        startActivity(new Intent(this, InicioActivity.class));
        finish();
    }

    private static String texto(TextInputEditText e) {
        return e.getText() == null ? "" : e.getText().toString();
    }
}
