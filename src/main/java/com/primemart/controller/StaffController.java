package com.primemart.controller;

import com.primemart.dto.Dtos.*;
import com.primemart.entity.*;
import com.primemart.exception.ResourceNotFoundException;
import com.primemart.repository.*;
import com.primemart.service.*;
import com.primemart.util.SecurityUtils;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/staff")
public class StaffController {

    private final AnalyticsService analyticsService;
    private final ProductService productService;
    private final InventoryService inventoryService;
    private final CheckoutService checkoutService;
    private final ProductReportRepository productReportRepository;
    private final UserRepository userRepository;
    private final CustomerRepository customerRepository;
    private final SaleRepository saleRepository;
    private final AuditService auditService;
    private final SecurityUtils securityUtils;

    public StaffController(
            AnalyticsService analyticsService,
            ProductService productService,
            InventoryService inventoryService,
            CheckoutService checkoutService,
            ProductReportRepository productReportRepository,
            UserRepository userRepository,
            CustomerRepository customerRepository,
            SaleRepository saleRepository,
            AuditService auditService,
            SecurityUtils securityUtils) {
        this.analyticsService = analyticsService;
        this.productService = productService;
        this.inventoryService = inventoryService;
        this.checkoutService = checkoutService;
        this.productReportRepository = productReportRepository;
        this.userRepository = userRepository;
        this.customerRepository = customerRepository;
        this.saleRepository = saleRepository;
        this.auditService = auditService;
        this.securityUtils = securityUtils;
    }

    @GetMapping("/dashboard")
    public StaffDashboardResponse dashboard() {
        return analyticsService.getStaffDashboard();
    }

    @GetMapping("/products")
    public List<ProductResponse> products(@RequestParam(required = false) String search,
                                          @RequestParam(required = false) Long categoryId) {
        return productService.searchProducts(false, categoryId, search, null, null, false);
    }

    @GetMapping("/customers")
    public List<Map<String, Object>> customers() {
        return userRepository.findByRoleName("CUSTOMER").stream().map(u -> {
            Customer c = customerRepository.findByUserId(u.getId()).orElse(null);
            List<Sale> orders = c != null ? saleRepository.findByCustomerIdOrderByCreatedAtDesc(c.getId()) : List.of();
            long totalOrders = orders.size();
            java.math.BigDecimal totalSpent = orders.stream()
                    .filter(s -> "SUCCESS".equalsIgnoreCase(s.getPaymentStatus()))
                    .map(Sale::getTotalAmount)
                    .reduce(java.math.BigDecimal.ZERO, java.math.BigDecimal::add);

            Map<String, Object> m = new LinkedHashMap<>();
            m.put("id", u.getId());
            m.put("customerId", c != null ? c.getId() : u.getId());
            m.put("fullName", u.getFullName());
            m.put("email", u.getEmail());
            m.put("phone", u.getPhone());
            m.put("city", c != null ? c.getCity() : null);
            m.put("address", c != null ? c.getAddress() : null);
            m.put("loyaltyPoints", c != null ? c.getLoyaltyPoints() : 0);
            m.put("registrationDate", u.getCreatedAt());
            m.put("totalOrders", totalOrders);
            m.put("totalSpent", totalSpent);
            m.put("active", u.getActive());
            return m;
        }).toList();
    }

    @GetMapping("/customers/{userId}/orders")
    public List<SaleResponse> customerOrders(@PathVariable Long userId) {
        Customer c = customerRepository.findByUserId(userId).orElse(null);
        if (c == null) return List.of();
        return saleRepository.findByCustomerIdOrderByCreatedAtDesc(c.getId()).stream()
                .map(checkoutService::toSaleResponse).toList();
    }

    @GetMapping("/sales/{saleId}")
    public SaleResponse getSaleDetails(@PathVariable Long saleId) {
        return checkoutService.getSaleById(saleId, securityUtils.getCurrentUserOrThrow());
    }

    @PostMapping("/sales")
    public ResponseEntity<SaleResponse> createInStoreSale(@Valid @RequestBody CheckoutOrderRequest req) {
        User staff = securityUtils.getCurrentUserOrThrow();
        SaleResponse pending = checkoutService.createPendingOrder(staff, req, "IN_STORE");
        SaleResponse confirmed = checkoutService.confirmSimulatedPayment(staff,
                new ConfirmPaymentRequest(pending.id(), req.paymentMethod(), true, "staff-" + pending.id(), null));
        return ResponseEntity.status(HttpStatus.CREATED).body(confirmed);
    }

    @GetMapping("/sales")
    public List<SaleResponse> salesHistory() {
        return checkoutService.getAllSales();
    }

    @PutMapping("/inventory/{productId}/stock")
    public ProductResponse updateStock(@PathVariable Long productId, @Valid @RequestBody StockUpdateRequest req) {
        Product p = inventoryService.updateStock(productId, req, securityUtils.getCurrentUserOrThrow());
        return productService.toResponse(p);
    }

    @PutMapping("/inventory/{productId}/shelf")
    public ProductResponse updateShelf(@PathVariable Long productId, @Valid @RequestBody ShelfUpdateRequest req) {
        Product p = inventoryService.updateShelfAvailability(productId, req, securityUtils.getCurrentUserOrThrow());
        return productService.toResponse(p);
    }

    @GetMapping("/inventory/transactions")
    public List<Map<String, Object>> inventoryTransactions(@RequestParam(required = false) Long productId) {
        return inventoryService.getTransactions(productId).stream().limit(100).map(tx -> {
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("id", tx.getId());
            m.put("productName", tx.getProduct().getName());
            m.put("sku", tx.getProduct().getSku());
            m.put("transactionType", tx.getTransactionType());
            m.put("quantityChange", tx.getQuantityChange());
            m.put("previousStock", tx.getPreviousStock());
            m.put("newStock", tx.getNewStock());
            m.put("userName", tx.getUser() != null ? tx.getUser().getFullName() : "System");
            m.put("notes", tx.getNotes());
            m.put("createdAt", tx.getCreatedAt());
            return m;
        }).toList();
    }

    @GetMapping("/reports")
    public List<Map<String, Object>> reports() {
        return productReportRepository.findAllByOrderByCreatedAtDesc().stream().map(r -> {
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("id", r.getId());
            m.put("productId", r.getProduct().getId());
            m.put("productName", r.getProduct().getName());
            m.put("sku", r.getProduct().getSku());
            m.put("reportType", r.getReportType());
            m.put("description", r.getDescription());
            m.put("expectedLocation", r.getExpectedLocation());
            m.put("status", r.getStatus());
            m.put("reportedBy", r.getReportedByUser() != null ? r.getReportedByUser().getFullName() : "Customer");
            m.put("resolutionNotes", r.getResolutionNotes());
            m.put("createdAt", r.getCreatedAt());
            return m;
        }).toList();
    }

    @PatchMapping("/reports/{id}")
    @Transactional
    public Map<String, Object> updateReportStatus(@PathVariable Long id, @Valid @RequestBody StatusUpdateRequest req) {
        User actor = securityUtils.getCurrentUserOrThrow();
        ProductReport report = productReportRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Report not found."));
        report.setStatus(req.status().trim().toUpperCase());
        report.setResolutionNotes(req.notes());
        report.setResolvedByUser(actor);
        productReportRepository.save(report);
        auditService.log(actor, "REPORT_UPDATED", "REPORT", report.getId(), "Report status -> " + report.getStatus());
        return Map.of("id", report.getId(), "status", report.getStatus());
    }

    @GetMapping("/replenishment")
    public List<Map<String, Object>> listReplenishment() {
        return inventoryService.getAllReplenishmentRequests().stream().map(sr -> {
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("id", sr.getId());
            m.put("productId", sr.getProduct().getId());
            m.put("productName", sr.getProduct().getName());
            m.put("sku", sr.getProduct().getSku());
            m.put("requestedQuantity", sr.getRequestedQuantity());
            m.put("currentStockSnapshot", sr.getCurrentStockSnapshot());
            m.put("priority", sr.getPriority());
            m.put("status", sr.getStatus());
            m.put("requestedBy", sr.getRequestedByUser() != null ? sr.getRequestedByUser().getFullName() : "Staff");
            m.put("notes", sr.getNotes());
            m.put("createdAt", sr.getCreatedAt());
            return m;
        }).toList();
    }

    @PostMapping("/replenishment")
    public ResponseEntity<Map<String, Object>> createReplenishment(@Valid @RequestBody ReplenishmentRequestDto req) {
        StockReplenishmentRequest sr = inventoryService.createReplenishmentRequest(req, securityUtils.getCurrentUserOrThrow());
        return ResponseEntity.status(HttpStatus.CREATED).body(Map.of("id", sr.getId(), "status", sr.getStatus()));
    }
}
