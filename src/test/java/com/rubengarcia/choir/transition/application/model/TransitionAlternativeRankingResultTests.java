package com.rubengarcia.choir.transition.application.model;

import static org.assertj.core.api.Assertions.assertThat;

import com.rubengarcia.choir.transition.domain.ConcertOptimizationPreferences;
import com.rubengarcia.choir.transition.domain.TransitionCoordinationAlternative;
import com.rubengarcia.choir.transition.domain.TransitionAlternativeArtisticAssessment;
import com.rubengarcia.choir.transition.domain.TransitionArtisticMetricAssessment;
import com.rubengarcia.choir.transition.domain.TransitionArtisticMetricCriterion;
import com.rubengarcia.choir.transition.domain.TransitionArtisticMetricEvaluability;
import com.rubengarcia.choir.transition.domain.TransitionArtisticMetricNonEvaluabilityReason;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Test;

class TransitionAlternativeRankingResultTests {

    @Test
    void structuralFallbackExplainsAllCriteriaWithoutApplyingWeights() {
        TransitionCoordinationAlternative alternative =
                org.mockito.Mockito.mock(TransitionCoordinationAlternative.class);

        List<TransitionArtisticMetricAssessment> criteria = List.of(
                assessment(
                        TransitionArtisticMetricCriterion.DISTANCE,
                        TransitionArtisticMetricNonEvaluabilityReason.COMMON_TO_ALL_ALTERNATIVES),
                assessment(
                        TransitionArtisticMetricCriterion.CROSSINGS,
                        TransitionArtisticMetricNonEvaluabilityReason.REAL_TRAJECTORIES_NOT_DEFINED),
                assessment(
                        TransitionArtisticMetricCriterion.COMPACTNESS,
                        TransitionArtisticMetricNonEvaluabilityReason.FUNCTIONAL_DEFINITION_MISSING),
                assessment(
                        TransitionArtisticMetricCriterion.SECTION_CONTINUITY,
                        TransitionArtisticMetricNonEvaluabilityReason.SECTION_CONTINUITY_RULE_MISSING));

        TransitionAlternativeCandidate candidate =
                org.mockito.Mockito.mock(TransitionAlternativeCandidate.class);

        org.mockito.Mockito.when(candidate.artisticAssessment())
                .thenReturn(new TransitionAlternativeArtisticAssessment(
                        alternative, criteria));

        var result = TransitionAlternativeRankingResult.structuralFallback(
                candidate, ConcertOptimizationPreferences.defaults());

        assertThat(result.candidate()).isSameAs(candidate);
        assertThat(result.rankingExplanation().mode())
                .isEqualTo(TransitionAlternativeRankingResult.RankingMode.STRUCTURAL_FALLBACK);
        assertThat(result.rankingExplanation().fallbackReason())
                .isEqualTo(TransitionAlternativeRankingResult.FallbackReason.NO_COMPARABLE_EVALUABLE_METRICS);

        assertThat(result.rankingExplanation().criteria())
                .hasSize(4)
                .allSatisfy(explanation -> {
                    assertThat(explanation.configuredWeight()).isEqualTo(25);
                    assertThat(explanation.evaluability())
                            .isEqualTo(TransitionArtisticMetricEvaluability.NOT_EVALUABLE);
                    assertThat(explanation.applied()).isFalse();
                    assertThat(explanation.reason()).isPresent();
                });

        assertThat(result.rankingExplanation().criteria())
                .extracting(
                        TransitionAlternativeRankingResult.CriterionExplanation::criterion,
                        explanation -> explanation.reason().orElseThrow())
                .containsExactly(
                        org.assertj.core.groups.Tuple.tuple(
                                TransitionArtisticMetricCriterion.DISTANCE,
                                TransitionArtisticMetricNonEvaluabilityReason.COMMON_TO_ALL_ALTERNATIVES),
                        org.assertj.core.groups.Tuple.tuple(
                                TransitionArtisticMetricCriterion.CROSSINGS,
                                TransitionArtisticMetricNonEvaluabilityReason.REAL_TRAJECTORIES_NOT_DEFINED),
                        org.assertj.core.groups.Tuple.tuple(
                                TransitionArtisticMetricCriterion.COMPACTNESS,
                                TransitionArtisticMetricNonEvaluabilityReason.FUNCTIONAL_DEFINITION_MISSING),
                        org.assertj.core.groups.Tuple.tuple(
                                TransitionArtisticMetricCriterion.SECTION_CONTINUITY,
                                TransitionArtisticMetricNonEvaluabilityReason.SECTION_CONTINUITY_RULE_MISSING));
    }

    private TransitionArtisticMetricAssessment assessment(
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
