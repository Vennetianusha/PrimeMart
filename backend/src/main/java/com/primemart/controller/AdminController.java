package com.primemart.controller;

import com.primemart.dto.Dtos.*;
import com.primemart.entity.*;
import com.primemart.exception.ApiException;
import com.primemart.exception.ResourceNotFoundException;
import com.primemart.repository.*;
import com.primemart.service.*;
import com.primemart.util.SecurityUtils;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.util.*;

@RestController
@RequestMapping("/api/admin")
public class AdminController {

    private final AnalyticsService analyticsService;
    private final ProductService productService;
    private final InventoryService inventoryService;
    private final CheckoutService checkoutService;
    private final AuditService auditService;
    private final CategoryRepository categoryRepository;
    private final SupplierRepository supplierRepository;
    private final StoreLocationRepository storeLocationRepository;
    private final ProductOfferRepository offerRepository;
    private final UserRepository userRepository;
    private final CustomerRepository customerRepository;
    private final SaleRepository saleRepository;
    private final RoleRepository roleRepository;
    private final AuditLogRepository auditLogRepository;
    private final PasswordEncoder passwordEncoder;
    private final SecurityUtils securityUtils;

    public AdminController(
            AnalyticsService analyticsService,
            ProductService productService,
            InventoryService inventoryService,
            CheckoutService checkoutService,
            AuditService auditService,
            CategoryRepository categoryRepository,
            SupplierRepository supplierRepository,
            StoreLocationRepository storeLocationRepository,
            ProductOfferRepository offerRepository,
            UserRepository userRepository,
            CustomerRepository customerRepository,
            SaleRepository saleRepository,
            RoleRepository roleRepository,
            AuditLogRepository auditLogRepository,
            PasswordEncoder passwordEncoder,
            SecurityUtils securityUtils) {
        this.analyticsService = analyticsService;
        this.productService = productService;
        this.inventoryService = inventoryService;
        this.checkoutService = checkoutService;
        this.auditService = auditService;
        this.categoryRepository = categoryRepository;
        this.supplierRepository = supplierRepository;
        this.storeLocationRepository = storeLocationRepository;
        this.offerRepository = offerRepository;
        this.userRepository = userRepository;
        this.customerRepository = customerRepository;
        this.saleRepository = saleRepository;
        this.roleRepository = roleRepository;
        this.auditLogRepository = auditLogRepository;
        this.passwordEncoder = passwordEncoder;
        this.securityUtils = securityUtils;
    }

    @GetMapping("/dashboard")
    public AdminDashboardResponse dashboard() {
        return analyticsService.getAdminDashboard();
    }

    // --- Products CRUD ---
    @GetMapping("/products")
    public List<ProductResponse> listProducts(@RequestParam(required = false) String search,
                                              @RequestParam(required = false) Long categoryId) {
        return productService.searchProducts(false, categoryId, search, null, null, false);
    }

    @PostMapping("/products")
    public ResponseEntity<ProductResponse> createProduct(@Valid @RequestBody ProductRequest req) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(productService.createProduct(req, securityUtils.getCurrentUserOrThrow()));
    }

    @PutMapping("/products/{id}")
    public ProductResponse updateProduct(@PathVariable Long id, @Valid @RequestBody ProductRequest req) {
        return productService.updateProduct(id, req, securityUtils.getCurrentUserOrThrow());
    }

    @DeleteMapping("/products/{id}")
    public ResponseEntity<Void> deleteProduct(@PathVariable Long id) {
        productService.deactivateProduct(id, securityUtils.getCurrentUserOrThrow());
        return ResponseEntity.noContent().build();
    }

    // --- Categories CRUD ---
    @GetMapping("/categories")
    public List<Category> listCategories() {
        return categoryRepository.findAllByOrderByDisplayOrderAscNameAsc();
    }

    @PostMapping("/categories")
    @Transactional
    public ResponseEntity<Category> createCategory(@Valid @RequestBody CategoryRequest req) {
        if (categoryRepository.existsByNameIgnoreCase(req.name())) {
            throw new ApiException("Category already exists: " + req.name());
        }
        Category c = new Category();
        c.setName(req.name().trim());
        c.setSlug(req.name().trim().toLowerCase().replaceAll("[^a-z0-9]+", "-"));
        c.setDescription(req.description());
        c.setIcon(req.icon() != null ? req.icon() : "bi-tag-fill");
        c.setDisplayOrder(req.displayOrder() != null ? req.displayOrder() : 0);
        c.setActive(req.active() == null || req.active());
        c = categoryRepository.save(c);
        auditService.log(securityUtils.getCurrentUserOrThrow(), "CATEGORY_CREATED", "CATEGORY", c.getId(), "Created " + c.getName());
        return ResponseEntity.status(HttpStatus.CREATED).body(c);
    }

    @PutMapping("/categories/{id}")
    @Transactional
    public Category updateCategory(@PathVariable Long id, @Valid @RequestBody CategoryRequest req) {
        Category c = categoryRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Category not found."));
        c.setName(req.name().trim());
        c.setDescription(req.description());
        if (req.icon() != null) c.setIcon(req.icon());
        if (req.displayOrder() != null) c.setDisplayOrder(req.displayOrder());
        if (req.active() != null) c.setActive(req.active());
        return categoryRepository.save(c);
    }

    // --- Suppliers CRUD ---
    @GetMapping("/suppliers")
    public List<Supplier> listSuppliers() {
        return supplierRepository.findAllByOrderByNameAsc();
    }

    @PostMapping("/suppliers")
    @Transactional
    public ResponseEntity<Supplier> createSupplier(@Valid @RequestBody SupplierRequest req) {
        if (supplierRepository.existsByNameIgnoreCase(req.name())) {
            throw new ApiException("Supplier already exists: " + req.name());
        }
        Supplier s = new Supplier();
        s.setName(req.name().trim());
        s.setContactPerson(req.contactPerson());
        s.setEmail(req.email());
        s.setPhone(req.phone());
        s.setAddress(req.address());
        s.setCity(req.city());
        s.setActive(req.active() == null || req.active());
        s = supplierRepository.save(s);
        auditService.log(securityUtils.getCurrentUserOrThrow(), "SUPPLIER_CREATED", "SUPPLIER", s.getId(), "Created " + s.getName());
        return ResponseEntity.status(HttpStatus.CREATED).body(s);
    }

    @PutMapping("/suppliers/{id}")
    @Transactional
    public Supplier updateSupplier(@PathVariable Long id, @Valid @RequestBody SupplierRequest req) {
        Supplier s = supplierRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Supplier not found."));
        s.setName(req.name().trim());
        s.setContactPerson(req.contactPerson());
        s.setEmail(req.email());
        s.setPhone(req.phone());
        s.setAddress(req.address());
        s.setCity(req.city());
        if (req.active() != null) s.setActive(req.active());
        return supplierRepository.save(s);
    }

    // --- Store Locations ---
    @GetMapping("/locations")
    public List<StoreLocation> listLocations() {
        return storeLocationRepository.findAll();
    }

    @PostMapping("/locations")
    @Transactional
    public ResponseEntity<StoreLocation> createLocation(@Valid @RequestBody StoreLocationRequest req) {
        if (storeLocationRepository.existsByCodeIgnoreCase(req.code())) {
            throw new ApiException("Location code already exists: " + req.code());
        }
        StoreLocation l = new StoreLocation();
        l.setCode(req.code().trim().toUpperCase());
        l.setName(req.name().trim());
        l.setFloorName(req.floorName().trim());
        l.setAisleCode(req.aisleCode().trim());
        l.setSide(req.side().trim().toUpperCase());
        l.setRackCode(req.rackCode().trim());
        l.setShelfCode(req.shelfCode().trim());
        l.setDescription(req.description());
        l.setActive(true);
        return ResponseEntity.status(HttpStatus.CREATED).body(storeLocationRepository.save(l));
    }

    // --- Offers Management ---
    @GetMapping("/offers")
    public List<OfferResponse> listOffers() {
        return offerRepository.findAllByOrderByEndDateDesc().stream().map(o -> {
            BigDecimal orig = o.getProduct().getSellingPrice();
            BigDecimal disc = productService.calculateDiscountedPrice(orig, o.getDiscountPercent());
            return new OfferResponse(
                    o.getId(), o.getProduct().getId(), o.getProduct().getName(), o.getProduct().getSku(),
                    orig, disc, o.getTitle(), o.getDescription(), o.getDiscountPercent(),
                    o.getStartDate(), o.getEndDate(), o.getActive(), o.isValidToday()
            );
        }).toList();
    }

    @PostMapping("/offers")
    @Transactional
    public ResponseEntity<Map<String, Object>> createOffer(@Valid @RequestBody OfferRequest req) {
        if (req.endDate().isBefore(req.startDate())) {
            throw new ApiException("Offer end date must be on or after start date.");
        }
        Product product = productService.getProductEntity(req.productId());
        User actor = securityUtils.getCurrentUserOrThrow();
        ProductOffer o = new ProductOffer();
        o.setProduct(product);
        o.setTitle(req.title().trim());
        o.setDescription(req.description());
        o.setDiscountPercent(req.discountPercent());
        o.setStartDate(req.startDate());
        o.setEndDate(req.endDate());
        o.setActive(req.active() == null || req.active());
        o.setCreatedByUser(actor);
        o = offerRepository.save(o);
        auditService.log(actor, "OFFER_CREATED", "OFFER", o.getId(), "Created offer '" + o.getTitle() + "' (" + o.getDiscountPercent() + "%)");
        return ResponseEntity.status(HttpStatus.CREATED).body(Map.of("id", o.getId(), "title", o.getTitle()));
    }

    @PatchMapping("/offers/{id}/toggle")
    @Transactional
    public Map<String, Object> toggleOffer(@PathVariable Long id, @RequestParam boolean active) {
        ProductOffer o = offerRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Offer not found."));
        o.setActive(active);
        offerRepository.save(o);
        return Map.of("id", o.getId(), "active", o.getActive());
    }

    // --- Staff & Customer Management ---
    @GetMapping("/staff")
    public List<Map<String, Object>> listStaff() {
        return userRepository.findByRoleName("STAFF").stream().map(this::toUserRow).toList();
    }

    @PostMapping("/staff")
    @Transactional
    public ResponseEntity<Map<String, Object>> createStaff(@Valid @RequestBody StaffCreateRequest req) {
        String email = req.email().trim().toLowerCase();
        if (userRepository.existsByEmailIgnoreCase(email)) {
            throw new ApiException(HttpStatus.CONFLICT, "Email already registered.");
        }
        String roleName = (req.role() != null && req.role().equalsIgnoreCase("ADMIN")) ? "ADMIN" : "STAFF";
        Role role = roleRepository.findByName(roleName)
                .orElseThrow(() -> new ResourceNotFoundException("Role not found: " + roleName));
        User u = new User();
        u.setFullName(req.fullName().trim());
        u.setEmail(email);
        u.setPhone(req.phone());
        u.setDesignation(req.designation() != null && !req.designation().isBlank() ? req.designation().trim() : "Sales Executive");
        u.setDepartment(req.department() != null && !req.department().isBlank() ? req.department().trim() : "Store Operations");
        u.setJoiningDate(req.joiningDate() != null ? req.joiningDate() : java.time.LocalDate.now());
        u.setPasswordHash(passwordEncoder.encode(req.password()));
        u.setActive(true);
        u.getRoles().add(role);
        u = userRepository.save(u);
        auditService.log(securityUtils.getCurrentUserOrThrow(), "STAFF_CREATED", "USER", u.getId(), "Created " + roleName + " account: " + email);
        return ResponseEntity.status(HttpStatus.CREATED).body(toUserRow(u));
    }

    @PutMapping("/staff/{id}")
    @Transactional
    public Map<String, Object> updateStaff(@PathVariable Long id, @Valid @RequestBody StaffUpdateRequest req) {
        User u = userRepository.findById(id).orElseThrow(() -> new ResourceNotFoundException("Staff member not found."));
        u.setFullName(req.fullName().trim());
        u.setPhone(req.phone());
        if (req.designation() != null) u.setDesignation(req.designation().trim());
        if (req.department() != null) u.setDepartment(req.department().trim());
        if (req.joiningDate() != null) u.setJoiningDate(req.joiningDate());
        if (req.active() != null) u.setActive(req.active());
        if (req.newPassword() != null && !req.newPassword().isBlank()) {
            u.setPasswordHash(passwordEncoder.encode(req.newPassword()));
        }
        u = userRepository.save(u);
        auditService.log(securityUtils.getCurrentUserOrThrow(), "STAFF_UPDATED", "USER", u.getId(), "Updated staff profile: " + u.getEmail());
        return toUserRow(u);
    }

    @PatchMapping("/users/{id}/toggle")
    @Transactional
    public Map<String, Object> toggleUserActive(@PathVariable Long id, @RequestParam boolean active) {
        User u = userRepository.findById(id).orElseThrow(() -> new ResourceNotFoundException("User not found."));
        u.setActive(active);
        userRepository.save(u);
        auditService.log(securityUtils.getCurrentUserOrThrow(), "USER_STATUS_CHANGED", "USER", u.getId(), "Set active=" + active);
        return toUserRow(u);
    }

    @GetMapping("/customers")
    public List<Map<String, Object>> listCustomers() {
        return userRepository.findByRoleName("CUSTOMER").stream().map(u -> {
            Customer c = customerRepository.findByUserId(u.getId()).orElse(null);
            List<Sale> orders = c != null ? saleRepository.findByCustomerIdOrderByCreatedAtDesc(c.getId()) : List.of();
            long totalOrders = orders.size();
            BigDecimal totalSpent = orders.stream()
                    .filter(s -> "SUCCESS".equalsIgnoreCase(s.getPaymentStatus()))
                    .map(Sale::getTotalAmount)
                    .reduce(BigDecimal.ZERO, BigDecimal::add);

            Map<String, Object> m = toUserRow(u);
            m.put("customerId", c != null ? c.getId() : u.getId());
            m.put("city", c != null ? c.getCity() : null);
            m.put("address", c != null ? c.getAddress() : null);
            m.put("loyaltyPoints", c != null ? c.getLoyaltyPoints() : 0);
            m.put("registrationDate", u.getCreatedAt());
            m.put("totalOrders", totalOrders);
            m.put("totalSpent", totalSpent);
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

    // --- Sales & Replenishment & Audit ---
    @GetMapping("/sales")
    public List<SaleResponse> allSales() {
        return checkoutService.getAllSales();
    }

    @GetMapping("/sales/{saleId}")
    public SaleResponse getSaleDetails(@PathVariable Long saleId) {
        return checkoutService.getSaleById(saleId, securityUtils.getCurrentUserOrThrow());
    }

    @PatchMapping("/replenishment/{id}")
    public Map<String, Object> reviewReplenishment(@PathVariable Long id, @Valid @RequestBody StatusUpdateRequest req) {
        StockReplenishmentRequest sr = inventoryService.updateReplenishmentStatus(id, req, securityUtils.getCurrentUserOrThrow());
        return Map.of("id", sr.getId(), "status", sr.getStatus());
    }

    @GetMapping("/audit-logs")
    public List<Map<String, Object>> auditLogs() {
        return auditLogRepository.findTop100ByOrderByCreatedAtDesc().stream().map(a -> {
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("id", a.getId());
            m.put("userEmail", a.getUserEmail());
            m.put("action", a.getAction());
            m.put("entityType", a.getEntityType());
            m.put("entityId", a.getEntityId());
            m.put("details", a.getDetails());
            m.put("createdAt", a.getCreatedAt());
            return m;
        }).toList();
    }

    private Map<String, Object> toUserRow(User u) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("id", u.getId());
        m.put("fullName", u.getFullName());
        m.put("email", u.getEmail());
        m.put("phone", u.getPhone());
        m.put("designation", u.getDesignation());
        m.put("department", u.getDepartment());
        m.put("joiningDate", u.getJoiningDate());
        m.put("active", u.getActive());
        m.put("roles", u.getRoles().stream().map(Role::getName).toList());
        m.put("createdAt", u.getCreatedAt());
        return m;
    }
}
