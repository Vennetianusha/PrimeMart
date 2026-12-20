package com.primemart.controller;

import com.primemart.dto.Dtos.*;
import com.primemart.entity.User;
import com.primemart.service.CartService;
import com.primemart.service.CheckoutService;
import com.primemart.util.SecurityUtils;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api")
public class CartCheckoutController {

    private final CartService cartService;
    private final CheckoutService checkoutService;
    private final SecurityUtils securityUtils;

    public CartCheckoutController(CartService cartService, CheckoutService checkoutService, SecurityUtils securityUtils) {
        this.cartService = cartService;
        this.checkoutService = checkoutService;
        this.securityUtils = securityUtils;
    }

    // --- Cart APIs ---
    @GetMapping("/cart")
    public CartResponse getCart() {
        return cartService.getCartResponse(securityUtils.getCurrentUserOrThrow());
    }

    @PostMapping("/cart/items")
    public CartResponse addItem(@Valid @RequestBody CartItemRequest req) {
        return cartService.addItem(securityUtils.getCurrentUserOrThrow(), req);
    }

    @PutMapping("/cart/items/{productId}")
    public CartResponse updateQuantity(@PathVariable Long productId, @RequestParam int quantity) {
        return cartService.updateItemQuantity(securityUtils.getCurrentUserOrThrow(), productId, quantity);
    }

    @DeleteMapping("/cart/items/{productId}")
    public CartResponse removeItem(@PathVariable Long productId) {
        return cartService.removeItem(securityUtils.getCurrentUserOrThrow(), productId);
    }

    @PostMapping("/cart/sync")
    public CartResponse syncGuestCart(@RequestBody List<CartItemRequest> items) {
        return cartService.syncGuestCart(securityUtils.getCurrentUserOrThrow(), items);
    }

    @PutMapping("/cart/budget")
    public CartResponse updateBudget(@Valid @RequestBody CartBudgetRequest req) {
        return cartService.updateBudget(securityUtils.getCurrentUserOrThrow(), req.budgetAmount());
    }

    // --- Checkout & Simulated Payment APIs ---
    @PostMapping("/checkout/orders")
    public ResponseEntity<SaleResponse> createOrder(@Valid @RequestBody CheckoutOrderRequest req) {
        User user = securityUtils.getCurrentUserOrThrow();
        return ResponseEntity.status(HttpStatus.CREATED).body(checkoutService.createPendingOrder(user, req, "ONLINE"));
    }

    @PostMapping("/checkout/pay")
    public ResponseEntity<SaleResponse> confirmPayment(@Valid @RequestBody ConfirmPaymentRequest req) {
        User user = securityUtils.getCurrentUserOrThrow();
        return ResponseEntity.ok(checkoutService.confirmSimulatedPayment(user, req));
    }

    @GetMapping("/checkout/orders/{id}")
    public SaleResponse getOrder(@PathVariable Long id) {
        return checkoutService.getSaleById(id, securityUtils.getCurrentUserOrThrow());
    }

    @GetMapping("/customer/orders")
    public List<SaleResponse> getMyOrders() {
        return checkoutService.getCustomerOrders(securityUtils.getCurrentUserOrThrow());
    }
}
