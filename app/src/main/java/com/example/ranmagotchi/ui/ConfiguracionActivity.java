package com.example.ranmagotchi.ui;

import android.Manifest;
import android.content.Intent;
import android.os.Build;
import android.os.Bundle;
import android.widget.CheckBox;
import android.widget.LinearLayout;
import android.widget.RadioGroup;
import android.widget.TextView;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AlertDialog;

import com.example.ranmagotchi.R;
import com.example.ranmagotchi.datos.Preferencias;
import com.example.ranmagotchi.datos.RepositorioJuego;
import com.example.ranmagotchi.modelo.Partida;
import com.example.ranmagotchi.util.Notificador;
import com.example.ranmagotchi.util.Sonidos;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.materialswitch.MaterialSwitch;

/** Sonido, alertas, velocidad del tiempo, reinicio con confirmación y cierre de sesión. */
public class ConfiguracionActivity extends BaseActivity {
    private MaterialSwitch swNotif;
    private boolean reiniciarPrincipal = false;

    @Override
    public void finish() {
        if (reiniciarPrincipal && Partida.actual() != null) {
            // Recrea la pantalla principal para crear o quitar el visor 3D.
            startActivity(new Intent(this, MainActivity.class)
                    .addFlags(Intent.FLAG_ACTIVITY_CLEAR_TASK | Intent.FLAG_ACTIVITY_NEW_TASK));
        }
        super.finish();
    }

    private final ActivityResultLauncher<String> pedirPermiso =
            registerForActivityResult(new ActivityResultContracts.RequestPermission(), ok -> {
                if (!ok) {
                    swNotif.setChecked(false);
                    Ui.snack(this, "Permiso de notificaciones denegado. Puedes activarlo en Ajustes de Android.", true);
                }
            });

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_configuracion);
        titulo("Configuración");

        MaterialSwitch swSonido = findViewById(R.id.swSonido);
        swSonido.setChecked(Preferencias.sonido(this));
        swSonido.setOnCheckedChangeListener((b, v) -> {
            Preferencias.setSonido(this, v);
            Sonidos.toque(this);
        });

        swNotif = findViewById(R.id.swNotificaciones);
        swNotif.setChecked(Preferencias.notificaciones(this));
        swNotif.setOnCheckedChangeListener((b, v) -> {
            Preferencias.setNotificaciones(this, v);
            if (v && Build.VERSION.SDK_INT >= 33 && !Notificador.tienePermiso(this)) {
                pedirPermiso.launch(Manifest.permission.POST_NOTIFICATIONS);
            }
        });

        MaterialSwitch sw3d = findViewById(R.id.sw3d);
        sw3d.setChecked(Preferencias.modelo3d(this));
        findViewById(R.id.tvAviso3d).setVisibility(Preferencias.aviso3d(this) ? android.view.View.VISIBLE
                : android.view.View.GONE);
        sw3d.setOnCheckedChangeListener((b, v) -> {
            Preferencias.setModelo3d(this, v);
            findViewById(R.id.tvAviso3d).setVisibility(android.view.View.GONE);
            Ui.snack(this, "Se aplicará al volver a la pantalla principal.", false);
            reiniciarPrincipal = true;
        });

        RadioGroup vel = findViewById(R.id.grupoVelocidad);
        vel.check(Preferencias.multiplicador(this) > 1 ? R.id.velDemo : R.id.velReal);
        vel.setOnCheckedChangeListener((g, id) -> {
            Partida p = Partida.actual();
            if (p != null) p.actualizar(System.currentTimeMillis()); // cierra el tramo con la velocidad anterior
            int m = id == R.id.velDemo ? 60 : 1;
            Preferencias.setMultiplicador(this, m);
            if (p != null) {
                p.multiplicador = m;
                RepositorioJuego.get(this).guardar(p);
            }
            Ui.snack(this, m > 1 ? "Modo demostración: el tiempo corre 60 veces más rápido." : "Tiempo real activado.", false);
        });

        ((TextView) findViewById(R.id.tvReglas)).setText(
                "Por cada hora de juego:\n"
                        + "🍗 Alimentación −5 (dormida −2.5)\n"
                        + "🫧 Higiene −3 (dormida −1.5)\n"
                        + "⚡ Energía −4 despierta | +25 dormida\n"
                        + "😊 Felicidad −3 (−8% por decoración)\n"
                        + "   −3 extra si alimentación o higiene < 30\n"
                        + "❤️ Salud −4 si alimentación < 20, −3 si higiene < 20,\n"
                        + "   −2 si energía < 10, −2 si felicidad < 15;\n"
                        + "   +1.5 si no hay carencias y promedio ≥ 60\n"
                        + "Neko-Hanten: todo baja 25% más lento.\n"
                        + "Al reabrir la app se aplica el tiempo transcurrido.");

        findViewById(R.id.btnReiniciar).setOnClickListener(v -> confirmarReinicio());
        findViewById(R.id.btnCerrarSesion).setOnClickListener(v -> {
            Partida p = Partida.actual();
            if (p != null) RepositorioJuego.get(this).guardar(p);
            Partida.establecer(null);
            Notificador.cancelarProgramadas(this);
            Preferencias.cerrarSesion(this);
            startActivity(new Intent(this, LoginActivity.class)
                    .addFlags(Intent.FLAG_ACTIVITY_CLEAR_TASK | Intent.FLAG_ACTIVITY_NEW_TASK));
            finish();
        });
        ((TextView) findViewById(R.id.tvAcerca)).setText("Usuario: " + Preferencias.nombreUsuario(this)
                + "\nRanmagotchi · RetroPet 90 · Programación Móvil I\nModelo 3D: Shampoo (gata) — Ranma ½ © Rumiko Takahashi. Proyecto escolar sin fines de lucro.");
    }

    /** Doble confirmación para evitar reinicios accidentales. */
    private void confirmarReinicio() {
        Partida p = Partida.actual();
        if (p == null) return;
        CheckBox seguro = new CheckBox(this);
        seguro.setText("Entiendo que se borrará a " + p.personaje.nombre + " y todo su progreso.");
        LinearLayout caja = new LinearLayout(this);
        caja.setPadding(60, 20, 60, 0);
        caja.addView(seguro);
        AlertDialog d = new MaterialAlertDialogBuilder(this)
                .setTitle("¿Reiniciar la partida?")
                .setMessage("Esta acción no se puede deshacer.")
                .setView(caja)
                .setNegativeButton("Cancelar", null)
                .setPositiveButton("Borrar todo", (dlg, w) -> {
                    long id = p.personaje.id;
                    Partida.establecer(null);
                    Notificador.cancelarProgramadas(this);
                    RepositorioJuego.get(this).borrar(id, () -> {
                        startActivity(new Intent(this, InicioActivity.class)
                                .addFlags(Intent.FLAG_ACTIVITY_CLEAR_TASK | Intent.FLAG_ACTIVITY_NEW_TASK));
                        finish();
                    });
                })
                .show();
        d.getButton(AlertDialog.BUTTON_POSITIVE).setEnabled(false);
        seguro.setOnCheckedChangeListener((b, v) -> d.getButton(AlertDialog.BUTTON_POSITIVE).setEnabled(v));
    }
}
