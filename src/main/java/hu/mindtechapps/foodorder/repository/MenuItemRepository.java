package hu.mindtechapps.foodorder.repository;

import hu.mindtechapps.foodorder.domain.MenuItem;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface MenuItemRepository extends JpaRepository<MenuItem, Long> {
    List<MenuItem> findByRestaurantId(Long restaurantId);
    List<MenuItem> findByIdInAndRestaurantId(List<Long> ids, Long restaurantId);
}
