# CazaJefes 1.60.2 — Rares entre jugadores

Se unifica la validación de los destinatarios de efectos de rares: jugadores enemigos, criaturas y bosses. Los efectos ofensivos se pueden aplicar a otros jugadores en supervivencia o aventura, dentro de un mundo con PvP habilitado y regiones que permitan PvP. Se mantienen las probabilidades, niveles, costes, enfriamientos y counters existentes. No se activan poderes a partir de impactos cancelados.

Las represalias de ceguera del casco ahora identifican al tirador de un proyectil; antes ignoraban las flechas por no ser entidades vivas. Se vuelve a comprobar la validez del rival antes de aplicar el efecto pendiente. Los efectos de poción de las reliquias de duelo pasan por la misma ruta de aplicación de rares; la ceguera respeta el counter de claridad. Las quemaduras comunes también consultan el evento de combustión de Bukkit para respetar cancelaciones de otros plugins.

El combate clásico queda habilitado por defecto: Juramento Carmesí y Desgarro del Bastión no requieren esperar el medidor de carga moderno para que sus golpes válidos activen la mecánica. Juramento conserva su condición de tercer impacto aceptado contra el mismo rival. Esto no elimina las probabilidades ni enfriamientos de cada rare, ni cambia por sí solo el daño base de Minecraft.

Cuando se publica una activación de rare entre dos jugadores enemigos, ambos reciben su nombre y nivel. Los mensajes de defensa indican que se activó una defensa, sin afirmar que se haya aplicado un perjuicio al rival. Se limita la repetición del mismo aviso a una vez cada 1.5 segundos por pareja y rare; ese filtro afecta solo al mensaje, no al poder. Los efectos personales de vida, reparación y movilidad siguen beneficiando a su portador.

## Configuración

En `rare-balance.json` se añade, conservando las opciones existentes:

```json
{
  "playerEffects": {
    "enabled": true,
    "legacyCombat": true,
    "respectScoreboardTeams": true,
    "activationMessages": true
  }
}
```

`enabled` activa los efectos de rares contra otros jugadores. No desactiva beneficios propios ni efectos contra criaturas. `legacyCombat` evita el requisito de carga moderna en las reliquias de duelo. `respectScoreboardTeams` mantiene como aliados a los miembros de un mismo equipo con fuego amigo desactivado; si los equipos se usan solo para nombres y no representan alianzas, el administrador puede desactivar esa comprobación. El PvP del mundo y de WorldGuard se sigue respetando. `activationMessages` controla los avisos de activación. Aplica cambios con `/ri reload`.

## Instalación y validación

Sustituye el JAR anterior por `CazaJefes-1.60.2-20261205.jar` y reinicia Paper 1.21.11 con Java 21 y las dependencias existentes. Conserva todas las correcciones de apertura de huevos y auras de 1.60.1.

Compilan los cuatro módulos y pasan **445 pruebas JUnit**: 59 de IA y 386 del plugin. Las nuevas pruebas cubren enemigos, aliados de equipo, PvP deshabilitado, modos de juego, identificación del tirador, combate clásico, conservación de configuración y entrega de avisos a ambos jugadores con control de repetición.

La compilación usa JDK 21 `javac` y `JUnitCore` con dependencias locales. No se realizó una nueva prueba multijugador en Paper: el entorno no permite las conexiones locales necesarias. Las pruebas de políticas y observadores simulados no equivalen a comprobar todas las rares con clientes reales.
