package com.rubengarcia.choir.transition.domain;

import java.util.List;

public record TransitionAlternativeMetrics(
        int groupCount,
        int movementCount) {

    public TransitionAlternativeMetrics {
        if (groupCount < 0 || movementCount < 0) {
            throw new IllegalArgumentException(
                    "Las cantidades de grupos y movimientos no pueden ser negativas");
        }
    }

    public static TransitionAlternativeMetrics fromGroups(
            List<TransitionCoordinationGroup> groups) {

        int movementCount = 0;
        for (TransitionCoordinationGroup group : groups) {
            movementCount = Math.addExact(
                    movementCount, group.movements().size());
        }

        return new TransitionAlternativeMetrics(
                groups.size(), movementCount);
    }
}
