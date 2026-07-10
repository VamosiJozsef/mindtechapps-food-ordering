package hu.mindtechapps.foodorder.dto;

import hu.mindtechapps.foodorder.domain.Restaurant;
import java.util.List;

public record RestaurantDetailResponse(
        Long id,
        String name,
        String description,
        String address,
        String phoneNumber,
        List<MenuItemResponse> menu
) {
    public static RestaurantDetailResponse from(Restaurant restaurant) {
        List<MenuItemResponse> menu = restaurant.getMenuItems().stream()
                .map(MenuItemResponse::from)
                .toList();
        return new RestaurantDetailResponse(
                restaurant.getId(),
                restaurant.getName(),
                restaurant.getDescription(),
                restaurant.getAddress(),
                restaurant.getPhoneNumber(),
                menu
        );
    }
}
