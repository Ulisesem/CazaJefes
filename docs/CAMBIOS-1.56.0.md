# CazaJefes 1.56.0 — Entrenamiento, contrajuego y oportunidades

Esta versión conecta el aprendizaje del equipo con los combates: puedes consultar una respuesta a una rare, abrir su receta, equiparte y medir el resultado. Los 168 bosses reciben ajustes de oportunidades y señales de carga en sus JSON individuales, sin cambiar los IDs de los objetos existentes.

## Cómo verlo

1. Reemplaza el JAR anterior por `CazaJefes-1.56.0-20261204.jar` y reinicia Paper 1.21.11 con Java 21. Mantén las dependencias que ya usas. No instales dos versiones de CazaJefes simultáneamente.
2. Abre `/rares`: abajo aparecen **Guía de counters** y **Sala de pruebas**.
3. En una receta de rare, pulsa **Uso y contrajuego**. Puedes abrir recetas relacionadas con clic izquierdo y explorar otra rare con clic derecho. Volver conserva el recorrido.
4. Un administrador coloca un objetivo con `/ri pruebas crear`, en suelo firme y con espacio delante. Los jugadores lo golpean con su propio equipo; `/ri pruebas` muestra la medición.
5. En combates reales, busca el aviso verde **VULNERABLE** y el aro menta del boss. Aprovecha la ventana para atacar.

El JAR principal contiene la API y el motor de IA. Los JAR de módulos separados son para integradores; no sustituyen al plugin principal.

## Sala de pruebas

| Comando | Uso |
| --- | --- |
| `/ri pruebas` | Abre tu informe privado. |
| `/ri pruebas crear` | Coloca un objetivo. Requiere `rareitemhunter.admin.diagnostico` o `cazajefes.admin`. |
| `/ri pruebas retirar` | Retira los objetivos que colocaste. |
| `/ri pruebas reiniciar` | Limpia tu muestra. |
| `/ri counters` | Abre la guía de contrajuego. |

El informe muestra HP reales perdidos por el objetivo, impactos aceptados, HP por segundo y las últimas ocho activaciones observadas con nivel y recarga restante. **Actualizar medición** refresca el panel. Las reducciones pasivas se reflejan en el daño y no necesariamente generan un evento de activación.

El objetivo no tiene protección de boss: sirve para comparar el funcionamiento del equipo, no para predecir exactamente el daño a un Abismal. Un golpe cancelado no activa una rare. Las probabilidades, costos y recargas siguen siendo las reales; la sala no fuerza activaciones.

**Simular golpe no letal** permite probar defensas equipadas al estar cerca del objetivo. Aplica el daño base configurado y respeta mitigación. **Probar Poison I** aplica dos segundos de Veneno para comprobar Antidote; no es una simulación visual y puede causar daño de veneno si no lo bloqueas.

Los objetivos nunca se registran como bosses: no dan su botín, experiencia de muerte ni victorias de boss. No recogen objetos ni se transforman en ahogados. Se retiran al salir su creador, descargar el chunk, vencer su tiempo o apagar el plugin. Los informes son temporales y privados.

`plugins/CazaJefes/training-room.json`:

```json
{
  "enabled": true,
  "health": 1024,
  "windowSeconds": 30,
  "timeoutSeconds": 600,
  "maximumDummies": 16,
  "simulatedHitDamage": 2
}
```

Se recarga con `/ri reload`, preservando valores del administrador. La creación respeta espacio libre y cancelaciones de aparición de Paper; no excava una sala ni modifica el terreno.

## Recetario de counters

La guía contiene relaciones dirigidas y explicadas: no presenta todos los counters como inmunidades. Incluye Poison/Antidote, Bleed/Antidote, Hex/Cleanse, Backstab/Turtle, VampiricRegeneration/Garlic, Pull/Anchor, Combo/Guard, Combo/Breaker y Veil/Track, entre otras.

Cada ficha indica compatibilidad, qué te frena o qué contrarrestas y cómo abrir su receta. Las recetas se abren en la forja existente, con las mismas comprobaciones de ingredientes, permisos y espacio. La guía no entrega materiales ni duplica el sistema de fabricación.

## Ventanas de vulnerabilidad

- **Magos:** tres impactos aceptados durante una carga especial rompen su concentración. Una cura puede interrumpirse si ha recibido suficientes impactos recientes. No se modifica el renacimiento por tótem.
- **Arqueros y otros bosses a distancia:** mantener cobertura y cortar la línea de visión durante la carga abre una respuesta. No cancela proyectiles ya disparados.
- **Cuerpo a cuerpo, voladores y acuáticos:** alejarte de un golpe fallado permite castigar su recuperación. Recibir el golpe no cuenta como esquiva perfecta.
- **Mecánicas de puntos débiles existentes:** romper el punto débil del hacha o las anclas también conecta con la ventana.

Por defecto, el boss queda interrumpido 15 ticks y recibe **20% de daño directo adicional durante 3 segundos**, con recarga de **8 segundos** entre oportunidades. El resto de la ventana puede seguir atacando: aprovecha la ventaja sin dejar de esquivar. El daño periódico no abre ni aprovecha por sí mismo estas ventanas.

Cada JSON de boss contiene:

```json
{
  "combat": {
    "opportunities": {
      "enabled": true,
      "windowTicks": 60,
      "cooldownTicks": 160,
      "interruptHits": 3,
      "coverTicks": 10,
      "stunTicks": 15,
      "bonusDamage": 0.2,
      "dodgeRadius": 3.5
    }
  }
}
```

Los valores inválidos se limitan o usan un valor seguro. La recarga efectiva siempre supera la ventana al menos un segundo para impedir renovaciones solapadas. Las opciones que falten en JSON existentes se completan sin sobrescribir las personalizaciones.

## Señales visuales

Las marcas de objetivo durante la carga tienen una identidad por familia: hexágonos violetas para magos, rombos dorados a distancia, triángulos ámbar para voladores, círculos cian para acuáticos y tonos rojizos cuerpo a cuerpo. Su tamaño se adapta al cuerpo. Son marcas de objetivo; el alcance de daño sigue definido por el ataque y sus avisos de área.

La vulnerabilidad usa un aro menta móvil y un sonido breve, diferenciados de las señales de peligro. El panel de práctica separa mediciones, activaciones y acciones en filas simétricas. Los títulos de inventario conservan el límite de ancho.

Cada boss incluye `combat.telegraph`:

```json
{
  "enabled": true,
  "chargeColor": "AUTO",
  "linePoints": 12,
  "groundPoints": 18,
  "particleSize": 0.6,
  "radiusScale": 1.0
}
```

Puedes sustituir `AUTO` por un color `#RRGGBB`. Los puntos se limitan y las partículas pasan por el presupuesto compartido de PacketEvents; la audiencia de cada aro se consulta una sola vez por actualización. La lógica de daño no depende de que haya presupuesto visual.

## API

`RareProcEvent` informa UUID del dueño y del objetivo, ID de la rare, nivel, recarga restante en segundos y si fue defensiva. Se emite en el hilo principal para activaciones observadas; no es cancelable ni obliga a que una rare active. Puede usarse para integrar estadísticas o una interfaz externa.

## Propuestas para la siguiente versión

1. **Posturas legibles:** un boss alterna agresión, persecución y recuperación con movimientos y señales que se puedan aprender. El jugador decide cuándo entrar a un combo.
2. **Súbditos con funciones:** un guardián intercepta, un mago sostiene una cura interrumpible y un hostigador intenta separar al grupo. Cada uno lleva una señal visual reconocible.
3. **Adaptación a patrones:** repetir siempre la misma distancia hace que el boss prepare una respuesta anunciada; cambiar de táctica evita esa respuesta. No usar inmunidades repentinas.
4. **Objetivos cooperativos:** jugadores que rompen anclas o interrumpen una cura reciben reconocimiento y materiales, conservando la victoria estadística para quien da el golpe final.
5. **Desafíos de maestría:** derrotar una familia sin recibir su ataque distintivo desbloquea cosméticos, títulos o materiales controlados, sin inflar el daño de las armas.
6. **Resonancias de arena:** zonas temporales, visibles y compatibles con WorldGuard que refuerzan una estrategia y obligan a moverse. Su estado desaparece al terminar el combate.

Estas seis propuestas no se activan en esta actualización.

## Validación

386 pruebas automatizadas pasan. En Paper 1.21.11 se verificó la navegación completa, creación y retirada de objetivos, daño medido, activaciones, Antidote, cancelaciones, cargas interrumpidas, cobertura, esquivas válidas y golpes que no deben contar como esquiva. También se ejecutó la regresión de rares de 1.55.0. Evidencia en `docs/validation/1.56.0-combat.json`. Las cargas de prueba se controlaron mediante la API; no es una prueba manual con cliente gráfico ni un benchmark de carga online.
