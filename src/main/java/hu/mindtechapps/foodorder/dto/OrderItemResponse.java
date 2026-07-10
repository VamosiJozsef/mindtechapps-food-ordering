package hu.mindtechapps.foodorder.dto;

import hu.mindtechapps.foodorder.domain.OrderItem;
import java.math.BigDecimal;

public record OrderItemResponse(
        Long id,
        Long menuItemId,
        String name,
        int quantity,
        BigDecimal unitPrice,
        BigDecimal lineTotal,
        String specialInstructions
) {
    public static OrderItemResponse from(OrderItem item) {
        return new OrderItemResponse(
                item.getId(),
                item.getMenuItem().getId(),
                item.getMenuItem().getName(),
                item.getQuantity(),
                item.getUnitPrice(),
                item.getLineTotal(),
                item.getSpecialInstructions()
        );
    }
}
