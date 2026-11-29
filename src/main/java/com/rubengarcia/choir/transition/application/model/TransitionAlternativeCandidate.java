package com.rubengarcia.choir.transition.application.model;

import com.rubengarcia.choir.transition.domain.TransitionAlternativeGeometryAssessment;
import com.rubengarcia.choir.transition.domain.TransitionCoordinationAlternative;
import java.util.Objects;

public record TransitionAlternativeCandidate(
        TransitionCoordinationAlternative alternative,
        TransitionAlternativeGeometryAssessment geometryAssessment) {

    public TransitionAlternativeCandidate {
        Objects.requireNonNull(alternative, "alternative");
        Objects.requireNonNull(geometryAssessment, "geometryAssessment");

        if (alternative.pattern() != geometryAssessment.pattern()
                || !alternative.metrics().equals(geometryAssessment.metrics())) {
            throw new IllegalArgumentException(
                    "La evaluación geométrica debe corresponder a la alternativa");
        }
    }
}
