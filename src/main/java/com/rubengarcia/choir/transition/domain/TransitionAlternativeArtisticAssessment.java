package com.rubengarcia.choir.transition.domain;

import java.util.EnumSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;

public record TransitionAlternativeArtisticAssessment(
        TransitionCoordinationAlternative alternative,
        List<TransitionArtisticMetricAssessment> criteria) {

    public TransitionAlternativeArtisticAssessment {
        Objects.requireNonNull(alternative, "alternative");
        criteria = List.copyOf(criteria);

        Set<TransitionArtisticMetricCriterion> assessedCriteria =
                EnumSet.noneOf(TransitionArtisticMetricCriterion.class);

        for (TransitionArtisticMetricAssessment assessment : criteria) {
            Objects.requireNonNull(assessment, "criterion assessment");
            if (!assessedCriteria.add(assessment.criterion())) {
                throw new IllegalArgumentException(
                        "No se puede evaluar dos veces el mismo criterio");
            }
        }

        if (!assessedCriteria.equals(EnumSet.allOf(TransitionArtisticMetricCriterion.class))) {
            throw new IllegalArgumentException(
                    "La evaluación debe incluir exactamente los cuatro criterios artísticos");
        }
    }
}
