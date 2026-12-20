package com.primemart.controller;

import com.primemart.dto.Dtos.*;
import com.primemart.entity.Category;
import com.primemart.entity.ProductOffer;
import com.primemart.entity.StoreLocation;
import com.primemart.repository.CategoryRepository;
import com.primemart.repository.ProductOfferRepository;
import com.primemart.repository.StoreLocationRepository;
import com.primemart.service.ProductService;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

@RestController
@RequestMapping("/api")
public class PublicCatalogController {

    private final ProductService productService;
    private final CategoryRepository categoryRepository;
    private final ProductOfferRepository productOfferRepository;
    private final StoreLocationRepository storeLocationRepository;

    public PublicCatalogController(
            ProductService productService,
            CategoryRepository categoryRepository,
            ProductOfferRepository productOfferRepository,
            StoreLocationRepository storeLocationRepository) {
        this.productService = productService;
        this.categoryRepository = categoryRepository;
        this.productOfferRepository = productOfferRepository;
        this.storeLocationRepository = storeLocationRepository;
    }

    @GetMapping("/products")
    public List<ProductResponse> listProducts(
            @RequestParam(required = false) Long categoryId,
            @RequestParam(required = false) String search,
            @RequestParam(required = false) BigDecimal minPrice,
            @RequestParam(required = false) BigDecimal maxPrice,
            @RequestParam(defaultValue = "false") boolean inStockOnly) {
        return productService.searchProducts(true, categoryId, search, minPrice, maxPrice, inStockOnly);
    }

    @GetMapping("/products/{id}")
    public ProductResponse getProduct(@PathVariable Long id) {
        return productService.getProductResponse(id);
    }

    @GetMapping("/categories")
    public List<Category> listCategories() {
        return categoryRepository.findByActiveTrueOrderByDisplayOrderAscNameAsc();
    }

    @GetMapping("/offers/active")
    public List<OfferResponse> listActiveOffers() {
        return productOfferRepository.findActiveOffersOn(LocalDate.now()).stream()
                .map(this::toOfferResponse).toList();
    }

    @GetMapping("/store-locations")
    public List<StoreLocation> listLocations() {
        return storeLocationRepository.findByActiveTrueOrderByFloorNameAscAisleCodeAsc();
    }

    private OfferResponse toOfferResponse(ProductOffer o) {
        BigDecimal orig = o.getProduct().getSellingPrice();
        BigDecimal disc = productService.calculateDiscountedPrice(orig, o.getDiscountPercent());
        return new OfferResponse(
                o.getId(), o.getProduct().getId(), o.getProduct().getName(), o.getProduct().getSku(),
                orig, disc, o.getTitle(), o.getDescription(), o.getDiscountPercent(),
                o.getStartDate(), o.getEndDate(), o.getActive(), o.isValidToday()
        );
    }
}
