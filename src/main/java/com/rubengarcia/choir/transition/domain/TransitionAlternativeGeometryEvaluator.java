package com.rubengarcia.choir.transition.domain;

public final class TransitionAlternativeGeometryEvaluator {

    public TransitionAlternativeGeometryAssessment evaluate(
            TransitionCoordinationAlternative alternative,
            TransitionTrajectoryAnalysis analysis) {

        if (alternative == null) {
            throw new IllegalArgumentException(
                    "La alternativa de coordinación es obligatoria");
        }

        if (analysis == null) {
            throw new IllegalArgumentException(
                    "El análisis geométrico es obligatorio");
        }

        return new TransitionAlternativeGeometryAssessment(
                alternative.pattern(),
                alternative.metrics(),
                analysis.crossings(),
                analysis.geometryIssues(),
                TransitionAlternativeEvaluability.NOT_EVALUABLE);
    }
}
