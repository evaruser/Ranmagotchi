package com.example.ranmagotchi.ui;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.example.ranmagotchi.R;
import com.example.ranmagotchi.modelo.GestorMisiones;
import com.example.ranmagotchi.modelo.Mision;
import com.example.ranmagotchi.modelo.Partida;
import com.example.ranmagotchi.modelo.ProgresoMision;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.progressindicator.LinearProgressIndicator;

/** Misiones diarias y logros con avance, estado y recompensa única. */
public class MisionesFragment extends BaseFragment {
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
        StringBuilder sb = new StringBuilder();
        for (ProgresoMision pm : p.misiones.values()) {
            sb.append(pm.misionId).append(pm.progreso).append(pm.completada).append(pm.reclamada).append(pm.periodo);
        }
        if (sb.toString().equals(firma)) return;
        firma = sb.toString();
        contenedor.removeAllViews();
        String hoy = GestorMisiones.hoy(System.currentTimeMillis());
        seccion("📅 Misiones diarias", "Se renuevan cada día. Hoy: " + hoy);
        for (Mision m : GestorMisiones.DEFINICIONES) if (m.tipo == Mision.Tipo.DIARIA) item(p, m);
        seccion("🏆 Logros", "Permanentes: no se reinician.");
        for (Mision m : GestorMisiones.DEFINICIONES) if (m.tipo == Mision.Tipo.LOGRO) item(p, m);
    }

    private void seccion(String titulo, String sub) {
        TextView t = new TextView(requireContext());
        t.setText(titulo);
        t.setTextAppearance(R.style.SubtituloRetro);
        t.setPadding(4, 16, 4, 0);
        contenedor.addView(t);
        TextView s = new TextView(requireContext());
        s.setText(sub);
        s.setPadding(4, 0, 4, 8);
        contenedor.addView(s);
    }

    private void item(Partida p, Mision m) {
        ProgresoMision pm = p.misiones.get(m.id);
        if (pm == null) return;
        View v = getLayoutInflater().inflate(R.layout.item_mision, contenedor, false);
        ((TextView) v.findViewById(R.id.tvDescripcion)).setText((pm.completada ? "✅ " : "▫️ ") + m.descripcion);
        LinearProgressIndicator barra = v.findViewById(R.id.barra);
        barra.setMax(m.meta);
        barra.setProgress(pm.progreso);
        String premio = m.monedas + " 🪙" + (m.xp > 0 ? " + " + m.xp + " XP" : "");
        ((TextView) v.findViewById(R.id.tvAvance)).setText(pm.progreso + " / " + m.meta + " · Premio: " + premio);
        MaterialButton b = v.findViewById(R.id.btnReclamar);
        if (pm.reclamada) {
            b.setText("✓ Reclamada");
            b.setEnabled(false);
            BotonRetro.aplicar(b, BotonRetro.VERDE);
        } else if (pm.completada) {
            b.setText("🎁 Reclamar");
            b.setEnabled(true);
            BotonRetro.aplicar(b, BotonRetro.DORADO);
            BotonRetro.pulso(b, true);
            b.setOnClickListener(x -> resultado(GestorMisiones.reclamar(p, m.id)));
        } else {
            b.setText("En progreso");
            b.setEnabled(false);
            BotonRetro.aplicar(b, BotonRetro.AZUL);
        }
        contenedor.addView(v);
    }
}
