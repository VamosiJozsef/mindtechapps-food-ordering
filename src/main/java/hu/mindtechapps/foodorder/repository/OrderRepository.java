package hu.mindtechapps.foodorder.repository;

import hu.mindtechapps.foodorder.domain.Order;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface OrderRepository extends JpaRepository<Order, Long> {
    List<Order> findByRestaurantId(Long restaurantId);
    List<Order> findByCustomerId(Long customerId);
    List<Order> findByRestaurantOwnerId(Long ownerId);
    @EntityGraph(attributePaths = {"customer", "restaurant", "items", "items.menuItem"})
    Optional<Order> findWithDetailsById(Long id);
}
