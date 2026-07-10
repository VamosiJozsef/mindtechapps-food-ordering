package hu.mindtechapps.foodorder.exception;

import hu.mindtechapps.foodorder.domain.OrderStatus;

public class InvalidStatusTransitionException extends RuntimeException {
    public InvalidStatusTransitionException(OrderStatus from, OrderStatus to) {
        super("Cannot move order from %s to %s".formatted(from, to));
    }
}
