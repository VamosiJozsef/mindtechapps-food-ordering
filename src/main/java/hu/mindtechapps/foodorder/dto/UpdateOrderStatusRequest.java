package hu.mindtechapps.foodorder.dto;

import hu.mindtechapps.foodorder.domain.OrderStatus;
import jakarta.validation.constraints.NotNull;

public record UpdateOrderStatusRequest(
        @NotNull OrderStatus status
) {
}
