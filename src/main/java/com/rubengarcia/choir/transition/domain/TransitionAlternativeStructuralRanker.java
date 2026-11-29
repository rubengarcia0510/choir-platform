package com.rubengarcia.choir.transition.domain;

import java.util.ArrayList;
import java.util.List;

public final class TransitionAlternativeStructuralRanker {

    public List<TransitionCoordinationAlternative> rank(
            List<TransitionCoordinationAlternative> alternatives) {

        if (alternatives == null) {
            throw new IllegalArgumentException(
                    "La lista de alternativas es obligatoria");
        }

        List<TransitionCoordinationAlternative> ranked =
                new ArrayList<>(alternatives);

        if (ranked.stream().anyMatch(java.util.Objects::isNull)) {
            throw new IllegalArgumentException(
                    "La lista no puede contener alternativas nulas");
        }

        ranked.sort((first, second) -> {
            int groupComparison = Integer.compare(
                    first.metrics().groupCount(),
                    second.metrics().groupCount());

            if (groupComparison != 0) {
                return groupComparison;
            }

            int firstSimultaneityPriority =
                    first.pattern() == TransitionCoordinationPattern.SIMULTANEOUS
                            ? 0 : 1;

            int secondSimultaneityPriority =
                    second.pattern() == TransitionCoordinationPattern.SIMULTANEOUS
                            ? 0 : 1;

            return Integer.compare(
                    firstSimultaneityPriority,
                    secondSimultaneityPriority);
        });

        return List.copyOf(ranked);
    }
}
