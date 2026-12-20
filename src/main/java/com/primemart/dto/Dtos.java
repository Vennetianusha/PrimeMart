package com.primemart.dto;

import jakarta.validation.constraints.*;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Set;

public final class Dtos {

    private Dtos() {}

    // --- Auth DTOs ---
    public record RegisterRequest(
        @NotBlank @Size(min = 2, max = 120) String fullName,
        @NotBlank @Email @Size(max = 150) String email,
        @NotBlank @Size(min = 6, max = 100) String password,
        @Size(max = 20) String phone,
        @Size(max = 350) String address,
        @Size(max = 80) String city,
        @Size(max = 15) String pincode
    ) {}

    public record LoginRequest(
        @NotBlank @Size(max = 150) String email,
        @NotBlank String password
    ) {}

    public record AdminSetupRequest(
        @NotBlank @Size(min = 2, max = 120) String fullName,
        @NotBlank @Email @Size(max = 150) String email,
        @NotBlank @Size(min = 8, max = 100) String password,
        @Size(max = 20) String phone
    ) {}

    public record UserInfoResponse(
        Long id,
        String email,
        String fullName,
        String phone,
        Set<String> roles,
        Boolean active,
        Long customerId,
        Integer loyaltyPoints,
        String address,
        String city,
        String pincode
    ) {}

    public record ProfileUpdateRequest(
        @NotBlank @Size(min = 2, max = 120) String fullName,
        @Size(max = 20) String phone,
        @Size(max = 350) String address,
        @Size(max = 80) String city,
        @Size(max = 15) String pincode
    ) {}

    // --- Catalog DTOs ---
    public record LocationDto(
        Long id,
        String code,
        String name,
        String floorName,
        String aisleCode,
        String side,
        String rackCode,
        String shelfCode,
        String shelfStatus,
        String formattedLocation
    ) {}

    public record ProductResponse(
        Long id,
        String sku,
        String name,
        String brand,
        Long categoryId,
        String categoryName,
        Long supplierId,
        String supplierName,
        BigDecimal sellingPrice,
        BigDecimal costPrice,
        BigDecimal discountPercent,
        BigDecimal discountedPrice,
        String offerTitle,
        LocalDate offerEndDate,
        Integer currentStock,
        Integer minStock,
        boolean lowStock,
        String unit,
        String description,
        String imageUrl,
        Boolean active,
        Boolean shelfAvailable,
        LocationDto location
    ) {}

    public record ProductRequest(
        @NotBlank @Size(max = 60) String sku,
        @NotBlank @Size(max = 180) String name,
        @NotBlank @Size(max = 100) String brand,
        @NotNull Long categoryId,
        Long supplierId,
        @NotNull @DecimalMin("0.01") BigDecimal sellingPrice,
        @NotNull @DecimalMin("0.00") BigDecimal costPrice,
        @NotNull @Min(0) Integer currentStock,
        @NotNull @Min(0) Integer minStock,
        @Size(max = 40) String unit,
        String description,
        @Size(max = 500) String imageUrl,
        Boolean active,
        Boolean shelfAvailable,
        Long storeLocationId
    ) {}

    public record CategoryRequest(
        @NotBlank @Size(max = 100) String name,
        @Size(max = 500) String description,
        @Size(max = 60) String icon,
        Integer displayOrder,
        Boolean active
    ) {}

    public record SupplierRequest(
        @NotBlank @Size(max = 150) String name,
        @Size(max = 120) String contactPerson,
        @Email @Size(max = 150) String email,
        @Size(max = 25) String phone,
        @Size(max = 300) String address,
        @Size(max = 80) String city,
        Boolean active
    ) {}

    public record StoreLocationRequest(
        @NotBlank @Size(max = 40) String code,
        @NotBlank @Size(max = 120) String name,
        @NotBlank @Size(max = 60) String floorName,
        @NotBlank @Size(max = 30) String aisleCode,
        @NotBlank String side,
        @NotBlank @Size(max = 30) String rackCode,
        @NotBlank @Size(max = 30) String shelfCode,
        @Size(max = 255) String description
    ) {}

    // --- Cart & Budget DTOs ---
    public record CartItemRequest(
        @NotNull Long productId,
        @NotNull @Min(1) @Max(500) Integer quantity
    ) {}

    public record CartBudgetRequest(
        @DecimalMin("0.00") BigDecimal budgetAmount
    ) {}

    public record CartItemResponse(
        Long productId,
        String sku,
        String name,
        String brand,
        String imageUrl,
        Integer quantity,
        Integer availableStock,
        BigDecimal unitPrice,
        BigDecimal discountPercent,
        BigDecimal effectivePrice,
        BigDecimal lineSubtotal,
        BigDecimal lineDiscount,
        BigDecimal lineTotal
    ) {}

    public record CartResponse(
        List<CartItemResponse> items,
        int totalItems,
        BigDecimal subtotal,
        BigDecimal discountTotal,
        BigDecimal estimatedTax,
        BigDecimal totalAmount,
        BigDecimal budgetAmount,
        BigDecimal remainingBudget,
        BigDecimal overBudgetAmount,
        boolean overBudget
    ) {}

    // --- Checkout & Payment DTOs ---
    public record CheckoutOrderRequest(
        @NotBlank String paymentMethod,
        @Size(max = 350) String shippingAddress,
        @Size(max = 500) String notes,
        List<CartItemRequest> items
    ) {}

    public record ConfirmPaymentRequest(
        @NotNull Long saleId,
        @NotBlank String paymentMethod,
        boolean simulateSuccess,
        String idempotencyKey,
        String failureReason
    ) {}

    public record SaleItemResponse(
        Long productId,
        String productName,
        String sku,
        Integer quantity,
        BigDecimal unitPrice,
        BigDecimal discountPercent,
        BigDecimal discountAmount,
        BigDecimal lineTotal
    ) {}

    public record SaleResponse(
        Long id,
        String invoiceNumber,
        String customerName,
        String customerEmail,
        String processedByName,
        String saleChannel,
        BigDecimal subtotal,
        BigDecimal discountTotal,
        BigDecimal taxTotal,
        BigDecimal totalAmount,
        String paymentMethod,
        String paymentStatus,
        String orderStatus,
        String shippingAddress,
        LocalDateTime createdAt,
        List<SaleItemResponse> items
    ) {}

    // --- Offer DTOs ---
    public record OfferRequest(
        @NotNull Long productId,
        @NotBlank @Size(max = 150) String title,
        @Size(max = 400) String description,
        @NotNull @DecimalMin("1.00") @DecimalMax("90.00") BigDecimal discountPercent,
        @NotNull LocalDate startDate,
        @NotNull LocalDate endDate,
        Boolean active
    ) {}

    public record OfferResponse(
        Long id,
        Long productId,
        String productName,
        String sku,
        BigDecimal originalPrice,
        BigDecimal discountedPrice,
        String title,
        String description,
        BigDecimal discountPercent,
        LocalDate startDate,
        LocalDate endDate,
        Boolean active,
        boolean validNow
    ) {}

    // --- Inventory & Shelf DTOs ---
    public record StockUpdateRequest(
        @NotNull Integer quantityChange,
        @NotBlank String transactionType,
        @Size(max = 350) String notes
    ) {}

    public record ShelfUpdateRequest(
        @NotNull Boolean shelfAvailable,
        String shelfStatus,
        String notes
    ) {}

    public record ReplenishmentRequestDto(
        @NotNull Long productId,
        @NotNull @Min(1) Integer requestedQuantity,
        String priority,
        String notes
    ) {}

    public record StatusUpdateRequest(
        @NotBlank String status,
        String notes
    ) {}

    // --- Staff & Customer Management ---
    public record StaffCreateRequest(
        @NotBlank @Size(min = 2, max = 120) String fullName,
        @NotBlank @Email @Size(max = 150) String email,
        @NotBlank @Size(min = 6, max = 100) String password,
        @Size(max = 20) String phone,
        @Size(max = 80) String designation,
        @Size(max = 80) String department,
        LocalDate joiningDate,
        String role
    ) {}

    public record StaffUpdateRequest(
        @NotBlank @Size(min = 2, max = 120) String fullName,
        @Size(max = 20) String phone,
        @Size(max = 80) String designation,
        @Size(max = 80) String department,
        LocalDate joiningDate,
        Boolean active,
        @Size(min = 6, max = 100) String newPassword
    ) {}

    // --- Reports & Shopping Lists ---
    public record ProductReportRequest(
        @NotNull Long productId,
        @NotBlank String reportType,
        @NotBlank @Size(max = 600) String description,
        @Size(max = 200) String expectedLocation
    ) {}

    public record ShoppingListCreateRequest(
        @NotBlank @Size(max = 120) String name,
        @Size(max = 300) String notes
    ) {}

    public record ShoppingListItemRequest(
        @NotNull Long productId,
        @NotNull @Min(1) Integer quantity,
        String notes
    ) {}

    // --- Analytics DTOs ---
    public record AdminDashboardResponse(
        long totalProducts,
        long totalCustomers,
        long totalStaff,
        long totalSales,
        BigDecimal totalRevenue,
        long lowStockCount,
        long openReportsCount,
        List<MonthlyRevenuePoint> monthlyRevenue,
        List<TopProductPoint> topProducts,
        List<CategorySalesPoint> categorySales,
        List<SaleResponse> recentSales,
        List<ProductResponse> lowStockProducts
    ) {}

    public record StaffDashboardResponse(
        long todaySales,
        BigDecimal todayRevenue,
        long availableProducts,
        long lowStockCount,
        long openReportsCount,
        List<ProductResponse> lowStockProducts,
        List<SaleResponse> recentSales
    ) {}

    public record MonthlyRevenuePoint(String month, BigDecimal revenue, long salesCount) {}
    public record TopProductPoint(Long productId, String productName, long unitsSold, BigDecimal revenue) {}
    public record CategorySalesPoint(String categoryName, BigDecimal revenue, long unitsSold) {}
}
