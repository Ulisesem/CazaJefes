# CazaJefes 1.62.1 · Paquete obligatorio y automático

## Instalación

Con el servidor apagado, retirar el JAR anterior de CazaJefes, colocar el nuevo y arrancar. Mantener la carpeta de datos y PacketEvents. No hace falta editar `server.properties`, instalar un servidor web ni activar `/ri pack local`.

El ZIP se publica fuera del código fuente, en la [release de recursos](https://github.com/Ulisesem/CazaJefes/releases/tag/visual-pack-1.62.1). Su [URL directa](https://github.com/Ulisesem/CazaJefes/releases/download/visual-pack-1.62.1/CazaJefes-Visual.zip) y SHA-1 ya vienen configurados. El workflow publica exclusivamente el ZIP y su hash en esa release; los JAR siguen siendo artefactos de compilación y no se añaden a carpetas del repositorio.

## Al entrar

- Se envía una solicitud obligatoria a cada jugador, incluidos los administradores.
- Minecraft muestra su confirmación inicial. Al aceptarla descarga y aplica el paquete; si el cliente ya conserva el mismo hash, reutiliza su caché.
- Rechazar el paquete, fallar su descarga o aplicación, o descartarlo desconecta al jugador con un mensaje en español.
- Aceptar o terminar la descarga todavía no cuenta como carga completa. Las auras y los modelos se habilitan únicamente al recibir `SUCCESSFULLY_LOADED` para el UUID de este paquete.
- El plazo predeterminado para completar el proceso es de 120 segundos. Repetir `/ri pack cargar` no reinicia ese plazo ni duplica solicitudes.
- Desconectarse o deshabilitar el plugin limpia las solicitudes y el temporizador. Se ignoran los estados de paquetes de otros plugins.
- La confirmación manual `/ri pack local` queda deshabilitada mientras el paquete sea obligatorio; no puede usarse para simular una carga.

La obligatoriedad no permite saltarse la confirmación del cliente: quien no lo acepte no podrá permanecer conectado. No se requiere un mod del cliente.

## Configuración y actualización de instalaciones anteriores

En `plugins/CazaJefes/cinematics.yml`:

```yaml
audio-pack:
  url: "https://github.com/Ulisesem/CazaJefes/releases/download/visual-pack-1.62.1/CazaJefes-Visual.zip"
  sha1: "010ea6ffd0cc132d084a95d8a79e1cc82e1ac983"
  required: true
  timeout-seconds: 120
```

Las instalaciones anteriores con URL vacía reciben automáticamente el enlace y el hash publicados. Se añaden `required: true` y el plazo cuando faltan, sin borrar los modelos ni otros ajustes. Un alojamiento personalizado ya configurado conserva su URL y hash; debe seguir disponible para los clientes. Reiniciar tras editar la configuración.

`/ri pack` muestra si el paquete terminó de cargar y, al administrador, el hash del paquete ofrecido. `/ri pack cargar` solicita el paquete si todavía no hay una solicitud en curso ni una carga confirmada.

## Construcción y verificación

El ZIP usa cabeceras fijas, nombres UTF-8, texto con saltos LF y entradas STORED. Gradle y `tools/package_visual_pack.py` generan los mismos bytes en Linux y Windows. Su tamaño es de **515 355 bytes** y su SHA-1 coincide con el valor incluido en el plugin. La prueba del archivo embebido evita publicar un JAR que ofrezca un hash diferente.

Se comprueban la migración, las transiciones de descarga, todos los fallos terminales, expiración, solicitudes repetidas, jugadores independientes, reconexión y limpieza. El estado de la validación está en `docs/validation/1.62.1-mandatory-pack.json`. La comprobación con clientes reales sigue pendiente.

## Resultado de validación

Compilan los cuatro módulos y pasan **491 pruebas** (74 de IA y 417 del plugin), en local y en [Gradle de GitHub Actions](https://github.com/Ulisesem/CazaJefes/actions/runs/48860829573). La publicación de recursos también terminó correctamente; el tamaño y SHA-256 del ZIP público coinciden con el archivo embebido probado localmente. No se realizó una conexión desde un cliente Minecraft real.

