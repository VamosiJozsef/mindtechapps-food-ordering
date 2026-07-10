package hu.mindtechapps.foodorder.dto;

import hu.mindtechapps.foodorder.domain.Restaurant;

public record RestaurantResponse(
        Long id,
        String name,
        String description,
        String address,
        String phoneNumber
) {
    public static RestaurantResponse from(Restaurant restaurant) {
        return new RestaurantResponse(
                restaurant.getId(),
                restaurant.getName(),
                restaurant.getDescription(),
                restaurant.getAddress(),
                restaurant.getPhoneNumber()
        );
    }
}
