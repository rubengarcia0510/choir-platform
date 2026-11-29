package com.rubengarcia.choir.transition;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.rubengarcia.choir.transition.domain.TransitionAlternativeEvaluability;
import com.rubengarcia.choir.transition.domain.TransitionAlternativeStructuralRanker;
import com.rubengarcia.choir.transition.domain.TransitionCoordinationAlternative;
import com.rubengarcia.choir.transition.domain.TransitionCoordinationGroup;
import com.rubengarcia.choir.transition.domain.TransitionCoordinationPattern;
import com.rubengarcia.choir.transition.domain.TransitionMovementReference;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import org.junit.jupiter.api.Test;

class TransitionAlternativeStructuralRankerTests {

    private final TransitionAlternativeStructuralRanker ranker =
            new TransitionAlternativeStructuralRanker();

    @Test
    void ranksAlternativesWithFewerGroupsFirst() {
        TransitionCoordinationAlternative sequential =
                alternative(
                        TransitionCoordinationPattern.SEQUENTIAL,
                        TransitionAlternativeEvaluability.NOT_EVALUATED,
                        List.of(
                                List.of(reference(10, 1)),
                                List.of(reference(11, 1)),
                                List.of(reference(12, 1))));

        TransitionCoordinationAlternative simultaneous =
                alternative(
                        TransitionCoordinationPattern.SIMULTANEOUS,
                        TransitionAlternativeEvaluability.NOT_EVALUATED,
                        List.of(List.of(
                                reference(10, 1),
                                reference(11, 1),
                                reference(12, 1))));

        assertThat(ranker.rank(List.of(sequential, simultaneous)))
                .containsExactly(simultaneous, sequential);
    }

    @Test
    void prioritizesSimultaneousPatternWhenGroupCountsAreEqual() {
        TransitionCoordinationAlternative sequential =
                alternative(
                        TransitionCoordinationPattern.SEQUENTIAL,
                        TransitionAlternativeEvaluability.NOT_EVALUATED,
                        List.of(List.of(reference(10, 1))));

        TransitionCoordinationAlternative simultaneous =
                alternative(
                        TransitionCoordinationPattern.SIMULTANEOUS,
                        TransitionAlternativeEvaluability.NOT_EVALUATED,
                        List.of(List.of(reference(11, 1))));

        assertThat(ranker.rank(List.of(sequential, simultaneous)))
                .containsExactly(simultaneous, sequential);
    }

    @Test
    void preservesInputOrderWhenStructuralCriteriaAreEqual() {
        TransitionCoordinationAlternative first =
                alternative(
                        TransitionCoordinationPattern.SIMULTANEOUS,
                        TransitionAlternativeEvaluability.NOT_EVALUATED,
                        List.of(List.of(reference(10, 1))));

        TransitionCoordinationAlternative second =
                alternative(
                        TransitionCoordinationPattern.SIMULTANEOUS,
                        TransitionAlternativeEvaluability.NOT_EVALUABLE,
                        List.of(List.of(
                                reference(10, 1),
                                reference(11, 1))));

        List<TransitionCoordinationAlternative> ranked =
                ranker.rank(List.of(first, second));

        assertThat(ranked).containsExactly(first, second);
    }

    @Test
    void doesNotUseMovementCountAsAnAdditionalRankingCriterion() {
        TransitionCoordinationAlternative withMoreMovements =
                alternative(
                        TransitionCoordinationPattern.SIMULTANEOUS,
                        TransitionAlternativeEvaluability.NOT_EVALUATED,
                        List.of(List.of(
                                reference(10, 1),
                                reference(11, 1),
                                reference(12, 1))));

        TransitionCoordinationAlternative withFewerMovements =
                alternative(
                        TransitionCoordinationPattern.SIMULTANEOUS,
                        TransitionAlternativeEvaluability.NOT_EVALUATED,
                        List.of(List.of(reference(20, 1))));

        assertThat(ranker.rank(List.of(
                withMoreMovements,
                withFewerMovements)))
                .containsExactly(withMoreMovements, withFewerMovements);
    }

    @Test
    void doesNotUseEvaluabilityToChangeStructuralRanking() {
        TransitionCoordinationAlternative notEvaluated =
                alternative(
                        TransitionCoordinationPattern.SIMULTANEOUS,
                        TransitionAlternativeEvaluability.NOT_EVALUATED,
                        List.of(List.of(reference(10, 1))));

        TransitionCoordinationAlternative notEvaluable =
                alternative(
                        TransitionCoordinationPattern.SIMULTANEOUS,
                        TransitionAlternativeEvaluability.NOT_EVALUABLE,
                        List.of(List.of(reference(20, 1))));

        assertThat(ranker.rank(List.of(notEvaluated, notEvaluable)))
                .containsExactly(notEvaluated, notEvaluable);
    }

    @Test
    void returnsAnEmptyListWhenThereAreNoAlternatives() {
        assertThat(ranker.rank(List.of())).isEmpty();
    }

    @Test
    void returnsTheSameRankingForTheSameInput() {
        List<TransitionCoordinationAlternative> alternatives =
                List.of(
                        alternative(
                                TransitionCoordinationPattern.SEQUENTIAL,
                                TransitionAlternativeEvaluability.NOT_EVALUATED,
                                List.of(
                                        List.of(reference(10, 1)),
                                        List.of(reference(11, 1)))),
                        alternative(
                                TransitionCoordinationPattern.SIMULTANEOUS,
                                TransitionAlternativeEvaluability.NOT_EVALUATED,
                                List.of(List.of(
                                        reference(10, 1),
                                        reference(11, 1)))));

        assertThat(ranker.rank(alternatives))
                .isEqualTo(ranker.rank(alternatives));
    }

    @Test
    void doesNotModifyTheInputList() {
        TransitionCoordinationAlternative sequential =
                alternative(
                        TransitionCoordinationPattern.SEQUENTIAL,
                        TransitionAlternativeEvaluability.NOT_EVALUATED,
                        List.of(
                                List.of(reference(10, 1)),
                                List.of(reference(11, 1))));

        TransitionCoordinationAlternative simultaneous =
                alternative(
                        TransitionCoordinationPattern.SIMULTANEOUS,
                        TransitionAlternativeEvaluability.NOT_EVALUATED,
                        List.of(List.of(
                                reference(10, 1),
                                reference(11, 1))));

        List<TransitionCoordinationAlternative> input =
                new ArrayList<>(List.of(sequential, simultaneous));

        List<TransitionCoordinationAlternative> original =
                List.copyOf(input);

        ranker.rank(input);

        assertThat(input).containsExactlyElementsOf(original);
    }

    @Test
    void returnsAnImmutableResult() {
        List<TransitionCoordinationAlternative> ranked =
                ranker.rank(List.of(
                        alternative(
                                TransitionCoordinationPattern.SIMULTANEOUS,
                                TransitionAlternativeEvaluability.NOT_EVALUATED,
                                List.of(List.of(reference(10, 1))))));

        assertThatThrownBy(() -> ranked.add(
                alternative(
                        TransitionCoordinationPattern.SIMULTANEOUS,
                        TransitionAlternativeEvaluability.NOT_EVALUATED,
                        List.of(List.of(reference(11, 1))))))
                .isInstanceOf(UnsupportedOperationException.class);
    }

    @Test
    void rejectsNullAlternativeList() {
        assertThatThrownBy(() -> ranker.rank(null))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void rejectsNullAlternativesInsideTheList() {
        List<TransitionCoordinationAlternative> alternatives =
                Arrays.asList(
                        alternative(
                                TransitionCoordinationPattern.SIMULTANEOUS,
                                TransitionAlternativeEvaluability.NOT_EVALUATED,
                                List.of(List.of(reference(10, 1)))),
                        null);

        assertThatThrownBy(() -> ranker.rank(alternatives))
                .isInstanceOf(IllegalArgumentException.class);
    }

    private TransitionCoordinationAlternative alternative(
            TransitionCoordinationPattern pattern,
            TransitionAlternativeEvaluability evaluability,
            List<List<TransitionMovementReference>> movementsByGroup) {

        List<TransitionCoordinationGroup> groups =
                movementsByGroup.stream()
                        .map(TransitionCoordinationGroup::new)
                        .toList();

        return new TransitionCoordinationAlternative(
                pattern,
                groups,
                evaluability);
    }

    private TransitionMovementReference reference(
            long singerId,
            int sequenceNumber) {

        return new TransitionMovementReference(singerId, sequenceNumber);
    }
}
