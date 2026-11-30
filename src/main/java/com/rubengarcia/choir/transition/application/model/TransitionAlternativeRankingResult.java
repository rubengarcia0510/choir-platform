package com.rubengarcia.choir.transition.application.model;

import com.rubengarcia.choir.transition.domain.ConcertOptimizationPreferences;
import com.rubengarcia.choir.transition.domain.TransitionAlternativeArtisticAssessment;
import com.rubengarcia.choir.transition.domain.TransitionArtisticMetricAssessment;
import com.rubengarcia.choir.transition.domain.TransitionArtisticMetricCriterion;
import com.rubengarcia.choir.transition.domain.TransitionArtisticMetricEvaluability;
import com.rubengarcia.choir.transition.domain.TransitionArtisticMetricNonEvaluabilityReason;
import java.util.EnumSet;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

public record TransitionAlternativeRankingResult(
        TransitionAlternativeCandidate candidate,
        RankingExplanation rankingExplanation) {

    public TransitionAlternativeRankingResult {
        Objects.requireNonNull(candidate, "candidate");
        Objects.requireNonNull(rankingExplanation, "rankingExplanation");
    }

    public static TransitionAlternativeRankingResult structuralFallback(
            TransitionAlternativeCandidate candidate,
            ConcertOptimizationPreferences preferences) {

        Objects.requireNonNull(candidate, "candidate");
        Objects.requireNonNull(preferences, "preferences");

        TransitionAlternativeArtisticAssessment assessment =
                candidate.artisticAssessment();

        List<CriterionExplanation> explanations =
                assessment.criteria().stream()
                        .sorted((first, second) ->
                                first.criterion().compareTo(second.criterion()))
                        .map(metric -> explain(metric, preferences))
                        .toList();

        return new TransitionAlternativeRankingResult(
                candidate,
                new RankingExplanation(
                        RankingMode.STRUCTURAL_FALLBACK,
                        FallbackReason.NO_COMPARABLE_EVALUABLE_METRICS,
                        preferences,
                        explanations,
                        "Se conserva el orden estructural CHOIR-25. "
                                + "Las preferencias artísticas no modificaron "
                                + "el ranking porque no existen métricas "
                                + "evaluables y comparables. No se redistribuyeron "
                                + "pesos ni se calcularon puntuaciones."));
    }

    private static CriterionExplanation explain(
            TransitionArtisticMetricAssessment metric,
            ConcertOptimizationPreferences preferences) {

        int weight = weightFor(metric.criterion(), preferences);

        String explanation;
        if (weight == 0) {
            explanation = "Criterio excluido porque su peso configurado es 0.";
        } else if (metric.evaluability()
                == TransitionArtisticMetricEvaluability.NOT_EVALUABLE) {
            explanation = "Criterio no aplicado porque no existe una métrica "
                    + "evaluable y comparable. No se redistribuye su peso.";
        } else {
            explanation = "El valor no se aplica porque todavía no existe "
                    + "una normalización aprobada y comparable para el ranking.";
        }

        return new CriterionExplanation(
                metric.criterion(),
                weight,
                metric.evaluability(),
                metric.reason(),
                false,
                explanation);
    }

    private static int weightFor(
            TransitionArtisticMetricCriterion criterion,
            ConcertOptimizationPreferences preferences) {

        return switch (criterion) {
            case DISTANCE -> preferences.distance();
            case CROSSINGS -> preferences.crossings();
            case COMPACTNESS -> preferences.compactness();
            case SECTION_CONTINUITY -> preferences.sectionContinuity();
        };
    }

    public enum RankingMode {
        STRUCTURAL_FALLBACK
    }

    public enum FallbackReason {
        NO_COMPARABLE_EVALUABLE_METRICS
    }

    public record CriterionExplanation(
            TransitionArtisticMetricCriterion criterion,
            int configuredWeight,
            TransitionArtisticMetricEvaluability evaluability,
            Optional<TransitionArtisticMetricNonEvaluabilityReason> reason,
            boolean applied,
            String explanation) {

        public CriterionExplanation {
            Objects.requireNonNull(criterion, "criterion");
            Objects.requireNonNull(evaluability, "evaluability");
            Objects.requireNonNull(reason, "reason");
            Objects.requireNonNull(explanation, "explanation");

            if (configuredWeight < 0 || configuredWeight > 100) {
                throw new IllegalArgumentException(
                        "El peso configurado debe estar entre 0 y 100");
            }
            if (explanation.isBlank()) {
                throw new IllegalArgumentException(
                        "La explicación del criterio es obligatoria");
            }
            if (applied) {
                throw new IllegalArgumentException(
                        "El fallback estructural no aplica criterios artísticos");
            }
            if (evaluability == TransitionArtisticMetricEvaluability.NOT_EVALUABLE
                    && reason.isEmpty()) {
                throw new IllegalArgumentException(
                        "Una métrica no evaluable requiere un motivo");
            }
        }
    }

    public record RankingExplanation(
            RankingMode mode,
            FallbackReason fallbackReason,
            ConcertOptimizationPreferences preferences,
            List<CriterionExplanation> criteria,
            String summary) {

        public RankingExplanation {
            Objects.requireNonNull(mode, "mode");
            Objects.requireNonNull(fallbackReason, "fallbackReason");
            Objects.requireNonNull(preferences, "preferences");
            criteria = List.copyOf(criteria);
            Objects.requireNonNull(summary, "summary");

            EnumSet<TransitionArtisticMetricCriterion> found =
                    EnumSet.noneOf(TransitionArtisticMetricCriterion.class);

            for (CriterionExplanation criterion : criteria) {
                Objects.requireNonNull(criterion, "criterion");
                if (!found.add(criterion.criterion())) {
                    throw new IllegalArgumentException(
                            "No se puede explicar dos veces el mismo criterio");
                }
            }

            if (!found.equals(EnumSet.allOf(
                    TransitionArtisticMetricCriterion.class))) {
                throw new IllegalArgumentException(
                        "La explicación debe incluir los cuatro criterios");
            }
            if (summary.isBlank()) {
                throw new IllegalArgumentException(
                        "El resumen del ranking es obligatorio");
            }
        }
    }
}
