package com.rubengarcia.choir.transition;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;

import com.rubengarcia.choir.transition.domain.TransitionAlternativeEvaluability;
import com.rubengarcia.choir.transition.domain.TransitionCoordinationAlternative;
import com.rubengarcia.choir.transition.domain.TransitionCoordinationGroup;
import com.rubengarcia.choir.transition.domain.TransitionCoordinationPattern;
import com.rubengarcia.choir.transition.domain.TransitionMovementReference;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;

class TransitionCoordinationModelTests {

    @Test
    void identifiesMovementBySingerAndSequence() {
        TransitionMovementReference first =
                new TransitionMovementReference(10, 1);
        TransitionMovementReference second =
                new TransitionMovementReference(10, 2);

        assertThat(first).isNotEqualTo(second);
        assertThat(first.singerId()).isEqualTo(10);
        assertThat(first.sequenceNumber()).isEqualTo(1);
    }

    @Test
    void rejectsInvalidMovementReferences() {
        assertThatIllegalArgumentException()
                .isThrownBy(() -> new TransitionMovementReference(0, 1));

        assertThatIllegalArgumentException()
                .isThrownBy(() -> new TransitionMovementReference(10, 0));
    }

    @Test
    void groupKeepsAnImmutableCopyOfItsMovements() {
        List<TransitionMovementReference> movements = new ArrayList<>(
                List.of(
                        new TransitionMovementReference(10, 1),
                        new TransitionMovementReference(11, 1)));

        TransitionCoordinationGroup group =
                new TransitionCoordinationGroup(movements);

        movements.clear();

        assertThat(group.movements()).hasSize(2);
        assertThat(group.movements()).containsExactly(
                new TransitionMovementReference(10, 1),
                new TransitionMovementReference(11, 1));
    }

    @Test
    void rejectsEmptyGroupsAndRepeatedMovements() {
        assertThatIllegalArgumentException()
                .isThrownBy(() -> new TransitionCoordinationGroup(List.of()));

        TransitionMovementReference movement =
                new TransitionMovementReference(10, 1);

        assertThatIllegalArgumentException()
                .isThrownBy(() -> new TransitionCoordinationGroup(
                        List.of(movement, movement)));
    }

    @Test
    void alternativeKeepsItsGroupsAndStartsNotEvaluated() {
        List<TransitionCoordinationGroup> groups = new ArrayList<>(List.of(
                new TransitionCoordinationGroup(List.of(
                        new TransitionMovementReference(10, 1))),
                new TransitionCoordinationGroup(List.of(
                        new TransitionMovementReference(11, 1))),
                new TransitionCoordinationGroup(List.of(
                        new TransitionMovementReference(10, 2)))));

        TransitionCoordinationAlternative alternative =
                new TransitionCoordinationAlternative(
                        TransitionCoordinationPattern.SEQUENTIAL,
                        groups,
                        TransitionAlternativeEvaluability.NOT_EVALUATED);

        groups.clear();

        assertThat(alternative.groups()).hasSize(3);
        assertThat(alternative.evaluability())
                .isEqualTo(TransitionAlternativeEvaluability.NOT_EVALUATED);
        assertThat(alternative.metrics().groupCount()).isEqualTo(3);
        assertThat(alternative.metrics().movementCount()).isEqualTo(3);
    }

    @Test
    void rejectsEmptyAlternativesAndMovementsRepeatedAcrossGroups() {
        assertThatIllegalArgumentException()
                .isThrownBy(() -> new TransitionCoordinationAlternative(
                        TransitionCoordinationPattern.SIMULTANEOUS,
                        List.of(),
                        TransitionAlternativeEvaluability.NOT_EVALUATED));

        TransitionMovementReference movement =
                new TransitionMovementReference(10, 1);

        assertThatIllegalArgumentException()
                .isThrownBy(() -> new TransitionCoordinationAlternative(
                        TransitionCoordinationPattern.SEQUENTIAL,
                        List.of(
                                new TransitionCoordinationGroup(List.of(movement)),
                                new TransitionCoordinationGroup(List.of(movement))),
                        TransitionAlternativeEvaluability.NOT_EVALUATED));
    }

    @Test
    void rejectsSimultaneousAlternativesWithMoreThanOneGroup() {
        assertThatIllegalArgumentException()
                .isThrownBy(() -> new TransitionCoordinationAlternative(
                        TransitionCoordinationPattern.SIMULTANEOUS,
                        List.of(
                                new TransitionCoordinationGroup(List.of(
                                        new TransitionMovementReference(10, 1))),
                                new TransitionCoordinationGroup(List.of(
                                        new TransitionMovementReference(11, 1)))),
                        TransitionAlternativeEvaluability.NOT_EVALUATED));
    }

    @Test
    void rejectsSequentialGroupsWithMoreThanOneMovement() {
        assertThatIllegalArgumentException()
                .isThrownBy(() -> new TransitionCoordinationAlternative(
                        TransitionCoordinationPattern.SEQUENTIAL,
                        List.of(
                                new TransitionCoordinationGroup(List.of(
                                        new TransitionMovementReference(10, 1),
                                        new TransitionMovementReference(11, 1)))),
                        TransitionAlternativeEvaluability.NOT_EVALUATED));
    }

    @Test
    void calculatesMetricsForSimultaneousAlternative() {
        TransitionCoordinationAlternative alternative =
                new TransitionCoordinationAlternative(
                        TransitionCoordinationPattern.SIMULTANEOUS,
                        List.of(
                                new TransitionCoordinationGroup(List.of(
                                        new TransitionMovementReference(10, 1),
                                        new TransitionMovementReference(11, 1),
                                        new TransitionMovementReference(12, 1)))),
                        TransitionAlternativeEvaluability.NOT_EVALUATED);

        assertThat(alternative.metrics().groupCount()).isEqualTo(1);
        assertThat(alternative.metrics().movementCount()).isEqualTo(3);
        assertThat(alternative.groups().getFirst().movements()).hasSize(3);
    }
}
