package hu.mindtechapps.foodorder.config;

import hu.mindtechapps.foodorder.domain.MenuItem;
import hu.mindtechapps.foodorder.domain.Restaurant;
import hu.mindtechapps.foodorder.domain.Role;
import hu.mindtechapps.foodorder.domain.User;
import hu.mindtechapps.foodorder.repository.RestaurantRepository;
import hu.mindtechapps.foodorder.repository.UserRepository;
import java.math.BigDecimal;
import lombok.RequiredArgsConstructor;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
@Profile("dev")
@RequiredArgsConstructor
public class DevDataSeeder implements CommandLineRunner {

    private final PasswordEncoder passwordEncoder;

    private final UserRepository userRepository;
    private final RestaurantRepository restaurantRepository;

    @Override
    @Transactional
    public void run(String... args) {
        if (userRepository.existsByEmail("owner@example.com")) {
            return;
        }

        User owner = userRepository.save(User.builder()
                .email("owner@example.com")
                .passwordHash(passwordEncoder.encode("supersecret"))
                .fullName("Otto Owner")
                .role(Role.RESTAURANT_OWNER)
                .enabled(true)
                .build());

        userRepository.save(User.builder()
                .email("jane@example.com")
                .passwordHash(passwordEncoder.encode("supersecret"))
                .fullName("Jane Doe")
                .role(Role.CUSTOMER)
                .enabled(true)
                .build());

        Restaurant pizzeria = Restaurant.builder()
                .name("Trattoria Bella")
                .description("Wood fired pizza and fresh pasta")
                .address("Budapest, Kiraly utca 12")
                .phoneNumber("+3612345678")
                .owner(owner)
                .active(true)
                .build();
        pizzeria.addMenuItem(menuItem("Margherita", "Tomato, mozzarella, basil", "2490.00"));
        pizzeria.addMenuItem(menuItem("Carbonara", "Guanciale, pecorino, egg yolk", "3190.00"));
        pizzeria.addMenuItem(menuItem("Tiramisu", "Sold out today", "1490.00", false));

        Restaurant burgers = Restaurant.builder()
                .name("Grill House")
                .description("Smash burgers and craft beer")
                .address("Budapest, Bajcsy utca 4")
                .phoneNumber("+3619876543")
                .owner(owner)
                .active(true)
                .build();
        burgers.addMenuItem(menuItem("Cheeseburger", "Double patty, cheddar", "2890.00"));

        restaurantRepository.save(pizzeria);
        restaurantRepository.save(burgers);
    }

    private MenuItem menuItem(String name, String description, String price) {
        return menuItem(name, description, price, true);
    }

    private MenuItem menuItem(String name, String description, String price, boolean available) {
        return MenuItem.builder()
                .name(name)
                .description(description)
                .price(new BigDecimal(price))
                .available(available)
                .build();
    }
}
