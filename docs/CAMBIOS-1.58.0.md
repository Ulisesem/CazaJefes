# CazaJefes 1.58.0 — Saltos, impactos y muerte compartida

## Persecución por altura y cuevas

Los bosses terrestres usan saltos con gravedad para superar obstáculos y perseguir objetivos elevados. Se eliminan el ascenso continuo y las órdenes de romper el bloque que sostiene al jugador. Un jugador que vuela no provoca que un boss terrestre levite para seguirlo.

La excavación se limita por defecto a rutas cubiertas: el boss o el jugador debe encontrarse bajo techo. Si el objetivo está por encima de la tolerancia configurada, no se inicia excavación ni TNT para subir hacia él. Una carga pendiente se retira si el jugador pasa por encima del boss.

Se conserva la excavación inmediata para abrir pasos en cuevas, las comprobaciones de WorldGuard y bedrock y la restauración de bloques a veinte minutos de la derrota. Las cuevas y construcciones con techo se consideran rutas cubiertas; se ignoran las hojas al buscar ese techo.

Cada boss incluye estas opciones:

```json
{
  "combat": {
    "mobility": {
      "jumpHeight": 1.45,
      "jumpCooldownTicks": 12,
      "slimeHopHeight": 1.05,
      "slimeHopPauseTicks": 6
    },
    "excavation": {
      "onlyInCaves": true,
      "maxTargetHeightDifference": 0.05,
      "roofScan": 12
    }
  }
}
```

La tolerancia evita diferencias numéricas mínimas; las losas y los bloques elevados se siguen saltando. `jumpHeight` controla el impulso inicial del salto, que después sigue una trayectoria con gravedad y colisiones. Los nuevos parámetros sustituyen el ascenso continuo del controlador anterior; se conservan las claves antiguas del archivo para no borrar personalizaciones.

## Slimes y cubos de magma

Ambos se desplazan mediante ciclos de salto, vuelo y una breve pausa al aterrizar. No avanzan deslizándose durante esas pausas. Los sonidos acompañan el despegue y el aterrizaje. El cambio de movimiento no redimensiona al mob ni modifica su vida.

## Reacción física al daño

El daño conserva el cálculo de arma, encantamientos y mitigaciones. Un impacto aceptado de un jugador o de su proyectil produce retroceso en el motor cinemático. El efecto tiene en cuenta el daño, el sprint y el encantamiento de empuje, con una fuerza máxima configurable.

El golpe normal no cancela el ataque del boss ni lo deja aturdido durante una cadena de impactos. Su reacción física termina y puede retomar la persecución. Un impulso fuerte de una rare no se reemplaza por el retroceso débil de un golpe normal. Los golpes cancelados, absorbidos completamente, periódicos o letales no crean una reacción adicional.

`combat.hitReaction`:

```json
{
  "enabled": true,
  "horizontal": 0.36,
  "vertical": 0.18,
  "enchantBonus": 0.12,
  "damageScale": 0.005,
  "maximumHorizontal": 1.2,
  "recoveryTicks": 6
}
```

## Muerte compartida

Al aire libre, la escena usa una proyección de PacketEvents del boss que se eleva y cae. La proyección tiene una audiencia independiente del seguimiento nativo de criaturas, e incluye tamaño y equipo. No hay un límite de cantidad de espectadores: puede dirigirse a 100 jugadores o más dentro del alcance configurado. Así los espectadores cercanos pueden recibir la animación aunque no sean el jugador que lo derrotó.

En una cueva se muestra la explosión en el lugar de la muerte, sin elevar al boss contra el techo. El efecto central y el sonido se distribuyen a los observadores cercanos sin depender de la participación en combate o del modo de juego. El presupuesto de esta escena es independiente del presupuesto normal de auras.

```json
{
  "combat": {
    "deathVisuals": { "audienceRadius": 64 }
  }
}
```

El cliente debe haber recibido el chunk para mostrar la proyección. Las escenas conservan límites y presupuestos por observador para no acumular efectos sin control. Si se interrumpe una escena o se apaga el plugin, se retiran sus proyecciones y se completa la entrega de recompensas una sola vez. Las explosiones de muerte también comprueban el PvP permitido en el destino.

## Instalación

Reemplaza el JAR anterior por `CazaJefes-1.58.0-20261205.jar` y reinicia el servidor. Mantén Paper 1.21.11, Java 21, PacketEvents y NBTAPI. Los apartados que faltan se añaden a los JSON conservando los valores existentes del administrador.

## Validación y límite de esta entrega

Se compilaron los cuatro módulos con JDK 21 y pasaron **404 pruebas JUnit**: 54 del motor y 350 del plugin. Se incluyen simulaciones de colisiones, salto de escalón, altura limitada, ciclos de slime y magma cube, retroceso con recuperación, prioridad de impulsos de rares, restricciones de excavación y reparto del núcleo visual a 128 observadores simulados con el presupuesto normal de auras agotado.

Gradle no pudo comunicar sus procesos por el bloqueo de conexiones locales del entorno. Se utilizó compilación directa con `javac` y ejecución de `JUnitCore`, con las dependencias locales ya disponibles, para construir y comprobar los módulos sin sockets. No se ejecutó una nueva prueba multijugador en Paper; esa validación visual queda pendiente. La evidencia está en `docs/validation/1.58.0-movement.json`.
