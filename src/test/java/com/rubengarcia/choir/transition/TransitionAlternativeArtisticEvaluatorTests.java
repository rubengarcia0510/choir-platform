package com.rubengarcia.choir.transition;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.rubengarcia.choir.transition.domain.TransitionAlternativeArtisticAssessment;
import com.rubengarcia.choir.transition.domain.TransitionAlternativeArtisticEvaluator;
import com.rubengarcia.choir.transition.domain.TransitionArtisticMetricEvaluability;
import com.rubengarcia.choir.transition.domain.TransitionArtisticMetricAssessment;
import com.rubengarcia.choir.transition.domain.TransitionArtisticMetricCriterion;
import com.rubengarcia.choir.transition.domain.TransitionArtisticMetricNonEvaluabilityReason;
import com.rubengarcia.choir.transition.domain.TransitionCoordinationAlternative;
import com.rubengarcia.choir.transition.domain.TransitionCoordinationAlternativeGenerator;
import com.rubengarcia.choir.transition.domain.TransitionMovementStep;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Test;

class TransitionAlternativeArtisticEvaluatorTests {

    private final TransitionAlternativeArtisticEvaluator evaluator =
            new TransitionAlternativeArtisticEvaluator();

    private final TransitionCoordinationAlternativeGenerator generator =
            new TransitionCoordinationAlternativeGenerator();

    @Test
    void declaresAllArtisticCriteriaAsNotEvaluableWithExplicitReasons() {
        TransitionCoordinationAlternative alternative = alternative();

        TransitionAlternativeArtisticAssessment assessment =
                evaluator.evaluate(alternative);

        assertThat(assessment.alternative()).isSameAs(alternative);
        assertThat(assessment.criteria())
                .extracting(TransitionArtisticMetricAssessment::criterion)
                .containsExactly(
                        TransitionArtisticMetricCriterion.DISTANCE,
                        TransitionArtisticMetricCriterion.CROSSINGS,
                        TransitionArtisticMetricCriterion.COMPACTNESS,
                        TransitionArtisticMetricCriterion.SECTION_CONTINUITY);

        assertThat(assessment.criteria())
                .extracting(TransitionArtisticMetricAssessment::evaluability)
                .containsOnly(TransitionArtisticMetricEvaluability.NOT_EVALUABLE);

        assertThat(assessment.criteria())
                .extracting(TransitionArtisticMetricAssessment::reason)
                .containsExactly(
                        Optional.of(
                                TransitionArtisticMetricNonEvaluabilityReason
                                        .COMMON_TO_ALL_ALTERNATIVES),
                        Optional.of(
                                TransitionArtisticMetricNonEvaluabilityReason
                                        .REAL_TRAJECTORIES_NOT_DEFINED),
                        Optional.of(
                                TransitionArtisticMetricNonEvaluabilityReason
                                        .FUNCTIONAL_DEFINITION_MISSING),
                        Optional.of(
                                TransitionArtisticMetricNonEvaluabilityReason
                                        .SECTION_CONTINUITY_RULE_MISSING));

        assertThat(assessment.criteria())
                .allSatisfy(metric -> {
                    assertThat(metric.value()).isEmpty();
                    assertThat(metric.unit()).isEmpty();
                });
    }

    @Test
    void producesTheSameAssessmentForTheSameAlternative() {
        TransitionCoordinationAlternative alternative = alternative();

        TransitionAlternativeArtisticAssessment first =
                evaluator.evaluate(alternative);
        TransitionAlternativeArtisticAssessment second =
                evaluator.evaluate(alternative);

        assertThat(second).isEqualTo(first);
    }

    @Test
    void doesNotModifyTheOriginalAlternative() {
        TransitionCoordinationAlternative alternative = alternative();
        TransitionCoordinationAlternative original = alternative;

        evaluator.evaluate(alternative);

        assertThat(alternative).isSameAs(original);
        assertThat(alternative.groups()).hasSize(1);
        assertThat(alternative.metrics().movementCount()).isEqualTo(2);
    }

    @Test
    void rejectsANullAlternative() {
        assertThatThrownBy(() -> evaluator.evaluate(null))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void rejectsAnIncompleteAssessment() {
        TransitionCoordinationAlternative alternative = alternative();

        assertThatThrownBy(() -> new TransitionAlternativeArtisticAssessment(
                        alternative,
                        List.of(evaluator.evaluate(alternative).criteria().getFirst())))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void rejectsDuplicateCriteriaInAnAssessment() {
        TransitionCoordinationAlternative alternative = alternative();
        TransitionArtisticMetricAssessment metric =
                evaluator.evaluate(alternative).criteria().getFirst();

        assertThatThrownBy(() -> new TransitionAlternativeArtisticAssessment(
                        alternative,
                        List.of(
                                metric,
                                metric,
                                evaluator.evaluate(alternative).criteria().get(1),
                                evaluator.evaluate(alternative).criteria().get(2),
                                evaluator.evaluate(alternative).criteria().get(3))))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void assessmentCriteriaAreImmutable() {
        TransitionAlternativeArtisticAssessment assessment =
                evaluator.evaluate(alternative());

        assertThatThrownBy(() -> assessment.criteria().clear())
                .isInstanceOf(UnsupportedOperationException.class);
    }


    @Test
    void rejectsANotEvaluableMetricWithoutAReason() {
        assertThatThrownBy(() -> new TransitionArtisticMetricAssessment(
                        TransitionArtisticMetricCriterion.DISTANCE,
                        TransitionArtisticMetricEvaluability.NOT_EVALUABLE,
                        Optional.empty(),
                        Optional.empty(),
                        Optional.empty()))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void rejectsANotEvaluableMetricWithAFabricatedValue() {
        assertThatThrownBy(() -> new TransitionArtisticMetricAssessment(
                        TransitionArtisticMetricCriterion.DISTANCE,
                        TransitionArtisticMetricEvaluability.NOT_EVALUABLE,
                        Optional.of(java.math.BigDecimal.ZERO),
                        Optional.empty(),
                        Optional.of(
                                TransitionArtisticMetricNonEvaluabilityReason
                                        .COMMON_TO_ALL_ALTERNATIVES)))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void rejectsAReasonThatDoesNotMatchTheCriterion() {
        assertThatThrownBy(() -> new TransitionArtisticMetricAssessment(
                        TransitionArtisticMetricCriterion.DISTANCE,
                        TransitionArtisticMetricEvaluability.NOT_EVALUABLE,
                        Optional.empty(),
                        Optional.empty(),
                        Optional.of(
                                TransitionArtisticMetricNonEvaluabilityReason
                                        .FUNCTIONAL_DEFINITION_MISSING)))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void acceptsAnEvaluableMetricWithoutAUnitWhenItIsNotApplicable() {
        TransitionArtisticMetricAssessment metric =
                new TransitionArtisticMetricAssessment(
                        TransitionArtisticMetricCriterion.COMPACTNESS,
                        TransitionArtisticMetricEvaluability.EVALUABLE,
                        Optional.of(java.math.BigDecimal.ONE),
                        Optional.empty(),
                        Optional.empty());

        assertThat(metric.evaluability())
                .isEqualTo(TransitionArtisticMetricEvaluability.EVALUABLE);
        assertThat(metric.value()).contains(java.math.BigDecimal.ONE);
        assertThat(metric.unit()).isEmpty();
        assertThat(metric.reason()).isEmpty();
    }

    private TransitionCoordinationAlternative alternative() {
        return generator.generate(List.of(
                step(10, 1, "MOVE"),
                step(11, 1, "TURN"))).getFirst();
    }

    private TransitionMovementStep step(
            long singerId,
            int sequenceNumber,
            String action) {
        return new TransitionMovementStep(
                100,
                200,
                300,
                400,
                singerId,
                sequenceNumber,
                OffsetDateTime.parse("2026-11-29T10:00:00-03:00"),
                action);
    }
}
