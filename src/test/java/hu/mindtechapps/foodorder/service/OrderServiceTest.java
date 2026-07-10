package hu.mindtechapps.foodorder.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.assertj.core.api.Assertions.tuple;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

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
import hu.mindtechapps.foodorder.exception.ForbiddenOperationException;
import hu.mindtechapps.foodorder.exception.InvalidOrderException;
import hu.mindtechapps.foodorder.exception.InvalidStatusTransitionException;
import hu.mindtechapps.foodorder.exception.ResourceNotFoundException;
import hu.mindtechapps.foodorder.repository.MenuItemRepository;
import hu.mindtechapps.foodorder.repository.OrderRepository;
import hu.mindtechapps.foodorder.repository.RestaurantRepository;
import hu.mindtechapps.foodorder.repository.UserRepository;
import hu.mindtechapps.foodorder.security.AppUserPrincipal;
import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class OrderServiceTest {

    private static final long CUSTOMER_ID = 10L;
    private static final long OWNER_ID = 20L;
    private static final long OTHER_OWNER_ID = 30L;
    private static final long RESTAURANT_ID = 100L;

    @Mock
    private OrderRepository orderRepository;
    @Mock
    private RestaurantRepository restaurantRepository;
    @Mock
    private MenuItemRepository menuItemRepository;
    @Mock
    private UserRepository userRepository;

    @InjectMocks
    private OrderService orderService;

    private User customer;
    private User owner;
    private Restaurant restaurant;
    private MenuItem margherita;
    private MenuItem carbonara;

    @BeforeEach
    void setUp() {
        customer = user(CUSTOMER_ID, "jane@example.com", Role.CUSTOMER);
        owner = user(OWNER_ID, "otto@example.com", Role.RESTAURANT_OWNER);
        restaurant = restaurant(RESTAURANT_ID, owner);
        margherita = menuItem(1L, "Margherita", "2490.00", true);
        carbonara = menuItem(2L, "Carbonara", "3190.00", true);
    }

    @Test
    @DisplayName("the total is the sum of the line totals and each line keeps the price it was ordered at")
    void placeOrderSnapshotsPricesAndSumsTotal() {
        stubPlaceOrder(List.of(margherita, carbonara));
        stubSaveReturnsArgument();
        CreateOrderRequest request = new CreateOrderRequest(null, RESTAURANT_ID, List.of(
                new OrderItemRequest(1L, 2, "extra basil"),
                new OrderItemRequest(2L, 1, null)));

        OrderDetailResponse response = orderService.placeOrder(principal(customer), request);

        assertThat(response.totalAmount()).isEqualByComparingTo("8170.00");
        assertThat(response.status()).isEqualTo(OrderStatus.RECEIVED);
        assertThat(response.items())
                .extracting(item -> item.unitPrice().toPlainString(), item -> item.lineTotal().toPlainString())
                .containsExactly(
                        tuple("2490.00", "4980.00"),
                        tuple("3190.00", "3190.00"));
    }

    @Test
    @DisplayName("a later menu price change does not touch an order already placed")
    void placeOrderIsImmuneToLaterPriceChanges() {
        stubPlaceOrder(List.of(margherita));
        stubSaveReturnsArgument();
        CreateOrderRequest request = new CreateOrderRequest(null, RESTAURANT_ID,
                List.of(new OrderItemRequest(1L, 1, null)));

        OrderDetailResponse response = orderService.placeOrder(principal(customer), request);
        margherita.setPrice(new BigDecimal("9999.00"));

        assertThat(response.items().getFirst().unitPrice()).isEqualByComparingTo("2490.00");
    }

    @Test
    @DisplayName("a customer cannot place an order in somebody else's name")
    void placeOrderRejectsSpoofedCustomerId() {
        CreateOrderRequest request = new CreateOrderRequest(999L, RESTAURANT_ID,
                List.of(new OrderItemRequest(1L, 1, null)));

        assertThatThrownBy(() -> orderService.placeOrder(principal(customer), request))
                .isInstanceOf(ForbiddenOperationException.class)
                .hasMessageContaining("another customer");
        verify(orderRepository, never()).save(any());
    }

    @Test
    @DisplayName("a restaurant owner cannot place an order")
    void placeOrderRejectsNonCustomer() {
        CreateOrderRequest request = new CreateOrderRequest(null, RESTAURANT_ID,
                List.of(new OrderItemRequest(1L, 1, null)));

        assertThatThrownBy(() -> orderService.placeOrder(principal(owner), request))
                .isInstanceOf(ForbiddenOperationException.class);
        verify(orderRepository, never()).save(any());
    }

    @Test
    @DisplayName("an unavailable menu item cannot be ordered")
    void placeOrderRejectsUnavailableItem() {
        MenuItem soldOut = menuItem(3L, "Tiramisu", "1490.00", false);
        stubPlaceOrder(List.of(soldOut));
        CreateOrderRequest request = new CreateOrderRequest(null, RESTAURANT_ID,
                List.of(new OrderItemRequest(3L, 1, null)));

        assertThatThrownBy(() -> orderService.placeOrder(principal(customer), request))
                .isInstanceOf(InvalidOrderException.class)
                .hasMessageContaining("Tiramisu");
    }

    @Test
    @DisplayName("a menu item of another restaurant cannot be ordered")
    void placeOrderRejectsForeignMenuItem() {
        when(restaurantRepository.findById(RESTAURANT_ID)).thenReturn(Optional.of(restaurant));
        when(menuItemRepository.findByIdInAndRestaurantId(anyList(), eq(RESTAURANT_ID))).thenReturn(List.of());
        CreateOrderRequest request = new CreateOrderRequest(null, RESTAURANT_ID,
                List.of(new OrderItemRequest(42L, 1, null)));

        assertThatThrownBy(() -> orderService.placeOrder(principal(customer), request))
                .isInstanceOf(InvalidOrderException.class)
                .hasMessageContaining("do not belong");
    }

    @Test
    @DisplayName("ordering from an unknown restaurant is a not found")
    void placeOrderRejectsUnknownRestaurant() {
        when(restaurantRepository.findById(RESTAURANT_ID)).thenReturn(Optional.empty());
        CreateOrderRequest request = new CreateOrderRequest(null, RESTAURANT_ID,
                List.of(new OrderItemRequest(1L, 1, null)));

        assertThatThrownBy(() -> orderService.placeOrder(principal(customer), request))
                .isInstanceOf(ResourceNotFoundException.class);
    }

    @Test
    @DisplayName("the owner of a different restaurant cannot advance this order")
    void updateStatusRejectsForeignOwner() {
        Order order = placedOrder();
        when(orderRepository.findWithDetailsById(1L)).thenReturn(Optional.of(order));
        User stranger = user(OTHER_OWNER_ID, "eve@example.com", Role.RESTAURANT_OWNER);

        assertThatThrownBy(() -> orderService.updateStatus(principal(stranger), 1L, OrderStatus.PREPARING))
                .isInstanceOf(ForbiddenOperationException.class);
        assertThat(order.getStatus()).isEqualTo(OrderStatus.RECEIVED);
    }

    @Test
    @DisplayName("a customer cannot advance the status of their own order")
    void updateStatusRejectsCustomer() {
        Order order = placedOrder();
        when(orderRepository.findWithDetailsById(1L)).thenReturn(Optional.of(order));

        assertThatThrownBy(() -> orderService.updateStatus(principal(customer), 1L, OrderStatus.PREPARING))
                .isInstanceOf(ForbiddenOperationException.class);
    }

    @Test
    @DisplayName("the status cannot skip a step")
    void updateStatusRejectsInvalidTransition() {
        Order order = placedOrder();
        when(orderRepository.findWithDetailsById(1L)).thenReturn(Optional.of(order));

        assertThatThrownBy(() -> orderService.updateStatus(principal(owner), 1L, OrderStatus.DELIVERED))
                .isInstanceOf(InvalidStatusTransitionException.class);
        assertThat(order.getStatus()).isEqualTo(OrderStatus.RECEIVED);
    }

    @Test
    @DisplayName("the owning restaurant advances the order and the transition is recorded")
    void updateStatusAppendsHistory() {
        Order order = placedOrder();
        when(orderRepository.findWithDetailsById(1L)).thenReturn(Optional.of(order));
        when(userRepository.findById(OWNER_ID)).thenReturn(Optional.of(owner));

        orderService.updateStatus(principal(owner), 1L, OrderStatus.PREPARING);

        assertThat(order.getStatus()).isEqualTo(OrderStatus.PREPARING);
        assertThat(order.getStatusHistory()).hasSize(2);
        assertThat(order.getStatusHistory().getLast().getStatus()).isEqualTo(OrderStatus.PREPARING);
        assertThat(order.getStatusHistory().getLast().getChangedBy()).isEqualTo(owner);
    }

    @Test
    @DisplayName("a customer cannot read another customer's order")
    void findByIdRejectsForeignCustomer() {
        Order order = placedOrder();
        when(orderRepository.findWithDetailsById(1L)).thenReturn(Optional.of(order));
        User stranger = user(99L, "eve@example.com", Role.CUSTOMER);

        assertThatThrownBy(() -> orderService.findById(principal(stranger), 1L))
                .isInstanceOf(ForbiddenOperationException.class);
    }

    @Test
    @DisplayName("the order list is scoped by role")
    void findAllIsScopedByRole() {
        when(orderRepository.findByCustomerId(CUSTOMER_ID)).thenReturn(List.of());
        orderService.findAll(principal(customer));
        verify(orderRepository).findByCustomerId(CUSTOMER_ID);

        when(orderRepository.findByRestaurantOwnerId(OWNER_ID)).thenReturn(List.of());
        orderService.findAll(principal(owner));
        verify(orderRepository).findByRestaurantOwnerId(OWNER_ID);
    }

    private void stubPlaceOrder(List<MenuItem> menuItems) {
        when(restaurantRepository.findById(RESTAURANT_ID)).thenReturn(Optional.of(restaurant));
        when(menuItemRepository.findByIdInAndRestaurantId(anyList(), eq(RESTAURANT_ID))).thenReturn(menuItems);
        when(userRepository.findById(CUSTOMER_ID)).thenReturn(Optional.of(customer));
    }

    private void stubSaveReturnsArgument() {
        when(orderRepository.save(any(Order.class))).thenAnswer(invocation -> invocation.getArgument(0));
    }

    private Order placedOrder() {
        Order order = new Order(customer, restaurant);
        order.addItem(new OrderItem(margherita, 1, null));
        order.setId(1L);
        return order;
    }

    private AppUserPrincipal principal(User user) {
        return new AppUserPrincipal(user);
    }

    private User user(long id, String email, Role role) {
        User user = User.builder()
                .email(email)
                .passwordHash("hash")
                .fullName("Test User")
                .role(role)
                .enabled(true)
                .build();
        user.setId(id);
        return user;
    }

    private Restaurant restaurant(long id, User owner) {
        Restaurant restaurant = Restaurant.builder()
                .name("Trattoria Bella")
                .address("Budapest")
                .owner(owner)
                .active(true)
                .build();
        restaurant.setId(id);
        return restaurant;
    }

    private MenuItem menuItem(long id, String name, String price, boolean available) {
        MenuItem item = MenuItem.builder()
                .restaurant(restaurant)
                .name(name)
                .price(new BigDecimal(price))
                .available(available)
                .build();
        item.setId(id);
        return item;
    }
}
