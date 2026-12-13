# CraftWarHolograms 1.2 (Paper 1.20.1 en adelante)

Hologramas gigantes (TextDisplay) con particulas y movimiento, visibles desde muy lejos.

## Obtener el .jar
Sube el proyecto a GitHub. En la pagina principal del repositorio, a la derecha, aparece
"Releases": abre la ultima y descarga `CraftWarHolograms.jar` (seccion Assets).

## Uso rapido
    /cwh create bienvenida &6&lCraftWar
    /cwh scale bienvenida 40
    /cwh effect preset bienvenida fuego
    /cwh effect preset bienvenida corazon
    /cwh move add bienvenida flotar
    /cwh move add bienvenida girar 0.5

## Efectos
    /cwh effect add <nombre> <particula> [forma=helice count=60 r=3 ry=8 speed=0 y=0 spin=1 extra=#ff0000]
    /cwh effect preset <nombre> <preset>      (/cwh presets)
    /cwh particles   -> todas las particulas
    /cwh shapes      -> caja, circulo, aro, esfera, helice, tornado, rayo, corazon, estrella, lluvia, fuente
Ejemplos:
    /cwh effect add bienvenida end_rod forma=estrella count=80 r=5 ry=6
    /cwh effect add bienvenida dust forma=aro r=5 ry=5 extra=#FFD700
    /cwh effect add bienvenida snowflake forma=lluvia count=80 r=20 ry=15 speed=0.08

## Movimientos (se pueden combinar varios)
    /cwh move types
    /cwh move add <nombre> <tipo> [velocidad] [amplitud]
    /cwh move remove <nombre> <n> | clear | list
Ruta propia: ponte en un punto, `/cwh path add <nombre>` (repite por cada punto),
y luego `/cwh move add <nombre> ruta 1` (velocidad = x2 bloques/segundo).

## Para verlos desde MUY lejos
1. `/cwh viewrange <nombre> <x>`  -> x64 bloques (por defecto 16 = 1024).
2. `spigot.yml` -> `entity-tracking-range: display:` (subelo, ej. 512).
3. `server.properties` -> `view-distance`.
4. Cliente: "Distancia de entidades" al maximo y particulas en "Todas".

## Compatibilidad
- Servidor: **Paper** 1.20.1 o superior (probado en el codigo contra la API 1.20.1; funciona en 1.20.x y 1.21.x).
- Java: 17 o superior (1.20.5+ ya exige Java 21 en el servidor, el plugin funciona con ambos).
- Los nombres de particulas antiguos y modernos se aceptan en cualquier version
  (ej. `redstone`/`dust`, `spell_witch`/`witch`) y se guardan con el nombre moderno.
- En 1.20 y 1.20.1 los movimientos funcionan pero sin el suavizado de teletransporte (eso solo existe desde 1.20.2).
