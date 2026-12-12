# CazaJefes 1.63.0 · Figuras por criatura y corrección del atlas

## Corrección del rosa y negro

Los modelos anteriores referenciaban texturas `cazajefes:boss/...` y `cazajefes:attack/...`, situadas fuera de las carpetas que Minecraft 1.21.11 incorpora a sus atlas. El archivo PNG existía, pero el renderizador de objetos no podía encontrarlo en su atlas.

Las texturas de adornos y meteoritos pasan a **`textures/item/boss/...`** y **`textures/item/attack/...`**. Todas las caras y sus partículas referencian el mismo atlas de objetos. Se evita alterar los atlas globales o las texturas de mobs de otros paquetes.

La estructura de los atlas de referencia está en `resourcepack-source/vanilla/atlases`, tomada de [los recursos de Minecraft 1.21.11](https://github.com/misode/mcmeta/tree/1.21.11-assets/assets/minecraft/atlases). La validación ahora comprueba la pertenencia al atlas, no solo que exista el archivo.

## 59 variantes para las 168 definiciones de boss

Los cuerpos originales reciben adornos tridimensionales específicos de su criatura, con espacios abiertos para conservar la lectura de su silueta, equipo y golpes. Se mueven con ellos, se orientan con su mirada, flotan suavemente y reaccionan a la preparación y liberación de ataques.

Ejemplos:

| Criatura | Figura |
|---|---|
| Abeja | Panal dorado de siete celdas y alas rúnicas |
| Araña y araña de cueva | Telar octogonal, radios y colmillos |
| Blaze | Corona de columnas de fuego y puntas incandescentes |
| Shulker | Relicario abierto con esquinas luminosas |
| Warden | Costillas de sculk y antenas de luz |
| Evocador y bruja | Códice flotante, runas y variantes de alquimia |
| Guardianes | Iris prismático con fragmentos orbitantes |
| Ahogado | Cresta de tridente con una onda de marea |
| Magma cube y slime | Marcos segmentados y prismas de magma o gel |
| Phantom y ajolote | Alas o branquias que flanquean su cuerpo |
| Devastador e iron golem | Placas de bastión y yelmos de asedio |
| Armadillo y tortuga | Arcos de coraza y caparazones |
| Zorro, lobo y felinos | Garras, lunas y crestas de depredador |
| Mooshroom y panda | Jardines de hongos o santuario de bambú |

El catálogo completo está en `src/main/resources/visual-pack-figures.json`. Cada criatura tiene una variante registrada; algunas comparten una estructura temática con variaciones de color y geometría. No se incluye un reemplazo completo de los cuerpos por personajes con esqueletos y extremidades nuevos.

## Galería dentro de Minecraft

```text
/ri pack figuras
```

Abre una galería de tres páginas con los modelos reales del paquete. Debe haber terminado de cargar el paquete antes de abrirla. Los objetos de muestra no se pueden retirar del menú. La galería muestra el nombre y el ID de la figura para configurarla.

## Instalación y actualización automática

1. Apagar el servidor, retirar el JAR anterior y colocar el nuevo, conservando la carpeta de datos.
2. Arrancar y aceptar el paquete obligatorio cuando Minecraft lo solicite.
3. Usar `/ri pack figuras` y despertar un boss para comprobar el resultado.

La URL oficial y el hash de 1.62.1 se actualizan automáticamente a la [release de recursos 1.63.0](https://github.com/Ulisesem/CazaJefes/releases/tag/visual-pack-1.63.0). El hash nuevo obliga a descargar el contenido corregido en lugar de reutilizar la caché anterior. Los alojamientos personalizados conservan su configuración; su administrador debe actualizar el ZIP y el hash.

SHA-1: `0d45f4b9a9c54607b626d6d82b31d9455be3950c`.

## Configuración por boss

```json
"packModel": {
  "enabled": true,
  "family": "wild",
  "figure": "bee",
  "followFacing": true,
  "scale": 1.0,
  "height": 0.55,
  "rotationSpeed": 1.5
}
```

`figure: "auto"` selecciona la figura de la entidad; un ID como `bee` o `warden` fuerza esa figura. `figure: "family"` permite usar el adorno anterior de la familia, ahora con texturas corregidas. Los IDs desconocidos vuelven a la selección automática.

`followFacing` orienta la figura con el boss y añade un balanceo suave; al desactivarlo, `rotationSpeed` controla el giro continuo. La escala sigue siendo proporcional al cuerpo. La migración añade solamente las opciones que falten en los JSON existentes.

## Rendimiento y validación

Se conserva **un ItemDisplay virtual por boss**, enviado únicamente a los espectadores que terminaron de cargar el paquete. Las 59 variantes usan un máximo de **49 cubos** cada una, texturas de 16×16 y la interpolación existente de cuatro ticks. No se añaden entidades físicas para estas figuras.

`tools/validate_visual_pack.py` comprueba atlas, existencia de texturas y modelos, PNG, límites, rotaciones, mezclas de atlas, formas duplicadas y presupuesto de geometría. Se ejecuta antes de construir y publicar.

Se aprobaron **496 pruebas locales**: 74 de IA y 422 del plugin. El resultado de GitHub y del ZIP público se registra en `docs/validation/1.63.0-creature-figures.json`. Las vistas geométricas se generan con `tools/render_figure_previews.py`; no son capturas de Minecraft. Falta verificar el aspecto final desde un cliente real.

## Entrega validada

La construcción [Gradle de GitHub Actions](https://github.com/Ulisesem/CazaJefes/actions/runs/48904921581) terminó correctamente con las **496 pruebas**. El ZIP público fue publicado y su tamaño y SHA-256 coinciden con el archivo probado localmente. La comprobación visual dentro de Minecraft continúa pendiente.

