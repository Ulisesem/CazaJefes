# CazaJefes 1.60.1 — Corrección de apertura en espacios bajos

Se corrige el recorrido completo de apertura de huevos:

- Se intenta primero el tamaño preferido del boss. Si no cabe, se prueba un tamaño compacto y reducciones graduales configurables, en lugar de rechazar la apertura por el volumen original. Los bosses con espacio suficiente conservan su tamaño preferido antes del ajuste normal existente del catálogo.
- El ajuste posterior del cuerpo nunca puede volver a aumentar un boss que acaba de reducirse para caber.
- La apertura valida el volumen calculado para la escala seleccionada. Se elimina la segunda comprobación inmediata basada en el cuerpo nativo, que podía rechazar un volumen ya validado antes de actualizarse sus dimensiones. El seguimiento normal de seguridad del encuentro sigue activo.
- La búsqueda recorre el radio horizontal configurado antes de gastar los intentos en otras alturas. Antes, el presupuesto podía agotarse en los primeros anillos.
- Si la apertura no es posible, la consola registra `[Apertura 1.60.1]`, ID del boss, posición, escalas intentadas y restricciones encontradas. Se distinguen bedrock, terreno protegido, PvP/arena no permitidos, cambios cancelados por otros plugins, chunks no cargados, límites del mundo, teletransporte cancelado y problemas del registro de restauración.

La bedrock y las protecciones continúan intactas. La reducción de tamaño no permite entrar en una región que prohíbe el combate ni forzar cambios de bloques cancelados. El huevo se conserva si no hay una apertura válida.

## Configuración por boss

```json
{
  "combat": {
    "hatching": {
      "searchRadius": 6,
      "maxCandidates": 128,
      "allowClearing": true,
      "compactFallback": true,
      "minimumScale": 0.25
    }
  }
}
```

`minimumScale` es un límite de último recurso, no el tamaño habitual. Se utiliza solo si fallan las escalas anteriores. Se respeta el mínimo elegido por el administrador. Desactivar `compactFallback` o `compactBody` evita las reducciones automáticas de apertura. Los campos que falten se añaden a los JSON sin sobrescribir los valores existentes.

Se mantienen las auras de 1.60.0, separadas del cuerpo y sin límite de cantidad de espectadores dentro del alcance configurado.

## Instalación y comprobación de versión

Detén el servidor, deja solamente `CazaJefes-1.60.1-20261205.jar` como JAR de CazaJefes dentro de `plugins` y arranca de nuevo. Conserva PacketEvents, NBTAPI y las demás dependencias. Evita `/reload`. `/version CazaJefes` debe indicar **1.60.1**; los nuevos errores de apertura incluyen también esa versión para identificar un JAR antiguo.

## Validación

Compilan los cuatro módulos y pasan **434 pruebas JUnit**: 59 de IA y 375 del plugin. Las nuevas pruebas ejercitan la reducción de un boss grande para abrirse en una cueva protegida de dos bloques de altura sin modificar bloques, cuerpos nativos grandes, tamaño preferido conservado cuando hay espacio, búsqueda hasta seis bloques, mínimos configurados, intentos acotados y diagnósticos distintos para eventos cancelados y fallos de restauración.

La construcción usa JDK 21 `javac` y `JUnitCore` con dependencias locales. No se realizó una nueva comprobación en Paper con clientes reales porque el entorno no permite las conexiones locales necesarias. Estas pruebas no sustituyen la comprobación visual en el servidor del usuario.
