# CazaJefes 1.57.0 — PvP, excavación y armadillo

## Rares en PvP

Se unifica la política de objetivos de las rares de armas, proyectiles, represalias de armadura y Spore. Los efectos ofensivos van al rival y las represalias al atacante. Se conservan niveles, probabilidades, costos y counters; no se fuerza una activación en cada golpe.

Un equipo visual del scoreboard con fuego amigo permitido ya no se interpreta como alianza. Los equipos que desactivan fuego amigo siguen protegidos. También se comprueba el PvP del mundo y una denegación explícita de WorldGuard en origen y destino, incluyendo efectos diferidos. Una zona sin flag PvP explícito utiliza el comportamiento normal del mundo, no una prohibición implícita.

Los efectos aplicados por rares dejan de figurar como propiedad de un boss anterior; matar a ese boss no debe quitar un debuff de PvP que haya reemplazado al suyo.

## Excavación y cargas de ruptura

La excavación elimina obstáculos inmediatamente, sin simular la espera de rotura de un pico. Comprueba el volumen real del boss y hasta seis bloques hacia el jugador, en horizontal o desnivel. Al abrir un paso, el boss obtiene por defecto un multiplicador de persecución de 1,25 durante dos segundos, renovable mientras excava. No elimina el suelo al caminar por un pasillo ya libre.

Al abrir camino puede colocar una **Carga de ruptura**: una representación de TNT mediante PacketEvents, con sonido, aviso y un perímetro rojo durante la mecha. No se generan entidades reales de TNT ni fuego. La detonación ensancha el paso y hace daño a jugadores dentro del radio, con comprobación de línea de visión después de abrir el terreno.

Por defecto: aviso de **1,5 segundos**, recarga de **8 segundos**, radio de **3 bloques** y daño base de **6 HP / 3 corazones**. El daño pasa por los eventos cancelables del plugin y las comprobaciones de zona; la Debilidad aplicada al boss puede reducirlo.

Cada boss incluye `combat.excavation`:

```json
{
  "maximumBlocks": 96,
  "lookAhead": 6,
  "pursuitSpeedMultiplier": 1.25,
  "tntEnabled": true,
  "tntCooldownTicks": 160,
  "fuseTicks": 30,
  "blastRadius": 3,
  "playerDamage": 6
}
```

Se mantienen el interruptor global de excavación y la opción de respetar `mobGriefing`. La mecha tiene un mínimo de un segundo y las cargas no se solapan para el mismo boss. Existen límites compartidos de bloques y cargas para evitar ráfagas de trabajo sin control.

**La bedrock no se rompe.** Se vuelven a validar los bloques y regiones al excavar y al detonar. Las cancelaciones de `EntityChangeBlockEvent` y `EntityExplodeEvent` se respetan. Si se cancela la explosión, no se aplica su daño.

Los bloques se registran antes de modificarlos en el sistema de restauración existente. Se restauran tras pasar 20 minutos desde la derrota de sus bosses responsables. Una zona protegida sigue sin perder bloques; una zona protegida con PvP permitido puede permitir daño a jugadores sin permitir destrucción.

## Armadillo

La defensa deja de cerrar físicamente el cuerpo de daño mediante el cerebro nativo. La animación de caja se comunica a los jugadores con PacketEvents, mientras el cuerpo real conserva la IA nativa desactivada. NBTAPI permite reparar un estado nativo cerrado que haya quedado de una versión anterior, conservando vida y vida máxima.

Durante la defensa no puede atacar, pero sí recibe daño reducido. Al terminar vuelve a combatir. La curación es pequeña y acotada; no rellena la barra ni sustituye la vida del boss. Se verificó que puede morir con poca vida.

Los JSON de armadillos incluyen `combat.armadilloShell`:

```json
{
  "cooldownMillis": 15000,
  "durationMillis": 5000,
  "incomingMultiplier": 0.65,
  "healFraction": 0.005,
  "maximumHeal": 8
}
```

Por defecto se cubre cinco segundos cada quince, recibe un 65% del daño durante esa habilidad y puede recuperar un 0,5% de vida, con máximo de 8 HP. La duración no puede exceder cinco segundos ni renovarse continuamente.

## Instalación

Reemplaza el JAR anterior por `CazaJefes-1.57.0-20261204.jar` y reinicia Paper 1.21.11 con Java 21. Conserva PacketEvents y NBTAPI de la instalación existente. Los nuevos apartados se completan en los JSON sin sobrescribir personalizaciones.

## Validación

393 pruebas automatizadas pasan. En Paper se comprobaron efectos PvP con dos jugadores sin OP, equipos visuales y aliados, WorldGuard, recuperación del armadillo cerrado sin curarlo, daño durante su defensa, fin de la habilidad, muerte con poca vida, excavación de obsidiana, TNT, bedrock, regiones protegidas, cancelación de explosiones y registro de restauración a veinte minutos. Evidencia en `docs/validation/1.57.0-pvp-excavation.json`. Las pruebas son controladas y no constituyen una prueba gráfica manual ni un benchmark de carga online.
