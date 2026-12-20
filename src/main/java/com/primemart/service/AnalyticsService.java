package com.primemart.service;

import com.primemart.dto.Dtos.*;
import com.primemart.entity.Sale;
import com.primemart.repository.*;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.YearMonth;
import java.time.format.DateTimeFormatter;
import java.util.*;

@Service
public class AnalyticsService {

    private final ProductRepository productRepository;
    private final UserRepository userRepository;
    private final SaleRepository saleRepository;
    private final SaleItemRepository saleItemRepository;
    private final ProductReportRepository productReportRepository;
    private final ProductService productService;
    private final CheckoutService checkoutService;

    public AnalyticsService(
            ProductRepository productRepository,
            UserRepository userRepository,
            SaleRepository saleRepository,
            SaleItemRepository saleItemRepository,
            ProductReportRepository productReportRepository,
            ProductService productService,
            CheckoutService checkoutService) {
        this.productRepository = productRepository;
        this.userRepository = userRepository;
        this.saleRepository = saleRepository;
        this.saleItemRepository = saleItemRepository;
        this.productReportRepository = productReportRepository;
        this.productService = productService;
        this.checkoutService = checkoutService;
    }

    public AdminDashboardResponse getAdminDashboard() {
        long totalProducts = productRepository.count();
        long totalCustomers = userRepository.countByRoleName("CUSTOMER");
        long totalStaff = userRepository.countByRoleName("STAFF");
        long totalSales = saleRepository.countSuccessfulSales();
        BigDecimal totalRevenue = saleRepository.sumConfirmedRevenue();
        long lowStockCount = productRepository.countLowStockProducts();
        long openReportsCount = productReportRepository.countByStatus("OPEN") + productReportRepository.countByStatus("IN_REVIEW");

        // Monthly revenue (last 6 months)
        LocalDateTime sixMonthsAgo = LocalDate.now().minusMonths(5).withDayOfMonth(1).atStartOfDay();
        List<Sale> sales = saleRepository.findSuccessfulSalesSince(sixMonthsAgo);
        Map<YearMonth, BigDecimal> revMap = new LinkedHashMap<>();
        Map<YearMonth, Long> countMap = new LinkedHashMap<>();
        for (int i = 5; i >= 0; i--) {
            YearMonth ym = YearMonth.now().minusMonths(i);
            revMap.put(ym, BigDecimal.ZERO);
            countMap.put(ym, 0L);
        }
        for (Sale s : sales) {
            YearMonth ym = YearMonth.from(s.getCreatedAt());
            if (revMap.containsKey(ym)) {
                revMap.put(ym, revMap.get(ym).add(s.getTotalAmount()));
                countMap.put(ym, countMap.get(ym) + 1);
            }
        }
        DateTimeFormatter fmt = DateTimeFormatter.ofPattern("MMM yyyy");
        List<MonthlyRevenuePoint> monthly = new ArrayList<>();
        revMap.forEach((ym, rev) -> monthly.add(new MonthlyRevenuePoint(ym.format(fmt), rev, countMap.get(ym))));

        // Top 5 selling products
        List<TopProductPoint> topProducts = saleItemRepository.findTopSellingProducts().stream()
                .limit(5)
                .map(row -> new TopProductPoint(
                        ((Number) row[0]).longValue(),
                        (String) row[1],
                        ((Number) row[2]).longValue(),
                        (BigDecimal) row[3]
                )).toList();

        // Category-wise sales
        List<CategorySalesPoint> categorySales = saleItemRepository.findCategoryWiseSales().stream()
                .map(row -> new CategorySalesPoint(
                        (String) row[0],
                        (BigDecimal) row[1],
                        ((Number) row[2]).longValue()
                )).toList();

        List<SaleResponse> recentSales = saleRepository.findTop10ByOrderByCreatedAtDesc().stream()
                .map(checkoutService::toSaleResponse).toList();
        List<ProductResponse> lowStock = productService.getLowStockProducts();

        return new AdminDashboardResponse(
                totalProducts, totalCustomers, totalStaff, totalSales, totalRevenue,
                lowStockCount, openReportsCount, monthly, topProducts, categorySales, recentSales, lowStock
        );
    }

    public StaffDashboardResponse getStaffDashboard() {
        LocalDateTime startOfToday = LocalDate.now().atStartOfDay();
        long todaySales = saleRepository.countSuccessfulSalesSince(startOfToday);
        BigDecimal todayRevenue = saleRepository.sumRevenueSince(startOfToday);
        long availableProducts = productRepository.countAvailableProducts();
        long lowStockCount = productRepository.countLowStockProducts();
        long openReportsCount = productReportRepository.countByStatus("OPEN") + productReportRepository.countByStatus("IN_REVIEW");
        List<ProductResponse> lowStock = productService.getLowStockProducts();
        List<SaleResponse> recentSales = saleRepository.findTop10ByOrderByCreatedAtDesc().stream()
                .map(checkoutService::toSaleResponse).toList();

        return new StaffDashboardResponse(
                todaySales, todayRevenue, availableProducts, lowStockCount, openReportsCount, lowStock, recentSales
        );
    }
}
