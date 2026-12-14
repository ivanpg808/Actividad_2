## Ejecución con un solo comando

| Windows | `ejecutar.bat` |
| Linux / macOS | `./ejecutar.sh` o `make run` |

Esto compila, genera las instancias si no existen (`instances/n10.json` … `n25.json`) y ejecuta los
experimentos (3 técnicas × 4 instancias × 5 réplicas).Los resultados quedan en `resultados/`.

Otros usos:

```bash
# Resolver una instancia concreta (.json) con una o todas las técnicas
ejecutar.bat resolver instances/n10.json --algo todos        # bb | geo | sa | todos
./ejecutar.sh resolver instances/n25.json --algo sa --semilla 7

# Experimentos con otros parámetros
./ejecutar.sh experimentos --replicas 5 --bb-tiempo 20000 --sa-iter 2000

# Regenerar las instancias
./ejecutar.sh generar instances
```
Uso:
```
  java -cp out Main                       -> todo: genera instancias (si faltan) y lanza los experimentos
  java -cp out Main generar [dir]         -> genera instances/n10.json ... n25.json
  java -cp out Main resolver <fichero.json> [--algo bb|geo|sa|todos] [--semilla 1] [--bb-tiempo 20000]
  java -cp out Main experimentos [--instancias instances] [--salida resultados]
                                 [--replicas 5] [--bb-tiempo 20000] [--sa-iter 2000]
```

## Estructura

```
src/
├── common/            Modelo compartido
│   ├── Json.java                  lector JSON mínimo
│   ├── Instancia.java             lectura/escritura de instancias .json
│   ├── Geometria.java             orientación, intersección de segmentos, punto en polígono, envolvente convexa
│   ├── GrafoVisibilidad.java      grafo de visibilidad + Dijkstra (caminos que rodean zonas no-fly)
│   ├── ModeloCostes.java          grafo dirigido completo con pesos <distancia, riesgo, consumo>
│   ├── EvaluadorRuta.java         decodificador: orden de destinos -> ruta con recargas + objetivos
│   ├── Solucion.java              solución y dominancia de Pareto
│   ├── ArchivoPareto.java         archivo de no dominadas (con crowding de NSGA-II)
│   └── Metricas.java              normalización, hipervolumen 2D/3D, diversidad
├── exact_bb/          RamificacionPoda.java      Branch & Bound multiobjetivo con cotas inferiores
├── geo_heuristic/     HeuristicaGeometrica.java  envolvente convexa, barrido angular, 2-opt con descruzado
├── metaheuristic/     RecocidoSimulado.java      recocido simulado multiobjetivo (Tchebycheff + archivo)
├── experimentos/      GeneradorInstancias, Experimentos (banco de pruebas), GraficasSvg
└── Main.java
instances/             dataset: n10.json, n15.json, n20.json, n25.json
resultados/            resumen.csv, ejecuciones.csv, fronteras/*.csv, graficas/*.svg
```

## Formato de instancia

```json
{
  "name": "n10",
  "hub": {"id": "H", "x": 5.0, "y": 5.0},
  "deliveries": [{"id": "D1", "x": 2.1, "y": 7.3}, ...],
  "stations":   [{"id": "S1", "x": 8.0, "y": 2.5}, ...],
  "noFly": [ [[x1,y1],[x2,y2],[x3,y3], ...], ... ],
  "sensitiveZones": [{"x": 3.0, "y": 4.0, "radius": 1.2, "weight": 2.0}, ...],
  "battery": {"capacity": 14.0},
  "wind": {"vx": 0.12, "vy": -0.08}
}
```

## Salidas

- `resultados/resumen.csv`: por instancia y técnica, tiempo medio y desviación, memoria, tamaño de
  la frontera, hipervolumen (media y desviación), diversidad y mejores valores de cada objetivo.
- `resultados/ejecuciones.csv`: una fila por réplica.
- `resultados/fronteras/`: frontera de cada técnica (réplica 1) con la ruta completa.
- `resultados/graficas/`: `tiempo_vs_n.svg` (escala log), `hipervolumen.svg`, `diversidad.svg`,
  `pareto_nXX.svg` y `mapa_nXX.svg`.


