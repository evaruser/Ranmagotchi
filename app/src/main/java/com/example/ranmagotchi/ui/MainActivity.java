package com.example.ranmagotchi.ui;

import android.Manifest;
import android.content.Intent;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.View;
import android.widget.TextView;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.fragment.app.Fragment;
import androidx.fragment.app.FragmentManager;
import androidx.fragment.app.FragmentTransaction;

import com.example.ranmagotchi.R;
import com.example.ranmagotchi.datos.Preferencias;
import com.example.ranmagotchi.datos.RepositorioJuego;
import com.example.ranmagotchi.modelo.Evolucion;
import com.example.ranmagotchi.modelo.Partida;
import com.example.ranmagotchi.modelo.Personaje;
import com.example.ranmagotchi.util.Notificador;
import com.example.ranmagotchi.util.Sonidos;
import com.google.android.material.bottomnavigation.BottomNavigationView;

import java.util.List;

/**
 * Pantalla principal con pestañas. Mientras está abierta actualiza el tiempo cada
 * segundo; al salir guarda la partida y programa las alertas locales.
 */
public class MainActivity extends BaseActivity implements Partida.Observador {
    private static final long TICK_MS = 1000;
    private static final String[] TAGS = {"hogar", "juegos", "tienda", "misiones", "progreso"};

    private final Handler handler = new Handler(Looper.getMainLooper());
    private BottomNavigationView navegacion;
    private TextView tvNombre, tvEtapa, tvNivel, tvMonedas;
    private boolean lista = false;
    private boolean evolucionLanzada = false;
    private int ticks = 0;

    private final ActivityResultLauncher<String> pedirPermiso =
            registerForActivityResult(new ActivityResultContracts.RequestPermission(), ok -> {
                if (!ok) Ui.snack(this, "Sin permiso no recibirás alertas cuando la app esté cerrada.", false);
            });

    private final Runnable tick = new Runnable() {
        @Override
        public void run() {
            Partida p = Partida.actual();
            if (p != null) {
                p.actualizar(System.currentTimeMillis());
                mostrarEventos(p);
                p.notificar();
                if (++ticks % 10 == 0) RepositorioJuego.get(MainActivity.this).guardar(p);
                revisarEvolucion(p);
            }
            handler.postDelayed(this, TICK_MS);
        }
    };

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);
        navegacion = findViewById(R.id.navegacion);
        tvNombre = findViewById(R.id.tvNombre);
        tvEtapa = findViewById(R.id.tvEtapa);
        tvNivel = findViewById(R.id.tvNivel);
        tvMonedas = findViewById(R.id.tvMonedas);
        findViewById(R.id.btnConfig).setOnClickListener(v ->
                startActivity(new Intent(this, ConfiguracionActivity.class)));
        navegacion.setOnItemSelectedListener(item -> {
            mostrar(indice(item.getItemId()));
            Sonidos.toque(this);
            return true;
        });
        CargadorPartida.asegurar(this, () -> {
            lista = true;
            if (getSupportFragmentManager().findFragmentByTag(TAGS[0]) == null) mostrar(0);
            for (Fragment f : getSupportFragmentManager().getFragments()) {
                if (f instanceof BaseFragment) ((BaseFragment) f).conectar();
            }
            Partida.actual().observar(this);
            onPartidaCambio();
            pedirPermisoNotificaciones();
            iniciarTick();
        });
    }

    @Override
    public View anclaSnackbar() {
        return navegacion;
    }

    private int indice(int id) {
        if (id == R.id.nav_juegos) return 1;
        if (id == R.id.nav_tienda) return 2;
        if (id == R.id.nav_misiones) return 3;
        if (id == R.id.nav_progreso) return 4;
        return 0;
    }

    private Fragment crear(int i) {
        switch (i) {
            case 1:
                return new JuegosFragment();
            case 2:
                return new TiendaFragment();
            case 3:
                return new MisionesFragment();
            case 4:
                return new ProgresoFragment();
            default:
                return new HogarFragment();
        }
    }

    /** Muestra una pestaña conservando las demás (la vista 3D no se recrea). */
    private void mostrar(int i) {
        FragmentManager fm = getSupportFragmentManager();
        FragmentTransaction t = fm.beginTransaction().setReorderingAllowed(true);
        for (int k = 0; k < TAGS.length; k++) {
            Fragment f = fm.findFragmentByTag(TAGS[k]);
            if (k == i) {
                if (f == null) t.add(R.id.contenedor, crear(k), TAGS[k]);
                else t.show(f);
            } else if (f != null) {
                t.hide(f);
            }
        }
        t.commitNow();
    }

    private void pedirPermisoNotificaciones() {
        if (Build.VERSION.SDK_INT >= 33 && Preferencias.notificaciones(this)
                && !Notificador.tienePermiso(this) && !Preferencias.permisoPedido(this)) {
            Preferencias.setPermisoPedido(this);
            pedirPermiso.launch(Manifest.permission.POST_NOTIFICATIONS);
        }
    }

    private void iniciarTick() {
        handler.removeCallbacks(tick);
        handler.post(tick);
    }

    @Override
    protected void onResume() {
        super.onResume();
        evolucionLanzada = false;
        Notificador.cancelarProgramadas(this);
        Partida p = Partida.actual();
        if (lista && p != null) {
            p.multiplicador = Preferencias.multiplicador(this);
            iniciarTick();
        } else if (lista) {
            // La partida se reinició desde Configuración.
            startActivity(new Intent(this, InicioActivity.class));
            finish();
        }
    }

    @Override
    protected void onPause() {
        handler.removeCallbacks(tick);
        Partida p = Partida.actual();
        if (p != null) {
            p.actualizar(System.currentTimeMillis());
            RepositorioJuego.get(this).guardar(p);
            Notificador.programar(this, p);
        }
        super.onPause();
    }

    @Override
    protected void onDestroy() {
        Partida p = Partida.actual();
        if (p != null) p.dejarDeObservar(this);
        super.onDestroy();
    }

    private void mostrarEventos(Partida p) {
        List<String> eventos = p.consumirEventos();
        if (eventos.isEmpty()) return;
        boolean nivel = false;
        for (String e : eventos) if (e.startsWith("⭐")) nivel = true;
        Ui.snack(this, String.join("\n", eventos), false);
        if (nivel) Sonidos.nivel(this);
        else Sonidos.premio(this);
        RepositorioJuego.get(this).guardar(p);
    }

    private void revisarEvolucion(Partida p) {
        if (!evolucionLanzada && Evolucion.puedeEvolucionar(p.personaje)) {
            evolucionLanzada = true;
            startActivity(new Intent(this, EvolucionActivity.class));
        }
    }

    @Override
    public void onPartidaCambio() {
        Partida p = Partida.actual();
        if (p == null) return;
        Personaje per = p.personaje;
        // Los eventos generados por acciones (p. ej. subir de nivel) se muestran al instante.
        mostrarEventos(p);
        tvNombre.setText(per.nombre);
        tvEtapa.setText(per.getEtapa().nombre + (per.esHumana(System.currentTimeMillis()) ? " · ♨️ humana" : "")
                + (p.multiplicador > 1 ? " · ⏩ ×" + p.multiplicador : ""));
        tvNivel.setText("Nv " + per.nivel);
        tvMonedas.setText("🪙 " + per.monedas);
    }
}
