# CazaJefes 1.59.0 — Salida de huecos y refuerzos para todo el catálogo

Los bosses terrestres pueden realizar un salto de salida hacia un jugador elevado y cercano cuando un obstáculo les impide salir de un hueco. El salto usa gravedad y colisiones por pasos: no es una teletransportación ni un ascenso permanente. Su altura máxima se configura por boss, con seis bloques por defecto. Se comprueba el espacio vertical disponible antes de saltar; un techo sólido limita el salto. Un jugador con vuelo activo no provoca el salto alto de salida.

Los slimes y cubos de magma se deslizan por el suelo bajo techo a un multiplicador de velocidad de 1.35. Pueden saltar obstáculos para salir de huecos. Al salir al aire libre recuperan sus saltos y pausas normales. La detección de techo se actualiza cada diez ticks, ignora hojas y no carga chunks. También se corrige el pequeño hueco visual entre los pies y el suelo al terminar una caída.

La invocación periódica de súbditos ya no está reservada a las ballestas: todos los 168 bosses incluyen la opción habilitada desde la primera etapa. Se utiliza el mismo controlador de enfriamiento para evitar invocaciones duplicadas entre la IA central y la ballesta. Se conservan las composiciones de `combate.yml`, las familias de animales y magos y los refuerzos combinados de los saqueadores. Sin una composición explícita, los acuáticos, slimes y cubos de magma invocan criaturas de su propio tipo.

Por defecto se solicitan seis súbditos: primera invocación tras cinco segundos de combate disponible, enfriamiento de veinticinco segundos y duración de cuarenta segundos. La FSM coordina la invocación con los demás ataques; la disponibilidad del objetivo, el espacio, la arena y los presupuestos existentes pueden posponerla. Se conservan los portales, los avisos y la agresividad de los súbditos.

## Configuración por boss

```json
{
  "combat": {
    "mobility": {
      "jumpHeight": 1.45,
      "escapeJumpHeight": 6,
      "jumpCooldownTicks": 12,
      "slimeSlideInCaves": true,
      "slimeCaveSpeedMultiplier": 1.35,
      "caveRoofScan": 12
    },
    "minionSupport": {
      "enabled": true,
      "count": 6,
      "cooldownTicks": 500,
      "firstDelayTicks": 100,
      "lifetimeTicks": 800,
      "minimumPhase": 1
    }
  }
}
```

Los saqueadores conservan `combat.crossbowSupport` para sus opciones ya existentes. Los demás usan `combat.minionSupport`. Los valores que falten se añaden sin sobrescribir la configuración del administrador. Las opciones de salto, gravedad, protección de terreno y combate anteriores permanecen vigentes: no se mina para subir hacia jugadores elevados y nunca se rompe bedrock.

## Instalación y validación

Reemplaza el JAR anterior por `CazaJefes-1.59.0-20261205.jar` y reinicia Paper 1.21.11 con Java 21 y las dependencias existentes. Esta versión conserva las escenas de muerte sin límite de cantidad de espectadores dentro del alcance configurado.

Los cuatro módulos compilan con JDK 21. Pasan **414 pruebas JUnit** (59 del motor y 355 del plugin), incluidas salida de un hueco de cuatro bloques, techo bajo, exclusión de jugadores con vuelo, deslizamiento y retorno a saltos, detección de techo sin cargar chunks y configuración de los 168 bosses.

La construcción se realizó con `javac` y `JUnitCore` usando las dependencias locales. El entorno sigue bloqueando las conexiones locales entre procesos de Gradle; no se realizó una nueva prueba visual con clientes reales en Paper. Las pruebas de simulación no sustituyen esa validación en juego.
