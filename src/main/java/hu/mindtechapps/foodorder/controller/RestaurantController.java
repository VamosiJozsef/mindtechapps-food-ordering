package hu.mindtechapps.foodorder.controller;

import hu.mindtechapps.foodorder.dto.MenuItemResponse;
import hu.mindtechapps.foodorder.dto.RestaurantDetailResponse;
import hu.mindtechapps.foodorder.dto.RestaurantResponse;
import hu.mindtechapps.foodorder.service.RestaurantService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/restaurants")
@RequiredArgsConstructor
@Tag(name = "Restaurants")
public class RestaurantController {

    private final RestaurantService restaurantService;

    @GetMapping
    @Operation(summary = "List every active restaurant")
    public List<RestaurantResponse> findAll() {
        return restaurantService.findAll();
    }

    @GetMapping("/{id}")
    @Operation(summary = "Return one restaurant together with its menu")
    public RestaurantDetailResponse findById(@PathVariable Long id) {
        return restaurantService.findById(id);
    }

    @GetMapping("/{id}/menu")
    @Operation(summary = "Return the menu of one restaurant")
    public List<MenuItemResponse> findMenu(@PathVariable Long id) {
        return restaurantService.findMenu(id);
    }
}
