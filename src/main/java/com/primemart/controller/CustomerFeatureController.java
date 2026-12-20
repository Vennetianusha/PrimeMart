package com.primemart.controller;

import com.primemart.dto.Dtos.*;
import com.primemart.entity.*;
import com.primemart.exception.ApiException;
import com.primemart.exception.ResourceNotFoundException;
import com.primemart.repository.*;
import com.primemart.service.AuditService;
import com.primemart.service.ProductService;
import com.primemart.util.SecurityUtils;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.util.*;

@RestController
@RequestMapping("/api")
public class CustomerFeatureController {

    private final WishlistRepository wishlistRepository;
    private final ShoppingListRepository shoppingListRepository;
    private final ShoppingListItemRepository shoppingListItemRepository;
    private final RecentlyViewedRepository recentlyViewedRepository;
    private final ProductReportRepository productReportRepository;
    private final CustomerRepository customerRepository;
    private final ProductRepository productRepository;
    private final ProductService productService;
    private final AuditService auditService;
    private final SecurityUtils securityUtils;

    public CustomerFeatureController(
            WishlistRepository wishlistRepository,
            ShoppingListRepository shoppingListRepository,
            ShoppingListItemRepository shoppingListItemRepository,
            RecentlyViewedRepository recentlyViewedRepository,
            ProductReportRepository productReportRepository,
            CustomerRepository customerRepository,
            ProductRepository productRepository,
            ProductService productService,
            AuditService auditService,
            SecurityUtils securityUtils) {
        this.wishlistRepository = wishlistRepository;
        this.shoppingListRepository = shoppingListRepository;
        this.shoppingListItemRepository = shoppingListItemRepository;
        this.recentlyViewedRepository = recentlyViewedRepository;
        this.productReportRepository = productReportRepository;
        this.customerRepository = customerRepository;
        this.productRepository = productRepository;
        this.productService = productService;
        this.auditService = auditService;
        this.securityUtils = securityUtils;
    }

    private Customer getOrCreateCustomer(User user) {
        return customerRepository.findByUserId(user.getId()).orElseGet(() -> {
            Customer c = new Customer();
            c.setUser(user);
            c.setLoyaltyPoints(0);
            return customerRepository.save(c);
        });
    }

    // --- Wishlist ---
    @GetMapping("/wishlist")
    public List<ProductResponse> getWishlist() {
        Customer customer = getOrCreateCustomer(securityUtils.getCurrentUserOrThrow());
        return wishlistRepository.findByCustomerIdOrderByCreatedAtDesc(customer.getId()).stream()
                .map(w -> productService.toResponse(w.getProduct()))
                .toList();
    }

    @PostMapping("/wishlist/{productId}")
    @Transactional
    public Map<String, Object> addToWishlist(@PathVariable Long productId) {
        Customer customer = getOrCreateCustomer(securityUtils.getCurrentUserOrThrow());
        Product product = productRepository.findById(productId)
                .orElseThrow(() -> new ResourceNotFoundException("Product not found."));
        if (!wishlistRepository.existsByCustomerIdAndProductId(customer.getId(), productId)) {
            Wishlist w = new Wishlist();
            w.setCustomer(customer);
            w.setProduct(product);
            wishlistRepository.save(w);
        }
        return Map.of("saved", true, "productId", productId);
    }

    @DeleteMapping("/wishlist/{productId}")
    @Transactional
    public Map<String, Object> removeFromWishlist(@PathVariable Long productId) {
        Customer customer = getOrCreateCustomer(securityUtils.getCurrentUserOrThrow());
        wishlistRepository.findByCustomerIdAndProductId(customer.getId(), productId)
                .ifPresent(wishlistRepository::delete);
        return Map.of("removed", true, "productId", productId);
    }

    // --- Recently Viewed ---
    @GetMapping("/recently-viewed")
    public List<ProductResponse> getRecentlyViewed() {
        Customer customer = getOrCreateCustomer(securityUtils.getCurrentUserOrThrow());
        return recentlyViewedRepository.findTop12ByCustomerIdOrderByViewedAtDesc(customer.getId()).stream()
                .map(rv -> productService.toResponse(rv.getProduct()))
                .toList();
    }

    @PostMapping("/recently-viewed/{productId}")
    @Transactional
    public ResponseEntity<Void> recordRecentlyViewed(@PathVariable Long productId) {
        Customer customer = getOrCreateCustomer(securityUtils.getCurrentUserOrThrow());
        Product product = productRepository.findById(productId)
                .orElseThrow(() -> new ResourceNotFoundException("Product not found."));
        RecentlyViewed rv = recentlyViewedRepository.findByCustomerIdAndProductId(customer.getId(), productId)
                .orElseGet(() -> {
                    RecentlyViewed created = new RecentlyViewed();
                    created.setCustomer(customer);
                    created.setProduct(product);
                    return created;
                });
        rv.setViewedAt(java.time.LocalDateTime.now());
        recentlyViewedRepository.save(rv);
        return ResponseEntity.noContent().build();
    }

    // --- Shopping Lists ---
    @GetMapping("/shopping-lists")
    public List<Map<String, Object>> getShoppingLists() {
        Customer customer = getOrCreateCustomer(securityUtils.getCurrentUserOrThrow());
        return shoppingListRepository.findByCustomerIdOrderByUpdatedAtDesc(customer.getId()).stream()
                .map(this::toShoppingListView).toList();
    }

    @PostMapping("/shopping-lists")
    @Transactional
    public ResponseEntity<Map<String, Object>> createShoppingList(@Valid @RequestBody ShoppingListCreateRequest req) {
        Customer customer = getOrCreateCustomer(securityUtils.getCurrentUserOrThrow());
        ShoppingList list = new ShoppingList();
        list.setCustomer(customer);
        list.setName(req.name().trim());
        list.setNotes(req.notes());
        list = shoppingListRepository.save(list);
        return ResponseEntity.status(HttpStatus.CREATED).body(toShoppingListView(list));
    }

    @PostMapping("/shopping-lists/{listId}/items")
    @Transactional
    public Map<String, Object> addShoppingListItem(@PathVariable Long listId, @Valid @RequestBody ShoppingListItemRequest req) {
        Customer customer = getOrCreateCustomer(securityUtils.getCurrentUserOrThrow());
        ShoppingList list = shoppingListRepository.findById(listId)
                .orElseThrow(() -> new ResourceNotFoundException("Shopping list not found."));
        if (!list.getCustomer().getId().equals(customer.getId())) {
            throw new ApiException(HttpStatus.FORBIDDEN, "Not authorized to edit this shopping list.");
        }
        Product product = productRepository.findById(req.productId())
                .orElseThrow(() -> new ResourceNotFoundException("Product not found."));
        ShoppingListItem item = shoppingListItemRepository.findByShoppingListIdAndProductId(listId, req.productId())
                .orElseGet(() -> {
                    ShoppingListItem sli = new ShoppingListItem();
                    sli.setShoppingList(list);
                    sli.setProduct(product);
                    sli.setQuantity(0);
                    return sli;
                });
        item.setQuantity(item.getQuantity() + req.quantity());
        item.setNotes(req.notes());
        shoppingListItemRepository.save(item);
        return toShoppingListView(shoppingListRepository.findById(listId).orElse(list));
    }

    @PatchMapping("/shopping-lists/{listId}/items/{itemId}")
    @Transactional
    public Map<String, Object> togglePurchased(@PathVariable Long listId, @PathVariable Long itemId, @RequestParam boolean purchased) {
        Customer customer = getOrCreateCustomer(securityUtils.getCurrentUserOrThrow());
        ShoppingList list = shoppingListRepository.findById(listId)
                .orElseThrow(() -> new ResourceNotFoundException("Shopping list not found."));
        if (!list.getCustomer().getId().equals(customer.getId())) {
            throw new ApiException(HttpStatus.FORBIDDEN, "Not authorized to edit this shopping list.");
        }
        ShoppingListItem item = shoppingListItemRepository.findById(itemId)
                .orElseThrow(() -> new ResourceNotFoundException("Item not found."));
        item.setPurchased(purchased);
        shoppingListItemRepository.save(item);
        return toShoppingListView(shoppingListRepository.findById(listId).orElse(list));
    }

    @DeleteMapping("/shopping-lists/{listId}/items/{itemId}")
    @Transactional
    public Map<String, Object> deleteShoppingListItem(@PathVariable Long listId, @PathVariable Long itemId) {
        Customer customer = getOrCreateCustomer(securityUtils.getCurrentUserOrThrow());
        ShoppingList list = shoppingListRepository.findById(listId)
                .orElseThrow(() -> new ResourceNotFoundException("Shopping list not found."));
        if (!list.getCustomer().getId().equals(customer.getId())) {
            throw new ApiException(HttpStatus.FORBIDDEN, "Not authorized to edit this shopping list.");
        }
        list.getItems().removeIf(i -> i.getId().equals(itemId));
        shoppingListRepository.save(list);
        return toShoppingListView(list);
    }

    // --- Missing Product Reports ---
    @PostMapping("/reports")
    @Transactional
    public ResponseEntity<Map<String, Object>> submitProductReport(@Valid @RequestBody ProductReportRequest req) {
        User user = securityUtils.getCurrentUserOrThrow();
        Product product = productRepository.findById(req.productId())
                .orElseThrow(() -> new ResourceNotFoundException("Product not found."));
        ProductReport report = new ProductReport();
        report.setProduct(product);
        report.setReportedByUser(user);
        report.setReportType(req.reportType().trim().toUpperCase());
        report.setDescription(req.description().trim());
        report.setExpectedLocation(req.expectedLocation());
        report.setStatus("OPEN");
        report = productReportRepository.save(report);
        auditService.log(user, "PRODUCT_REPORT_CREATED", "REPORT", report.getId(),
                "Reported " + report.getReportType() + " for " + product.getSku());
        return ResponseEntity.status(HttpStatus.CREATED).body(Map.of(
                "id", report.getId(),
                "status", report.getStatus(),
                "message", "Thank you! Your report has been sent to our store staff."
        ));
    }

    private Map<String, Object> toShoppingListView(ShoppingList list) {
        BigDecimal estimatedTotal = BigDecimal.ZERO;
        List<Map<String, Object>> items = new ArrayList<>();
        for (ShoppingListItem item : list.getItems()) {
            BigDecimal line = item.getProduct().getSellingPrice().multiply(BigDecimal.valueOf(item.getQuantity()));
            estimatedTotal = estimatedTotal.add(line);
            Map<String, Object> row = new LinkedHashMap<>();
            row.put("id", item.getId());
            row.put("productId", item.getProduct().getId());
            row.put("productName", item.getProduct().getName());
            row.put("unitPrice", item.getProduct().getSellingPrice());
            row.put("quantity", item.getQuantity());
            row.put("lineTotal", line);
            row.put("purchased", item.getPurchased());
            row.put("notes", item.getNotes());
            items.add(row);
        }
        Map<String, Object> view = new LinkedHashMap<>();
        view.put("id", list.getId());
        view.put("name", list.getName());
        view.put("notes", list.getNotes());
        view.put("estimatedTotal", estimatedTotal);
        view.put("items", items);
        return view;
    }
}
