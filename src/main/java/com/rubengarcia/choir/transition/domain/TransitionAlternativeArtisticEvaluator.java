package com.rubengarcia.choir.transition.domain;

import static com.rubengarcia.choir.transition.domain.TransitionArtisticMetricNonEvaluabilityReason.COMMON_TO_ALL_ALTERNATIVES;
import static com.rubengarcia.choir.transition.domain.TransitionArtisticMetricNonEvaluabilityReason.FUNCTIONAL_DEFINITION_MISSING;
import static com.rubengarcia.choir.transition.domain.TransitionArtisticMetricNonEvaluabilityReason.REAL_TRAJECTORIES_NOT_DEFINED;
import static com.rubengarcia.choir.transition.domain.TransitionArtisticMetricNonEvaluabilityReason.SECTION_CONTINUITY_RULE_MISSING;

import java.util.List;
import java.util.Optional;

public final class TransitionAlternativeArtisticEvaluator {

    public TransitionAlternativeArtisticAssessment evaluate(
            TransitionCoordinationAlternative alternative) {
        if (alternative == null) {
            throw new IllegalArgumentException(
                    "La alternativa de coordinación es obligatoria");
        }

        return new TransitionAlternativeArtisticAssessment(
                alternative,
                List.of(
                        notEvaluable(
                                TransitionArtisticMetricCriterion.DISTANCE,
                                COMMON_TO_ALL_ALTERNATIVES),
                        notEvaluable(
                                TransitionArtisticMetricCriterion.CROSSINGS,
                                REAL_TRAJECTORIES_NOT_DEFINED),
                        notEvaluable(
                                TransitionArtisticMetricCriterion.COMPACTNESS,
                                FUNCTIONAL_DEFINITION_MISSING),
                        notEvaluable(
                                TransitionArtisticMetricCriterion.SECTION_CONTINUITY,
                                SECTION_CONTINUITY_RULE_MISSING)));
    }

    private static TransitionArtisticMetricAssessment notEvaluable(
            TransitionArtisticMetricCriterion criterion,
            TransitionArtisticMetricNonEvaluabilityReason reason) {
        return new TransitionArtisticMetricAssessment(
                criterion,
                TransitionArtisticMetricEvaluability.NOT_EVALUABLE,
                Optional.empty(),
                Optional.empty(),
                Optional.of(reason));
    }
}
