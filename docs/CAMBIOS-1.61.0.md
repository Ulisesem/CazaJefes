# CazaJefes 1.61.0 — Combate persistente y familias de bosses

## Scoreboard de combate

La selección de la scoreboard queda separada de la navegación de la brújula. Los huevos siguen dando su flecha y distancia. Al activarse un boss cercano, la scoreboard muestra su nombre, categoría, vida, quién lo despertó y las victorias del jugador, sin dirección, coordenadas ni distancia.

La scoreboard permanece aunque el jugador guarde la brújula. Una pelea seleccionada se conserva hasta la derrota del boss o el cambio de mundo; no se cambia por otro huevo cercano. Al terminar se recupera la scoreboard anterior o la navegación de huevos, según corresponda. Se evitan reescrituras de líneas si su contenido no cambió.

`config.yml`: `tracker.active-boss-radius: 64` controla la selección inicial de combates cercanos.

## Ballestas en la IA central

Los saqueadores y perfiles con ballesta tienen una rotación prioritaria de disparo normal, Tempestad del Destierro y Bombardeo de la Grieta. Ya no dependen del antiguo temporizador de IA vainilla.

- Disparo normal: enfriamiento de 16 ticks y preparación de 4 ticks.
- Tempestad: seis tandas de treinta flechas, separadas por cinco ticks. Preparación de 24 ticks y recarga de 240 ticks.
- Bombardeo: seis cohetes con daño en área, preparación de 28 ticks y recarga de 300 ticks. Sus explosiones son visuales y no destruyen bloques.

Los proyectiles son entidades virtuales de PacketEvents, con colisión y daño calculados en el servidor. El proyectil central de la gran andanada corrige su trayectoria hacia el jugador, incluida su altura; las flechas restantes forman un abanico. Paredes y elegibilidad del objetivo se siguen respetando.

Las treinta flechas de una tanda comparten un registro de impactos: una misma víctima no recibe treinta aplicaciones de daño simultáneas por esa tanda. Los proyectiles ya lanzados se siguen actualizando mientras el boss prepara su siguiente acción. La carga y las tandas de un especial sí ocupan su turno de ataque y respetan enfriamientos. Al retirar al boss se retiran todos sus proyectiles virtuales. Hay un máximo de 256 proyectiles activos por boss.

La IA mantiene la mirada hacia su objetivo incluso al retroceder. Los disparos incluyen animación de brazo, sonidos y explosiones de cohetes enviadas a los espectadores. El perfil JSON permite ajustar `shots`, `salvos`, `intervalTicks`, `warningTicks`, `cooldownTicks`, `damage`, `speed`, `area` y `maxRange`. `combat.crossbowCombat.focusedRotation` permite recuperar la selección general de ataques si se desactiva.

## Esqueletos: espada y arco

Esqueletos, strays, bogged y esqueletos wither tienen dos modos. A menos de ocho bloques pasan a espada de diamante con Filo X e Irrompibilidad X y persiguen para pelear de cerca. Mantienen la persecución con espada hasta que el jugador supera once bloques; entonces recuperan su arco y disparan. Esta diferencia entre umbrales evita cambios constantes de arma.

El arma se elige antes de seleccionar el ataque y no se reemplaza a mitad de una ráfaga ni de una habilidad que controla la mano. Se guarda y restaura el objeto completo, incluidos sus encantamientos y datos, en lugar de reconstruir un arco sin mejoras.

Lluvia del Osario lanza tres tandas de cinco flechas. Entre ráfagas se usa el disparo normal. Los parámetros están en `ai.rangedMeleeSwap`, las filas `lluvia_osea` y `disparo_esqueletico`, y `combat.skeletonCombat.focusedRotation`.

## Blazes

Los blazes usan vuelo cinemático con altura preferida de 2.5 bloques, configurable mediante `combat.mobility.flightHoverHeight`. Ascienden hacia su altura de combate sin atravesar techos. Lanzan bolas de fuego normales y una ráfaga de tres, con daño y combustión sujetos a los eventos de Paper. Estas bolas no incendian ni destruyen bloques. Las filas `bola_de_fuego` y `rafaga_ignea` contienen su configuración.

## Shulkers

La proyección de PacketEvents transmite explícitamente la apertura y el color de la caja. Fuera del refugio defensivo, el boss se mantiene abierto. Se vuelve a aplicar su apertura después de moverse, porque la implementación nativa de Shulker puede restablecer Peek al cambiar de bloque.

El refugio sigue cerrando la caja durante tres segundos, con recarga de veinticinco y curación de hasta cinco por ciento. Termina aunque en ese instante no pueda iniciarse otro especial. Sus valores están en `combat.shulkerShell`. La apertura del huevo reserva la altura de una caja completamente abierta.

## Saqueadores de las hordas

Los vindicadores reciben hacha explícitamente, los saqueadores ballesta y los ilusionistas arco. El controlador les asigna objetivo, los mantiene conscientes y agresivos y elimina la celebración y la patrulla que podían dejarlos con los brazos cruzados. Los vindicadores también ejecutan un ataque de contacto cuando alcanzan al jugador. Las poses de agresividad de los bosses se envían a sus espectadores.

## Presión de golpes y cinco súbditos

La cadencia de contacto publicada para los 168 bosses es de diez ticks, con preparación de un tick y combos que comparten el mismo reloj. Se mantiene la presión cuerpo a cuerpo durante especiales móviles. Las familias de combate cercano y acuáticas se aproximan más al jugador; los tiradores conservan distancia y presionan con sus disparos. La prioridad del último atacante y el foco de persecución duran cuatro segundos. No se reinician los ticks de inmunidad del jugador.

Todas las hordas publicadas pasan a cinco súbditos. Una migración de `populationRevision` actualiza una vez los conteos antiguos; después se respetan ediciones del administrador. `pressureRevision` actualiza una vez la cadencia. Las composiciones antiguas de seis entradas de `combate.yml` siguen siendo válidas: la cantidad efectiva de apariciones depende de `minionSupport.count` o `crossbowSupport.count`.

Los súbditos no entregan equipo, materiales normales de su especie ni experiencia. Se filtran también sus objetos soltados durante la vida y se impide que slimes/cubos de magma generen hijos sin la marca de súbdito al dividirse. Los fragmentos especiales de CazaJefes configurados previamente siguen siendo recompensas separadas; no se confunden con botín vainilla.

## Devastadores

Ariete de la Ruina carga hacia el jugador después de un aviso, derriba obstáculos de su trayectoria mediante el registro protegido de excavación, inflige un topetazo y empuja hacia atrás y arriba a cada jugador alcanzado una sola vez por embestida. El desplazamiento se comprueba por pasos para no atravesar obstáculos.

Los devastadores pueden despejar rutas también fuera de cuevas. La bedrock, los cambios cancelados por plugins y las regiones protegidas siguen impidiendo la demolición. Los bloques destruidos conservan la restauración a veinte minutos de la derrota. Se mantienen las reglas existentes para no excavar hacia jugadores elevados. El ataque `embestida_devastadora` permite modificar velocidad, duración, radio, daño y recarga; `combat.excavation` controla la demolición.

## Instalación y validación

Detén el servidor, sustituye el JAR anterior por `CazaJefes-1.61.0-20261205.jar` y arranca de nuevo con Paper 1.21.11, Java 21 y las dependencias existentes. No uses `/reload` de Bukkit. Se añaden las opciones que faltan a los JSON; las migraciones puntuales descritas arriba actualizan las hordas, la presión y el cambio de arma de esqueletos.

Compilan los cuatro módulos y pasan **475 pruebas JUnit**: 74 de IA y 401 del plugin. Incluyen ejecución de 180 flechas con seis impactos máximos por víctima, seis cohetes, puntería hacia altura, limpieza de proyectiles, vuelo bajo techo, embestida con obstáculos, apertura del shulker tras movimiento, selección de arma antes del ataque, conservación de datos de arco y espada, scoreboard sin brújula, perfiles por familia, cinco súbditos y filtrado de botín normal.

La construcción se realizó con JDK 21 `javac` y `JUnitCore` usando las dependencias locales. No se hizo una nueva prueba visual ni de carga con clientes reales en Paper por el bloqueo de conexiones locales del entorno. Las simulaciones no garantizan ausencia de lag con las grandes andanadas; sus cantidades y duraciones siguen configurables.
