# CazaJefes 1.60.0 — Apertura de huevos y auras compartidas

## Apertura de huevos

La apertura anterior intentaba despejar únicamente el volumen original del boss y fallaba antes de buscar espacio alternativo. Ahora prepara la cámara completa sin modificar bloques durante la búsqueda. Si ese lugar está bloqueado, prueba posiciones cercanas con apoyo en el suelo o agua, priorizando espacio ya libre antes de despejar otra cámara.

Se verifica el cuerpo completo, chunks cargados, altura del mundo, borde del mundo, límites de arena y PvP permitido. La bedrock nunca se rompe. Los bloques protegidos y los cambios cancelados por otros plugins no se fuerzan. Los bloques permitidos se registran para restauración antes de despejarlos. Si ninguna alternativa es válida, el huevo se conserva y el mensaje explica que falta espacio permitido, sin atribuir siempre el problema a bedrock.

```json
{
  "combat": {
    "hatching": {
      "searchRadius": 6,
      "maxCandidates": 128,
      "allowClearing": true
    },
    "auraSpacing": {
      "bodyGap": 0.8
    }
  }
}
```

Los candidatos de búsqueda están acotados para evitar escaneos extensos al abrir un huevo. Desactivar `allowClearing` permite utilizar solo lugares ya libres. Una zona completamente cerrada con bedrock o sin PvP permitido sigue sin poder albergar al boss: se conserva el huevo.

## Separación de las auras

Los puntos de cada diseño se proyectan fuera del volumen del boss con una separación de 0.8 bloques por defecto. El cálculo usa anchura y altura reales para mantener el efecto fuera de cuerpos pequeños o grandes. Se conserva el movimiento y el diseño existente; también se ajustan los extremos de las estelas y el efecto sobre la cabeza. El radio automático aumenta para dejar más aire alrededor del cuerpo.

Cada uno de los 168 JSON incluye `combat.auraSpacing.bodyGap`, configurable entre 0.2 y 3 bloques. Los valores existentes del administrador se conservan al añadir campos que falten.

## Espectadores sin límite de cantidad

Se elimina el presupuesto global por fotograma que podía dejar jugadores sin auras. Cada jugador tiene su propio presupuesto y la geometría se reutiliza entre espectadores. No hay un máximo de jugadores que puedan recibirlas: se recorre toda la audiencia válida dentro del alcance y con el chunk recibido por su cliente.

Se conservan el alcance configurable `particles.auras.radius` (32 bloques por defecto), la calidad elegida por el jugador y los límites de partículas por jugador y de bosses mostrados a cada jugador. `max-sends-per-frame` deja de utilizarse como presupuesto global. Esto no garantiza un coste de red constante al aumentar espectadores; la carga crece con el número de clientes que reciben paquetes.

## Instalación y validación

Reemplaza el JAR anterior por `CazaJefes-1.60.0-20261205.jar` y reinicia Paper 1.21.11 con Java 21 y las dependencias existentes.

Los cuatro módulos compilan. Pasan **425 pruebas JUnit**: 59 de IA y 366 del plugin. Las nuevas pruebas cubren búsqueda junto a bedrock, uso de espacio libre junto a terreno protegido, cancelación de cambios, fallo del registro de restauración, conservación del agua, separación de diseños y envío independiente a 256 observadores simulados.

La construcción utiliza `javac` y `JUnitCore` con las dependencias locales. El entorno mantiene bloqueadas las conexiones locales necesarias para Gradle y una nueva prueba multijugador de Paper. No se realizó una prueba de carga con 256 clientes reales ni se garantiza ausencia de lag por esas simulaciones.
