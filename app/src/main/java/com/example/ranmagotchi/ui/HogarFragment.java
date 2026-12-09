package com.example.ranmagotchi.ui;

import android.content.Intent;
import android.content.res.ColorStateList;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;

import com.example.ranmagotchi.R;
import com.example.ranmagotchi.modelo.EstadoAnimo;
import com.example.ranmagotchi.modelo.Necesidades;
import com.example.ranmagotchi.modelo.Nivel;
import com.example.ranmagotchi.modelo.Partida;
import com.example.ranmagotchi.modelo.Personaje;
import com.example.ranmagotchi.modelo.Resultado;
import com.example.ranmagotchi.util.Sonidos;
import com.example.ranmagotchi.vista3d.Mascota3DView;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.progressindicator.LinearProgressIndicator;

import java.util.Random;

/** Hogar: habitación con la mascota 3D, estado, indicadores y las acciones de cuidado. */
public class HogarFragment extends BaseFragment {
    private static final String[] ETIQUETAS = {"🍗 Alimentación", "😊 Felicidad", "⚡ Energía", "🫧 Higiene", "❤️ Salud"};
    private static final int[] COLORES = {R.color.stat_alimentacion, R.color.stat_felicidad,
            R.color.stat_energia, R.color.stat_higiene, R.color.stat_salud};
    private static final String[] FRASES = {"¡Nǐ hǎo!", "¡Nyaa~!", "¡Shampoo feliz!", "¿Ramen?", "¡Wo ai ni, Ranma!"};
    private static final String[] FRASES_HUMANA = {"Nǐ hǎo! 👋", "¿Quieres ramen? 🍜", "Wo ài nǐ ♥", "¡Airen! 💕", "Shampoo es la más fuerte 💪"};

    private Mascota3DView mascota;
    private View imgRespaldo, capaNoche, textoZzz;
    private TextView textoReparto, tvEstado, tvHumana, tvMensaje;
    private FrameLayout capaEfectos;
    private final LinearProgressIndicator[] barras = new LinearProgressIndicator[5];
    private final TextView[] valores = new TextView[5];
    private MaterialButton btnDormir, btnRepartir;
    private View raiz;
    private final Random azar = new Random();

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inf, @Nullable ViewGroup c, @Nullable Bundle b) {
        raiz = inf.inflate(R.layout.fragment_hogar, c, false);
        mascota = raiz.findViewById(R.id.mascota3d);
        imgRespaldo = raiz.findViewById(R.id.imgRespaldo);
        capaNoche = raiz.findViewById(R.id.capaNoche);
        textoZzz = raiz.findViewById(R.id.textoZzz);
        textoReparto = raiz.findViewById(R.id.textoReparto);
        capaEfectos = raiz.findViewById(R.id.capaEfectos);
        tvEstado = raiz.findViewById(R.id.tvEstado);
        tvHumana = raiz.findViewById(R.id.tvHumana);
        tvMensaje = raiz.findViewById(R.id.tvMensaje);
        btnDormir = raiz.findViewById(R.id.btnDormir);
        btnRepartir = raiz.findViewById(R.id.btnRepartir);

        if (!mascota.disponible()) {
            mascota.setVisibility(View.GONE);
            imgRespaldo.setVisibility(View.VISIBLE);
        }
        mascota.setOnToqueListener(() -> {
            Sonidos.toque(requireContext());
            Ui.flotante(capaEfectos, FRASES[azar.nextInt(FRASES.length)]);
        });

        raiz.findViewById(R.id.imgHumana).setOnClickListener(v -> {
            Sonidos.toque(requireContext());
            Ui.flotante(capaEfectos, FRASES_HUMANA[azar.nextInt(FRASES_HUMANA.length)]);
            v.animate().translationY(-18 * getResources().getDisplayMetrics().density).setDuration(140)
                    .withEndAction(() -> v.animate().translationY(0).setDuration(260)
                            .setInterpolator(new android.view.animation.BounceInterpolator()).start()).start();
        });

        LinearLayout cont = raiz.findViewById(R.id.contenedorStats);
        for (int i = 0; i < 5; i++) {
            View fila = inf.inflate(R.layout.item_stat, cont, false);
            ((TextView) fila.findViewById(R.id.tvEtiqueta)).setText(ETIQUETAS[i]);
            barras[i] = fila.findViewById(R.id.barra);
            barras[i].setIndicatorColor(ContextCompat.getColor(requireContext(), COLORES[i]));
            valores[i] = fila.findViewById(R.id.tvValor);
            cont.addView(fila);
        }

        raiz.findViewById(R.id.btnAlimentar).setOnClickListener(v ->
                DialogosCuidado.alimentar(requireActivity(), this::reaccionar));
        raiz.findViewById(R.id.btnJugar).setOnClickListener(v -> accion(partida().jugar(ahora())));
        btnDormir.setOnClickListener(v -> {
            Partida p = partida();
            accion(p.personaje.dormida ? p.despertar(ahora()) : p.dormir(ahora()));
        });
        raiz.findViewById(R.id.btnBanar).setOnClickListener(v ->
                DialogosCuidado.banar(requireActivity(), this::reaccionar));
        raiz.findViewById(R.id.btnCurar).setOnClickListener(v ->
                DialogosCuidado.curar(requireActivity(), this::reaccionar));
        raiz.findViewById(R.id.btnEntrenar).setOnClickListener(v -> accion(partida().entrenar(ahora())));
        btnRepartir.setOnClickListener(v -> accion(partida().iniciarReparto(ahora())));
        raiz.findViewById(R.id.btnDecorar).setOnClickListener(v ->
                startActivity(new Intent(requireContext(), HabitacionActivity.class)));
        int[] ids = {R.id.btnAlimentar, R.id.btnJugar, R.id.btnDormir, R.id.btnBanar,
                R.id.btnCurar, R.id.btnEntrenar, R.id.btnRepartir, R.id.btnDecorar};
        for (int i = 0; i < ids.length; i++) {
            MaterialButton boton = raiz.findViewById(ids[i]);
            BotonRetro.texto(boton, boton.getText().toString());
            if (b == null) BotonRetro.entrada(boton, i);
        }
        return raiz;
    }

    private static long ahora() {
        return System.currentTimeMillis();
    }

    private String mensajeTemporal = null;
    private boolean mensajeError = false;
    private long mensajeHasta = 0;

    private void accion(Resultado r) {
        reaccionar(r);
    }

    /** Retroalimentación en el Hogar: globo de diálogo, animación 3D, texto flotante y sonido. */
    private void reaccionar(Resultado r) {
        if (getActivity() == null) return;
        mensajeTemporal = Ui.resultado(requireActivity(), r, false);
        mensajeError = !r.exito;
        mensajeHasta = System.currentTimeMillis() + 5000;
        mascota.reaccionar(r.reaccion);
        if (r.exito) Ui.flotante(capaEfectos, r.efectos);
        tvMensaje.animate().cancel();
        tvMensaje.setScaleX(0.92f);
        tvMensaje.setScaleY(0.92f);
        tvMensaje.animate().scaleX(1f).scaleY(1f).setDuration(220).start();
        refrescar();
    }

    @Override
    public void onResume() {
        super.onResume();
        if (!isHidden()) mascota.reanudar();
    }

    @Override
    public void onPause() {
        mascota.pausar();
        super.onPause();
    }

    @Override
    public void onHiddenChanged(boolean hidden) {
        super.onHiddenChanged(hidden);
        if (hidden) mascota.pausar();
        else mascota.reanudar();
    }

    @Override
    protected void refrescar() {
        Partida p = partida();
        Personaje per = p.personaje;
        long ahora = ahora();
        EstadoAnimo e = p.estado(ahora);
        boolean repartiendo = per.estaRepartiendo(ahora);

        mascota.setEstado(e);
        mascota.setEtapa(per.getEtapa());
        mascota.setHumana(per.esHumana(ahora));
        VistaHabitacion.mostrarHumana(raiz, mascota, per.esHumana(ahora), repartiendo);
        VistaHabitacion.pintar(raiz, p, false);
        capaNoche.setVisibility(per.dormida ? View.VISIBLE : View.GONE);
        textoZzz.setVisibility(per.dormida ? View.VISIBLE : View.GONE);
        textoReparto.setVisibility(repartiendo ? View.VISIBLE : View.GONE);
        if (repartiendo) {
            textoReparto.setText("🛵 Repartiendo ramen…\nVuelve en " + ((per.repartoHasta - ahora) / 1000 + 1) + " s");
        }

        tvEstado.setText(e.emoji + " " + e.etiqueta.toUpperCase());
        tvEstado.setBackgroundTintList(ColorStateList.valueOf(e.color));
        if (per.esHumana(ahora)) {
            tvHumana.setVisibility(View.VISIBLE);
            tvHumana.setText("♨️ Forma humana: " + VistaHabitacion.restante(per.formaHumanaHasta - ahora));
        } else {
            tvHumana.setVisibility(View.GONE);
        }
        if (mensajeTemporal != null && ahora < mensajeHasta) {
            tvMensaje.setText(mensajeTemporal);
            tvMensaje.setBackgroundResource(mensajeError ? R.drawable.fondo_burbuja_error : R.drawable.fondo_burbuja_ok);
        } else if (mascota.disponible() && mascota.estaDeambulando() && !per.esHumana(ahora)) {
            tvMensaje.setText("🐾 Como no le haces caso, " + per.nombre + " se aburrió y se puso a pasear "
                    + "por la habitación. Toca la pantalla para llamar su atención.");
            tvMensaje.setBackgroundResource(R.drawable.fondo_burbuja);
        } else {
            tvMensaje.setText(p.mensajeContextual(ahora));
            tvMensaje.setBackgroundResource(R.drawable.fondo_burbuja);
        }

        Necesidades n = per.necesidades;
        double[] v = {n.alimentacion, n.felicidad, n.energia, n.higiene, n.salud};
        for (int i = 0; i < 5; i++) {
            int val = Necesidades.entero(v[i]);
            barras[i].setProgressCompat(val, true);
            valores[i].setText(String.valueOf(val));
            valores[i].setTextColor(ContextCompat.getColor(requireContext(),
                    val < 25 ? R.color.rojo : R.color.tinta));
        }
        BotonRetro.texto(btnDormir, per.dormida ? "☀️\nDespertar" : "💤\nDormir");
        BotonRetro.aplicar(btnDormir, per.dormida ? BotonRetro.DORADO : BotonRetro.INDIGO);
        boolean repartoBloqueado = per.nivel < Nivel.NIVEL_REPARTO;
        BotonRetro.texto(btnRepartir, repartoBloqueado ? "🔒\nNivel " + Nivel.NIVEL_REPARTO : "🛵\nRepartir");
        BotonRetro.aplicar(btnRepartir, repartoBloqueado ? BotonRetro.GRIS : BotonRetro.TURQUESA);
    }
}
