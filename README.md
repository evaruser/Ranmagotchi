# Ranmagotchi

Mascota virtual para Android (Java) inspirada en los Tamagotchi y en *Ranma ½*: cuida a **Shampoo** en su forma de gata.
Proyecto final «RetroPet 90» de Programación Móvil I (CESBA, 2026).

## Funciones

- 5 indicadores (alimentación, felicidad, energía, higiene, salud) que bajan con el tiempo, también con la app cerrada.
- 8 acciones de cuidado con validaciones, 9 estados de ánimo y modelo 3D animado (Filament) que camina, parpadea y deambula.
- 2 minijuegos, tienda con 14 artículos, inventario, 5 niveles y alertas locales (WorkManager).
- Retos: habitación personalizable, 8 misiones (diarias y logros) y evolución por decisiones (Guerrera Amazona o Gata del Neko-Hanten).
- Mecánicas propias: Agua de Jusenkyo y Reparto de ramen.
- Cuenta local y guardado con Room (SQLite); funciona sin Internet.

## Compilar

Abrir la carpeta en Android Studio y ejecutar `app`, o:

```bash
./gradlew :app:assembleDebug
./gradlew :app:testDebugUnitTest
```

Requisitos: JDK 17+, Android SDK 37, `minSdk` 24. En el emulador usa la GPU de hardware (con SwiftShader el 3D se desactiva solo).

## Documentación

- `DOCUMENTO_TECNICO.md`: reglas del juego, tasas de tiempo, regla de evolución y mecánicas propias.
- `tools/build_model.py`: script de Blender que genera `app/src/main/assets/models/shampoo.glb` (texturas, accesorios, esqueleto y animaciones).

## Créditos

*Ranma ½* y sus personajes © Rumiko Takahashi. Modelo 3D «Shampoo cat version» de su autor original. Proyecto escolar sin fines de lucro.
