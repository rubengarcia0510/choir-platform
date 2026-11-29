package com.rubengarcia.choir.transition.domain;

import java.util.HashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;

public record TransitionCoordinationAlternative(
        TransitionCoordinationPattern pattern,
        List<TransitionCoordinationGroup> groups,
        TransitionAlternativeEvaluability evaluability) {

    public TransitionCoordinationAlternative {
        Objects.requireNonNull(pattern, "pattern");
        Objects.requireNonNull(evaluability, "evaluability");
        groups = List.copyOf(groups);

        if (groups.isEmpty()) {
            throw new IllegalArgumentException(
                    "Una alternativa debe contener al menos un grupo");
        }

        Set<TransitionMovementReference> references = new HashSet<>();

        for (TransitionCoordinationGroup group : groups) {
            for (TransitionMovementReference movement : group.movements()) {
                if (!references.add(movement)) {
                    throw new IllegalArgumentException(
                            "Un movimiento no puede pertenecer a más de un grupo");
                }
            }
        }

        if (pattern == TransitionCoordinationPattern.SIMULTANEOUS
                && groups.size() != 1) {
            throw new IllegalArgumentException(
                    "Una alternativa simultánea debe contener exactamente un grupo");
        }

        if (pattern == TransitionCoordinationPattern.SEQUENTIAL
                && groups.stream().anyMatch(group -> group.movements().size() != 1)) {
            throw new IllegalArgumentException(
                    "Cada grupo de una alternativa secuencial debe contener un movimiento");
        }
    }

    public TransitionAlternativeMetrics metrics() {
        return TransitionAlternativeMetrics.fromGroups(groups);
    }
}
