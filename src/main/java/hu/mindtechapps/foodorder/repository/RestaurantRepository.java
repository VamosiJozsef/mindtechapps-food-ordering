package hu.mindtechapps.foodorder.repository;

import hu.mindtechapps.foodorder.domain.Restaurant;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface RestaurantRepository extends JpaRepository<Restaurant, Long> {
    List<Restaurant> findByActiveTrue();
    @EntityGraph(attributePaths = "menuItems")
    Optional<Restaurant> findWithMenuItemsById(Long id);
}
