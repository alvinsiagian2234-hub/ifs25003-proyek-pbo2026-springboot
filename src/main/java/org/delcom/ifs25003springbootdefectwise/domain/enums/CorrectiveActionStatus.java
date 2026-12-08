package org.delcom.ifs25003springbootdefectwise.domain.enums;

public enum CorrectiveActionStatus {
    OPEN,
    IN_PROGRESS,
    WAITING_VERIFICATION,
    VERIFIED,
    CLOSED,
    REJECTED;

    public boolean canTransitionTo(CorrectiveActionStatus target) {
        if (target == null || target == this) {
            return false;
        }
        return switch (this) {
            case OPEN -> target == IN_PROGRESS || target == REJECTED;
            case IN_PROGRESS -> target == WAITING_VERIFICATION || target == REJECTED;
            case WAITING_VERIFICATION -> target == VERIFIED || target == IN_PROGRESS || target == REJECTED;
            case VERIFIED -> target == CLOSED;
            case CLOSED -> target == OPEN;
            case REJECTED -> target == OPEN;
        };
    }
}
