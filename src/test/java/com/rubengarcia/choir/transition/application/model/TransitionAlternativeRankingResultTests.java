package com.rubengarcia.choir.transition.application.model;

import static org.assertj.core.api.Assertions.assertThat;

import com.rubengarcia.choir.transition.domain.ConcertOptimizationPreferences;
import com.rubengarcia.choir.transition.application.model.TransitionAlternativeRankingResult.CriterionExplanation;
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

    @Test
    void zeroWeightExcludesTheCriterionFromTheExplanation() {
        ConcertOptimizationPreferences preferences = new ConcertOptimizationPreferences(0, 34, 33, 33);

        TransitionAlternativeRankingResult result =
                TransitionAlternativeRankingResult.structuralFallback(candidate(), preferences);

        CriterionExplanation distance = criterion(result, TransitionArtisticMetricCriterion.DISTANCE);
        assertThat(distance.configuredWeight()).isZero();
        assertThat(distance.applied()).isFalse();
        assertThat(distance.explanation()).contains("peso configurado es 0");
        assertThat(result.rankingExplanation().preferences()).isEqualTo(preferences);
    }

    @Test
    void notEvaluableCriteriaKeepTheirConfiguredWeightsWithoutRedistribution() {
        ConcertOptimizationPreferences preferences = new ConcertOptimizationPreferences(10, 20, 30, 40);

        TransitionAlternativeRankingResult result =
                TransitionAlternativeRankingResult.structuralFallback(candidate(), preferences);

        assertThat(result.rankingExplanation().criteria())
                .extracting(CriterionExplanation::configuredWeight)
                .containsExactly(10, 20, 30, 40);
        assertThat(result.rankingExplanation().criteria())
                .allSatisfy(explanation -> {
                    assertThat(explanation.applied()).isFalse();
                    assertThat(explanation.evaluability())
                            .isEqualTo(TransitionArtisticMetricEvaluability.NOT_EVALUABLE);
                    assertThat(explanation.explanation()).contains("No se redistribuye su peso");
                });
    }

    @Test
    void structuralFallbackIsDeterministicForTheSameInput() {
        TransitionAlternativeCandidate candidate = candidate();
        ConcertOptimizationPreferences preferences = ConcertOptimizationPreferences.defaults();

        TransitionAlternativeRankingResult first =
                TransitionAlternativeRankingResult.structuralFallback(candidate, preferences);
        TransitionAlternativeRankingResult second =
                TransitionAlternativeRankingResult.structuralFallback(candidate, preferences);

        assertThat(second).isEqualTo(first);
        assertThat(second.rankingExplanation()).isEqualTo(first.rankingExplanation());
    }

    private static CriterionExplanation criterion(
            TransitionAlternativeRankingResult result, TransitionArtisticMetricCriterion criterion) {
        return result.rankingExplanation().criteria().stream()
                .filter(explanation -> explanation.criterion() == criterion)
                .findFirst()
                .orElseThrow();
    }

    private static TransitionAlternativeCandidate candidate() {
        TransitionAlternativeCandidate candidate =
                org.mockito.Mockito.mock(TransitionAlternativeCandidate.class);
        TransitionCoordinationAlternative alternative =
                org.mockito.Mockito.mock(TransitionCoordinationAlternative.class);
        org.mockito.Mockito.when(candidate.artisticAssessment()).thenReturn(
                new TransitionAlternativeArtisticAssessment(alternative, List.of(
                        notEvaluable(TransitionArtisticMetricCriterion.DISTANCE,
                                TransitionArtisticMetricNonEvaluabilityReason.COMMON_TO_ALL_ALTERNATIVES),
                        notEvaluable(TransitionArtisticMetricCriterion.CROSSINGS,
                                TransitionArtisticMetricNonEvaluabilityReason.REAL_TRAJECTORIES_NOT_DEFINED),
                        notEvaluable(TransitionArtisticMetricCriterion.COMPACTNESS,
                                TransitionArtisticMetricNonEvaluabilityReason.FUNCTIONAL_DEFINITION_MISSING),
                        notEvaluable(TransitionArtisticMetricCriterion.SECTION_CONTINUITY,
                                TransitionArtisticMetricNonEvaluabilityReason.SECTION_CONTINUITY_RULE_MISSING))));
        return candidate;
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
