package com.rubengarcia.choir.transition;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;

import com.rubengarcia.choir.transition.domain.TransitionAlternativeEvaluability;
import com.rubengarcia.choir.transition.domain.TransitionAlternativeGeometryAssessment;
import com.rubengarcia.choir.transition.domain.TransitionAlternativeGeometryEvaluator;
import com.rubengarcia.choir.transition.domain.TransitionAlternativeMetrics;
import com.rubengarcia.choir.transition.domain.TransitionCoordinationAlternative;
import com.rubengarcia.choir.transition.domain.TransitionCoordinationGroup;
import com.rubengarcia.choir.transition.domain.TransitionCoordinationPattern;
import com.rubengarcia.choir.transition.domain.TransitionMovementReference;
import com.rubengarcia.choir.transition.domain.TransitionTrajectoryAnalysis;
import com.rubengarcia.choir.transition.domain.TransitionTrajectoryAnalysis.GeometryIssue;
import com.rubengarcia.choir.transition.domain.TransitionTrajectoryAnalysis.GeometryIssueCode;
import com.rubengarcia.choir.transition.domain.TransitionTrajectoryAnalysis.TemporalConflictStatus;
import com.rubengarcia.choir.transition.domain.TransitionTrajectoryAnalysis.TrajectoryFinding;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;

class TransitionAlternativeGeometryEvaluatorTests {

    private final TransitionAlternativeGeometryEvaluator evaluator =
            new TransitionAlternativeGeometryEvaluator();

    @Test
    void preservesPreliminaryCrossingsWithoutDeclaringPhysicalSafety() {
        TrajectoryFinding finding = new TrajectoryFinding(
                10, 20, TemporalConflictStatus.CONFIRMED);

        TransitionAlternativeGeometryAssessment result = evaluator.evaluate(
                simultaneousAlternative(),
                analysis(List.of(finding), List.of()));

        assertThat(result.preliminaryCrossings()).containsExactly(finding);
        assertThat(result.evaluability())
                .isEqualTo(TransitionAlternativeEvaluability.NOT_EVALUABLE);
    }

    @Test
    void remainsNotEvaluableWhenNoCrossingsAreDetected() {
        TransitionAlternativeGeometryAssessment result = evaluator.evaluate(
                simultaneousAlternative(),
                analysis(List.of(), List.of()));

        assertThat(result.preliminaryCrossings()).isEmpty();
        assertThat(result.evaluability())
                .isEqualTo(TransitionAlternativeEvaluability.NOT_EVALUABLE);
    }

    @Test
    void preservesGeometryIssuesFromTheOriginalAnalysis() {
        GeometryIssue issue = new GeometryIssue(
                GeometryIssueCode.MISSING_COUNTERPART,
                "TO",
                10L);

        TransitionAlternativeGeometryAssessment result = evaluator.evaluate(
                sequentialAlternative(),
                analysis(List.of(), List.of(issue)));

        assertThat(result.geometryIssues()).containsExactly(issue);
        assertThat(result.evaluability())
                .isEqualTo(TransitionAlternativeEvaluability.NOT_EVALUABLE);
    }

    @Test
    void reportsTheAlternativePatternAndStructuralMetrics() {
        TransitionAlternativeGeometryAssessment result = evaluator.evaluate(
                sequentialAlternative(),
                analysis(List.of(), List.of()));

        assertThat(result.pattern())
                .isEqualTo(TransitionCoordinationPattern.SEQUENTIAL);
        assertThat(result.metrics())
                .isEqualTo(new TransitionAlternativeMetrics(2, 2));
    }

    @Test
    void preservesDifferentTemporalStatusesAsPreliminaryEvidence() {
        List<TrajectoryFinding> findings = List.of(
                new TrajectoryFinding(
                        10, 20, TemporalConflictStatus.CONFIRMED),
                new TrajectoryFinding(
                        10, 30, TemporalConflictStatus.NOT_CONCURRENT),
                new TrajectoryFinding(
                        20, 30, TemporalConflictStatus.NOT_EVALUABLE));

        TransitionAlternativeGeometryAssessment result = evaluator.evaluate(
                simultaneousAlternative(),
                analysis(findings, List.of()));

        assertThat(result.preliminaryCrossings()).containsExactlyElementsOf(findings);
        assertThat(result.evaluability())
                .isEqualTo(TransitionAlternativeEvaluability.NOT_EVALUABLE);
    }

    @Test
    void returnsImmutableCopiesOfAnalysisCollections() {
        List<TrajectoryFinding> crossings = new ArrayList<>(List.of(
                new TrajectoryFinding(
                        10, 20, TemporalConflictStatus.NOT_EVALUABLE)));
        List<GeometryIssue> issues = new ArrayList<>(List.of(
                new GeometryIssue(
                        GeometryIssueCode.INVALID_COORDINATE,
                        "FROM",
                        10L)));

        TransitionAlternativeGeometryAssessment result = evaluator.evaluate(
                simultaneousAlternative(),
                analysis(crossings, issues));

        crossings.clear();
        issues.clear();

        assertThat(result.preliminaryCrossings()).hasSize(1);
        assertThat(result.geometryIssues()).hasSize(1);
        assertThat(result.preliminaryCrossings())
                .isUnmodifiable();
        assertThat(result.geometryIssues())
                .isUnmodifiable();
    }

    @Test
    void producesDeterministicResultsWithoutModifyingInputs() {
        TransitionCoordinationAlternative alternative = sequentialAlternative();
        TransitionTrajectoryAnalysis analysis = analysis(
                List.of(new TrajectoryFinding(
                        10, 20, TemporalConflictStatus.NOT_EVALUABLE)),
                List.of());

        TransitionAlternativeGeometryAssessment first =
                evaluator.evaluate(alternative, analysis);
        TransitionAlternativeGeometryAssessment second =
                evaluator.evaluate(alternative, analysis);

        assertThat(second).isEqualTo(first);
        assertThat(alternative.groups()).hasSize(2);
        assertThat(analysis.crossings()).hasSize(1);
    }

    @Test
    void rejectsNullAlternative() {
        assertThatIllegalArgumentException()
                .isThrownBy(() -> evaluator.evaluate(null, analysis(List.of(), List.of())));
    }

    @Test
    void rejectsNullAnalysis() {
        assertThatIllegalArgumentException()
                .isThrownBy(() -> evaluator.evaluate(simultaneousAlternative(), null));
    }

    @Test
    void doesNotAllowAnAssessmentToClaimPhysicalEvaluability() {
        assertThatIllegalArgumentException()
                .isThrownBy(() -> new TransitionAlternativeGeometryAssessment(
                        TransitionCoordinationPattern.SIMULTANEOUS,
                        new TransitionAlternativeMetrics(1, 2),
                        List.of(),
                        List.of(),
                        TransitionAlternativeEvaluability.EVALUABLE));
    }

    private static TransitionCoordinationAlternative simultaneousAlternative() {
        return new TransitionCoordinationAlternative(
                TransitionCoordinationPattern.SIMULTANEOUS,
                List.of(new TransitionCoordinationGroup(List.of(
                        new TransitionMovementReference(10, 1),
                        new TransitionMovementReference(20, 1)))),
                TransitionAlternativeEvaluability.NOT_EVALUATED);
    }

    private static TransitionCoordinationAlternative sequentialAlternative() {
        return new TransitionCoordinationAlternative(
                TransitionCoordinationPattern.SEQUENTIAL,
                List.of(
                        new TransitionCoordinationGroup(List.of(
                                new TransitionMovementReference(10, 1))),
                        new TransitionCoordinationGroup(List.of(
                                new TransitionMovementReference(20, 1)))),
                TransitionAlternativeEvaluability.NOT_EVALUATED);
    }

    private static TransitionTrajectoryAnalysis analysis(
            List<TrajectoryFinding> crossings,
            List<GeometryIssue> issues) {
        return new TransitionTrajectoryAnalysis(70, crossings, issues);
    }
}
