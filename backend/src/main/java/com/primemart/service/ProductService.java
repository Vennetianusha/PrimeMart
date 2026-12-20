package com.primemart.service;

import com.primemart.dto.Dtos.*;
import com.primemart.entity.*;
import com.primemart.exception.ApiException;
import com.primemart.exception.ResourceNotFoundException;
import com.primemart.repository.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

@Service
public class ProductService {

    private final ProductRepository productRepository;
    private final CategoryRepository categoryRepository;
    private final SupplierRepository supplierRepository;
    private final ProductLocationRepository productLocationRepository;
    private final StoreLocationRepository storeLocationRepository;
    private final ProductOfferRepository productOfferRepository;
    private final InventoryTransactionRepository inventoryTransactionRepository;
    private final AuditService auditService;

    public ProductService(
            ProductRepository productRepository,
            CategoryRepository categoryRepository,
            SupplierRepository supplierRepository,
            ProductLocationRepository productLocationRepository,
            StoreLocationRepository storeLocationRepository,
            ProductOfferRepository productOfferRepository,
            InventoryTransactionRepository inventoryTransactionRepository,
            AuditService auditService) {
        this.productRepository = productRepository;
        this.categoryRepository = categoryRepository;
        this.supplierRepository = supplierRepository;
        this.productLocationRepository = productLocationRepository;
        this.storeLocationRepository = storeLocationRepository;
        this.productOfferRepository = productOfferRepository;
        this.inventoryTransactionRepository = inventoryTransactionRepository;
        this.auditService = auditService;
    }

    public List<ProductResponse> searchProducts(boolean activeOnly, Long categoryId, String search,
                                                BigDecimal minPrice, BigDecimal maxPrice, boolean inStockOnly) {
        String cleanSearch = (search == null || search.isBlank()) ? null : search.trim();
        return productRepository.searchProducts(activeOnly, categoryId, cleanSearch, minPrice, maxPrice, inStockOnly)
                .stream()
                .map(this::toResponse)
                .toList();
    }

    public ProductResponse getProductResponse(Long id) {
        return toResponse(getProductEntity(id));
    }

    public Product getProductEntity(Long id) {
        return productRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Product not found with id: " + id));
    }

    public List<ProductResponse> getLowStockProducts() {
        return productRepository.findLowStockProducts().stream().map(this::toResponse).toList();
    }

    public Optional<ProductOffer> getBestActiveOffer(Long productId) {
        List<ProductOffer> offers = productOfferRepository.findActiveOffersForProduct(productId, LocalDate.now());
        return offers.isEmpty() ? Optional.empty() : Optional.of(offers.get(0));
    }

    public BigDecimal calculateDiscountedPrice(BigDecimal sellingPrice, BigDecimal discountPercent) {
        if (discountPercent == null || discountPercent.compareTo(BigDecimal.ZERO) <= 0) {
            return sellingPrice.setScale(2, RoundingMode.HALF_UP);
        }
        BigDecimal factor = BigDecimal.ONE.subtract(discountPercent.divide(BigDecimal.valueOf(100), 6, RoundingMode.HALF_UP));
        return sellingPrice.multiply(factor).setScale(2, RoundingMode.HALF_UP);
    }

    @Transactional
    public ProductResponse createProduct(ProductRequest req, User actor) {
        if (productRepository.existsBySkuIgnoreCase(req.sku())) {
            throw new ApiException("A product with SKU '" + req.sku() + "' already exists.");
        }
        Category category = categoryRepository.findById(req.categoryId())
                .orElseThrow(() -> new ResourceNotFoundException("Category not found."));
        Supplier supplier = req.supplierId() != null
                ? supplierRepository.findById(req.supplierId()).orElseThrow(() -> new ResourceNotFoundException("Supplier not found."))
                : null;

        Product p = new Product();
        p.setSku(req.sku().trim().toUpperCase());
        p.setName(req.name().trim());
        p.setBrand(req.brand().trim());
        p.setCategory(category);
        p.setSupplier(supplier);
        p.setSellingPrice(req.sellingPrice().setScale(2, RoundingMode.HALF_UP));
        p.setCostPrice(req.costPrice().setScale(2, RoundingMode.HALF_UP));
        p.setCurrentStock(req.currentStock());
        p.setMinStock(req.minStock());
        p.setUnit(req.unit() != null && !req.unit().isBlank() ? req.unit().trim() : "unit");
        p.setDescription(req.description());
        p.setImageUrl(req.imageUrl());
        p.setActive(req.active() == null || req.active());
        p.setShelfAvailable(req.shelfAvailable() == null ? req.currentStock() > 0 : req.shelfAvailable());
        p = productRepository.save(p);

        if (req.storeLocationId() != null) {
            assignLocation(p, req.storeLocationId(), actor);
        }

        if (req.currentStock() > 0) {
            InventoryTransaction it = new InventoryTransaction();
            it.setProduct(p);
            it.setUser(actor);
            it.setTransactionType("INITIAL");
            it.setQuantityChange(req.currentStock());
            it.setPreviousStock(0);
            it.setNewStock(req.currentStock());
            it.setReferenceType("PRODUCT_CREATE");
            it.setReferenceId(p.getId());
            it.setNotes("Initial stock on product creation");
            inventoryTransactionRepository.save(it);
        }

        auditService.log(actor, "PRODUCT_CREATED", "PRODUCT", p.getId(), "Created product " + p.getSku() + " - " + p.getName());
        return toResponse(p);
    }

    @Transactional
    public ProductResponse updateProduct(Long id, ProductRequest req, User actor) {
        Product p = getProductEntity(id);
        if (!p.getSku().equalsIgnoreCase(req.sku()) && productRepository.existsBySkuIgnoreCase(req.sku())) {
            throw new ApiException("A product with SKU '" + req.sku() + "' already exists.");
        }
        Category category = categoryRepository.findById(req.categoryId())
                .orElseThrow(() -> new ResourceNotFoundException("Category not found."));
        Supplier supplier = req.supplierId() != null
                ? supplierRepository.findById(req.supplierId()).orElseThrow(() -> new ResourceNotFoundException("Supplier not found."))
                : null;

        p.setSku(req.sku().trim().toUpperCase());
        p.setName(req.name().trim());
        p.setBrand(req.brand().trim());
        p.setCategory(category);
        p.setSupplier(supplier);
        p.setSellingPrice(req.sellingPrice().setScale(2, RoundingMode.HALF_UP));
        p.setCostPrice(req.costPrice().setScale(2, RoundingMode.HALF_UP));
        p.setMinStock(req.minStock());
        p.setUnit(req.unit() != null && !req.unit().isBlank() ? req.unit().trim() : "unit");
        p.setDescription(req.description());
        p.setImageUrl(req.imageUrl());
        if (req.active() != null) p.setActive(req.active());
        if (req.shelfAvailable() != null) p.setShelfAvailable(req.shelfAvailable());
        p = productRepository.save(p);

        if (req.storeLocationId() != null) {
            assignLocation(p, req.storeLocationId(), actor);
        }

        auditService.log(actor, "PRODUCT_UPDATED", "PRODUCT", p.getId(), "Updated product " + p.getSku());
        return toResponse(p);
    }

    @Transactional
    public void deactivateProduct(Long id, User actor) {
        Product p = getProductEntity(id);
        p.setActive(false);
        p.setShelfAvailable(false);
        productRepository.save(p);
        auditService.log(actor, "PRODUCT_DEACTIVATED", "PRODUCT", p.getId(), "Deactivated product " + p.getSku());
    }

    private void assignLocation(Product product, Long storeLocationId, User actor) {
        StoreLocation loc = storeLocationRepository.findById(storeLocationId)
                .orElseThrow(() -> new ResourceNotFoundException("Store location not found."));
        List<ProductLocation> existing = productLocationRepository.findByProductId(product.getId());
        for (ProductLocation pl : existing) {
            pl.setIsPrimary(false);
            productLocationRepository.save(pl);
        }
        ProductLocation target = productLocationRepository.findByProductIdAndStoreLocationId(product.getId(), storeLocationId)
                .orElseGet(ProductLocation::new);
        target.setProduct(product);
        target.setStoreLocation(loc);
        target.setIsPrimary(true);
        target.setShelfStatus(product.getCurrentStock() == 0 ? "OUT_OF_STOCK" :
                product.getCurrentStock() <= product.getMinStock() ? "LOW_STOCK" : "IN_STOCK");
        target.setUpdatedByUser(actor);
        productLocationRepository.save(target);
    }

    public ProductResponse toResponse(Product p) {
        Optional<ProductOffer> offerOpt = getBestActiveOffer(p.getId());
        BigDecimal discPct = offerOpt.map(ProductOffer::getDiscountPercent).orElse(BigDecimal.ZERO);
        BigDecimal discPrice = calculateDiscountedPrice(p.getSellingPrice(), discPct);
        String offerTitle = offerOpt.map(ProductOffer::getTitle).orElse(null);
        LocalDate offerEnd = offerOpt.map(ProductOffer::getEndDate).orElse(null);

        LocationDto locDto = productLocationRepository.findFirstByProductIdAndIsPrimaryTrue(p.getId())
                .map(pl -> {
                    StoreLocation sl = pl.getStoreLocation();
                    return new LocationDto(
                            sl.getId(), sl.getCode(), sl.getName(), sl.getFloorName(),
                            sl.getAisleCode(), sl.getSide(), sl.getRackCode(), sl.getShelfCode(),
                            pl.getShelfStatus(), sl.getFormattedLocation()
                    );
                })
                .orElse(null);

        return new ProductResponse(
                p.getId(), p.getSku(), p.getName(), p.getBrand(),
                p.getCategory() != null ? p.getCategory().getId() : null,
                p.getCategory() != null ? p.getCategory().getName() : null,
                p.getSupplier() != null ? p.getSupplier().getId() : null,
                p.getSupplier() != null ? p.getSupplier().getName() : null,
                p.getSellingPrice(), p.getCostPrice(), discPct, discPrice, offerTitle, offerEnd,
                p.getCurrentStock(), p.getMinStock(), p.getCurrentStock() <= p.getMinStock(),
                p.getUnit(), p.getDescription(), p.getImageUrl(),
                p.getActive(), p.getShelfAvailable(), locDto
        );
    }
}
