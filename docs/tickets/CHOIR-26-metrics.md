# CHOIR-26 — Contrato y evaluabilidad de métricas artísticas

- **Historia:** [CHOIR-26 — Preferencias artísticas del director](https://rubengarcia0510.atlassian.net/browse/CHOIR-26)
- **Subtarea:** [CHOIR-165 — Definir contrato y evaluabilidad de métricas artísticas](https://rubengarcia0510.atlassian.net/browse/CHOIR-165)
- **Dependencias:** CHOIR-115 (preferencias persistidas) y CHOIR-25 (alternativas de coordinación).
- **Continuación:** CHOIR-166 (cálculo de métricas) y CHOIR-167 (integración con preferencias y ranking).

## 1. Objetivo

Definir qué información puede evaluarse para los cuatro criterios artísticos de CHOIR-26, utilizando exclusivamente datos y capacidades existentes del dominio.

El contrato debe distinguir entre:

- Una métrica calculada con evidencia suficiente.
- Una métrica que no puede evaluarse con la información disponible.
- El motivo por el cual una métrica no es evaluable.

La ausencia de evidencia no equivale a un valor cero ni a una evaluación favorable.

Este documento define el contrato semántico y sus limitaciones. El contrato HTTP implementado para consultar alternativas y sus explicaciones se describe en la sección 10.

## 2. Contexto funcional

CHOIR-25 genera alternativas de coordinación temporal para los movimientos definidos por el director:

- `SIMULTANEOUS`: todos los movimientos se coordinan en un grupo.
- `SEQUENTIAL`: cada movimiento se coordina en un grupo independiente.

Las alternativas conservan los movimientos originales y sus referencias (`singerId` y `sequenceNumber`). No modifican posiciones, recorridos, coreutas ni timestamps.

El ranking actual es estructural y determinista:

1. Menor cantidad de grupos.
2. `SIMULTANEOUS` antes que `SEQUENTIAL` cuando hay empate.
3. Orden de entrada estable para los empates restantes.

No utiliza métricas artísticas ni preferencias del director.

CHOIR-115 persiste por concierto cuatro pesos: `distance`, `crossings`, `compactness` y `sectionContinuity`. La existencia de esos pesos no implica que las cuatro métricas estén disponibles ni que puedan compararse entre alternativas.

## 3. Fuentes de datos y evaluación por criterio

### 3.1. Distancia (`distance`)

**Fuente existente**

`TransitionDisplacementCalculator` calcula desplazamientos entre las posiciones de origen y destino de los coreutas. El resultado incluye, entre otros datos:

- Distancia individual.
- Distancia total.
- Máximo desplazamiento individual.
- Cantidad de coreutas en movimiento.
- Incidencias de datos.

El cálculo utiliza las posiciones de los snapshots FROM y TO y precisión decimal de seis posiciones.

**Qué permite afirmar**

Es posible calcular un desplazamiento geométrico entre snapshots para una transición, siempre que las posiciones sean válidas y estén disponibles.

**Qué no permite afirmar**

- No representa el recorrido físico realizado por un coreuta.
- No calcula el camino que el director haya decidido.
- No distingue las alternativas `SIMULTANEOUS` y `SEQUENTIAL`: ambas conservan los mismos movimientos y posiciones de origen y destino.
- No permite atribuir una distancia diferente a cada alternativa de coordinación.

**Contrato para CHOIR-25**

El desplazamiento puede conservarse como dato contextual de la transición, pero no debe presentarse como una métrica diferencial de las alternativas ni aportar una contribución distinta al ranking.

**Evaluabilidad para ponderación por alternativa:** `NOT_EVALUABLE`.

Motivo: el dato disponible es común a las alternativas y no permite compararlas por este criterio.

Unidad: distancia en las unidades del sistema de coordenadas existente. No debe etiquetarse como metros ni como tiempo o esfuerzo físico sin una conversión o definición respaldada.

### 3.2. Cruces (`crossings`)

**Fuente existente**

El análisis geométrico y de trayectorias existente puede detectar intersecciones preliminares entre segmentos construidos a partir de posiciones FROM-TO. CHOIR-25 conserva información como `preliminaryCrossings`, incidencias geométricas y evaluabilidad geométrica.

**Limitación obligatoria**

Un segmento recto entre dos posiciones no representa necesariamente el recorrido real decidido por el director.

Por lo tanto:

- Una intersección preliminar no demuestra que dos coreutas se crucen físicamente.
- La ausencia de intersecciones detectadas no demuestra que no existan cruces reales.
- No se puede afirmar seguridad física ni ausencia de conflictos.
- No se deben transformar estos hallazgos en una puntuación artística de cruces.

Los resultados geométricos preliminares pueden conservarse como diagnósticos técnicos, claramente identificados como tales, pero no como una medición de recorridos reales.

**Evaluabilidad para ponderación por alternativa:** `NOT_EVALUABLE`.

Motivo: no existen recorridos reales definidos para las alternativas que permitan evaluar cruces físicos o artísticos.

Unidad y normalización: no definidas para el criterio artístico. No debe utilizarse un conteo preliminar como sustituto.

### 3.3. Compactación (`compactness`)

**Fuentes existentes**

El dominio contiene posiciones y coordenadas de formación. Sin embargo, no existe una definición funcional aprobada de compactación para las alternativas de transición.

No está definido:

- Qué entidades deben considerarse en el cálculo.
- Si la compactación se evalúa sobre una formación, un grupo de coordinación o un instante.
- Qué geometría o ámbito debe utilizarse.
- Qué fórmula, unidad, rango o límites determinan el resultado.
- Qué dirección de preferencia debe aplicarse a la métrica.

No debe elegirse una fórmula de distancia entre coreutas, dispersión, área, densidad u otra aproximación sin una decisión funcional explícita.

**Evaluabilidad:** `NOT_EVALUABLE`.

Motivo: falta una definición funcional y matemática del criterio.

Unidad y normalización: pendientes de definición.

### 3.4. Continuidad de secciones (`sectionContinuity`)

**Fuentes existentes**

Los datos de formación pueden contener referencias a secciones vocales, pero no existe una regla funcional aprobada que defina cómo medir su continuidad durante una transición.

No está definido:

- Qué significa mantener la continuidad de una sección.
- Si se evalúa proximidad, pertenencia a grupos, orden, desplazamiento u otra propiedad.
- Qué instante o ámbito se compara.
- Cómo se tratan cambios de sección o coreutas sin sección asignada.
- Qué fórmula, unidad y dirección de preferencia corresponden.

No se deben agrupar coreutas por `voiceSectionId`, cuerda, identificador u otra propiedad para fabricar alternativas o inferir una regla artística que no fue acordada.

**Evaluabilidad:** `NOT_EVALUABLE`.

Motivo: falta una definición funcional de continuidad y de su forma de medición.

Unidad y normalización: pendientes de definición.

## 4. Contrato semántico de evaluabilidad

Toda evaluación de un criterio debe distinguir el estado de evaluabilidad del valor numérico.

Estados definidos por el contrato técnico:

| Estado | Significado |
| --- | --- |
| `EVALUABLE` | Existe evidencia suficiente y se ha aplicado una definición aprobada. |
| `NOT_EVALUABLE` | No existe evidencia suficiente o falta una definición necesaria para calcular el criterio. |

Reglas:

1. `EVALUABLE` requiere un valor calculado conforme a una definición aprobada.
2. `NOT_EVALUABLE` requiere un motivo explícito y no debe incluir un valor numérico sustituto.
3. Un dato ausente, inválido o inconsistente no se transforma en cero.
4. No se imputan valores ni se inventan valores predeterminados para métricas.
5. Una métrica `NOT_EVALUABLE` no aporta una contribución al ranking.
6. El peso configurado por el director no cambia la evaluabilidad de la métrica.
7. La evaluabilidad debe poder explicarse sin afirmar seguridad física ni calidad escénica objetiva.

### Información lógica mínima por criterio (contrato conceptual, no DTO ni API)

El contrato semántico de cada criterio debe permitir identificar:

- El criterio evaluado.
- Su estado de evaluabilidad.
- El valor, únicamente cuando sea evaluable.
- La unidad, cuando corresponda.
- El motivo de no evaluación, cuando corresponda.

La contribución ponderada no forma parte de esta etapa: solo podrá calcularse cuando exista una métrica evaluable, una normalización aprobada y una regla de ponderación compatible con CHOIR-25.

### Explicabilidad de las preferencias

El contrato semántico deberá permitir explicar, para cada criterio:

- El peso configurado por el director.
- El estado de evaluabilidad y, cuando corresponda, el motivo de no evaluación.
- El valor y la unidad, únicamente cuando exista una evaluación válida.
- El valor normalizado y la contribución ponderada, únicamente cuando existan reglas aprobadas de normalización y ponderación.

Cuando un criterio sea `NOT_EVALUABLE`, no se calculará ni se presentará una contribución numérica para ese criterio. Su peso configurado no se redistribuirá automáticamente entre los demás criterios.

Mientras no existan métricas comparables, la explicación deberá indicar que las preferencias están configuradas pero no intervienen en el ranking estructural. No se atribuirán contribuciones ni resultados artísticos al ranking de CHOIR-25.

Los nombres definitivos de propiedades, tipos serializados y ubicación dentro de una respuesta HTTP quedan pendientes del contrato consumidor. Este documento no crea un endpoint ni modifica contratos públicos existentes.

## 5. Normalización y comparación

CHOIR-115 establece pesos enteros entre 0 y 100 cuya suma debe ser exactamente 100. También establece que la comparación requiere métricas normalizadas a una escala comparable.

Con la evidencia actual no es posible definir reglas deterministas de normalización para los cuatro criterios:

| Criterio | Evidencia actual | ¿Normalizable para comparar alternativas? |
| --- | --- | --- |
| `distance` | Desplazamiento FROM-TO común a la transición | No |
| `crossings` | Intersecciones preliminares de segmentos FROM-TO | No |
| `compactness` | Sin definición funcional | No |
| `sectionContinuity` | Sin definición funcional | No |

No se debe:

- Normalizar con mínimos y máximos arbitrarios.
- Convertir datos no evaluables en cero.
- Comparar magnitudes de distinta naturaleza sin una escala aprobada.
- Redistribuir automáticamente pesos entre criterios evaluables sin una decisión funcional.
- Crear una fórmula de ranking paralela.

Hasta que existan métricas comparables, las preferencias persistidas no se aplican al ranking de CHOIR-25.

## 6. Compatibilidad con CHOIR-25

El ranking estructural actual permanece sin cambios.

Las métricas y su evaluabilidad no deben:

- Alterar el conjunto de movimientos.
- Crear agrupaciones intermedias.
- Cambiar los patrones de coordinación.
- Modificar posiciones o recorridos.
- Cambiar el orden estructural actual.
- Persistir candidatos o snapshots por alternativa.

Una futura integración deberá consumir las alternativas generadas por CHOIR-25 y respetar sus referencias e invariantes.

La información artística deberá explicar qué criterios fueron evaluables y cuáles no, sin atribuir al ranking propiedades que no mide.

## 7. Decisiones funcionales pendientes

Se requiere definición y aprobación funcional antes de implementar cálculos para los criterios que no cuentan con contrato suficiente.

1. **Distancia:** confirmar si se desea ponderar el desplazamiento entre snapshots como característica común de la transición o si se requiere una métrica basada en recorridos definidos por el director.
2. **Cruces:** definir qué constituye un cruce artístico relevante y qué representación de recorridos será la fuente válida.
3. **Compactación:** definir entidades, ámbito, fórmula, unidad, límites y dirección de preferencia.
4. **Continuidad de secciones:** definir el significado funcional de continuidad, reglas de pertenencia y forma de medición.
5. **Normalización:** aprobar una escala comparable y reglas deterministas para cada métrica que llegue a ser evaluable.
6. **Explicabilidad:** acordar cómo presentar criterios no evaluables y contribuciones cuando existan métricas comparables.

Estas decisiones no se resuelven mediante inferencias técnicas ni mediante el uso de campos existentes sin una semántica aprobada.

## 8. Responsabilidades posteriores

- **CHOIR-165:** definir fuentes, evaluabilidad, limitaciones y contrato semántico.
- **CHOIR-166:** calcular únicamente las métricas que cuenten con definición y evidencia aprobadas.
- **CHOIR-167:** integrar preferencias por concierto con métricas comparables y explicar el resultado, sin duplicar el ranking de CHOIR-25.
- **CHOIR-116:** consumir el contrato confirmado para editar preferencias y explicar el ranking.

Si una métrica sigue sin definición funcional al comenzar CHOIR-166, debe permanecer `NOT_EVALUABLE`; no se debe bloquear la integridad del resto de los criterios ni inventar una aproximación.

## 9. Criterios de aceptación de CHOIR-165

- [x] Se identificaron las fuentes existentes para los cuatro criterios.
- [x] Se documentaron las limitaciones de los datos FROM-TO.
- [x] Se distinguió el desplazamiento de snapshots de un recorrido real.
- [x] Se documentaron como no evaluables los criterios sin evidencia o definición suficiente.
- [x] Se definió el contrato semántico de evaluabilidad y tratamiento de valores ausentes.
- [x] Se documentó por qué todavía no puede definirse una normalización comparable.
- [x] Se estableció que el ranking estructural de CHOIR-25 permanece intacto.
- [x] Se identificaron las decisiones funcionales pendientes.
- [x] Se documentó el alcance para CHOIR-166 y CHOIR-167.

La documentación no implica que las decisiones funcionales pendientes estén aprobadas ni que las métricas ya estén implementadas.

## 10. Contrato HTTP de consulta de alternativas

### Endpoint

`GET /api/choirs/{choirId}/transitions/{transitionId}/versions/{transitionVersionId}/alternatives?concertId={concertId}`

Requiere una sesión autenticada y autorización sobre el coro, la versión de transición y el concierto asociado a la obra.

Parámetros:

| Parámetro | Ubicación | Descripción |
| --- | --- | --- |
| `choirId` | Path | Identificador del coro. |
| `transitionId` | Path | Identificador de la transición. |
| `transitionVersionId` | Path | Identificador de la versión de transición. |
| `concertId` | Query | Identificador del concierto para el que se consultan las alternativas y preferencias. |

### Estructura de respuesta

La respuesta contiene las alternativas generadas por CHOIR-25, cada una acompañada por su evaluación geométrica, artística y explicación del ranking.

El resultado de cada alternativa utiliza `TransitionAlternativeRankingResult`:

- `candidate`
- `rankingExplanation`

`candidate` contiene:

- `alternative`
- `geometryAssessment`
- `artisticAssessment`

`alternative` conserva la estructura de coordinación:

- `pattern`: `SIMULTANEOUS` o `SEQUENTIAL`.
- `groups`: grupos de coordinación.
- `evaluability`: estado de evaluabilidad de la alternativa.

Cada grupo contiene `movements`. Cada movimiento conserva `singerId` y `sequenceNumber`.

### Evaluación geométrica

`geometryAssessment` contiene:

- `pattern`
- `metrics`
- `preliminaryCrossings`
- `geometryIssues`
- `evaluability`

`metrics` expone:

- `groupCount`
- `movementCount`

Los hallazgos de trayectorias identifican `firstSingerId`, `secondSingerId` y `temporalConflictStatus`, cuyos estados son `CONFIRMED`, `NOT_CONCURRENT` y `NOT_EVALUABLE`.

Las incidencias geométricas identifican `code`, `stage` y `singerId`. Los códigos definidos son:

- `INVALID_SINGER_ID`
- `DUPLICATE_SINGER_POSITION`
- `INVALID_COORDINATE`
- `MISSING_COUNTERPART`

Los cruces preliminares y las incidencias geométricas son información diagnóstica. No representan recorridos físicos reales ni una evaluación de seguridad.

### Evaluación artística

`artisticAssessment` contiene:

- `alternative`
- `criteria`

Cada elemento de `criteria` utiliza `TransitionArtisticMetricAssessment` y contiene:

- `criterion`
- `evaluability`
- `value`
- `unit`
- `reason`

Los criterios definidos son:

- `DISTANCE`
- `CROSSINGS`
- `COMPACTNESS`
- `SECTION_CONTINUITY`

Los estados de evaluabilidad son `NOT_EVALUATED`, `EVALUABLE` y `NOT_EVALUABLE`.

Los motivos de no evaluabilidad definidos son:

- `COMMON_TO_ALL_ALTERNATIVES`
- `REAL_TRAJECTORIES_NOT_DEFINED`
- `FUNCTIONAL_DEFINITION_MISSING`
- `SECTION_CONTINUITY_RULE_MISSING`

`value`, `unit` y `reason` son propiedades opcionales en el modelo. Su representación JSON concreta debe mantenerse alineada con la configuración efectiva de serialización; no se debe asumir que un valor opcional ausente se representa necesariamente como `null` o que se omite.

### Explicación del ranking

`rankingExplanation` contiene:

- `mode`
- `fallbackReason`
- `preferences`
- `criteria`
- `summary`

En el modo `STRUCTURAL_FALLBACK`, la explicación indica que las métricas disponibles no permiten una comparación artística ponderada y que se conserva el ranking estructural de CHOIR-25.

Cada explicación de criterio contiene:

- `criterion`
- `configuredWeight`
- `evaluability`
- `reason`
- `applied`
- `explanation`

Los pesos proceden de las preferencias persistidas para el concierto. Los criterios no evaluables no aportan contribuciones al ranking y sus pesos no se redistribuyen automáticamente.

El motivo de fallback `NO_COMPARABLE_EVALUABLE_METRICS` identifica la ausencia de métricas comparables para aplicar las preferencias.

### Reglas para consumidores HTTP

1. El consumidor debe conservar las alternativas y sus movimientos recibidos; no debe reconstruir agrupaciones.
2. Debe distinguir el ranking estructural de una evaluación artística ponderada.
3. No debe interpretar `NOT_EVALUABLE` como un valor cero.
4. Debe mostrar los motivos de no evaluabilidad cuando estén disponibles.
5. No debe presentar los cruces preliminares como cruces físicos confirmados.
6. Debe mostrar los pesos configurados sin insinuar que fueron aplicados cuando `applied` es falso.
7. Debe tolerar propiedades opcionales ausentes o nulas según la serialización efectiva del servidor.

Esta sección documenta los nombres y estructuras del modelo implementado. La representación JSON exacta de las propiedades opcionales y los estados HTTP debe quedar respaldada por pruebas de integración del endpoint.
