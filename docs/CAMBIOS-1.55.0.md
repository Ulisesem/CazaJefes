# CazaJefes 1.55.0 — Rares y contrajuego

Los procs de armas, proyectiles y represalias de armadura se conectan con la IA personalizada de los bosses. Se conservan los IDs, recetas y objetos existentes; el equipo que cae de los bosses sigue sin rares preinstaladas.

## Efectos contra bosses

- Poison y Bleed causan daño periódico incluso contra especies no muertas que ignoran esos efectos nativos. El daño se atribuye al jugador, pasa por los eventos de daño y respeta sus cancelaciones. Poison no da el golpe mortal; Bleed sí puede hacerlo. No generan cadenas de nuevos procs.
- Slow reduce la velocidad de la IA aunque el boss tenga Haste. Confuse reduce su movilidad, en lugar de intentar simular una cámara de jugador.
- Weaken reduce el daño de la IA y de los ataques de daño fijo; Blinding reduce su daño un 15% por defecto. El mantenimiento del boss conserva estos efectos aplicados por rares.
- Pull, Launch, Breaker y los empujes de proyectiles utilizan el motor cinemático; el movimiento del boss ya no los sobrescribe.
- Disarm aplica Debilidad II durante 3 segundos contra bosses. Su equipo permanece íntegro. Contra jugadores mantiene su comportamiento de guardar el arma en un hueco libre.
- Brasas inflige quemadura de rare simulada sin retirar la inmunidad ambiental al fuego del boss.
- Spore de armadura afecta a criaturas y bosses con los que has intercambiado golpes durante los últimos 10 segundos, con distancia y línea de visión comprobadas.
- VenomStrike reconoce el Poison simulado y Pursuit reconoce el movimiento de la nueva IA.

Los efectos relacionados con comida o inventarios mantienen su aplicación a jugadores; un boss no tiene barra de comida ni inventario de jugador. Los objetos de duelo intrínsecos siguen siendo PvP.

## Counters de armadura y espada/hacha

| Counter | Interacción |
| --- | --- |
| Guard | Cuando activa, además de su reducción normal amortigua 10/20/30/40% del bonus de Combo, Pursuit, VenomStrike, RevealStrike, Skycut, Fury y ScorchStrike. No elimina el golpe base. |
| Antidote | Puede rechazar Poison y Wither de Bleed. No borra efectos anteriores. |
| Cleanse | Purifica daño periódico, Lentitud, Debilidad, Hex y Ruin; impide reaplicaciones durante 3/4/5/6 segundos. |
| Breaker | Tras recibir tres golpes del mismo rival, el contraataque borra su Combo acumulado contra ti, consume su Focus, lo repele y lo debilita. |
| Turtle / Backstab | Turtle conserva su probabilidad de anular el daño adicional por la espalda. |
| Garlic / Leech | Garlic puede impedir el robo de vida. |
| Clarity / Confuse | Reduce la duración de los efectos mentales sobre jugadores. |
| Anchor / Pull y Launch | Reduce el siguiente impulso dentro de su ventana de activación. |
| Hex / Regeneration y LastStand | Reduce la curación recibida, también la curación de bosses emitida mediante eventos. Cleanse lo elimina. |
| RevealStrike y Track / Veil | Brillo revela y prepara el daño condicionado contra objetivos invisibles o marcados. |

Las descripciones de objetos y recetas explican estas interacciones. No se añaden recetas duplicadas ni se cambia la cantidad de rares de las categorías.

## Configuración

`plugins/CazaJefes/rare-balance.json` conserva probabilidades por nivel, recargas y multiplicadores de cada rare. Añade `bossEffects` sin sobrescribir valores del administrador:

```json
{
  "bossEffects": {
    "enabled": true,
    "weaknessReductionPerLevel": 0.12,
    "blindnessDamageReduction": 0.15,
    "nauseaSpeedReduction": 0.15,
    "damageOverTimePerLevel": 0.75,
    "knockbackMultiplier": 0.75
  }
}
```

El daño periódico se procesa una vez por segundo y está limitado a 3 HP por aplicación. Las marcas se eliminan al expirar, morir, desconectarse el atacante o apagar el plugin. Recargar con `/ri reload`.

## Opciones para futuras mejoras

1. Sala de ensayo: un objetivo que muestre rare activada, counter aplicado, daño real y recarga restante; permite ajustar el balance sin arriesgar equipo.
2. Ventanas de vulnerabilidad por familia: interrumpir una cura de un mago o esquivar el hacha abre una oportunidad breve de combo.
3. Roles de grupo: Track prepara al perseguidor, Hex limita la cura del boss y Anchor protege al jugador que mantiene su atención; recompensas por aportación sin alterar la estadística del golpe final.
4. Vista de compatibilidad: seleccionar una rare en recetas muestra qué contrarresta y qué piezas la aceptan, con enlaces a los counters.

Son propuestas; no se activan en esta versión.

## Verificación

376 pruebas automatizadas pasan. En Paper 1.21.11 se comprobaron armas equipadas contra boss zombie, daño periódico sin recursión, Antidote, Cleanse y su ventana, Hex, Spore desde armadura, conservación de efectos, ralentización, impulso cinemático, cancelaciones y Poison no letal con Fuerza 100. Evidencia en `docs/validation/1.55.0-rares.json`. No es un benchmark de carga ni una prueba manual con cliente gráfico.
