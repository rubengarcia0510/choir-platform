package com.rubengarcia.choir.transition.domain;

public record TransitionMovementReference(
        long singerId,
        int sequenceNumber) {

    public TransitionMovementReference {
        if (singerId <= 0) {
            throw new IllegalArgumentException("singerId debe ser positivo");
        }
        if (sequenceNumber <= 0) {
            throw new IllegalArgumentException("sequenceNumber debe ser positivo");
        }
    }
}
