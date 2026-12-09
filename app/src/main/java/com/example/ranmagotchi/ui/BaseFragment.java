package com.example.ranmagotchi.ui;

import androidx.fragment.app.Fragment;

import com.example.ranmagotchi.modelo.Partida;
import com.example.ranmagotchi.modelo.Resultado;

/** Fragmento que se redibuja cada vez que cambia la partida. */
public abstract class BaseFragment extends Fragment implements Partida.Observador {
    private boolean conectado = false;

    protected Partida partida() {
        return Partida.actual();
    }

    @Override
    public void onViewCreated(@androidx.annotation.NonNull android.view.View view,
                              @androidx.annotation.Nullable android.os.Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        BotonRetro.estilizarArbol(view);
    }

    @Override
    public void onStart() {
        super.onStart();
        conectar();
    }

    /** Se registra como observador (también se llama cuando la partida termina de cargar). */
    public void conectar() {
        Partida p = partida();
        if (p == null || !isAdded() || getView() == null) return;
        p.observar(this);
        conectado = true;
        refrescar();
    }

    @Override
    public void onStop() {
        Partida p = partida();
        if (p != null) p.dejarDeObservar(this);
        conectado = false;
        super.onStop();
    }

    @Override
    public void onPartidaCambio() {
        if (conectado && isAdded() && getView() != null && partida() != null) refrescar();
    }

    protected abstract void refrescar();

    protected void resultado(Resultado r) {
        if (getActivity() != null) Ui.resultado(getActivity(), r);
    }
}
