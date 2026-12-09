package com.example.ranmagotchi.ui;

import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.View;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.activity.OnBackPressedCallback;

import com.example.ranmagotchi.R;
import com.example.ranmagotchi.datos.RepositorioJuego;
import com.example.ranmagotchi.modelo.Etapa;
import com.example.ranmagotchi.modelo.EstadoAnimo;
import com.example.ranmagotchi.modelo.Evolucion;
import com.example.ranmagotchi.modelo.Partida;
import com.example.ranmagotchi.modelo.Personaje;
import com.example.ranmagotchi.modelo.Reaccion;
import com.example.ranmagotchi.modelo.Resultado;
import com.example.ranmagotchi.util.Sonidos;
import com.example.ranmagotchi.vista3d.Mascota3DView;

import java.util.Locale;

/** Evento visual de evolución: giro, destello y revelación de la nueva forma. */
public class EvolucionActivity extends BaseActivity {
    private final Handler handler = new Handler(Looper.getMainLooper());
    private boolean terminado = false;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_evolucion);
        getOnBackPressedDispatcher().addCallback(this, new OnBackPressedCallback(true) {
            @Override
            public void handleOnBackPressed() {
                if (terminado) finish();
            }
        });
        CargadorPartida.asegurar(this, this::iniciar);
    }

    private void iniciar() {
        Partida p = Partida.actual();
        Personaje per = p.personaje;
        Mascota3DView mascota = findViewById(R.id.mascota3d);
        ImageView respaldo = findViewById(R.id.imgRespaldo);
        TextView titulo = findViewById(R.id.tvTituloEvo);
        TextView detalle = findViewById(R.id.tvDetalleEvo);
        View destello = findViewById(R.id.destello);
        View boton = findViewById(R.id.btnContinuarEvo);
        boolean hay3d = mascota.disponible();
        if (!hay3d) {
            mascota.setVisibility(View.GONE);
            respaldo.setVisibility(View.VISIBLE);
            respaldo.setImageResource(Etapa.CRIA.imagen);
        }
        int disciplina = Evolucion.puntosDisciplina(per);
        int cuidado = Evolucion.puntosCuidado(per);
        double bienestar = per.promedioBienestarHistorico();

        // La evolución se aplica y se guarda de inmediato (aunque se cierre la app a mitad de la animación).
        Resultado r = p.evolucionar(System.currentTimeMillis());
        if (!r.exito) {
            finish();
            return;
        }
        p.consumirEventos();
        RepositorioJuego.get(this).guardar(p);
        Etapa nueva = per.getEtapa();

        titulo.setText("¿Qué le pasa a " + per.nombre + "?");
        mascota.setPaseo(false);
        mascota.setEtapa(Etapa.CRIA);
        mascota.setEstado(EstadoAnimo.FELIZ);
        mascota.reaccionar(Reaccion.EVOLUCION);
        Sonidos.premio(this);

        handler.postDelayed(() -> destello.animate().alpha(1f).setDuration(450).withEndAction(() -> {
            mascota.setEtapa(nueva);
            respaldo.setImageResource(nueva.imagen);
            Sonidos.nivel(this);
            destello.animate().alpha(0f).setDuration(700).start();
        }).start(), 2600);

        handler.postDelayed(() -> {
            titulo.setText("¡" + per.nombre + " evolucionó a\n" + nueva.nombre + "!");
            detalle.setText(String.format(Locale.US,
                    "%s\n\n✨ Ventaja: %s\n\nRegla: Disciplina %d vs Cuidado %d (bienestar promedio %.0f).",
                    nueva.descripcion, nueva.ventaja, disciplina, cuidado, bienestar));
            detalle.setVisibility(View.VISIBLE);
            boton.setVisibility(View.VISIBLE);
            BotonRetro.pulso(boton, true);
            mascota.reaccionar(Reaccion.SALTO);
            terminado = true;
        }, 3900);
        boton.setOnClickListener(v -> finish());
    }

    @Override
    protected void onDestroy() {
        handler.removeCallbacksAndMessages(null);
        super.onDestroy();
    }
}
