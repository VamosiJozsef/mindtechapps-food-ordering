package hu.mindtechapps.foodorder.service;

import hu.mindtechapps.foodorder.dto.MenuItemResponse;
import hu.mindtechapps.foodorder.dto.RestaurantDetailResponse;
import hu.mindtechapps.foodorder.dto.RestaurantResponse;
import hu.mindtechapps.foodorder.exception.ResourceNotFoundException;
import hu.mindtechapps.foodorder.repository.MenuItemRepository;
import hu.mindtechapps.foodorder.repository.RestaurantRepository;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class RestaurantService {

    private final MenuItemRepository menuItemRepository;
    private final RestaurantRepository restaurantRepository;

    public List<RestaurantResponse> findAll() {
        return restaurantRepository.findByActiveTrue().stream()
                .map(RestaurantResponse::from)
                .toList();
    }

    public RestaurantDetailResponse findById(Long id) {
        return restaurantRepository.findWithMenuItemsById(id)
                .map(RestaurantDetailResponse::from)
                .orElseThrow(() -> new ResourceNotFoundException("Restaurant", id));
    }

    public List<MenuItemResponse> findMenu(Long restaurantId) {
        if (!restaurantRepository.existsById(restaurantId)) {
            throw new ResourceNotFoundException("Restaurant", restaurantId);
        }
        return menuItemRepository.findByRestaurantId(restaurantId).stream()
                .map(MenuItemResponse::from)
                .toList();
    }
}
