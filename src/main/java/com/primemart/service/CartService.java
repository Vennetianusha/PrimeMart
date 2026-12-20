package com.primemart.service;

import com.primemart.dto.Dtos.*;
import com.primemart.entity.*;
import com.primemart.exception.ApiException;
import com.primemart.exception.ResourceNotFoundException;
import com.primemart.repository.*;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

@Service
public class CartService {

    private final CartRepository cartRepository;
    private final CartItemRepository cartItemRepository;
    private final CustomerRepository customerRepository;
    private final ProductRepository productRepository;
    private final ProductService productService;

    @Value("${primemart.tax.rate:0.05}")
    private BigDecimal taxRate;

    public CartService(
            CartRepository cartRepository,
            CartItemRepository cartItemRepository,
            CustomerRepository customerRepository,
            ProductRepository productRepository,
            ProductService productService) {
        this.cartRepository = cartRepository;
        this.cartItemRepository = cartItemRepository;
        this.customerRepository = customerRepository;
        this.productRepository = productRepository;
        this.productService = productService;
    }

    @Transactional
    public Cart getOrCreateCart(User user) {
        Customer customer = customerRepository.findByUserId(user.getId()).orElseGet(() -> {
            Customer c = new Customer();
            c.setUser(user);
            c.setLoyaltyPoints(0);
            return customerRepository.save(c);
        });
        return cartRepository.findByCustomerId(customer.getId()).orElseGet(() -> {
            Cart cart = new Cart();
            cart.setCustomer(customer);
            return cartRepository.save(cart);
        });
    }

    @Transactional
    public CartResponse getCartResponse(User user) {
        Cart cart = getOrCreateCart(user);
        return buildCartResponse(cart);
    }

    @Transactional
    public CartResponse addItem(User user, CartItemRequest req) {
        Cart cart = getOrCreateCart(user);
        Product product = productRepository.findById(req.productId())
                .orElseThrow(() -> new ResourceNotFoundException("Product not found."));
        if (!Boolean.TRUE.equals(product.getActive())) {
            throw new ApiException("This product is currently unavailable.");
        }

        Optional<CartItem> existing = cartItemRepository.findByCartIdAndProductId(cart.getId(), product.getId());
        int targetQty = existing.map(ci -> ci.getQuantity() + req.quantity()).orElse(req.quantity());
        if (targetQty > product.getCurrentStock()) {
            throw new ApiException("Only " + product.getCurrentStock() + " unit(s) available for " + product.getName() + ".");
        }

        if (existing.isPresent()) {
            CartItem item = existing.get();
            item.setQuantity(targetQty);
            cartItemRepository.save(item);
        } else {
            CartItem item = new CartItem();
            item.setCart(cart);
            item.setProduct(product);
            item.setQuantity(targetQty);
            cart.getItems().add(item);
            cartItemRepository.save(item);
        }
        return buildCartResponse(cartRepository.findById(cart.getId()).orElse(cart));
    }

    @Transactional
    public CartResponse updateItemQuantity(User user, Long productId, int quantity) {
        Cart cart = getOrCreateCart(user);
        if (quantity <= 0) {
            return removeItem(user, productId);
        }
        CartItem item = cartItemRepository.findByCartIdAndProductId(cart.getId(), productId)
                .orElseThrow(() -> new ResourceNotFoundException("Item not found in cart."));
        Product product = item.getProduct();
        if (quantity > product.getCurrentStock()) {
            throw new ApiException("Only " + product.getCurrentStock() + " unit(s) available for " + product.getName() + ".");
        }
        item.setQuantity(quantity);
        cartItemRepository.save(item);
        return buildCartResponse(cartRepository.findById(cart.getId()).orElse(cart));
    }

    @Transactional
    public CartResponse removeItem(User user, Long productId) {
        Cart cart = getOrCreateCart(user);
        cart.getItems().removeIf(ci -> ci.getProduct().getId().equals(productId));
        cartRepository.save(cart);
        return buildCartResponse(cart);
    }

    @Transactional
    public CartResponse syncGuestCart(User user, List<CartItemRequest> guestItems) {
        Cart cart = getOrCreateCart(user);
        if (guestItems != null) {
            for (CartItemRequest req : guestItems) {
                if (req.productId() == null || req.quantity() == null || req.quantity() <= 0) continue;
                Optional<Product> pOpt = productRepository.findById(req.productId());
                if (pOpt.isEmpty() || !Boolean.TRUE.equals(pOpt.get().getActive()) || pOpt.get().getCurrentStock() <= 0) {
                    continue;
                }
                Product product = pOpt.get();
                Optional<CartItem> existing = cartItemRepository.findByCartIdAndProductId(cart.getId(), product.getId());
                int desiredQty = existing.map(ci -> Math.max(ci.getQuantity(), req.quantity())).orElse(req.quantity());
                int clampedQty = Math.min(desiredQty, product.getCurrentStock());
                if (existing.isPresent()) {
                    existing.get().setQuantity(clampedQty);
                    cartItemRepository.save(existing.get());
                } else {
                    CartItem item = new CartItem();
                    item.setCart(cart);
                    item.setProduct(product);
                    item.setQuantity(clampedQty);
                    cart.getItems().add(item);
                    cartItemRepository.save(item);
                }
            }
        }
        return buildCartResponse(cartRepository.findById(cart.getId()).orElse(cart));
    }

    @Transactional
    public CartResponse updateBudget(User user, BigDecimal budgetAmount) {
        Cart cart = getOrCreateCart(user);
        cart.setBudgetAmount(budgetAmount);
        cartRepository.save(cart);
        return buildCartResponse(cart);
    }

    @Transactional
    public void clearCart(User user) {
        Cart cart = getOrCreateCart(user);
        cart.getItems().clear();
        cartRepository.save(cart);
    }

    private CartResponse buildCartResponse(Cart cart) {
        List<CartItemResponse> itemResponses = new ArrayList<>();
        BigDecimal subtotal = BigDecimal.ZERO;
        BigDecimal discountTotal = BigDecimal.ZERO;
        int totalItems = 0;

        for (CartItem ci : cart.getItems()) {
            Product p = ci.getProduct();
            BigDecimal discPct = productService.getBestActiveOffer(p.getId())
                    .map(ProductOffer::getDiscountPercent)
                    .orElse(BigDecimal.ZERO);
            BigDecimal effectivePrice = productService.calculateDiscountedPrice(p.getSellingPrice(), discPct);
            BigDecimal lineSubtotal = p.getSellingPrice().multiply(BigDecimal.valueOf(ci.getQuantity())).setScale(2, RoundingMode.HALF_UP);
            BigDecimal lineTotal = effectivePrice.multiply(BigDecimal.valueOf(ci.getQuantity())).setScale(2, RoundingMode.HALF_UP);
            BigDecimal lineDiscount = lineSubtotal.subtract(lineTotal).setScale(2, RoundingMode.HALF_UP);

            subtotal = subtotal.add(lineSubtotal);
            discountTotal = discountTotal.add(lineDiscount);
            totalItems += ci.getQuantity();

            itemResponses.add(new CartItemResponse(
                    p.getId(), p.getSku(), p.getName(), p.getBrand(), p.getImageUrl(),
                    ci.getQuantity(), p.getCurrentStock(), p.getSellingPrice(), discPct, effectivePrice,
                    lineSubtotal, lineDiscount, lineTotal
            ));
        }

        BigDecimal netBeforeTax = subtotal.subtract(discountTotal);
        BigDecimal estimatedTax = netBeforeTax.multiply(taxRate).setScale(2, RoundingMode.HALF_UP);
        BigDecimal totalAmount = netBeforeTax.add(estimatedTax).setScale(2, RoundingMode.HALF_UP);

        BigDecimal budget = cart.getBudgetAmount();
        BigDecimal remaining = null;
        BigDecimal overBudgetAmount = BigDecimal.ZERO;
        boolean overBudget = false;
        if (budget != null && budget.compareTo(BigDecimal.ZERO) > 0) {
            BigDecimal diff = budget.subtract(totalAmount);
            if (diff.compareTo(BigDecimal.ZERO) < 0) {
                overBudget = true;
                remaining = BigDecimal.ZERO;
                overBudgetAmount = diff.abs().setScale(2, RoundingMode.HALF_UP);
            } else {
                remaining = diff.setScale(2, RoundingMode.HALF_UP);
            }
        }

        return new CartResponse(
                itemResponses, totalItems, subtotal, discountTotal, estimatedTax, totalAmount,
                budget, remaining, overBudgetAmount, overBudget
        );
    }
}
