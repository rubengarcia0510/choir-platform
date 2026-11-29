# CHOIR-25 — Generar y rankear alternativas de transición

- **Estado:** Implementación backend en integración; pendiente de integración final en `develop`.
- **Fuente de verdad:** [CHOIR-25 en Jira](https://rubengarcia0510.atlassian.net/browse/CHOIR-25).
- **Rama de integración:** `feature/CHOIR-25-transition-alternatives`.
- **Dependencias:** CHOIR-20, CHOIR-24 y los datos de planificación de transición.
- **Desbloquea:** CHOIR-28 y CHOIR-117, según sus respectivos contratos.

---

## 1. Objetivo y alcance

Generar alternativas de coordinación temporal para los pasos de movimiento definidos por el director en una versión de transición.

Las alternativas representan distintas formas de organizar temporalmente los mismos movimientos. No cambian quién se mueve, las posiciones de origen o destino, ni el recorrido decidido por el director.

La implementación actual genera dos patrones:

- **Simultáneo:** todos los movimientos se coordinan en un único grupo.
- **Secuencial:** cada movimiento se coordina en un grupo independiente.

Las alternativas son candidatas calculadas en memoria. No se persisten ni generan nuevas versiones de transición.

## 2. Referencia a los movimientos originales

Cada movimiento propuesto referencia inequívocamente un paso original mediante:

- `singerId`: identificador del coreuta.
- `sequenceNumber`: número de secuencia del paso dentro de la planificación.

La combinación de ambos valores identifica el paso. No debe utilizarse únicamente `singerId`, porque un mismo coreuta puede tener varios pasos.

La generación conserva las referencias y el orden de entrada. Los timestamps y demás datos originales de los pasos no se recalculan ni modifican.

No se crean movimientos nuevos ni se omiten o duplican pasos.

## 3. Patrones de coordinación

### 3.1. Simultáneo (`SIMULTANEOUS`)

Todos los movimientos recibidos forman parte de un único grupo de coordinación.

### 3.2. Secuencial (`SEQUENTIAL`)

Cada movimiento forma su propio grupo de coordinación, respetando el orden de los pasos recibidos.

### 3.3. Límites de agrupación

Esta primera versión no genera agrupaciones intermedias.

No se agrupan coreutas por cuerda, sección vocal, identificador u otro criterio no acordado. Tampoco se generan combinaciones de coreutas diferentes.

Si no existen pasos, el generador devuelve una lista vacía: no fabrica alternativas sin movimientos.

## 4. Evaluación geométrica y limitaciones

La evaluación geométrica actual es preliminar y conservadora.

El análisis reutiliza la información disponible de planificación y los resultados del análisis de trayectorias existente. Puede conservar información sobre cruces preliminares e incidencias geométricas, pero no dispone de recorridos físicos completos para cada alternativa.

En particular:

- Un segmento recto entre origen y destino no representa necesariamente el recorrido real de un coreuta.
- No se puede inferir compatibilidad física ni seguridad a partir de esos segmentos.
- La ausencia de cruces detectados no demuestra que un recorrido sea seguro.
- No se inventan velocidades, duraciones ni tiempos de desplazamiento.
- Los recorridos siguen siendo una decisión del director.

Por estas limitaciones, las evaluaciones generadas se marcan como `NOT_EVALUABLE`.

`NOT_EVALUABLE` significa que la información disponible no permite determinar la evaluabilidad geométrica de la alternativa. No significa que no existan conflictos ni equivale a una evaluación satisfactoria.

## 5. Ranking estructural preliminar

Las alternativas se ordenan por simplicidad estructural:

1. Menor cantidad de grupos de coordinación primero.
2. En igualdad de grupos, el patrón simultáneo precede al secuencial.
3. En igualdad total, se conserva el orden relativo de entrada.

El ranking es determinístico.

Las métricas estructurales actuales incluyen:

- `groupCount`: cantidad de grupos de coordinación.
- `movementCount`: cantidad de referencias a movimientos.

El ranking no utiliza distancias, timestamps, preferencias del director ni evaluabilidad geométrica.

Por lo tanto, el orden resultante no representa una medición de seguridad, rapidez, fluidez ni calidad escénica. Es exclusivamente un orden estructural preliminar.

Las preferencias persistidas por concierto de CHOIR-26 no forman parte de este ranking.

## 6. Integración del caso de uso

El puerto de entrada es `TransitionAlternativeGenerationService`.

Su implementación es `TransitionAlternativeGenerationServiceImpl`, que recibe:

- `transitionId`
- `transitionVersionId`

La implementación obtiene el contexto de planificación y los datos asociados a la versión solicitada mediante:

- `TransitionPlanningPositionRepository.findPlanningContext(...)`
- `TransitionPlanningPositionRepository.findByTransitionVersionId(...)`
- `TransitionMovementStepRepository.findByTransitionVersionId(...)`

A partir de esos datos reutiliza el análisis de trayectorias, genera los patrones de coordinación, calcula la evaluación geométrica preliminar y aplica el ranking estructural.

La respuesta contiene candidatos (`TransitionAlternativeCandidate`) que relacionan la alternativa con su evaluación geométrica (`TransitionAlternativeGeometryAssessment`).

El caso de uso es de solo lectura respecto de la planificación original.

## 7. Persistencia e inmutabilidad

La generación de alternativas:

- No persiste candidatos ni evaluaciones.
- No crea versiones de transición.
- No modifica los pasos originales.
- No reemplaza datos de borradores.
- No altera las posiciones originales ni las decisiones del director.

La información de entrada se consulta para producir una respuesta en memoria.

La selección, aplicación y persistencia de una alternativa quedan fuera del alcance actual. Cualquier operación futura de ese tipo deberá definir su propio contrato y respetar el ciclo de vida de versiones existente.

## 8. Contrato HTTP y consumo

Esta implementación no define un endpoint HTTP para generar alternativas.

Tampoco define el contrato para que un consumidor seleccione o aplique una alternativa.

No debe asumirse que existe un endpoint `POST` ni un payload de selección hasta que se acuerde explícitamente el contrato consumidor.

La integración actual expone el caso de uso a nivel de aplicación; no implica una API pública.

## 9. Relación con otros dominios

- **CHOIR-24:** se reutiliza la información y el análisis existente sin cambiar la semántica de sus métricas ni su responsabilidad.
- **CHOIR-153:** se respeta el modelo de snapshots geométricos y su inmutabilidad. No se crean snapshots por alternativa.
- **Formation:** no se importan validadores internos de ese dominio ni se modifica su responsabilidad.
- **CHOIR-26:** las preferencias del director no se aplican al ranking estructural de esta versión.

## 10. Validación y pruebas

La implementación incorpora pruebas para:

- Invariantes de los modelos de coordinación.
- Generación simultánea y secuencial.
- Conservación de referencias y orden de los pasos.
- Varios pasos asociados al mismo coreuta.
- Entrada vacía, determinismo e inmutabilidad.
- Evaluación geométrica `NOT_EVALUABLE`.
- Ranking estructural y desempates.
- Validación de identificadores y contexto de planificación.
- Propagación de errores de repositorios.
- Ausencia de persistencia y modificaciones de la planificación original.

La validación final debe ejecutar la suite completa y verificar los perfiles de CI correspondientes a H2 y PostgreSQL.

---

## 11. Fuera de alcance

No forman parte de esta entrega:

- Seleccionar una alternativa.
- Aplicar una alternativa a un borrador.
- Persistir alternativas generadas.
- Crear versiones por candidato.
- Definir un endpoint HTTP o un contrato público de selección.
- Calcular recorridos físicos reales.
- Declarar alternativas seguras o libres de conflictos físicos.
- Inventar velocidades, duraciones o tiempos.
- Generar agrupaciones intermedias no acordadas.
- Aplicar preferencias CHOIR-26 al ranking.
