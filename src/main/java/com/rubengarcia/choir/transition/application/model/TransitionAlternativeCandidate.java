package com.rubengarcia.choir.transition.application.model;

import com.rubengarcia.choir.transition.domain.TransitionAlternativeArtisticAssessment;
import com.rubengarcia.choir.transition.domain.TransitionAlternativeGeometryAssessment;
import com.rubengarcia.choir.transition.domain.TransitionCoordinationAlternative;
import java.util.Objects;

public record TransitionAlternativeCandidate(
        TransitionCoordinationAlternative alternative,
        TransitionAlternativeGeometryAssessment geometryAssessment,
        TransitionAlternativeArtisticAssessment artisticAssessment) {

    public TransitionAlternativeCandidate {
        Objects.requireNonNull(alternative, "alternative");
        Objects.requireNonNull(geometryAssessment, "geometryAssessment");
        Objects.requireNonNull(artisticAssessment, "artisticAssessment");

        if (alternative.pattern() != geometryAssessment.pattern()
                || !alternative.metrics().equals(geometryAssessment.metrics())) {
            throw new IllegalArgumentException(
                    "La evaluación geométrica debe corresponder a la alternativa");
        }

        if (artisticAssessment.alternative() != alternative) {
            throw new IllegalArgumentException(
                    "La evaluación artística debe corresponder a la alternativa");
        }
    }
}
