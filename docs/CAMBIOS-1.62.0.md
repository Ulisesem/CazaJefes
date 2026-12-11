# CazaJefes 1.62.0 · Forja del Umbral

Paquete visual para **Java 1.21.11**, integrado con la IA y los objetos existentes.

## Qué cambia

- Los **168 bosses** tienen `combat.packModel` en su JSON. Diez familias de modelos ornamentales tridimensionales: coronas de verdugo, flechas orbitales, runas arcanas, corriente marina, brasas, fragmentos del vacío, plumas de viento, hojas, espinas y placas de bastión. Se mantienen los cuerpos originales de las criaturas; estos modelos los rodean, no sustituyen sus esqueletos por personajes nuevos.
- Los adornos siguen la posición y los saltos, ajustan su escala al ancho del boss, giran y flotan. Durante la carga de un especial pulsan y al liberarlo se expanden brevemente. La animación observa el ataque real; no aplica daño adicional ni inicia temporizadores de combate paralelos.
- Los meteoritos reciben un núcleo de obsidiana con grietas luminosas para los espectadores que hayan cargado el paquete. La textura Base64 o el bloque configurado anteriormente sigue siendo la alternativa para los demás.
- **30 clips OGG originales**, cortos y mono: preparación, liberación y recuperación por familia. Los ataques de la IA central usan los avisos sonoros de preparación y liberación; la recuperación queda disponible para las secuencias cinematográficas existentes. Los impactos repetidos de una andanada no disparan un clip por cada flecha.
- **32 variantes de esencia**, 32 de libro, ocho materiales e iconos de navegación y equipo. Las variantes son estables por identificador de rare; distintas rares pueden compartir una variante visual. Los objetos mantienen sus nombres, niveles, datos y encantamientos.
- Fondo propio para los menús de 54 casillas del bestiario, recetas, materiales y santuario. Sus títulos conservan la fuente normal y sus iconos mantienen las posiciones y acciones existentes.
- Los objetos antiguos se actualizan mediante la migración existente de inventarios y contenedores. Sin el paquete, los objetos siguen usando su material normal. No se modifican las texturas globales de los mobs.
- Se conservan las definiciones originales de arcos, ballestas, brújulas, tridentes y pecheras en las alternativas del paquete: carga, orientación y adornos de armadura siguen funcionando.

## Instalación para probarlo

1. Detener el servidor, sustituir el JAR de CazaJefes y mantener PacketEvents instalado.
2. Añadir **CazaJefes-Visual.zip** a la carpeta `resourcepacks` del cliente y activarlo.
3. Como administrador, ejecutar `/ri pack local`. Este comando confirma que has instalado el ZIP manualmente; no descarga el paquete.
4. Abrir `/rares` y `/bestiario`, y despertar un jefe. Probar un arcanista, un blaze, un shulker y un acuático para comparar familias. Los adornos corresponden al boss despierto.
5. `/ri pack off` retira la confirmación local. `/ri pack` muestra el estado y, para administradores, el SHA-1 del ZIP extraído.

## Distribución a todos los jugadores

En cada arranque el plugin extrae su paquete en `plugins/CazaJefes/visual-pack/CazaJefes-Visual.zip` y escribe el SHA-1 en el archivo contiguo. Alojar **ese ZIP exacto** en una URL HTTPS de descarga directa. No es una página de descarga ni un enlace que requiera iniciar sesión.

Configurar `plugins/CazaJefes/cinematics.yml` y reiniciar:

```yaml
audio-pack:
  url: "https://tu-dominio.example/CazaJefes-Visual.zip"
  sha1: "COPIAR_EL_SHA1_DEL_ZIP_QUE_SE_HA_SUBIDO"
```

La clave histórica `audio-pack` ahora distribuye todo el paquete. Se ofrece al entrar; `/ri pack cargar` vuelve a ofrecerlo. El cliente debe aceptar y terminar de cargarlo. El plugin no considera cargado un paquete ajeno solo porque haya llegado un evento de éxito. `/ri pack local` es una confirmación de prueba para administradores, no un sustituto de la distribución a los demás.

El ZIP y el JAR entregados localmente pertenecen a la misma compilación. El ZIP generado por Gradle puede tener otro SHA-1 por las marcas de tiempo del archivador: usar siempre el hash del archivo que se aloja, disponible en `/ri pack`.

## Configuración

```yaml
visual-pack:
  ornaments: true
  view-distance: 40
  menu-icons: true
  menu-background: true
```

`menu-icons` controla la decoración adicional de iconos de los menús. Los modelos propios de esencias, libros y materiales forman parte de sus metadatos cosméticos y se actualizan mediante la migración de objetos existente.

En el JSON de cada boss:

```json
"combat": {
  "packModel": {
    "enabled": true,
    "family": "arcane",
    "scale": 1.0,
    "height": 0.55,
    "rotationSpeed": 1.5
  }
}
```

`scale`: multiplicador del ancho corporal; `height`: proporción de la altura; `rotationSpeed`: grados por tick. Las familias son `executioner`, `archer`, `arcane`, `tide`, `ember`, `void`, `sky`, `wild`, `venom`, `bastion`. Se validan los nombres y se acotan las dimensiones. Los JSON de servidores existentes reciben solo los campos faltantes, conservando sus ajustes.

## Rendimiento y dependencias

El renderizador propio usa **una entidad virtual ItemDisplay por boss y espectador**, sin entidades Bukkit adicionales para los adornos. Se actualiza cada cuatro ticks con interpolación de cliente. Se revisan los espectadores cada diez ticks; no hay un máximo de jugadores dentro del alcance configurado. Se retiran los modelos al desaparecer el boss, cambiar de mundo o deshabilitar el plugin. Solo se muestran a clientes con recursos confirmados.

No hace falta instalar BetterModel, ModelEngine, ItemsAdder ni un mod del cliente para esta presentación. El puente opcional de ModelEngine que ya existía permanece disponible para modelos externos; esta versión no incluye una colección de personajes con esqueletos y animaciones de extremidades nuevos.

El tamaño comprimido ronda los **245 KiB**. No se promete impacto cero: siguen existiendo costes de paquetes, animación y renderizado del cliente. El alcance es configurable y los grandes efectos de combate siguen usando sus presupuestos anteriores.

## Fuentes y construcción

- `tools/build_visual_pack.py`: autoría reproducible de pixel art, geometría y síntesis de audio; requiere Pillow y ffmpeg para volver a crear los recursos.
- `resourcepack-source/binary-assets.json`: PNG y OGG originales codificados como texto. Gradle los reconstruye sin Python ni ffmpeg.
- `resourcepack-source/vanilla`: definiciones de alternativas de [Minecraft 1.21.11, inventario de mcmeta](https://github.com/misode/mcmeta/tree/1.21.11-assets/assets/minecraft/items).
- `resourcepack`: modelos, fuentes, asociaciones y subtítulos.
- `gradle :CazaJefes:visualPack` construye el ZIP. `gradle build` lo incluye en el JAR y el workflow lo entrega como artefacto separado. No se versionan los ZIP ni los JAR.

La validación de esta entrega se registra en `docs/validation/1.62.0-visual-pack.json`. Las comprobaciones automáticas no sustituyen una prueba visual y de carga con clientes reales en Paper.

## Validación de la entrega

Compilan los cuatro módulos y pasan **482 pruebas** (74 de IA y 408 del plugin), tanto con JDK 21 local como en la construcción Gradle de [GitHub Actions](https://github.com/Ulisesem/CazaJefes/actions/runs/48854840003). El workflow entrega los cuatro JAR, el ZIP y los informes. Se verificaron las referencias de modelos y la decodificación de los 30 clips OGG. La prueba visual y de carga con clientes reales sigue pendiente.

