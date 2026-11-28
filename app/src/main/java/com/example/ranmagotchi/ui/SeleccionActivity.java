package com.example.ranmagotchi.ui;

import android.content.Intent;
import android.os.Bundle;
import android.widget.RadioButton;
import android.widget.RadioGroup;

import com.example.ranmagotchi.R;
import com.example.ranmagotchi.datos.Preferencias;
import com.example.ranmagotchi.datos.RepositorioJuego;
import com.example.ranmagotchi.modelo.Partida;
import com.example.ranmagotchi.modelo.Temperamento;
import com.example.ranmagotchi.util.Sonidos;
import com.google.android.material.textfield.TextInputEditText;
import com.google.android.material.textfield.TextInputLayout;

/** Selección del personaje: imagen, descripción, nombre y temperamento inicial. */
public class SeleccionActivity extends BaseActivity {
    private RadioGroup grupo;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_seleccion);
        grupo = findViewById(R.id.grupoTemperamento);
        for (Temperamento t : Temperamento.values()) {
            RadioButton rb = new RadioButton(this);
            rb.setId(1000 + t.ordinal());
            rb.setText(t.nombre + " — " + t.descripcion);
            rb.setPadding(0, 8, 0, 8);
            grupo.addView(rb);
        }
        grupo.check(1000);
        TextInputLayout capa = findViewById(R.id.capaNombre);
        TextInputEditText edit = findViewById(R.id.editNombre);
        findViewById(R.id.btnComenzar).setOnClickListener(v -> {
            String nombre = edit.getText() == null ? "" : edit.getText().toString().trim();
            if (!nombre.matches("[\\p{L}0-9 ]{2,12}")) {
                capa.setError("Entre 2 y 12 letras o números");
                Sonidos.error(this);
                return;
            }
            capa.setError(null);
            v.setEnabled(false);
            Temperamento t = Temperamento.values()[grupo.getCheckedRadioButtonId() - 1000];
            long uid = Preferencias.usuarioId(this);
            Partida p = Partida.nueva(uid, nombre, t, System.currentTimeMillis());
            p.multiplicador = Preferencias.multiplicador(this);
            RepositorioJuego.get(this).crear(p, () -> {
                Partida.establecer(p);
                Sonidos.premio(this);
                startActivity(new Intent(this, MainActivity.class)
                        .addFlags(Intent.FLAG_ACTIVITY_CLEAR_TASK | Intent.FLAG_ACTIVITY_NEW_TASK));
                finish();
            });
        });
    }
}
