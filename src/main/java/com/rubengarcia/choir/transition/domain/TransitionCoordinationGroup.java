package com.rubengarcia.choir.transition.domain;

import java.util.HashSet;
import java.util.List;

public record TransitionCoordinationGroup(
        List<TransitionMovementReference> movements) {

    public TransitionCoordinationGroup {
        movements = List.copyOf(movements);

        if (movements.isEmpty()) {
            throw new IllegalArgumentException(
                    "Un grupo de coordinación debe contener movimientos");
        }

        if (new HashSet<>(movements).size() != movements.size()) {
            throw new IllegalArgumentException(
                    "Un movimiento no puede repetirse dentro del mismo grupo");
        }
    }
}
