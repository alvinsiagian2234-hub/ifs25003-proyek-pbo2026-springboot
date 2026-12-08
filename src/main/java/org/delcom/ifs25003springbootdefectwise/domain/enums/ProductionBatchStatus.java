package org.delcom.ifs25003springbootdefectwise.domain.enums;

public enum ProductionBatchStatus {
    PLANNED,
    IN_PROGRESS,
    READY_FOR_INSPECTION,
    COMPLETED,
    CANCELLED;

    public boolean canTransitionTo(ProductionBatchStatus target, boolean isAdmin) {
        if (target == null || target == this) {
            return false;
        }
        return switch (this) {
            case PLANNED -> target == IN_PROGRESS || target == CANCELLED;
            case IN_PROGRESS -> target == READY_FOR_INSPECTION || target == CANCELLED;
            case READY_FOR_INSPECTION -> target == IN_PROGRESS || target == COMPLETED || target == CANCELLED;
            case COMPLETED -> isAdmin && target == READY_FOR_INSPECTION;
            case CANCELLED -> false;
        };
    }

    public boolean isInspectable() {
        return this == IN_PROGRESS || this == READY_FOR_INSPECTION;
    }
}
