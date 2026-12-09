# Ranmagotchi — Documento técnico

**Proyecto final RetroPet 90 · Programación Móvil I (CESBA) · Julio–diciembre 2026**
Mascota virtual inspirada en *Ranma ½* (1989–1996). Personaje: **Shampoo** en su forma de gata.

- **Plataforma:** Android, Java, Android Studio. `minSdk 24`, `targetSdk 37`.
- **Bibliotecas gratuitas:** AndroidX (AppCompat, Material 3, Room, WorkManager) y Filament/gltfio de Google para el 3D.
- **Funciona sin Internet.** La cuenta y el avance se guardan en el teléfono.

---

## 1. Experiencia del jugador

| Paso | Pantalla | Clase |
|---|---|---|
| Iniciar sesión o crear una cuenta local | Login | `ui/LoginActivity` |
| Nueva partida, continuar o cerrar sesión | Inicio | `ui/InicioActivity` |
| Elegir personaje: imagen, descripción, nombre y temperamento | Selección | `ui/SeleccionActivity` |
| Ver el personaje 3D, su estado, los indicadores, las monedas y las acciones | Hogar (pestaña) | `ui/MainActivity`, `ui/HogarFragment` |
| Jugar tres minijuegos | Juegos (pestaña) | `JuegosFragment`, `MemoriaActivity`, `AtrapaRamenActivity`, `RestauranteActivity` |
| Comprar artículos, ver el saldo y usar o equipar lo comprado | Tienda / Inventario (pestaña) | `TiendaFragment` |
| Decorar la habitación (4 posiciones) | Habitación (botón «Decorar») | `HabitacionActivity` |
| Ver misiones diarias y logros, y reclamar premios | Misiones (pestaña) | `MisionesFragment` |
| Ver nivel, experiencia, desbloqueos, evolución y récords | Progreso (pestaña) | `ProgresoFragment` |
| Evento de evolución animado | Evolución | `EvolucionActivity` |
| Sonido, alertas, modelo 3D, velocidad del tiempo, reinicio y cierre de sesión | Configuración (⚙️) | `ConfiguracionActivity` |

---

## 2. Arquitectura y clases

```
com.example.ranmagotchi
├── modelo/            ← reglas del juego (Java puro, sin dependencias de Android; probadas con JUnit)
│   ├── Personaje          identidad, etapa, estado temporal, historial de hábitos  (@Entity)
│   ├── Necesidades        los 5 indicadores 0..100 y sus límites                    (@Embedded)
│   ├── Partida            la partida en curso: todas las acciones con validación
│   ├── ReglasTiempo       deterioro en tiempo real (app abierta y cerrada)
│   ├── EstadoAnimo        9 estados calculados por reglas + mensaje contextual
│   ├── Articulo / CatalogoTienda / Inventario     tienda e inventario
│   ├── Mision / ProgresoMision / GestorMisiones / EventoJuego   misiones
│   ├── Evolucion / Etapa   regla de evolución y ventajas de cada ruta
│   ├── Nivel               5 niveles y sus desbloqueos
│   ├── Minijuego / RecordMinijuego   datos, premio y récords
│   └── Temperamento, Resultado, Reaccion
├── datos/             ← persistencia
│   ├── BaseDatos (Room)   JuegoDao   RepositorioJuego (hilo de fondo)
│   ├── Usuario  ArticuloInventario  DecoracionEquipada
│   ├── Preferencias (SharedPreferences: sesión, sonido, alertas, velocidad, 3D)
│   └── Seguridad (SHA-256 con sal)
├── vista3d/Mascota3DView  ← visor 3D (Filament) con animaciones hechas por código
├── ui/                ← actividades, fragmentos y diálogos
└── util/              ← Sonidos, Notificador, AlertaWorker (WorkManager)
```

**Correspondencia con el modelo de clases que pide la guía:**

| Guía | Implementación |
|---|---|
| Personaje / Estado | `Personaje`, `EstadoAnimo`, `Etapa` |
| Necesidades | `Necesidades`, `ReglasTiempo` |
| Inventario / Artículo | `Inventario`, `Articulo`, `CatalogoTienda` |
| Misión / GestorMisiones | `Mision`, `ProgresoMision`, `GestorMisiones` |
| Minijuego / Partida | `Minijuego`, `RecordMinijuego`, `Partida` |
| Evolución | `Evolucion`, `Etapa` |
| Repositorio de datos | `RepositorioJuego`, `BaseDatos`, `JuegoDao` |

**Flujo:** la UI llama a un método de `Partida` (por ejemplo `alimentar()`). Ese método valida, modifica el estado y devuelve un `Resultado` con el mensaje, los efectos y la reacción 3D. Después, `Ui.resultado()` da la retroalimentación (globo de diálogo o Snackbar, sonido y texto flotante), guarda con `RepositorioJuego.guardar()` y avisa a las pantallas que observan la partida.

---

## 3. Persistencia (Room / SQLite)

Base de datos `ranmagotchi.db`:

| Tabla | Qué guarda |
|---|---|
| `usuario` | nombre de usuario (único), hash SHA-256 de la contraseña y sal |
| `personaje` | nombre, temperamento, etapa, **los 5 indicadores**, **`ultimaActualizacion`**, monedas, XP, nivel, sueño, forma humana, reparto, tiempos de espera e historial de hábitos |
| `inventario` | artículo y cantidad |
| `decoracion` | posición → artículo equipado |
| `progreso_mision` | avance, completada, **reclamada** y día (para las diarias) |
| `record_minijuego` | mejor puntaje, victorias y partidas |

Las preferencias simples (sesión iniciada, sonido, alertas, velocidad del tiempo y 3D) se guardan en `SharedPreferences`.

Cuándo se guarda:
- después de cada acción;
- cada 10 segundos mientras la app está abierta;
- al salir (`onPause`).

Las consultas corren en un solo hilo de fondo, así que la interfaz no se bloquea y las escrituras quedan en orden. Si Android cierra el proceso, `CargadorPartida` vuelve a cargar la partida desde Room.

---

## 4. Indicadores y reglas de tiempo real

Los cinco indicadores (Alimentación, Felicidad, Energía, Higiene y Salud) van de 0 a 100 y se muestran con barra y número. `Necesidades.limitar()` impide que salgan de ese rango.

**Tasas por hora de juego** (`ReglasTiempo`):

| Indicador | Regla |
|---|---|
| Alimentación | −5/h (dormida −2.5/h; Glotona ×1.25) |
| Higiene | −3/h (dormida −1.5/h) |
| Energía | −4/h despierta (Juguetona ×1.1) · **+25/h dormida** |
| Felicidad | −3/h (−8% por cada decoración equipada, máximo −40%; Juguetona ×0.8; dormida ×0.5) y −3/h extra si alimentación < 30 o higiene < 30 |
| Salud | −4/h si alimentación < 20 · −3/h si higiene < 20 · −2/h si energía < 10 · −2/h si felicidad < 15. Sin carencias y con promedio ≥ 60: +1.5/h |
| Gata del Neko-Hanten | todos los descensos ×0.75 |

**Cómo se aplica:**
1. `personaje.ultimaActualizacion` guarda la hora real del último cálculo.
2. Al abrir la app, y cada segundo mientras está abierta, `Partida.actualizar(ahora)` calcula el tiempo transcurrido y lo simula en pasos de 10 minutos de juego (máximo 14 días). Con pasos pequeños, las reglas que dependen de umbrales, como la salud, se aplican correctamente.
3. Durante la simulación también se resuelve lo que pasó con la app cerrada: el reparto termina y paga, la mascota despierta sola y se renuevan las misiones diarias.

**Caso obligatorio:** si se cierra la app con alimentación 80 y se abre 4 horas después, la alimentación es **60** (80 − 5 × 4) sin pulsar nada. Lo verifica la prueba `casoObligatorio_alimentacion80_bajaAlReabrir`.

**Modo demostración:** en Configuración → Velocidad del tiempo → ×60, 1 hora de juego dura 1 minuto real. Sirve para mostrar el caso obligatorio en clase: se cierra la app y en 4 minutos la alimentación baja 20 puntos.

---

## 5. Estados (9, calculados por reglas)

Se evalúan en este orden (`EstadoAnimo.calcular`):

| Estado | Regla | Cómo se ve |
|---|---|---|
| Repartiendo | hay un reparto en curso | la mascota desaparece y aparece el cartel «🛵 Repartiendo… N s» |
| Dormida | se mandó a dormir | capa nocturna, 💤, tinte azul y respiración lenta |
| Enferma | salud < 35 | tinte verde y temblor |
| Hambrienta | alimentación < 25 | se balancea |
| Sucia | higiene < 25 | tinte café |
| Cansada | energía < 20 | cabeza baja y respiración lenta |
| Triste | felicidad < 35 | tinte azulado, cabeza baja y más pequeña |
| Feliz | felicidad ≥ 75 y promedio ≥ 65 | brinca y se mueve de lado a lado |
| Normal | ninguna de las anteriores | respira y gira suavemente |

Cada estado tiene una etiqueta de color y un **mensaje contextual** con el valor que lo provoca, por ejemplo «Shampoo tiene mucha hambre (18). Si no come, su salud empezará a bajar».

**Animaciones:** el FBX original no traía esqueleto, así que se le añadió un **rig sencillo** en Blender (sección 16). Con él, el modelo tiene cuatro animaciones que la app combina en tiempo real con el `Animator` de gltfio:
- **Reposo** (2 s, en bucle): respiración, cabeza que se mueve y cola que se mece.
- **Caminar** (1 s, en bucle): patas en diagonal (delantera izquierda con trasera derecha), balanceo del tronco, cabeza que asiente y cola. Al empezar o dejar de caminar se mezcla con Reposo (*cross-fade*).
- **Parpadear** (0.33 s): se cierran los ojos (iris y blanco). Parpadea sola cada 2–5.5 s, a veces dos veces seguidas. Dormida mantiene los ojos cerrados; cansada o enferma los tiene entrecerrados.
- **Mirar** (3 s): los iris miran a un lado y al otro de vez en cuando, cuando está quieta.

**Paseo por aburrimiento:** si el usuario no toca la pantalla durante **15 segundos** (`Mascota3DView.ESPERA_INACTIVIDAD`), la mascota se aburre y empieza a deambular:
- elige un punto al azar de la habitación, se gira hacia él y camina con la animación «Caminar»;
- al llegar se detiene 2–6 s mirando al frente y vuelve a pasear;
- el globo de diálogo avisa: «Como no le haces caso, Shampoo se aburrió y se puso a pasear…»;
- camina más rápido si está feliz y más lento si está triste;
- dormida, enferma, cansada o repartiendo no camina.

**Cualquier toque** en la pantalla cuenta como interacción (`BaseActivity.dispatchTouchEvent` → `registrarInteraccion()`): la mascota se detiene donde está, se gira hacia el usuario y vuelve a esperar 15 s antes de deambular otra vez.

Además, por código (`Mascota3DView`) se aplican:
- reacciones a las acciones: salto, giro de 360°, sacudida, asentir y negar;
- efectos de estado: tinte de color, rebote de felicidad y temblor de enfermedad;
- el evento de evolución: giro acelerado, pulso y destello.

Al tocar a la mascota, brinca y dice una frase. Arrastrando el dedo de lado a lado se gira el modelo.

---

## 6. Acciones (8) — validación, efectos y retroalimentación

| Acción | Efectos | Restricciones | XP |
|---|---|---|---|
| Alimentar (elige comida) | según el artículo (ej. Ramen +30🍗 +8😊 −3🫧) | tener el artículo; alimentación < 95; despierta; no repartiendo | 5 |
| Jugar | +15😊 −10⚡ −5🍗 −6🫧 | energía ≥ 10; espera de 15 s | 6 |
| Dormir / Despertar | dormida: +25⚡/h; despertar con energía < 40: −10😊 | dormir sólo si energía < 90 | 2 |
| Bañar (agua fría o caliente) | +40🫧, ver mecánica 1 | higiene < 95; espera de 45 s; 5🪙 si es caliente | 5 |
| Curar (elige medicina) | Medicina +35❤️ −5😊; Hierbas +50❤️ +10⚡ | tener el artículo; salud < 90 | 5 |
| Entrenar | −20⚡ (−14 si es Guerrera) −8🍗 −10🫧 +3😊 +4❤️ | energía suficiente; alimentación ≥ 15; salud ≥ 35; espera de 25 s | 15 (×1.2 si es Disciplinada) |
| Repartir ramen | ver mecánica 2 | nivel ≥ 2; energía ≥ 25; alimentación ≥ 20; salud ≥ 35 | 20 |
| Decorar | abre la habitación | — | — |

Retroalimentación de cada acción:
- **Visual:** globo de diálogo (amarillo si sale bien, rojo si hay error), texto flotante con los cambios («+30🍗 +8😊») y animación 3D.
- **Sonora:** tonos tipo juguete de los 90 con `ToneGenerator` (se pueden apagar).

Toda acción exitosa se guarda en Room y, si corresponde, suma avance a las misiones.

---

## 7. Mecánicas exclusivas del personaje

### 💧 Mecánica 1 — Agua de Jusenkyo
En el universo de *Ranma ½*, Shampoo se convierte en gata con agua fría y vuelve a ser humana con agua caliente. Al bañarla, el jugador elige:

- **Agua fría (gratis):** +40 higiene y −8 felicidad (la gata odia el agua). Si estaba en forma humana, vuelve a ser gata.
- **Agua caliente (5 🪙):** +40 higiene, +5 felicidad y **forma humana durante 1 hora real** (`Partida.DURACION_FORMA_HUMANA_MS`). En forma humana gana **+50% de XP y monedas** en acciones, minijuegos y repartos. En pantalla la gata 3D se oculta y en el cuarto aparece Shampoo humana de pie (`drawable-nodpi/shampoo_humana.webp`, `VistaHabitacion.mostrarHumana`), con un «puf» de vapor al aparecer, un balanceo suave y frases propias al tocarla; el contador muestra «♨️ Forma humana: mm:ss».
- **Jabón perfumado** (opcional, se consume): +20 higiene extra y evita la pérdida de felicidad del agua fría.

*Código:* `Partida.banar()` y `DialogosCuidado.banar()`.
*Demostración:* bañarla con agua caliente y luego jugar un minijuego; el premio muestra el bono.

### 🛵 Mecánica 2 — Reparto de ramen del Neko-Hanten
Shampoo trabaja en el restaurante Neko-Hanten. A partir del **nivel 2** puede salir **40 segundos reales** a repartir en bicicleta:

- Mientras reparte no está en la habitación y no se puede hacer ninguna otra acción.
- Al volver gana **25 🪙** (×1.5 si es Gata del Neko-Hanten y ×1.5 si estaba en forma humana) y 20 XP. Cuesta −25 energía, −15 alimentación y −8 higiene.
- **Termina aunque la app esté cerrada:** `ReglasTiempo` cobra el reparto en su hora real y se dispara la alerta «Reparto terminado».

*Código:* `Partida.iniciarReparto()` y `Partida.completarReparto()`.

---

## 8. Minijuegos

Los tres tienen pantalla de instrucciones, botón «Comenzar», interacción real, puntaje, victoria o derrota, opción de repetir, premio proporcional y récord guardado.

| | Memoria de tazones | Atrapa el ramen | Servicio del Neko-Hanten |
|---|---|---|---|
| Tipo | memoria por parejas con temporizador | reflejos y coordinación (lienzo propio, 60 fps) | gestión con arrastrar y soltar (lienzo propio) |
| Acceso | 10 ⚡, despierta, salud ≥ 25 | 15 ⚡, despierta, salud ≥ 25 | 12 ⚡, despierta, salud ≥ 25 |
| Puntaje | 10 por pareja + segundos sobrantes (si gana) − fallos después del 8.º | 🍜 = 1, 🐟 = 2, 🥟 = 3 | 2 por orden, +1 si se sirve con más de la mitad de la paciencia |
| Victoria | encontrar las 6 parejas en 60 s | sobrevivir 40 s (3 vidas, el 💧 quita una) con ≥ 20 puntos | atender a 15 clientes o más; la partida termina cuando 3 clientes se van enojados |
| Premio | monedas = puntaje/2 (+10 si gana); XP = puntaje/3 (+8 si gana, +2 si pierde); ×1.5 si es Guerrera (monedas) o está en forma humana | igual | igual |

**Servicio del Neko-Hanten** (`RestauranteActivity` + `RestauranteView`, reglas en `modelo/ReglasRestaurante`): los clientes se sientan en 6 mesas y piden un plato en un globo, con una barra de paciencia (verde → rojo). El jugador arrastra el plato desde la bandeja inferior y lo suelta sobre el cliente; un plato equivocado le quita 30 % de paciencia. La dificultad sube con cada cliente atendido: llegan más seguido (de 3.4 s a 1.1 s), puede haber más clientes a la vez (de 2 a 6), tienen menos paciencia (de 10 s a 5 s) y el menú crece de 3 a 5 platos (🍜 🥟 🍙, luego 🍤 a los 5 y 🍵 a los 10).

Se guardan el mejor puntaje, las victorias y las partidas (`record_minijuego`). Si se sale a media partida, el juego pide confirmación y la energía ya gastada no se devuelve.

---

## 9. Tienda, monedas e inventario

Se empieza con 100 🪙, 2 ramen, 1 pescado, 1 medicina y 1 jabón. Hay **14 artículos**: 3 comidas, 3 de cuidado y 8 decoraciones.

| Comida | Precio | Cuidado | Precio | Decoración (posición) | Precio |
|---|---|---|---|---|---|
| 🍜 Ramen | 15 | 💊 Medicina | 25 | 🏮 Farol rojo (techo) | 40 |
| 🐟 Pescado | 10 | 🧼 Jabón perfumado | 12 | 🎐 Campanita (techo) | 35 |
| 🥟 Nikuman (nivel 3) | 25 | 🌿 Hierbas de Cologne (nivel 4) | 45 | 🖼️ Cuadro de Jusenkyo (pared) | 50 |
| | | | | 🕰️ Reloj (pared, nivel 2) | 45 |
| | | | | 🎍 Bambú (piso izquierdo) | 40 |
| | | | | 🐠 Pecera (piso izquierdo, nivel 3) | 70 |
| | | | | 🛋️ Sillón (piso derecho) | 60 |
| | | | | 🎎 Muñecas hina (piso derecho, nivel 4) | 55 |

Validaciones:
- Sin saldo suficiente aparece «Saldo insuficiente» y no se descuenta nada.
- Un artículo de un nivel mayor está bloqueado.
- Una decoración no se puede comprar dos veces.
- Los consumibles bajan su cantidad al usarse y desaparecen al llegar a 0.
- Las decoraciones se equipan sin consumirse.

---

## 10. Habitación personalizable

Es una escena con pared, viga, ventana redonda china y piso de madera, con **4 posiciones definidas**: Techo, Pared, Piso izquierdo y Piso derecho.

En «Mi habitación» se puede equipar, cambiar o retirar la decoración de cada posición. Sólo se ofrecen las decoraciones que se poseen. Retirar una decoración la regresa al inventario. Cada decoración equipada reduce un 8% la pérdida de felicidad, así que decorar tiene un efecto en el juego.

La decoración se guarda en la tabla `decoracion` y se ve igual al volver a abrir la app.

---

## 11. Misiones (8)

| Diarias (se renuevan al cambiar el día) | Meta | Premio |
|---|---|---|
| Alimenta a tu mascota | 3 | 20 🪙 + 15 XP |
| Juega minijuegos | 2 | 25 🪙 + 20 XP |
| Báñala | 1 | 15 🪙 + 10 XP |
| Entrena | 2 | 20 🪙 + 15 XP |

| Logros (no se reinician) | Meta | Premio |
|---|---|---|
| Alcanza el nivel 4 | 4 | 80 🪙 |
| Gana minijuegos | 5 | 60 🪙 + 30 XP |
| Compra decoraciones | 3 | 50 🪙 + 20 XP |
| Completa repartos | 3 | 70 🪙 + 30 XP |

- Las misiones se alimentan de eventos reales que emite `Partida` (`EventoJuego`).
- Al reclamar se marca `reclamada = true`; un segundo intento da error «Ya reclamaste esta recompensa».
- Las diarias guardan el día (`aaaa-mm-dd`) y se reinician cuando cambia.

---

## 12. Niveles y experiencia

| Nivel | XP | Desbloquea |
|---|---|---|
| 1 | 0 | cuidados básicos, tienda y minijuegos |
| 2 | 60 | **Reparto de ramen** y reloj de pared |
| 3 | 150 | Nikuman y pecera |
| 4 | 280 | Hierbas de Cologne y muñecas hina |
| 5 | 450 | **Evolución** |

Se gana XP al cuidar, entrenar, jugar minijuegos, repartir y reclamar misiones.

---

## 13. Evolución por decisiones

La mascota empieza como **Gatita** (modelo más pequeño). Al llegar al **nivel 5**, el juego decide la ruta con esta **regla medible** (`Evolucion.decidirRuta`):

```
Disciplina = entrenamientos × 2 + minijuegos ganados × 2 + repartos
Cuidado    = alimentar + bañar + curar + jugar + (10 si el bienestar promedio histórico ≥ 70)
Disciplina > Cuidado  →  Guerrera Amazona
en otro caso          →  Gata del Neko-Hanten
```

El *bienestar promedio histórico* es el promedio de los 5 indicadores ponderado por el tiempo transcurrido (`sumaBienestar / horasRegistradas`). La pestaña Progreso muestra ambos puntajes en vivo y la «ruta probable».

| Ruta | Apariencia (modelo 3D) | Ventaja en el juego |
|---|---|---|
| ⚔️ Guerrera Amazona | dos **bonbori** dorados en la espalda y tinte rojizo | +50% de monedas en minijuegos; entrenar gasta 30% menos energía |
| 🍜 Gata del Neko-Hanten | **gorro de chef** y tinte cálido | necesidades −25% más lentas; comida +20%; repartos +50% de monedas |

El **evento visual** (`EvolucionActivity`) muestra la mascota girando, un destello blanco y la nueva forma con su ventaja y la regla aplicada. La etapa se guarda en Room y la evolución sólo ocurre una vez.

---

## 14. Alertas locales

`Notificador` + `AlertaWorker` (WorkManager). Al salir de la app se programan:

1. **Necesidad crítica:** se calcula cuándo la alimentación o la higiene llegarán a 20 según las tasas actuales.
2. **Fin del descanso:** a la hora en que despertará.
3. **Reparto terminado.**

Al abrir la app se cancelan las alertas pendientes. En Android 13 o superior se pide el permiso `POST_NOTIFICATIONS` y se respeta si se niega. También se pueden apagar en Configuración.

---

## 15. Inicio de sesión y validaciones

- **Cuenta local:**
  - usuario de 3 a 20 caracteres (letras, números o `_`);
  - contraseña de 4 caracteres o más;
  - la contraseña se guarda con hash SHA-256 y sal, nunca en texto plano.
- **Nombre de la mascota:** de 2 a 12 letras o números.
- **Reinicio con doble confirmación:** hay que marcar una casilla para habilitar el botón «Borrar todo».
- **Otras validaciones:** límites 0..100, compras sin saldo, artículos bloqueados por nivel, acciones imposibles (dormida, repartiendo, sin energía), tiempos de espera y recompensas duplicadas.

---

## 16. Modelo 3D (Blender → Android)

El modelo original es `ShampooCat.fbx` con texturas en la carpeta `textures/`. El script `tools/build_model.py` lo procesa con Blender en modo de fondo:

1. Importa el FBX y quita el escenario.
2. Conecta las texturas de la carpeta del modelo:
   - `ShampooCat.png` como paleta del cuerpo;
   - `Eyes.png` para los ojos, con transparencia.
3. Convierte los materiales a *unlit* (`KHR_materials_unlit`) para un look de anime plano. El contorno negro (*inverted hull*) funciona con *backface culling*.
4. Modela los accesorios de evolución (bonbori y gorro de chef) con contorno propio.
5. **Crea el rig** (esqueleto `RigShampoo`, 18 huesos):
   - `cadera` → `pecho` → `cabeza`; 4 patas (`pata_del.L/R`, `pata_tra.L/R`); cola de 5 huesos (`cola.0`–`cola.4`);
   - por ojo, `ojo_mira` (mueve el iris), `ojo_parpado` (cierra el iris) y `ojo_blanco` (cierra lo blanco del ojo, que forma parte de la piel del cuerpo).
   - Las posiciones de las patas y la cola se **calculan de la geometría**: centro de los pies y centro de cada tramo de la cola.
6. **Asigna pesos** a mano por reglas, en lugar del pesado automático, que falla con el contorno de casco invertido:
   - cada pata es una isla conectada de vértices bajo la panza, así que las patas delanteras, que están juntas, no se mezclan;
   - la cola y la cabeza se mezclan suavemente con el tronco;
   - lo blanco de los ojos se detecta por su UV (el cuadro blanco de `ShampooCat.png`);
   - el pelo, las orejas, los cascabeles, los ojos y los accesorios son piezas rígidas pegadas a su hueso.
7. **Crea las 4 acciones** (Reposo, Caminar, Parpadear, Mirar) a 24 fps. Cada una anima sólo sus propios huesos para que la app pueda aplicarlas una encima de otra.
8. Exporta `app/src/main/assets/models/shampoo.glb` (con *skin* y animaciones) y renders PNG de cada forma (`res/drawable-nodpi/shampoo_*.png`) para el ícono, la selección, la tienda y la vista 2D de respaldo.

Con la variable `RIG_CHECK=1`, el script también genera renders de verificación de la caminata y del parpadeo.

Para regenerarlo:

```bash
blender -b --factory-startup --python tools/build_model.py -- \
  ruta/ShampooCat.fbx ruta/textures app/src/main/assets/models/shampoo.glb app/src/main/res/drawable-nodpi
```

En la app, `Mascota3DView` usa Filament con un `TextureView` transparente sobre la habitación 2D. Cada cuadro aplica la animación base (Reposo o Caminar), encima Parpadear y Mirar, y luego `updateBoneMatrices()`. Los accesorios de cada etapa se muestran u ocultan con *layer masks* y los tintes de estado se aplican con `baseColorFactor`.

**Protección contra fallos del GPU:** si el driver de un teléfono no puede compilar los shaders de Filament (pasa con el emulador en modo de GPU por software, SwiftShader), la app detecta en el siguiente arranque que el 3D provocó el cierre. Entonces lo desactiva sola y muestra la imagen 2D. En Configuración hay un interruptor «Modelo 3D animado» para volver a activarlo.

---

## 17. Pruebas

- **Unitarias (JUnit, `app/src/test/.../ReglasJuegoTest.java`):** 10 pruebas que pasan. Cubren:
  - el caso obligatorio de tiempo y el modo ×60;
  - los límites 0..100;
  - la compra sin saldo;
  - que no se pueda equipar lo que no se posee;
  - que alimentar consuma el artículo y modifique 2 indicadores;
  - que una recompensa no se reclame dos veces;
  - la renovación diaria de misiones;
  - las dos rutas de evolución;
  - que el reparto termine con la app cerrada.
- **Emulador Pixel (Android 16, GPU del equipo):** se recorrió todo el juego:
  - registro e inicio de sesión;
  - creación de la partida;
  - las acciones y sus restricciones;
  - baño con agua caliente;
  - tienda, inventario y equipar;
  - habitación;
  - misiones y reclamo;
  - ambos minijuegos (derrota, récord y premio);
  - cierre y reapertura con deterioro aplicado (88 → 80 en modo ×60);
  - evolución a Guerrera Amazona;
  - sueño;
  - rig: a los 8 s sin tocar sigue quieta; a los 18 s ya deambula con el aviso en el globo; al tocar se detiene y mira al frente. También parpadea y cierra los ojos al dormir.

Para ejecutar las pruebas unitarias:

```bash
./gradlew :app:testDebugUnitTest
```

---

## 18. Créditos y límites

- *Ranma ½* y sus personajes © Rumiko Takahashi. Proyecto escolar sin fines de lucro; no debe publicarse en tiendas de aplicaciones.
- Modelo 3D «Shampoo cat version» del autor original del archivo FBX.
- Íconos de artículos: emojis del sistema (Noto Color Emoji).
