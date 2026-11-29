package com.rubengarcia.choir.transition.domain;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

public class TransitionCoordinationAlternativeGenerator {

    public List<TransitionCoordinationAlternative> generate(
            List<TransitionMovementStep> steps) {

        Objects.requireNonNull(steps, "steps");

        if (steps.isEmpty()) {
            return List.of();
        }

        List<TransitionMovementReference> movements = steps.stream()
                .map(step -> new TransitionMovementReference(
                        step.singerId(),
                        step.sequenceNumber()))
                .toList();

        TransitionCoordinationGroup simultaneousGroup =
                new TransitionCoordinationGroup(movements);

        TransitionCoordinationAlternative simultaneous =
                new TransitionCoordinationAlternative(
                        TransitionCoordinationPattern.SIMULTANEOUS,
                        List.of(simultaneousGroup),
                        TransitionAlternativeEvaluability.NOT_EVALUATED);

        List<TransitionCoordinationGroup> sequentialGroups =
                movements.stream()
                        .map(movement -> new TransitionCoordinationGroup(
                                List.of(movement)))
                        .toList();

        TransitionCoordinationAlternative sequential =
                new TransitionCoordinationAlternative(
                        TransitionCoordinationPattern.SEQUENTIAL,
                        sequentialGroups,
                        TransitionAlternativeEvaluability.NOT_EVALUATED);

        return List.of(simultaneous, sequential);
    }
}
