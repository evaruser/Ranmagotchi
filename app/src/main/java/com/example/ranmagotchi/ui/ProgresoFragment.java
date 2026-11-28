package com.example.ranmagotchi.ui;

import android.os.Bundle;
import android.view.Gravity;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.example.ranmagotchi.R;
import com.example.ranmagotchi.modelo.Etapa;
import com.example.ranmagotchi.modelo.Evolucion;
import com.example.ranmagotchi.modelo.Minijuego;
import com.example.ranmagotchi.modelo.Nivel;
import com.example.ranmagotchi.modelo.Partida;
import com.example.ranmagotchi.modelo.Personaje;
import com.example.ranmagotchi.modelo.RecordMinijuego;
import com.google.android.material.card.MaterialCardView;
import com.google.android.material.progressindicator.LinearProgressIndicator;

import java.util.Locale;

/** Nivel, experiencia, desbloqueos, ruta de evolución, récords e historial. */
public class ProgresoFragment extends BaseFragment {
    private LinearLayout contenedor;
    private String firma = "";

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inf, @Nullable ViewGroup c, @Nullable Bundle b) {
        View v = inf.inflate(R.layout.fragment_lista, c, false);
        contenedor = v.findViewById(R.id.contenedor);
        return v;
    }

    @Override
    protected void refrescar() {
        Partida p = partida();
        Personaje per = p.personaje;
        String nueva = per.xp + "|" + per.etapa + "|" + Evolucion.puntosDisciplina(per) + "|"
                + Evolucion.puntosCuidado(per) + "|" + (int) per.promedioBienestarHistorico() + "|" + p.records.size()
                + "|" + per.minijuegosJugados;
        if (nueva.equals(firma)) return;
        firma = nueva;
        contenedor.removeAllViews();

        // Nivel y experiencia
        LinearLayout nivel = tarjeta("⭐ Nivel " + per.nivel + " de " + Nivel.MAXIMO);
        int sig = Nivel.xpSiguiente(per.nivel);
        LinearProgressIndicator barra = new LinearProgressIndicator(requireContext());
        barra.setTrackThickness(24);
        barra.setTrackStopIndicatorSize(0);
        barra.setIndicatorTrackGapSize(0);
        barra.setTrackCornerRadius(12);
        if (sig > 0) {
            int base = Nivel.xpActualBase(per.nivel);
            barra.setMax(sig - base);
            barra.setProgress(per.xp - base);
            texto(nivel, "Experiencia: " + per.xp + " / " + sig + " XP");
        } else {
            barra.setMax(1);
            barra.setProgress(1);
            texto(nivel, "Experiencia: " + per.xp + " XP · ¡Nivel máximo!");
        }
        nivel.addView(barra);
        StringBuilder sb = new StringBuilder();
        for (int i = 1; i <= Nivel.MAXIMO; i++) {
            sb.append(per.nivel >= i ? "✅ " : "🔒 ").append("Nv ").append(i)
                    .append(" (").append(Nivel.UMBRALES[i - 1]).append(" XP): ")
                    .append(Nivel.desbloqueos(i)).append('\n');
        }
        texto(nivel, sb.toString().trim());

        // Evolución
        Etapa etapa = per.getEtapa();
        LinearLayout evo = tarjeta("🧬 Evolución: " + etapa.nombre);
        ImageView img = new ImageView(requireContext());
        img.setImageResource(etapa.imagen);
        img.setLayoutParams(new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(170)));
        evo.addView(img);
        texto(evo, etapa.descripcion + "\nVentaja: " + etapa.ventaja);
        int d = Evolucion.puntosDisciplina(per), c = Evolucion.puntosCuidado(per);
        String tendencia = etapa == Etapa.CRIA
                ? "\nRuta probable ahora: " + Evolucion.decidirRuta(per).nombre
                : "";
        texto(evo, String.format(Locale.US, "Disciplina: %d   ·   Cuidado: %d\nBienestar promedio histórico: %.0f%s",
                d, c, per.promedioBienestarHistorico(), tendencia));
        texto(evo, Evolucion.REGLA);
        LinearLayout rutas = new LinearLayout(requireContext());
        rutas.setGravity(Gravity.CENTER);
        for (Etapa e : new Etapa[]{Etapa.GUERRERA, Etapa.NEKO_HANTEN}) {
            LinearLayout col = new LinearLayout(requireContext());
            col.setOrientation(LinearLayout.VERTICAL);
            col.setGravity(Gravity.CENTER_HORIZONTAL);
            ImageView mini = new ImageView(requireContext());
            mini.setImageResource(e.imagen);
            mini.setAlpha(etapa == e || etapa == Etapa.CRIA ? 1f : 0.35f);
            col.addView(mini, new LinearLayout.LayoutParams(dp(110), dp(110)));
            TextView t = new TextView(requireContext());
            t.setText(e.nombre);
            t.setTextSize(11);
            col.addView(t);
            rutas.addView(col, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1));
        }
        evo.addView(rutas);

        // Récords
        LinearLayout rec = tarjeta("🏅 Récords de minijuegos");
        for (Minijuego j : Minijuego.values()) {
            RecordMinijuego r = p.record(j);
            texto(rec, j.emoji + " " + j.nombre + ": mejor " + r.mejorPuntaje + " · victorias "
                    + r.victorias + " · partidas " + r.partidas);
        }

        // Historial
        LinearLayout hist = tarjeta("📜 Historial de cuidados");
        texto(hist, "Alimentada: " + per.vecesAlimentar + "  ·  Jugó: " + per.vecesJugar
                + "\nBañada: " + per.vecesBanar + "  ·  Curada: " + per.vecesCurar
                + "\nEntrenó: " + per.vecesEntrenar + "  ·  Repartos: " + per.vecesRepartos
                + "\nMinijuegos jugados: " + per.minijuegosJugados + "  ·  ganados: " + per.minijuegosGanados
                + "\nDecoraciones compradas: " + per.decoracionesCompradas
                + "\nTemperamento: " + per.getTemperamento().nombre);
    }

    private int dp(int v) {
        return (int) (v * getResources().getDisplayMetrics().density);
    }

    private LinearLayout tarjeta(String titulo) {
        MaterialCardView card = new MaterialCardView(requireContext(), null,
                com.google.android.material.R.attr.materialCardViewOutlinedStyle);
        card.setStrokeColor(requireContext().getColor(R.color.rojo));
        card.setStrokeWidth(dp(2));
        card.setRadius(dp(14));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.bottomMargin = dp(12);
        LinearLayout interior = new LinearLayout(requireContext());
        interior.setOrientation(LinearLayout.VERTICAL);
        interior.setPadding(dp(14), dp(12), dp(14), dp(12));
        card.addView(interior);
        contenedor.addView(card, lp);
        TextView t = new TextView(requireContext());
        t.setText(titulo);
        t.setTextAppearance(R.style.SubtituloRetro);
        interior.addView(t);
        return interior;
    }

    private void texto(LinearLayout padre, String s) {
        TextView t = new TextView(requireContext());
        t.setText(s);
        t.setTextSize(13);
        t.setPadding(0, dp(6), 0, dp(2));
        padre.addView(t);
    }
}
