package hu.mindtechapps.foodorder.domain;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.EnumSource;

class OrderStatusTest {

    @ParameterizedTest
    @CsvSource({
            "RECEIVED, PREPARING",
            "PREPARING, READY",
            "READY, DELIVERED"
    })
    @DisplayName("each status may advance to the next one")
    void allowsForwardTransition(OrderStatus from, OrderStatus to) {
        assertThat(from.canTransitionTo(to)).isTrue();
    }

    @ParameterizedTest
    @CsvSource({
            "PREPARING, RECEIVED",
            "READY, PREPARING",
            "DELIVERED, READY"
    })
    @DisplayName("a status never moves backwards")
    void rejectsBackwardTransition(OrderStatus from, OrderStatus to) {
        assertThat(from.canTransitionTo(to)).isFalse();
    }

    @ParameterizedTest
    @CsvSource({
            "RECEIVED, READY",
            "RECEIVED, DELIVERED",
            "PREPARING, DELIVERED"
    })
    @DisplayName("a status cannot skip over the one in between")
    void rejectsSkippingAhead(OrderStatus from, OrderStatus to) {
        assertThat(from.canTransitionTo(to)).isFalse();
    }

    @ParameterizedTest
    @EnumSource(OrderStatus.class)
    @DisplayName("no status may transition to itself")
    void rejectsSelfTransition(OrderStatus status) {
        assertThat(status.canTransitionTo(status)).isFalse();
    }

    @Test
    @DisplayName("a delivered order is final")
    void deliveredIsTerminal() {
        for (OrderStatus target : OrderStatus.values()) {
            assertThat(OrderStatus.DELIVERED.canTransitionTo(target)).isFalse();
        }
    }
}
