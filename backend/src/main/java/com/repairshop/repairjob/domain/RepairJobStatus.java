package com.repairshop.repairjob.domain;

public enum RepairJobStatus {
    INTAKE,
    DIAGNOSING,
    AWAITING_APPROVAL,
    APPROVED,
    IN_PROGRESS,
    READY_FOR_PICKUP,
    COMPLETED,
    CANCELLED;

    public boolean canTransitionTo(RepairJobStatus next) {
        return switch (this) {
            case INTAKE -> next == DIAGNOSING || next == CANCELLED;
            case DIAGNOSING -> next == AWAITING_APPROVAL || next == CANCELLED;
            case AWAITING_APPROVAL -> next == APPROVED || next == DIAGNOSING || next == CANCELLED;
            case APPROVED -> next == IN_PROGRESS || next == CANCELLED;
            case IN_PROGRESS -> next == READY_FOR_PICKUP;
            case READY_FOR_PICKUP -> next == IN_PROGRESS || next == COMPLETED;
            case COMPLETED, CANCELLED -> false;
        };
    }
}
