package com.example.ranmagotchi.vista3d;

import android.content.Context;
import android.opengl.Matrix;
import android.util.AttributeSet;
import android.util.Log;
import android.view.Choreographer;
import android.view.MotionEvent;
import android.view.Surface;
import android.view.TextureView;

import com.example.ranmagotchi.datos.Preferencias;
import com.example.ranmagotchi.modelo.Etapa;
import com.example.ranmagotchi.modelo.EstadoAnimo;
import com.example.ranmagotchi.modelo.Reaccion;
import com.google.android.filament.Box;
import com.google.android.filament.Camera;
import com.google.android.filament.Colors;
import com.google.android.filament.Engine;
import com.google.android.filament.EntityManager;
import com.google.android.filament.MaterialInstance;
import com.google.android.filament.RenderableManager;
import com.google.android.filament.Renderer;
import com.google.android.filament.Scene;
import com.google.android.filament.SwapChain;
import com.google.android.filament.TransformManager;
import com.google.android.filament.View;
import com.google.android.filament.Viewport;
import com.google.android.filament.android.UiHelper;
import com.google.android.filament.gltfio.Animator;
import com.google.android.filament.gltfio.AssetLoader;
import com.google.android.filament.gltfio.FilamentAsset;
import com.google.android.filament.gltfio.Gltfio;
import com.google.android.filament.gltfio.ResourceLoader;
import com.google.android.filament.gltfio.UbershaderProvider;

import java.io.InputStream;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.util.HashMap;
import java.util.Map;
import java.util.Random;

/**
 * Muestra el modelo 3D de Shampoo (assets/models/shampoo.glb, exportado desde Blender)
 * con fondo transparente usando Filament. El modelo no trae esqueleto, así que las
 * animaciones (respirar, saltar, girar, temblar...) se calculan aquí por código según
 * el estado de ánimo, la etapa de evolución y las reacciones a las acciones.
 */
public class Mascota3DView extends TextureView implements Choreographer.FrameCallback {
    private static final String TAG = "Mascota3D";
    private static boolean nativoListo = false;
    /** true cuando este dispositivo ya dibujó el 3D sin problemas en este proceso. */
    private static boolean verificado = false;
    private long inicioPrueba = 0;

    private Engine engine;
    private Renderer renderer;
    private Scene scene;
    private View view;
    private Camera camera;
    private int camaraEntidad;
    private SwapChain swapChain;
    private UiHelper uiHelper;
    private AssetLoader assetLoader;
    private ResourceLoader resourceLoader;
    private UbershaderProvider materiales;
    private FilamentAsset asset;
    /** Color base original de cada material (los accesorios no tienen textura). */
    private final Map<MaterialInstance, float[]> instancias = new HashMap<>();
    private static final Map<String, float[]> COLORES = new HashMap<>();

    static {
        // Mismos colores que tools/build_model.py (lineales)
        COLORES.put("AccGold", new float[]{0.95f, 0.72f, 0.15f});
        COLORES.put("AccRed", new float[]{0.80f, 0.10f, 0.12f});
        COLORES.put("AccWood", new float[]{0.45f, 0.25f, 0.10f});
        COLORES.put("AccWhite", new float[]{0.97f, 0.97f, 0.95f});
        COLORES.put("Outline", new float[]{0.08f, 0.04f, 0.05f});
    }

    private float[] centro = {0, 0, 0};
    private float escalaBase = 1f;
    private boolean corriendo = false;
    private long inicioNanos = 0;

    // Estado visual
    private EstadoAnimo estado = EstadoAnimo.NORMAL;
    private Etapa etapa = Etapa.CRIA;
    private boolean humana = false;
    private boolean oculta = false;
    private Reaccion reaccion = Reaccion.NINGUNA;
    private float inicioReaccion = 0;
    private float yawUsuario = 0;
    private float ultimoX;
    private float[] tinteActual = {-1, -1, -1};
    private OnToqueListener onToque;

    // Esqueleto y animaciones del GLB (rig creado en tools/build_model.py)
    private Animator animator;
    private int animReposo = -1, animCaminar = -1, animParpadear = -1, animMirar = -1;
    private float durReposo = 2, durCaminar = 1, durParpadear = 0.33f, durMirar = 3;
    private float tReposo = 0, tCaminar = 0, pesoCaminar = 0;
    // Paseo por la habitación
    private boolean paseoPermitido = true;
    private float posX = 0, destinoX = 0, yawActual = 200f;
    private boolean caminando = false;
    private float proximoPaseo = 0f;
    private static final float LIMITE_PASEO = 0.55f;
    /** Segundos sin que el usuario toque la pantalla antes de que la mascota se ponga a deambular. */
    public static final float ESPERA_INACTIVIDAD = 15f;
    private float ultimaInteraccion = 0f;
    // Ojos
    private float proximoParpadeo = 1.5f, inicioParpadeo = -10f;
    private boolean dobleParpadeo = false;
    private float proximoMirar = 4f, inicioMirar = -10f;
    private float ultimoT = 0;
    private final Random azar = new Random();

    public interface OnToqueListener {
        void onToque();
    }

    public Mascota3DView(Context context) {
        this(context, null);
    }

    public Mascota3DView(Context context, AttributeSet attrs) {
        super(context, attrs);
        setOpaque(false);
        if (isInEditMode() || !Preferencias.modelo3d(context)) return;
        try {
            iniciar();
        } catch (Throwable t) {
            Log.e(TAG, "No se pudo iniciar Filament", t);
            engine = null;
        }
    }

    private static synchronized void cargarNativo() {
        if (!nativoListo) {
            Gltfio.init();
            nativoListo = true;
        }
    }

    private void iniciar() throws Exception {
        cargarNativo();
        engine = Engine.create();
        renderer = engine.createRenderer();
        scene = engine.createScene();
        view = engine.createView();
        camaraEntidad = EntityManager.get().create();
        camera = engine.createCamera(camaraEntidad);
        view.setScene(scene);
        view.setCamera(camera);
        view.setBlendMode(View.BlendMode.TRANSLUCENT);
        view.setPostProcessingEnabled(false);

        Renderer.ClearOptions clear = new Renderer.ClearOptions();
        clear.clear = true;
        clear.setClearColor(0, 0, 0, 0);
        renderer.setClearOptions(clear);

        uiHelper = new UiHelper(UiHelper.ContextErrorPolicy.DONT_CHECK);
        uiHelper.setOpaque(false);
        uiHelper.setRenderCallback(new UiHelper.RendererCallback() {
            @Override
            public void onNativeWindowChanged(Surface surface) {
                if (swapChain != null) engine.destroySwapChain(swapChain);
                swapChain = engine.createSwapChain(surface, uiHelper.getSwapChainFlags());
            }

            @Override
            public void onDetachedFromSurface() {
                if (swapChain != null) {
                    engine.destroySwapChain(swapChain);
                    engine.flushAndWait();
                    swapChain = null;
                }
            }

            @Override
            public void onResized(int width, int height) {
                view.setViewport(new Viewport(0, 0, width, height));
                double aspecto = (double) width / Math.max(1, height);
                camera.setProjection(30.0, aspecto, 0.1, 50.0, Camera.Fov.VERTICAL);
            }
        });
        uiHelper.attachTo(this);

        materiales = new UbershaderProvider(engine);
        assetLoader = new AssetLoader(engine, materiales, EntityManager.get());
        resourceLoader = new ResourceLoader(engine);
        cargarModelo();
        camera.lookAt(0, 0.15, 4.4, 0, -0.05, 0, 0, 1, 0);
    }

    private void cargarModelo() throws Exception {
        byte[] datos;
        try (InputStream in = getContext().getAssets().open("models/shampoo.glb")) {
            datos = new byte[in.available()];
            int leidos = 0;
            while (leidos < datos.length) {
                int n = in.read(datos, leidos, datos.length - leidos);
                if (n < 0) break;
                leidos += n;
            }
        }
        ByteBuffer buffer = ByteBuffer.allocateDirect(datos.length).order(ByteOrder.nativeOrder());
        buffer.put(datos);
        buffer.rewind();
        asset = assetLoader.createAsset(buffer);
        if (asset == null) throw new IllegalStateException("GLB inválido");
        resourceLoader.loadResources(asset);
        asset.releaseSourceData();
        scene.addEntities(asset.getEntities());

        Box caja = asset.getBoundingBox();
        float[] c = caja.getCenter();
        float[] m = caja.getHalfExtent();
        centro = c;
        escalaBase = 1f / Math.max(m[0], Math.max(m[1], m[2]));

        RenderableManager rm = engine.getRenderableManager();
        for (int e : asset.getRenderableEntities()) {
            int ri = rm.getInstance(e);
            for (int p = 0; p < rm.getPrimitiveCount(ri); p++) {
                MaterialInstance mi = rm.getMaterialInstanceAt(ri, p);
                if (mi == null || instancias.containsKey(mi)) continue;
                float[] base = null;
                try {
                    String nombre = mi.getName();
                    for (Map.Entry<String, float[]> c2 : COLORES.entrySet()) {
                        if (nombre != null && nombre.startsWith(c2.getKey())) base = c2.getValue();
                    }
                } catch (Throwable ignored) {
                }
                instancias.put(mi, base != null ? base : new float[]{1, 1, 1});
            }
        }
        aplicarAccesorios();

        animator = asset.getInstance().getAnimator();
        for (int i = 0; i < animator.getAnimationCount(); i++) {
            String n = animator.getAnimationName(i);
            float d = Math.max(0.05f, animator.getAnimationDuration(i));
            if ("Reposo".equals(n)) { animReposo = i; durReposo = d; }
            else if ("Caminar".equals(n)) { animCaminar = i; durCaminar = d; }
            else if ("Parpadear".equals(n)) { animParpadear = i; durParpadear = d; }
            else if ("Mirar".equals(n)) { animMirar = i; durMirar = d; }
        }
        Log.i(TAG, "Animaciones: " + animator.getAnimationCount());
    }

    // ------------------------------------------------------------------ API pública
    /**
     * El usuario tocó la pantalla: la mascota deja de deambular, se gira hacia él y
     * vuelve a esperar {@link #ESPERA_INACTIVIDAD} segundos antes de pasear otra vez.
     */
    public void registrarInteraccion() {
        ultimaInteraccion = inicioNanos == 0 ? 0f : tiempo();
        if (caminando) {
            caminando = false;
            destinoX = posX;
        }
        proximoPaseo = 0f;
    }

    /** true mientras deambula por aburrimiento (se usa para el mensaje del globo). */
    public boolean estaDeambulando() {
        return caminando || (velocidadPaseo() > 0 && inicioNanos != 0
                && tiempo() - ultimaInteraccion > ESPERA_INACTIVIDAD);
    }

    /** Permite o impide que la mascota camine sola por la habitación. */
    public void setPaseo(boolean permitido) {
        paseoPermitido = permitido;
        if (!permitido) {
            caminando = false;
            destinoX = posX;
        }
    }

    public boolean disponible() {
        return engine != null && asset != null;
    }

    public void setEstado(EstadoAnimo estado) {
        this.estado = estado;
    }

    public void setEtapa(Etapa etapa) {
        if (this.etapa != etapa) {
            this.etapa = etapa;
            aplicarAccesorios();
        }
    }

    public void setHumana(boolean humana) {
        this.humana = humana;
    }

    public void setOculta(boolean oculta) {
        this.oculta = oculta;
    }

    public void reaccionar(Reaccion r) {
        if (r == null || r == Reaccion.NINGUNA) return;
        reaccion = r;
        inicioReaccion = tiempo();
    }

    public void setOnToqueListener(OnToqueListener l) {
        onToque = l;
    }

    /** Muestra sólo los accesorios de la etapa actual (bonbori o gorro de chef). */
    private void aplicarAccesorios() {
        if (asset == null) return;
        RenderableManager rm = engine.getRenderableManager();
        mostrar(rm, "Acc_Warrior", etapa == Etapa.GUERRERA);
        mostrar(rm, "Acc_Chef", etapa == Etapa.NEKO_HANTEN);
    }

    private void mostrar(RenderableManager rm, String prefijo, boolean visible) {
        for (int e : asset.getEntitiesByPrefix(prefijo)) {
            if (rm.hasComponent(e)) rm.setLayerMask(rm.getInstance(e), 0xFF, visible ? 0x01 : 0x00);
        }
    }

    private void ocultarTodo(boolean ocultar) {
        RenderableManager rm = engine.getRenderableManager();
        for (int e : asset.getRenderableEntities()) {
            if (rm.hasComponent(e)) rm.setLayerMask(rm.getInstance(e), 0xFF, ocultar ? 0x00 : 0x01);
        }
        if (!ocultar) aplicarAccesorios();
    }

    // ------------------------------------------------------------------ ciclo de vida
    public void reanudar() {
        if (!disponible() || corriendo) return;
        corriendo = true;
        Choreographer.getInstance().postFrameCallback(this);
    }

    public void pausar() {
        corriendo = false;
        Choreographer.getInstance().removeFrameCallback(this);
    }

    @Override
    protected void onAttachedToWindow() {
        super.onAttachedToWindow();
        reanudar();
    }

    @Override
    protected void onDetachedFromWindow() {
        pausar();
        liberar();
        super.onDetachedFromWindow();
    }

    private void liberar() {
        if (engine == null) return;
        if (!verificado && inicioPrueba != 0) Preferencias.marcarPrueba3d(getContext(), false);
        uiHelper.detach();
        if (asset != null) {
            scene.removeEntities(asset.getEntities());
            assetLoader.destroyAsset(asset);
            asset = null;
        }
        resourceLoader.destroy();
        assetLoader.destroy();
        materiales.destroyMaterials();
        materiales.destroy();
        if (swapChain != null) engine.destroySwapChain(swapChain);
        engine.destroyRenderer(renderer);
        engine.destroyView(view);
        engine.destroyScene(scene);
        engine.destroyCameraComponent(camaraEntidad);
        EntityManager.get().destroy(camaraEntidad);
        engine.destroy();
        engine = null;
    }

    // ------------------------------------------------------------------ interacción
    @Override
    public boolean onTouchEvent(MotionEvent ev) {
        switch (ev.getActionMasked()) {
            case MotionEvent.ACTION_DOWN:
                ultimoX = ev.getX();
                getParent().requestDisallowInterceptTouchEvent(true);
                return true;
            case MotionEvent.ACTION_MOVE:
                yawUsuario += (ev.getX() - ultimoX) * 0.6f;
                ultimoX = ev.getX();
                return true;
            case MotionEvent.ACTION_UP:
                if (Math.abs(ev.getX() - ultimoX) < 8 && ev.getEventTime() - ev.getDownTime() < 250) {
                    reaccionar(Reaccion.SALTO);
                    if (onToque != null) onToque.onToque();
                    performClick();
                }
                getParent().requestDisallowInterceptTouchEvent(false);
                return true;
            default:
                return super.onTouchEvent(ev);
        }
    }

    @Override
    public boolean performClick() {
        return super.performClick();
    }

    // ------------------------------------------------------------------ animación procedimental
    private float tiempo() {
        return (System.nanoTime() - inicioNanos) / 1e9f;
    }

    @Override
    public void doFrame(long frameTimeNanos) {
        if (!corriendo || engine == null) return;
        Choreographer.getInstance().postFrameCallback(this);
        if (inicioNanos == 0) inicioNanos = System.nanoTime();
        actualizarTransformacion(tiempo());
        if (uiHelper.isReadyToRender() && swapChain != null && renderer.beginFrame(swapChain, frameTimeNanos)) {
            if (!verificado && inicioPrueba == 0) {
                inicioPrueba = System.nanoTime();
                Preferencias.marcarPrueba3d(getContext(), true);
            }
            renderer.render(view);
            renderer.endFrame();
            if (!verificado && System.nanoTime() - inicioPrueba > 4_000_000_000L) {
                verificado = true;
                Preferencias.marcarPrueba3d(getContext(), false);
            }
        }
    }

    /** Estados en los que la mascota pasea sola, y su velocidad (unidades/s). */
    private float velocidadPaseo() {
        if (!paseoPermitido || oculta) return 0;
        switch (estado) {
            case FELIZ: return 0.55f;
            case NORMAL: return 0.4f;
            case HAMBRIENTA: case SUCIA: return 0.3f;
            case TRISTE: return 0.22f;
            default: return 0; // dormida, enferma, cansada, repartiendo: no camina
        }
    }

    /** Decide a dónde caminar y avanza la posición. */
    private void actualizarPaseo(float t, float dt) {
        float v = velocidadPaseo();
        if (v <= 0) {
            caminando = false;
        } else if (!caminando && t - ultimaInteraccion > ESPERA_INACTIVIDAD
                && t > proximoPaseo && reaccion == Reaccion.NINGUNA) {
            // El usuario no ha interactuado en un rato: se aburre y deambula por la habitación.
            float nuevo;
            do {
                nuevo = (azar.nextFloat() * 2 - 1) * LIMITE_PASEO;
            } while (Math.abs(nuevo - posX) < 0.3f);
            destinoX = nuevo;
            caminando = true;
        }
        if (caminando) {
            float dir = Math.signum(destinoX - posX);
            posX += dir * v * dt;
            if (Math.signum(destinoX - posX) != dir) {
                posX = destinoX;
                caminando = false;
                proximoPaseo = t + 2f + azar.nextFloat() * 4f; // pausa entre paseos
            }
        }
        // Gira hacia donde camina (3/4 hacia la cámara); quieta mira al frente.
        float objetivo = caminando ? (destinoX > posX ? 250f : 110f) : 200f;
        yawActual += (objetivo - yawActual) * Math.min(1f, dt * 5f);
        pesoCaminar += ((caminando ? 1f : 0f) - pesoCaminar) * Math.min(1f, dt * 6f);
        if (caminando) tCaminar = (tCaminar + dt * (0.6f + v * 1.6f)) % durCaminar;
        tReposo = (tReposo + dt) % durReposo;
    }

    /** Aplica las animaciones del esqueleto: cuerpo (reposo/caminar) + ojos (parpadear/mirar). */
    private void animarEsqueleto(float t) {
        if (animator == null || animReposo < 0) return;
        if (animCaminar >= 0 && pesoCaminar > 0.01f) {
            animator.applyAnimation(animCaminar, tCaminar);
            animator.applyCrossFade(animReposo, tReposo, pesoCaminar);
        } else {
            animator.applyAnimation(animReposo, tReposo);
        }
        if (animParpadear >= 0) {
            float tp;
            if (estado == EstadoAnimo.DORMIDA) {
                tp = durParpadear * 0.47f;                 // ojos cerrados
            } else if (estado == EstadoAnimo.CANSADA || estado == EstadoAnimo.ENFERMA) {
                tp = durParpadear * 0.22f;                 // ojos entrecerrados
                if (t - inicioParpadeo < durParpadear) tp = Math.max(tp, t - inicioParpadeo);
            } else {
                if (t > proximoParpadeo) {
                    inicioParpadeo = t;
                    if (dobleParpadeo || azar.nextFloat() > 0.2f) {
                        dobleParpadeo = false;
                        proximoParpadeo = t + 2f + azar.nextFloat() * 3.5f;
                    } else {
                        dobleParpadeo = true;               // a veces parpadea dos veces seguidas
                        proximoParpadeo = t + durParpadear + 0.12f;
                    }
                }
                float d = t - inicioParpadeo;
                tp = d < durParpadear ? d : 0f;
            }
            if (estado != EstadoAnimo.DORMIDA && (estado == EstadoAnimo.CANSADA || estado == EstadoAnimo.ENFERMA)
                    && t > proximoParpadeo) {
                inicioParpadeo = t;
                proximoParpadeo = t + 3f + azar.nextFloat() * 3f;
            }
            animator.applyAnimation(animParpadear, tp);
        }
        if (animMirar >= 0) {
            float tm = 0f;
            if (!caminando && estado != EstadoAnimo.DORMIDA) {
                if (t > proximoMirar) {
                    inicioMirar = t;
                    proximoMirar = t + durMirar + 4f + azar.nextFloat() * 6f;
                }
                float d = t - inicioMirar;
                if (d < durMirar) tm = d;
            }
            animator.applyAnimation(animMirar, tm);
        }
        animator.updateBoneMatrices();
    }

    private void actualizarTransformacion(float t) {
        if (asset == null) return;
        ocultarSiCambia();
        float dt = Math.max(0f, Math.min(0.1f, t - ultimoT));
        ultimoT = t;
        actualizarPaseo(t, dt);
        animarEsqueleto(t);
        float y = -0.12f, yaw = yawActual + yawUsuario, pitch = 0, roll = 0;
        float sx = 1, sy = 1, sz = 1, x = posX;
        float balanceo = caminando ? 0f : 1f; // el balanceo de estado sólo cuando está quieta
        float tam = etapa == Etapa.CRIA ? 0.82f : 1.0f;
        if (humana) tam *= 1.08f;
        float[] tinte = {1, 1, 1};

        switch (estado) {
            case FELIZ:
                y += balanceo * Math.abs((float) Math.sin(t * 4)) * 0.12f;
                yaw += balanceo * (float) Math.sin(t * 2) * 18;
                break;
            case TRISTE:
                pitch = 10;
                sy = 0.95f;
                yaw += balanceo * (float) Math.sin(t * 0.6) * 5;
                tinte = new float[]{0.80f, 0.86f, 1.0f};
                break;
            case ENFERMA:
                x = (float) Math.sin(t * 40) * 0.01f;
                sy = 0.96f;
                tinte = new float[]{0.80f, 1.0f, 0.75f};
                break;
            case DORMIDA:
                y -= 0.12f;
                sy = 0.88f + (float) Math.sin(t * 1.2) * 0.02f;
                pitch = 14;
                tinte = new float[]{0.62f, 0.66f, 0.9f};
                break;
            case HAMBRIENTA:
                roll = (float) Math.sin(t * 1.5) * 4;
                sy = 0.97f;
                break;
            case SUCIA:
                tinte = new float[]{0.82f, 0.72f, 0.6f};
                yaw += balanceo * (float) Math.sin(t * 0.9) * 8;
                break;
            case CANSADA:
                sy = 0.95f + (float) Math.sin(t * 0.8) * 0.015f;
                pitch = 8;
                break;
            default:
                sy = 1 + (float) Math.sin(t * 2.2) * 0.02f;
                yaw += balanceo * (float) Math.sin(t * 0.7) * 12;
        }
        if (caminando) y += Math.abs((float) Math.sin(tCaminar / durCaminar * Math.PI * 2)) * 0.025f;
        if (humana) tinte = new float[]{1.0f, 0.88f, 0.95f};
        if (etapa == Etapa.GUERRERA) tinte = mezclar(tinte, new float[]{1.0f, 0.86f, 0.86f});
        if (etapa == Etapa.NEKO_HANTEN) tinte = mezclar(tinte, new float[]{1.0f, 0.97f, 0.85f});

        // Reacción a una acción (dura ~1 s; la evolución 3 s)
        float r = t - inicioReaccion;
        float dur = reaccion == Reaccion.EVOLUCION ? 3.2f : 1.0f;
        if (reaccion != Reaccion.NINGUNA && r < dur) {
            float k = r / dur;
            switch (reaccion) {
                case SALTO:
                    y += (float) Math.sin(k * Math.PI) * 0.35f;
                    sy *= 1 + (float) Math.sin(k * Math.PI * 2) * 0.06f;
                    break;
                case GIRO:
                    yaw += k * 360;
                    y += (float) Math.sin(k * Math.PI) * 0.15f;
                    break;
                case SACUDIR:
                    x += (float) Math.sin(k * Math.PI * 10) * 0.06f * (1 - k);
                    break;
                case ASENTIR:
                    pitch += (float) Math.sin(k * Math.PI * 4) * 12 * (1 - k);
                    break;
                case NEGAR:
                    yaw += (float) Math.sin(k * Math.PI * 4) * 20 * (1 - k);
                    break;
                case EVOLUCION:
                    yaw += k * k * 1440;
                    float pulso = 1 + (float) Math.sin(k * Math.PI * 6) * 0.08f;
                    sx *= pulso;
                    sy *= pulso;
                    sz *= pulso;
                    y += (float) Math.sin(k * Math.PI) * 0.3f;
                    tinte = new float[]{1.12f, 1.1f, 1.02f};
                    break;
                default:
            }
        } else {
            reaccion = Reaccion.NINGUNA;
        }
        aplicarTinte(tinte);

        float s = escalaBase * tam;
        float[] m = new float[16];
        Matrix.setIdentityM(m, 0);
        Matrix.translateM(m, 0, x, y, 0);
        Matrix.rotateM(m, 0, yaw, 0, 1, 0);
        Matrix.rotateM(m, 0, pitch, 1, 0, 0);
        Matrix.rotateM(m, 0, roll, 0, 0, 1);
        Matrix.scaleM(m, 0, s * sx, s * sy, s * sz);
        Matrix.translateM(m, 0, -centro[0], -centro[1], -centro[2]);
        TransformManager tm = engine.getTransformManager();
        tm.setTransform(tm.getInstance(asset.getRoot()), m);
    }

    private boolean ocultaAplicada = false;

    private void ocultarSiCambia() {
        if (oculta != ocultaAplicada) {
            ocultarTodo(oculta);
            ocultaAplicada = oculta;
        }
    }

    private static float[] mezclar(float[] a, float[] b) {
        return new float[]{a[0] * b[0], a[1] * b[1], a[2] * b[2]};
    }

    private void aplicarTinte(float[] t) {
        if (Math.abs(t[0] - tinteActual[0]) < 0.001f && Math.abs(t[1] - tinteActual[1]) < 0.001f
                && Math.abs(t[2] - tinteActual[2]) < 0.001f) return;
        tinteActual = t;
        for (Map.Entry<MaterialInstance, float[]> e : instancias.entrySet()) {
            float[] b = e.getValue();
            e.getKey().setParameter("baseColorFactor", Colors.RgbaType.LINEAR,
                    b[0] * t[0], b[1] * t[1], b[2] * t[2], 1f);
        }
    }
}
