package com.rubengarcia.choir.transition.domain;

import com.rubengarcia.choir.transition.domain.TransitionTrajectoryAnalysis.GeometryIssue;
import com.rubengarcia.choir.transition.domain.TransitionTrajectoryAnalysis.TrajectoryFinding;
import java.util.List;
import java.util.Objects;

public record TransitionAlternativeGeometryAssessment(
        TransitionCoordinationPattern pattern,
        TransitionAlternativeMetrics metrics,
        List<TrajectoryFinding> preliminaryCrossings,
        List<GeometryIssue> geometryIssues,
        TransitionAlternativeEvaluability evaluability) {

    public TransitionAlternativeGeometryAssessment {
        Objects.requireNonNull(pattern, "pattern");
        Objects.requireNonNull(metrics, "metrics");
        Objects.requireNonNull(evaluability, "evaluability");

        preliminaryCrossings = List.copyOf(preliminaryCrossings);
        geometryIssues = List.copyOf(geometryIssues);

        if (evaluability != TransitionAlternativeEvaluability.NOT_EVALUABLE) {
            throw new IllegalArgumentException(
                    "La geometría preliminar no permite determinar seguridad física");
        }
    }
}
