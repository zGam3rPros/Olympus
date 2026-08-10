# Olympus Prison — resumen de avance

Última actualización: 2026-08-10

## Estado actual

Olympus ya cuenta con un entorno local funcional para Minecraft Java 26.2. El
servidor Paper, PrisonCore, PostgreSQL, LuckPerms, EssentialsX y
EssentialsXSpawn arrancan en localhost y permiten entrar, guardar perfiles y
probar el ciclo principal de una mina Prison.

La duración de las temporadas es indefinida. Todos los valores marcados como
Balance V1 son provisionales y se encuentran en archivos YAML para facilitar su
ajuste posterior.

## Infraestructura y persistencia

- Proyecto Java 25 con Gradle Kotlin DSL y Paper 26.2.
- PostgreSQL 17 ejecutado con Docker Compose.
- HikariCP para conexiones y Flyway para migraciones de base de datos.
- Perfiles persistentes por jugador y temporada.
- Persistencia de rango, prestigio, dinero, tokens, llaves, estadísticas, mina,
  pico, encantamientos y poderes de prestigio.
- Scripts para compilar, iniciar y detener servicios, verificar la instalación
  y generar respaldos.
- Política operativa, permisos y decisiones documentadas en `docs/`.

## Progresión Prison

- Rangos Prison A-Z con costes y multiplicadores configurables.
- Sistema de rankup y prestigio del jugador.
- Economía de dinero, tokens y llaves.
- Autosell de los bloques válidos de la mina.
- Multiplicadores de rango, prestigio, VIP, fortuna y bonificaciones
  permanentes.
- Scoreboard personal con balance, tokens, prestigio, bloques minados y
  porcentaje hacia el siguiente rango.

## Minas privadas

- Creación y persistencia de una mina individual por jugador.
- Menú gráfico para `/mina`.
- Teletransporte, generación y regeneración automática al llegar al umbral
  configurado.
- Plataforma temporal de prueba y concepto visual guardado en
  `docs/designs/temporary-olympus-mine-concept.png`.
- Bordes visibles de bedrock alrededor de la zona minable.
- Barreras invisibles de seguridad para impedir caídas fuera de la plataforma.

## Pico permanente del Olimpo

- Pico de netherita único, permanente, ligado al propietario e imposible de
  duplicar mediante los flujos normales del servidor.
- Restauración automática al entrar y protección contra pérdida o uso ajeno.
- Niveles 1-1000, experiencia propia y diez prestigios del pico.
- Menús para información, encantamientos, prestigio, poderes y respec.
- Tooltip personalizado con identidad, nivel, experiencia, encantamientos,
  estilo activo, poderes y bloques destruidos.
- Eficiencia 1-100 conectada con Eficiencia vanilla hasta nivel X y Haste hasta
  nivel V.

### Encantamientos implementados

1. Eficiencia
2. Fortuna
3. Buscador de Tokens
4. Explosivo
5. Buscador de Llaves
6. Avaricia de Tokens
7. Minería Afortunada
8. Excavación
9. Bloque de la Suerte
10. Multiplicador
11. Martillo Neumático
12. Tormenta de Tokens
13. Tormenta de Llaves
14. Jackpot

Explosivo y Excavación son estilos destructivos seleccionables. Excavación
progresa por áreas horizontales 4x4, 5x5, 6x6 y 7x7. Devastación amplía el área
hasta 8x8. Los efectos de área cuentan para recompensas y progreso, respetando
los límites de la mina.

Buscador de Tokens escala de 20% a 60% por bloque válido. Avaricia aumenta la
recompensa hasta cinco tokens por activación antes de otras bonificaciones. La
barra de acción informa en cada golpe los bloques destruidos, dinero, tokens y
el efecto activado.

### Poderes de prestigio del pico

- Dominio de Tokens
- Cazador de Llaves
- Overclock
- Suerte Divina
- Devastación

## Rangos, permisos y presentación

- LuckPerms configurado como proveedor de permisos.
- Grupos de staff: Helper, Moderator, Admin y Owner.
- Grupos VIP: Semi-Dios, Poseidón, Hades y Zeus.
- Beneficios y permisos comunes de EssentialsX asignados según jerarquía.
- Prefijos combinados para progreso Prison/prestigio, VIP o staff y usuario.
- Owner se presenta como OLYMPUS.
- Tema visual común con dorado, mármol, azul y púrpura.
- Mensajes, comandos y paneles con prefijo OLYMPUS.
- Chat, bienvenida, TAB y scoreboard personalizados.
- TAB muestra el rango principal del jugador: Miembro, VIP o staff.

## Validación realizada

- Compilación completa del plugin con ShadowJar.
- Pruebas automatizadas de economía, perfiles, rangos, prestigio, VIP, minería,
  pico y recompensas.
- Prueba local de arranque de Paper y conexión a PostgreSQL.
- Pruebas manuales de ingreso, persistencia, `/mina`, autosell, compras de
  encantamientos, rangos, prefijos, scoreboard, TAB y pico permanente.

## Pendiente por decisión del Owner

- Loot definitivo de crates y recompensas diarias.
- Spawn y mapa finales; actualmente se utiliza contenido temporal.
- Anticheat externo.
- OlympusPack y recursos visuales definitivos.
- Formato canónico y validación de objetos sensibles para intercambios.
- Private Vault e intercambios completos una vez definida esa validación.
- Balance final de costes, fórmulas y probabilidades después de pruebas de carga
  y economía.
- Pruebas en una VPS de staging antes del servidor oficial.

## Próximo orden recomendado

1. Terminar las pruebas manuales de todos los encantamientos del pico.
2. Ajustar Balance V1 con mediciones de dinero, tokens, XP y bloques por minuto.
3. Completar Private Vault e intercambios seguros.
4. Diseñar crates y recompensas definitivas.
5. Preparar una VPS de staging, respaldos y pruebas de carga.
6. Crear el mapa, spawn y OlympusPack finales.
