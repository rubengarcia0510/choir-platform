package com.rubengarcia.choir.transition;

import static org.assertj.core.api.Assertions.assertThat;

import com.rubengarcia.choir.transition.domain.TransitionAlternativeEvaluability;
import com.rubengarcia.choir.transition.domain.TransitionCoordinationAlternative;
import com.rubengarcia.choir.transition.domain.TransitionCoordinationAlternativeGenerator;
import com.rubengarcia.choir.transition.domain.TransitionCoordinationPattern;
import com.rubengarcia.choir.transition.domain.TransitionMovementReference;
import com.rubengarcia.choir.transition.domain.TransitionMovementStep;
import java.time.OffsetDateTime;
import java.util.List;
import org.junit.jupiter.api.Test;

class TransitionCoordinationAlternativeGeneratorTests {

    private final TransitionCoordinationAlternativeGenerator generator =
            new TransitionCoordinationAlternativeGenerator();

    @Test
    void returnsNoAlternativesWhenThereAreNoMovementSteps() {
        assertThat(generator.generate(List.of())).isEmpty();
    }

    @Test
    void generatesSimultaneousAndSequentialAlternatives() {
        List<TransitionMovementStep> steps = List.of(
                step(10, 1, "MOVE"),
                step(11, 1, "TURN"),
                step(12, 1, "MOVE"));

        List<TransitionCoordinationAlternative> alternatives =
                generator.generate(steps);

        assertThat(alternatives).hasSize(2);

        TransitionCoordinationAlternative simultaneous = alternatives.get(0);
        TransitionCoordinationAlternative sequential = alternatives.get(1);

        assertThat(simultaneous.pattern())
                .isEqualTo(TransitionCoordinationPattern.SIMULTANEOUS);
        assertThat(simultaneous.groups()).hasSize(1);
        assertThat(simultaneous.groups().getFirst().movements())
                .containsExactly(
                        new TransitionMovementReference(10, 1),
                        new TransitionMovementReference(11, 1),
                        new TransitionMovementReference(12, 1));

        assertThat(sequential.pattern())
                .isEqualTo(TransitionCoordinationPattern.SEQUENTIAL);
        assertThat(sequential.groups()).hasSize(3);
        assertThat(sequential.groups())
                .extracting(group -> group.movements().getFirst())
                .containsExactly(
                        new TransitionMovementReference(10, 1),
                        new TransitionMovementReference(11, 1),
                        new TransitionMovementReference(12, 1));
    }

    @Test
    void preservesDifferentSequencesForTheSameSinger() {
        List<TransitionMovementStep> steps = List.of(
                step(10, 1, "MOVE"),
                step(11, 1, "TURN"),
                step(10, 2, "MOVE"));

        List<TransitionCoordinationAlternative> alternatives =
                generator.generate(steps);

        assertThat(alternatives.get(0).groups().getFirst().movements())
                .containsExactly(
                        new TransitionMovementReference(10, 1),
                        new TransitionMovementReference(11, 1),
                        new TransitionMovementReference(10, 2));

        assertThat(alternatives.get(1).groups())
                .extracting(group -> group.movements().getFirst())
                .containsExactly(
                        new TransitionMovementReference(10, 1),
                        new TransitionMovementReference(11, 1),
                        new TransitionMovementReference(10, 2));
    }

    @Test
    void preservesInputOrderWithoutSortingTheMovementSteps() {
        List<TransitionMovementStep> steps = List.of(
                step(30, 3, "MOVE"),
                step(10, 1, "TURN"),
                step(20, 2, "MOVE"));

        List<TransitionCoordinationAlternative> alternatives =
                generator.generate(steps);

        assertThat(alternatives.get(0).groups().getFirst().movements())
                .containsExactly(
                        new TransitionMovementReference(30, 3),
                        new TransitionMovementReference(10, 1),
                        new TransitionMovementReference(20, 2));
    }

    @Test
    void doesNotModifyOriginalStepsOrTheirTimestamps() {
        OffsetDateTime firstTimestamp =
                OffsetDateTime.parse("2026-11-29T10:00:00-03:00");
        OffsetDateTime secondTimestamp =
                OffsetDateTime.parse("2026-11-29T10:00:05-03:00");

        List<TransitionMovementStep> steps = List.of(
                step(10, 1, firstTimestamp, "MOVE"),
                step(11, 1, secondTimestamp, "TURN"));

        List<TransitionMovementStep> originalSteps = List.copyOf(steps);

        generator.generate(steps);

        assertThat(steps).containsExactlyElementsOf(originalSteps);
        assertThat(steps.get(0).temporalReference()).isEqualTo(firstTimestamp);
        assertThat(steps.get(1).temporalReference()).isEqualTo(secondTimestamp);
    }

    @Test
    void marksGeneratedAlternativesAsNotEvaluated() {
        List<TransitionCoordinationAlternative> alternatives =
                generator.generate(List.of(
                        step(10, 1, "MOVE"),
                        step(11, 1, "TURN")));

        assertThat(alternatives)
                .extracting(TransitionCoordinationAlternative::evaluability)
                .containsOnly(TransitionAlternativeEvaluability.NOT_EVALUATED);
    }

    @Test
    void generatesTheSameAlternativesForTheSameInput() {
        List<TransitionMovementStep> steps = List.of(
                step(10, 1, "MOVE"),
                step(11, 1, "TURN"),
                step(10, 2, "MOVE"));

        List<TransitionCoordinationAlternative> first =
                generator.generate(steps);
        List<TransitionCoordinationAlternative> second =
                generator.generate(steps);

        assertThat(second).isEqualTo(first);
    }

    @Test
    void preservesEveryOriginalMovementExactlyOnceInEachAlternative() {
        List<TransitionMovementStep> steps = List.of(
                step(10, 1, "MOVE"),
                step(11, 1, "TURN"),
                step(10, 2, "MOVE"));

        List<TransitionCoordinationAlternative> alternatives =
                generator.generate(steps);

        List<TransitionMovementReference> expected = List.of(
                new TransitionMovementReference(10, 1),
                new TransitionMovementReference(11, 1),
                new TransitionMovementReference(10, 2));

        for (TransitionCoordinationAlternative alternative : alternatives) {
            assertThat(alternative.groups().stream()
                    .flatMap(group -> group.movements().stream())
                    .toList())
                    .containsExactlyElementsOf(expected);
        }
    }

    private TransitionMovementStep step(
            long singerId,
            int sequenceNumber,
            String action) {

        return step(
                singerId,
                sequenceNumber,
                OffsetDateTime.parse("2026-11-29T10:00:00-03:00"),
                action);
    }

    private TransitionMovementStep step(
            long singerId,
            int sequenceNumber,
            OffsetDateTime temporalReference,
            String action) {

        return new TransitionMovementStep(
                100,
                200,
                300,
                400,
                singerId,
                sequenceNumber,
                temporalReference,
                action);
    }
}
