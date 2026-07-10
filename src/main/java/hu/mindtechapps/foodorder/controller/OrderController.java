package hu.mindtechapps.foodorder.controller;

import hu.mindtechapps.foodorder.dto.CreateOrderRequest;
import hu.mindtechapps.foodorder.dto.OrderDetailResponse;
import hu.mindtechapps.foodorder.dto.OrderSummaryResponse;
import hu.mindtechapps.foodorder.dto.UpdateOrderStatusRequest;
import hu.mindtechapps.foodorder.security.AppUserPrincipal;
import hu.mindtechapps.foodorder.service.OrderService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;

import java.util.List;

import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/orders")
@RequiredArgsConstructor
@Tag(name = "Orders")
public class OrderController {

    private final OrderService orderService;

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Place an order as the authenticated customer")
    public OrderDetailResponse placeOrder(
            @AuthenticationPrincipal AppUserPrincipal principal,
            @Valid @RequestBody CreateOrderRequest request
    ) {
        return orderService.placeOrder(principal, request);
    }

    @GetMapping
    @Operation(summary = "List the caller's own orders, or the orders of the restaurants they own")
    public List<OrderSummaryResponse> findAll(@AuthenticationPrincipal AppUserPrincipal principal) {
        return orderService.findAll(principal);
    }

    @GetMapping("/{id}")
    @Operation(summary = "Return one order with its customer and items")
    public OrderDetailResponse findById(
            @AuthenticationPrincipal AppUserPrincipal principal,
            @PathVariable Long id
    ) {
        return orderService.findById(principal, id);
    }

    @PatchMapping("/{id}")
    @Operation(summary = "Advance the status of an order, restaurant owners only")
    public OrderDetailResponse updateStatus(
            @AuthenticationPrincipal AppUserPrincipal principal,
            @PathVariable Long id,
            @Valid @RequestBody UpdateOrderStatusRequest request
    ) {
        return orderService.updateStatus(principal, id, request.status());
    }
}
