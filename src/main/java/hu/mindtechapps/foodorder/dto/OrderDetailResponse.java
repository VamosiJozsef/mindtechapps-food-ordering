package hu.mindtechapps.foodorder.dto;

import hu.mindtechapps.foodorder.domain.Order;
import hu.mindtechapps.foodorder.domain.OrderStatus;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

public record OrderDetailResponse(
        Long id,
        UserResponse customer,
        RestaurantResponse restaurant,
        OrderStatus status,
        BigDecimal totalAmount,
        Instant createdAt,
        List<OrderItemResponse> items
) {
    public static OrderDetailResponse from(Order order) {
        return new OrderDetailResponse(
                order.getId(),
                UserResponse.from(order.getCustomer()),
                RestaurantResponse.from(order.getRestaurant()),
                order.getStatus(),
                order.getTotalAmount(),
                order.getCreatedAt(),
                order.getItems().stream().map(OrderItemResponse::from).toList()
        );
    }
}
