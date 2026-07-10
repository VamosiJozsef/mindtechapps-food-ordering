package hu.mindtechapps.foodorder.service;

import hu.mindtechapps.foodorder.domain.MenuItem;
import hu.mindtechapps.foodorder.domain.Order;
import hu.mindtechapps.foodorder.domain.OrderItem;
import hu.mindtechapps.foodorder.domain.OrderStatus;
import hu.mindtechapps.foodorder.domain.Restaurant;
import hu.mindtechapps.foodorder.domain.Role;
import hu.mindtechapps.foodorder.domain.User;
import hu.mindtechapps.foodorder.dto.CreateOrderRequest;
import hu.mindtechapps.foodorder.dto.OrderDetailResponse;
import hu.mindtechapps.foodorder.dto.OrderItemRequest;
import hu.mindtechapps.foodorder.dto.OrderSummaryResponse;
import hu.mindtechapps.foodorder.exception.ForbiddenOperationException;
import hu.mindtechapps.foodorder.exception.InvalidOrderException;
import hu.mindtechapps.foodorder.exception.InvalidStatusTransitionException;
import hu.mindtechapps.foodorder.exception.ResourceNotFoundException;
import hu.mindtechapps.foodorder.repository.MenuItemRepository;
import hu.mindtechapps.foodorder.repository.OrderRepository;
import hu.mindtechapps.foodorder.repository.RestaurantRepository;
import hu.mindtechapps.foodorder.repository.UserRepository;
import hu.mindtechapps.foodorder.security.AppUserPrincipal;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class OrderService {

    private final OrderRepository orderRepository;
    private final RestaurantRepository restaurantRepository;
    private final MenuItemRepository menuItemRepository;
    private final UserRepository userRepository;

    @Transactional
    public OrderDetailResponse placeOrder(AppUserPrincipal principal, CreateOrderRequest request) {
        if (principal.getRole() != Role.CUSTOMER) {
            throw new ForbiddenOperationException("Only customers can place orders");
        }
        if (request.customerId() != null && !request.customerId().equals(principal.getId())) {
            throw new ForbiddenOperationException("Cannot place an order on behalf of another customer");
        }

        Restaurant restaurant = restaurantRepository.findById(request.restaurantId())
                .orElseThrow(() -> new ResourceNotFoundException("Restaurant", request.restaurantId()));
        if (!restaurant.isActive()) {
            throw new InvalidOrderException("Restaurant is not accepting orders");
        }

        Map<Long, MenuItem> menu = loadMenuItems(request, restaurant.getId());
        User customer = userRepository.findById(principal.getId())
                .orElseThrow(() -> new ResourceNotFoundException("User", principal.getId()));

        Order order = new Order(customer, restaurant);
        for (OrderItemRequest item : request.items()) {
            MenuItem menuItem = menu.get(item.menuItemId());
            if (!menuItem.isAvailable()) {
                throw new InvalidOrderException("Menu item is not available: " + menuItem.getName());
            }
            order.addItem(new OrderItem(menuItem, item.quantity(), item.specialInstructions()));
        }
        return OrderDetailResponse.from(orderRepository.save(order));
    }

    public List<OrderSummaryResponse> findAll(AppUserPrincipal principal) {
        List<Order> orders = principal.getRole() == Role.CUSTOMER
                ? orderRepository.findByCustomerId(principal.getId())
                : orderRepository.findByRestaurantOwnerId(principal.getId());
        return orders.stream().map(OrderSummaryResponse::from).toList();
    }

    public OrderDetailResponse findById(AppUserPrincipal principal, Long id) {
        Order order = orderRepository.findWithDetailsById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Order", id));
        requireVisibleTo(principal, order);
        return OrderDetailResponse.from(order);
    }

    @Transactional
    public OrderDetailResponse updateStatus(AppUserPrincipal principal, Long id, OrderStatus target) {
        Order order = orderRepository.findWithDetailsById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Order", id));
        if (principal.getRole() != Role.RESTAURANT_OWNER || !ownsRestaurant(principal, order)) {
            throw new ForbiddenOperationException("Only the owning restaurant can update this order");
        }
        if (!order.getStatus().canTransitionTo(target)) {
            throw new InvalidStatusTransitionException(order.getStatus(), target);
        }
        User actor = userRepository.findById(principal.getId())
                .orElseThrow(() -> new ResourceNotFoundException("User", principal.getId()));
        order.changeStatus(target, actor);
        return OrderDetailResponse.from(order);
    }

    private Map<Long, MenuItem> loadMenuItems(CreateOrderRequest request, Long restaurantId) {
        List<Long> requestedIds = request.items().stream().map(OrderItemRequest::menuItemId).distinct().toList();
        Map<Long, MenuItem> menu = menuItemRepository.findByIdInAndRestaurantId(requestedIds, restaurantId).stream()
                .collect(Collectors.toMap(MenuItem::getId, Function.identity()));
        if (menu.size() != requestedIds.size()) {
            throw new InvalidOrderException("Some menu items do not belong to this restaurant");
        }
        return menu;
    }

    private void requireVisibleTo(AppUserPrincipal principal, Order order) {
        boolean visible = principal.getRole() == Role.CUSTOMER
                ? order.getCustomer().getId().equals(principal.getId())
                : ownsRestaurant(principal, order);
        if (!visible) {
            throw new ForbiddenOperationException("This order belongs to somebody else");
        }
    }

    private boolean ownsRestaurant(AppUserPrincipal principal, Order order) {
        return order.getRestaurant().getOwner().getId().equals(principal.getId());
    }
}
