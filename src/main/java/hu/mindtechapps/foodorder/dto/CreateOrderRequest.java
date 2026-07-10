package hu.mindtechapps.foodorder.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import java.util.List;

public record CreateOrderRequest(
        Long customerId,
        @NotNull Long restaurantId,
        @NotEmpty @Valid List<OrderItemRequest> items
) {
}
