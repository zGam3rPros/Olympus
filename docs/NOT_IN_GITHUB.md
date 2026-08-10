# Archivos y componentes no publicados en GitHub

Última actualización: 2026-08-10

Este documento registra todo lo que existe o puede generarse en el entorno
local de Olympus pero no forma parte del repositorio. Excluir un archivo de
GitHub no lo elimina de la computadora.

## Plugins y ejecutables descargados

Los siguientes binarios locales no se publicaron directamente. Sus versiones,
URLs y hashes SHA-256 sí están versionados en
`dependencies/server-components.yml`, y `scripts/setup-vps.sh` los descarga y
verifica automáticamente:

| Componente local | Ubicación | Motivo |
| --- | --- | --- |
| Paper 26.2 | `server/paper.jar` | Binario externo descargable de PaperMC. |
| LuckPerms 5.5.71 | `server/plugins/LuckPerms-Bukkit.jar` | Plugin externo; no es código propiedad de Olympus. |
| EssentialsX 2.22.0 | `server/plugins/EssentialsX-2.22.0.jar` | Plugin externo descargable. |
| EssentialsXSpawn 2.22.0 | `server/plugins/EssentialsXSpawn-2.22.0.jar` | Plugin externo descargable. |
| PrisonCore compilado | `server/plugins/PrisonCore.jar` | Artefacto generado desde el código fuente publicado. |

Tampoco se publican archivos `.jar` futuros ubicados en `server/plugins/`, ni
los plugins internos que Paper distribuye o genera, como Spark.

## Datos y configuración interna de plugins

Se excluye todo el contenido generado dentro de estas carpetas:

- `server/plugins/LuckPerms/`: base H2, caché y configuración local de
  LuckPerms. Los grupos, prefijos y permisos principales se reconstruyen desde
  `LuckPermsBootstrap` y los scripts publicados.
- `server/plugins/Essentials/`: datos de jugadores y archivos generados de
  EssentialsX. La configuración principal y los mensajes españoles decorados
  con OLYMPUS sí están publicados de forma segura en `config-templates/`.
- `server/plugins/PrisonCore/`: copia desplegada de `config.yml`, balances y
  datos de ejecución. Las fuentes originales sí están publicadas bajo
  `prisoncore/src/main/resources/`.
- `server/plugins/bStats/`: identificadores y preferencias locales de métricas.
- `server/plugins/spark/`: configuración y datos generados por el profiler.
- Cualquier carpeta futura situada directamente dentro de `server/plugins/`.

## Mundos y datos de jugadores

No se publican los mundos generados:

- `server/world/`
- `server/world_nether/`
- `server/world_the_end/`
- `server/mines_world/`

Estos directorios pueden contener terreno, minas privadas, inventarios,
posiciones y otros datos de jugadores. El diseño conceptual temporal de la mina
sí se publicó como imagen en `docs/designs/`.

También se excluyen:

- `server/ops.json`
- `server/whitelist.json`
- `server/banned-ips.json`
- `server/banned-players.json`
- `server/usercache.json`
- `server/session.lock`

## Base de datos y respaldos

No se publicó la base PostgreSQL real ni el volumen administrado por Docker.
Por ello, GitHub no contiene perfiles, balances, tokens, rangos adquiridos,
prestigios, minas asignadas, encantamientos comprados ni transacciones reales.

Los respaldos locales `backups/*.zip` tampoco se publican. Solo se versionan el
esquema Flyway, Docker Compose y el script necesario para reconstruir y respaldar
la base.

## Herramientas de desarrollo instaladas

La carpeta `tools/` completa está excluida, incluyendo:

- JDK 25 local.
- Gradle 9.6.1 local.
- Instaladores y descargas auxiliares.

Docker Desktop, WSL, Git, GitHub CLI y Minecraft tampoco forman parte del
repositorio porque son programas instalados en la computadora.

## Archivos generados, cachés y registros

Se excluyen:

- `.gradle/` y cualquier `**/build/`.
- `.idea/`.
- `server/cache/`.
- `server/logs/` y cualquier `server/*.log`.
- `server/.paper/`, incluido el historial de la consola.
- `server/libraries/`.
- `server/versions/`.
- Archivos generados de compilación y pruebas.

Estos elementos se regeneran al descargar dependencias, compilar o iniciar el
servidor.

## Secretos y aceptación local

No se publican:

- `.env`, que puede contener la contraseña real de PostgreSQL u otros secretos.
- Credenciales de GitHub, Docker o cualquier sesión autenticada.
- `server/eula.txt`, porque la aceptación de la EULA de Minecraft debe hacerla
  personalmente cada operador en su propia instalación.

El repositorio solo contiene `.env.example` y valores locales provisionales que
no deben utilizarse como contraseñas de producción.

## Configuración del servidor que sí se publicó

Para evitar confusiones, estos archivos base sí forman parte de GitHub:

- `server/server.properties`
- `server/bukkit.yml`
- `server/spigot.yml`
- `server/commands.yml`
- `server/config/paper-global.yml`
- `server/config/paper-world-defaults.yml`

## Trabajo recomendado para hacer el entorno reproducible

El instalador reproducible para Linux ya está disponible en
`scripts/setup-vps.sh`. Antes de producción todavía se debe automatizar la
creación del servicio systemd, firewall, rotación de logs, respaldos externos y
restauración probada, sin incluir bases de datos, UUID, IP, historiales ni
secretos en GitHub.
