package hu.mindtechapps.foodorder.domain;

import java.util.Set;

public enum OrderStatus {

    RECEIVED,
    PREPARING,
    READY,
    DELIVERED;

    private Set<OrderStatus> allowedTransitions() {
        return switch (this) {
            case RECEIVED -> Set.of(PREPARING);
            case PREPARING -> Set.of(READY);
            case READY -> Set.of(DELIVERED);
            case DELIVERED -> Set.of();
        };
    }

    public boolean canTransitionTo(OrderStatus target) {
        return allowedTransitions().contains(target);
    }
}
