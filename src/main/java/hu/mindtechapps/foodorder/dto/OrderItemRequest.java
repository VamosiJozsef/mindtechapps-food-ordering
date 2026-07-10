package hu.mindtechapps.foodorder.dto;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record OrderItemRequest(
        @NotNull Long menuItemId,
        @Min(1) int quantity,
        @Size(max = 500) String specialInstructions
) {
}
