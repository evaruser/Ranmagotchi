package com.example.ranmagotchi.datos;

import android.content.Context;
import android.os.Handler;
import android.os.Looper;

import com.example.ranmagotchi.modelo.Partida;
import com.example.ranmagotchi.modelo.Personaje;
import com.example.ranmagotchi.modelo.ProgresoMision;
import com.example.ranmagotchi.modelo.RecordMinijuego;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.function.Consumer;

/**
 * Guarda y recupera el estado persistente. Todas las consultas corren en un hilo
 * de fondo (un solo hilo => las escrituras quedan en orden) y los resultados se
 * entregan en el hilo principal.
 */
public class RepositorioJuego {
    private static RepositorioJuego instancia;

    private final JuegoDao dao;
    private final BaseDatos db;
    private final ExecutorService hilo = Executors.newSingleThreadExecutor();
    private final Handler principal = new Handler(Looper.getMainLooper());

    private RepositorioJuego(Context ctx) {
        db = BaseDatos.get(ctx);
        dao = db.dao();
    }

    public static synchronized RepositorioJuego get(Context ctx) {
        if (instancia == null) instancia = new RepositorioJuego(ctx.getApplicationContext());
        return instancia;
    }

    private void enPrincipal(Runnable r) {
        principal.post(r);
    }

    // ------------------------------------------------------------------ cuentas
    public void registrar(String nombre, String contrasena, Consumer<Usuario> ok, Consumer<String> error) {
        hilo.execute(() -> {
            if (dao.buscarUsuario(nombre) != null) {
                enPrincipal(() -> error.accept("Ese nombre de usuario ya existe."));
                return;
            }
            Usuario u = new Usuario();
            u.nombreUsuario = nombre;
            u.sal = Seguridad.nuevaSal();
            u.hashContrasena = Seguridad.hash(contrasena, u.sal);
            u.creadoEn = System.currentTimeMillis();
            try {
                u.id = dao.insertarUsuario(u);
                enPrincipal(() -> ok.accept(u));
            } catch (Exception e) {
                enPrincipal(() -> error.accept("No se pudo crear la cuenta."));
            }
        });
    }

    public void iniciarSesion(String nombre, String contrasena, Consumer<Usuario> ok, Consumer<String> error) {
        hilo.execute(() -> {
            Usuario u = dao.buscarUsuario(nombre);
            if (u == null || !Seguridad.hash(contrasena, u.sal).equals(u.hashContrasena)) {
                enPrincipal(() -> error.accept("Usuario o contraseña incorrectos."));
            } else {
                enPrincipal(() -> ok.accept(u));
            }
        });
    }

    // ------------------------------------------------------------------ partida
    /** Carga la partida del usuario (o null si no tiene). */
    public void cargar(long usuarioId, Consumer<Partida> listo) {
        hilo.execute(() -> {
            Personaje p = dao.personajeDe(usuarioId);
            if (p == null) {
                enPrincipal(() -> listo.accept(null));
                return;
            }
            Partida partida = new Partida(p);
            for (ArticuloInventario a : dao.inventario(p.id)) partida.inventario.establecer(a.articuloId, a.cantidad);
            for (DecoracionEquipada d : dao.decoracion(p.id)) partida.decoracion.put(d.ranura, d.articuloId);
            for (ProgresoMision m : dao.misiones(p.id)) partida.misiones.put(m.misionId, m);
            for (RecordMinijuego r : dao.records(p.id)) partida.records.put(r.juegoId, r);
            enPrincipal(() -> listo.accept(partida));
        });
    }

    public boolean tienePartidaSync(long usuarioId) {
        return dao.personajeDe(usuarioId) != null;
    }

    public void tienePartida(long usuarioId, Consumer<Boolean> listo) {
        hilo.execute(() -> {
            boolean tiene = dao.personajeDe(usuarioId) != null;
            enPrincipal(() -> listo.accept(tiene));
        });
    }

    /** Inserta una partida nueva (borrando la anterior del usuario, si existía). */
    public void crear(Partida partida, Runnable listo) {
        Personaje p = partida.personaje;
        hilo.execute(() -> {
            db.runInTransaction(() -> {
                Personaje viejo = dao.personajeDe(p.usuarioId);
                if (viejo != null) borrarTodo(viejo.id);
                p.id = dao.guardarPersonaje(p);
            });
            enPrincipal(() -> {
                for (ProgresoMision m : partida.misiones.values()) m.personajeId = p.id;
                for (RecordMinijuego r : partida.records.values()) r.personajeId = p.id;
                guardar(partida);
                listo.run();
            });
        });
    }

    /** Guarda todo el estado. Las listas se arman en el hilo principal (instantánea). */
    public void guardar(Partida partida) {
        Personaje p = partida.personaje;
        long pid = p.id;
        if (pid == 0) return;
        List<ArticuloInventario> inv = new ArrayList<>();
        for (Map.Entry<String, Integer> e : partida.inventario.todo().entrySet()) {
            inv.add(new ArticuloInventario(pid, e.getKey(), e.getValue()));
        }
        List<DecoracionEquipada> deco = new ArrayList<>();
        for (Map.Entry<String, String> e : partida.decoracion.entrySet()) {
            deco.add(new DecoracionEquipada(pid, e.getKey(), e.getValue()));
        }
        List<ProgresoMision> mis = new ArrayList<>();
        for (ProgresoMision m : partida.misiones.values()) {
            ProgresoMision c = new ProgresoMision();
            c.personajeId = pid;
            c.misionId = m.misionId;
            c.progreso = m.progreso;
            c.completada = m.completada;
            c.reclamada = m.reclamada;
            c.periodo = m.periodo;
            mis.add(c);
        }
        List<RecordMinijuego> rec = new ArrayList<>();
        for (RecordMinijuego r : partida.records.values()) {
            RecordMinijuego c = new RecordMinijuego();
            c.personajeId = pid;
            c.juegoId = r.juegoId;
            c.mejorPuntaje = r.mejorPuntaje;
            c.victorias = r.victorias;
            c.partidas = r.partidas;
            rec.add(c);
        }
        Personaje copia = copiar(p);
        hilo.execute(() -> db.runInTransaction(() -> {
            // Si la partida fue borrada (reinicio), no se vuelve a escribir.
            Personaje enDb = dao.personajeDe(copia.usuarioId);
            if (enDb == null || enDb.id != pid) return;
            dao.guardarPersonaje(copia);
            dao.borrarInventario(pid);
            dao.guardarInventario(inv);
            dao.borrarDecoracion(pid);
            dao.guardarDecoracion(deco);
            dao.guardarMisiones(mis);
            dao.guardarRecords(rec);
        }));
    }

    /** Reinicio: borra la partida del usuario. */
    public void borrar(long personajeId, Runnable listo) {
        hilo.execute(() -> {
            db.runInTransaction(() -> borrarTodo(personajeId));
            enPrincipal(listo);
        });
    }

    private void borrarTodo(long pid) {
        dao.borrarInventario(pid);
        dao.borrarDecoracion(pid);
        dao.borrarMisiones(pid);
        dao.borrarRecords(pid);
        dao.borrarPersonaje(pid);
    }

    /** Copia de los campos del personaje para escribir sin carreras con el hilo principal. */
    private static Personaje copiar(Personaje o) {
        Personaje c = new Personaje();
        c.id = o.id;
        c.usuarioId = o.usuarioId;
        c.nombre = o.nombre;
        c.temperamento = o.temperamento;
        c.etapa = o.etapa;
        c.necesidades.alimentacion = o.necesidades.alimentacion;
        c.necesidades.felicidad = o.necesidades.felicidad;
        c.necesidades.energia = o.necesidades.energia;
        c.necesidades.higiene = o.necesidades.higiene;
        c.necesidades.salud = o.necesidades.salud;
        c.ultimaActualizacion = o.ultimaActualizacion;
        c.monedas = o.monedas;
        c.xp = o.xp;
        c.nivel = o.nivel;
        c.dormida = o.dormida;
        c.dormidaHasta = o.dormidaHasta;
        c.formaHumanaHasta = o.formaHumanaHasta;
        c.repartoHasta = o.repartoHasta;
        c.ultimoJugar = o.ultimoJugar;
        c.ultimoEntrenar = o.ultimoEntrenar;
        c.ultimoBano = o.ultimoBano;
        c.vecesAlimentar = o.vecesAlimentar;
        c.vecesJugar = o.vecesJugar;
        c.vecesBanar = o.vecesBanar;
        c.vecesCurar = o.vecesCurar;
        c.vecesEntrenar = o.vecesEntrenar;
        c.vecesRepartos = o.vecesRepartos;
        c.minijuegosJugados = o.minijuegosJugados;
        c.minijuegosGanados = o.minijuegosGanados;
        c.decoracionesCompradas = o.decoracionesCompradas;
        c.sumaBienestar = o.sumaBienestar;
        c.horasRegistradas = o.horasRegistradas;
        c.creadoEn = o.creadoEn;
        c.evolucionadoEn = o.evolucionadoEn;
        return c;
    }
}
