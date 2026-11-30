package com.rubengarcia.choir.transition.domain;

import java.math.BigDecimal;
import java.util.Objects;
import java.util.Optional;

public record TransitionArtisticMetricAssessment(
        TransitionArtisticMetricCriterion criterion,
        TransitionArtisticMetricEvaluability evaluability,
        Optional<BigDecimal> value,
        Optional<String> unit,
        Optional<TransitionArtisticMetricNonEvaluabilityReason> reason) {

    public TransitionArtisticMetricAssessment {
        Objects.requireNonNull(criterion, "criterion");
        Objects.requireNonNull(evaluability, "evaluability");
        Objects.requireNonNull(value, "value");
        Objects.requireNonNull(unit, "unit");
        Objects.requireNonNull(reason, "reason");

        if (evaluability == TransitionArtisticMetricEvaluability.EVALUABLE) {
            if (value.isEmpty() || reason.isPresent()) {
                throw new IllegalArgumentException(
                        "Una métrica evaluable requiere valor y no admite motivo de no evaluación");
            }
            if (unit.isPresent() && unit.get().isBlank()) {
                throw new IllegalArgumentException("La unidad no puede estar vacía");
            }
        }

        if (evaluability == TransitionArtisticMetricEvaluability.NOT_EVALUABLE) {
            if (value.isPresent() || unit.isPresent() || reason.isEmpty()) {
                throw new IllegalArgumentException(
                        "Una métrica no evaluable requiere un motivo y no admite valor ni unidad");
            }
            if (reason.get() != expectedReason(criterion)) {
                throw new IllegalArgumentException(
                        "El motivo de no evaluación no corresponde al criterio");
            }
        }
    }

    private static TransitionArtisticMetricNonEvaluabilityReason expectedReason(
            TransitionArtisticMetricCriterion criterion) {
        return switch (criterion) {
            case DISTANCE ->
                    TransitionArtisticMetricNonEvaluabilityReason.COMMON_TO_ALL_ALTERNATIVES;
            case CROSSINGS ->
                    TransitionArtisticMetricNonEvaluabilityReason.REAL_TRAJECTORIES_NOT_DEFINED;
            case COMPACTNESS ->
                    TransitionArtisticMetricNonEvaluabilityReason.FUNCTIONAL_DEFINITION_MISSING;
            case SECTION_CONTINUITY ->
                    TransitionArtisticMetricNonEvaluabilityReason.SECTION_CONTINUITY_RULE_MISSING;
        };
    }
}
