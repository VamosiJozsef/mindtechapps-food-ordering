package hu.mindtechapps.foodorder.dto;

import hu.mindtechapps.foodorder.domain.Role;
import hu.mindtechapps.foodorder.domain.User;

public record UserResponse(
        Long id,
        String email,
        String fullName,
        Role role
) {
    public static UserResponse from(User user) {
        return new UserResponse(user.getId(), user.getEmail(), user.getFullName(), user.getRole());
    }
}
