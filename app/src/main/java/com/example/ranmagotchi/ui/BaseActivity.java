package com.example.ranmagotchi.ui;

import android.os.Bundle;
import android.view.View;
import android.view.ViewGroup;

import android.graphics.Color;

import androidx.activity.EdgeToEdge;
import androidx.activity.SystemBarStyle;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

/** Actividad base: dibuja de borde a borde respetando barras del sistema y teclado. */
public abstract class BaseActivity extends AppCompatActivity {
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        // Íconos claros en la barra de estado (las cabeceras son rojas).
        EdgeToEdge.enable(this, SystemBarStyle.dark(Color.TRANSPARENT),
                SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT));
        super.onCreate(savedInstanceState);
    }

    @Override
    public void setContentView(int layoutResID) {
        super.setContentView(layoutResID);
        View raiz = ((ViewGroup) findViewById(android.R.id.content)).getChildAt(0);
        BotonRetro.estilizarArbol(raiz);
        View barra = findViewById(com.example.ranmagotchi.R.id.barraSuperior);
        int arribaOriginal = barra != null ? barra.getPaddingTop() : 0;
        ViewCompat.setOnApplyWindowInsetsListener(raiz, (v, insets) -> {
            Insets b = insets.getInsets(WindowInsetsCompat.Type.systemBars() | WindowInsetsCompat.Type.ime());
            if (barra != null) {
                // La barra roja se extiende bajo la barra de estado.
                barra.setPadding(barra.getPaddingLeft(), arribaOriginal + b.top, barra.getPaddingRight(),
                        barra.getPaddingBottom());
                v.setPadding(b.left, 0, b.right, b.bottom);
            } else {
                v.setPadding(b.left, b.top, b.right, b.bottom);
            }
            return WindowInsetsCompat.CONSUMED;
        });
    }

    /** Configura la barra de título común (layout barra_titulo). */
    protected void titulo(String texto) {
        android.widget.TextView tv = findViewById(com.example.ranmagotchi.R.id.tvTitulo);
        if (tv != null) tv.setText(texto);
        View volver = findViewById(com.example.ranmagotchi.R.id.btnVolver);
        if (volver != null) volver.setOnClickListener(v -> getOnBackPressedDispatcher().onBackPressed());
    }

    /** Cualquier toque cuenta como interacción: la mascota 3D deja de deambular. */
    @Override
    public boolean dispatchTouchEvent(android.view.MotionEvent ev) {
        if (ev.getActionMasked() == android.view.MotionEvent.ACTION_DOWN) {
            View m = findViewById(com.example.ranmagotchi.R.id.mascota3d);
            if (m instanceof com.example.ranmagotchi.vista3d.Mascota3DView) {
                ((com.example.ranmagotchi.vista3d.Mascota3DView) m).registrarInteraccion();
            }
        }
        return super.dispatchTouchEvent(ev);
    }

    /** Vista sobre la que se ancla el Snackbar (la barra inferior en la pantalla principal). */
    public View anclaSnackbar() {
        return null;
    }
}
