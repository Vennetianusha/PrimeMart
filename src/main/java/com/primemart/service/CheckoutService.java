package com.primemart.service;

import com.primemart.dto.Dtos.*;
import com.primemart.entity.*;
import com.primemart.exception.ApiException;
import com.primemart.exception.ResourceNotFoundException;
import com.primemart.repository.*;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.util.*;

@Service
public class CheckoutService {

    private final SaleRepository saleRepository;
    private final PaymentTransactionRepository paymentTransactionRepository;
    private final ProductRepository productRepository;
    private final ProductLocationRepository productLocationRepository;
    private final InventoryTransactionRepository inventoryTransactionRepository;
    private final CustomerRepository customerRepository;
    private final CartService cartService;
    private final ProductService productService;
    private final AuditService auditService;

    @Value("${primemart.tax.rate:0.05}")
    private BigDecimal taxRate;

    public CheckoutService(
            SaleRepository saleRepository,
            PaymentTransactionRepository paymentTransactionRepository,
            ProductRepository productRepository,
            ProductLocationRepository productLocationRepository,
            InventoryTransactionRepository inventoryTransactionRepository,
            CustomerRepository customerRepository,
            CartService cartService,
            ProductService productService,
            AuditService auditService) {
        this.saleRepository = saleRepository;
        this.paymentTransactionRepository = paymentTransactionRepository;
        this.productRepository = productRepository;
        this.productLocationRepository = productLocationRepository;
        this.inventoryTransactionRepository = inventoryTransactionRepository;
        this.customerRepository = customerRepository;
        this.cartService = cartService;
        this.productService = productService;
        this.auditService = auditService;
    }

    @Transactional
    public SaleResponse createPendingOrder(User user, CheckoutOrderRequest req, String channel) {
        List<CartItemRequest> itemsToOrder = req.items();
        if (itemsToOrder == null || itemsToOrder.isEmpty()) {
            Cart cart = cartService.getOrCreateCart(user);
            if (cart.getItems().isEmpty()) {
                throw new ApiException("Your cart is empty. Add products before checkout.");
            }
            itemsToOrder = cart.getItems().stream()
                    .map(ci -> new CartItemRequest(ci.getProduct().getId(), ci.getQuantity()))
                    .toList();
        }

        Customer customer = customerRepository.findByUserId(user.getId()).orElseGet(() -> {
            Customer c = new Customer();
            c.setUser(user);
            c.setLoyaltyPoints(0);
            return customerRepository.save(c);
        });

        Sale sale = new Sale();
        sale.setInvoiceNumber(generateInvoiceNumber());
        sale.setCustomer(customer);
        sale.setProcessedByUser(user);
        sale.setSaleChannel(channel != null ? channel : "ONLINE");
        sale.setPaymentMethod(req.paymentMethod().trim().toUpperCase());
        sale.setPaymentStatus("PENDING");
        sale.setOrderStatus("PENDING");
        sale.setShippingAddress(req.shippingAddress() != null && !req.shippingAddress().isBlank()
                ? req.shippingAddress().trim() : customer.getAddress());
        sale.setNotes(req.notes());

        BigDecimal subtotal = BigDecimal.ZERO;
        BigDecimal discountTotal = BigDecimal.ZERO;

        for (CartItemRequest itemReq : itemsToOrder) {
            Product p = productRepository.findById(itemReq.productId())
                    .orElseThrow(() -> new ResourceNotFoundException("Product not found: " + itemReq.productId()));
            if (!Boolean.TRUE.equals(p.getActive())) {
                throw new ApiException("Product is no longer active: " + p.getName());
            }
            if (itemReq.quantity() > p.getCurrentStock()) {
                throw new ApiException("Insufficient stock for " + p.getName() + ". Available: " + p.getCurrentStock());
            }

            BigDecimal discPct = productService.getBestActiveOffer(p.getId())
                    .map(ProductOffer::getDiscountPercent)
                    .orElse(BigDecimal.ZERO);
            BigDecimal effectivePrice = productService.calculateDiscountedPrice(p.getSellingPrice(), discPct);
            BigDecimal lineSub = p.getSellingPrice().multiply(BigDecimal.valueOf(itemReq.quantity())).setScale(2, RoundingMode.HALF_UP);
            BigDecimal lineTotal = effectivePrice.multiply(BigDecimal.valueOf(itemReq.quantity())).setScale(2, RoundingMode.HALF_UP);
            BigDecimal lineDisc = lineSub.subtract(lineTotal).setScale(2, RoundingMode.HALF_UP);

            SaleItem si = new SaleItem();
            si.setSale(sale);
            si.setProduct(p);
            si.setProductName(p.getName());
            si.setSku(p.getSku());
            si.setQuantity(itemReq.quantity());
            si.setUnitPrice(p.getSellingPrice());
            si.setDiscountPercent(discPct);
            si.setDiscountAmount(lineDisc);
            si.setLineTotal(lineTotal);
            sale.getItems().add(si);

            subtotal = subtotal.add(lineSub);
            discountTotal = discountTotal.add(lineDisc);
        }

        BigDecimal netBeforeTax = subtotal.subtract(discountTotal);
        BigDecimal tax = netBeforeTax.multiply(taxRate).setScale(2, RoundingMode.HALF_UP);
        sale.setSubtotal(subtotal);
        sale.setDiscountTotal(discountTotal);
        sale.setTaxTotal(tax);
        sale.setTotalAmount(netBeforeTax.add(tax).setScale(2, RoundingMode.HALF_UP));

        sale = saleRepository.save(sale);
        auditService.log(user, "ORDER_CREATED", "SALE", sale.getId(),
                "Created pending order " + sale.getInvoiceNumber() + " for ₹" + sale.getTotalAmount());
        return toSaleResponse(sale);
    }

    /**
     * Processes a backend-driven simulated payment with pessimistic locking and idempotency protection.
     * Guarantees stock is deducted EXACTLY ONCE on success, and NEVER deducted on failure.
     */
    @Transactional
    public SaleResponse confirmSimulatedPayment(User actor, ConfirmPaymentRequest req) {
        if (req.idempotencyKey() != null && !req.idempotencyKey().isBlank()) {
            Optional<PaymentTransaction> prev = paymentTransactionRepository.findByIdempotencyKey(req.idempotencyKey());
            if (prev.isPresent()) {
                return toSaleResponse(prev.get().getSale());
            }
        }

        Sale sale = saleRepository.findByIdForUpdate(req.saleId())
                .orElseThrow(() -> new ResourceNotFoundException("Order not found with id: " + req.saleId()));

        // Verify ownership unless ADMIN/STAFF
        boolean privileged = actor.hasRole("ADMIN") || actor.hasRole("STAFF");
        if (!privileged && (sale.getCustomer() == null || !sale.getCustomer().getUser().getId().equals(actor.getId()))) {
            throw new ApiException(HttpStatus.FORBIDDEN, "You are not authorized to pay for this order.");
        }

        // Prevent duplicate payment confirmation
        if ("SUCCESS".equalsIgnoreCase(sale.getPaymentStatus())) {
            return toSaleResponse(sale);
        }

        PaymentTransaction txn = new PaymentTransaction();
        txn.setSale(sale);
        txn.setTransactionRef("TXN-" + UUID.randomUUID().toString().substring(0, 12).toUpperCase());
        txn.setPaymentMethod(req.paymentMethod().trim().toUpperCase());
        txn.setAmount(sale.getTotalAmount());
        txn.setIdempotencyKey(req.idempotencyKey() != null && !req.idempotencyKey().isBlank()
                ? req.idempotencyKey() : null);
        txn.setProcessedAt(LocalDateTime.now());

        if (!req.simulateSuccess()) {
            txn.setStatus("FAILED");
            txn.setFailureReason(req.failureReason() != null && !req.failureReason().isBlank()
                    ? req.failureReason() : "Payment declined during verification. No amount was deducted.");
            paymentTransactionRepository.save(txn);

            sale.setPaymentStatus("FAILED");
            sale.setOrderStatus("PENDING");
            saleRepository.save(sale);

            auditService.log(actor, "PAYMENT_FAILED", "SALE", sale.getId(),
                    "Payment failed for " + sale.getInvoiceNumber() + " (no stock deducted)");
            return toSaleResponse(sale);
        }

        // Lock and verify all product stocks BEFORE deducting anything
        boolean alreadyDeducted = inventoryTransactionRepository
                .existsByReferenceTypeAndReferenceIdAndTransactionType("SALE", sale.getId(), "SALE");

        if (!alreadyDeducted) {
            Map<Long, Product> lockedProducts = new LinkedHashMap<>();
            for (SaleItem item : sale.getItems()) {
                Product p = productRepository.findByIdForUpdate(item.getProduct().getId())
                        .orElseThrow(() -> new ResourceNotFoundException("Product not found: " + item.getProductName()));
                if (p.getCurrentStock() < item.getQuantity()) {
                    txn.setStatus("FAILED");
                    txn.setFailureReason("Insufficient stock for " + p.getName() + " (available: " + p.getCurrentStock() + ")");
                    paymentTransactionRepository.save(txn);
                    sale.setPaymentStatus("FAILED");
                    saleRepository.save(sale);
                    throw new ApiException(HttpStatus.CONFLICT,
                            "Insufficient stock for " + p.getName() + ". Available: " + p.getCurrentStock());
                }
                lockedProducts.put(p.getId(), p);
            }

            // Deduct stock exactly once and log inventory transactions
            for (SaleItem item : sale.getItems()) {
                Product p = lockedProducts.get(item.getProduct().getId());
                int previous = p.getCurrentStock();
                int updated = previous - item.getQuantity();
                p.setCurrentStock(updated);
                if (updated == 0) {
                    p.setShelfAvailable(false);
                }
                productRepository.save(p);

                productLocationRepository.findFirstByProductIdAndIsPrimaryTrue(p.getId()).ifPresent(pl -> {
                    pl.setShelfStatus(updated == 0 ? "OUT_OF_STOCK" : updated <= p.getMinStock() ? "LOW_STOCK" : "IN_STOCK");
                    pl.setUpdatedByUser(actor);
                    productLocationRepository.save(pl);
                });

                InventoryTransaction it = new InventoryTransaction();
                it.setProduct(p);
                it.setUser(actor);
                it.setTransactionType("SALE");
                it.setQuantityChange(-item.getQuantity());
                it.setPreviousStock(previous);
                it.setNewStock(updated);
                it.setReferenceType("SALE");
                it.setReferenceId(sale.getId());
                it.setNotes("Sold via invoice " + sale.getInvoiceNumber());
                inventoryTransactionRepository.save(it);
            }
        }

        txn.setStatus("SUCCESS");
        paymentTransactionRepository.save(txn);

        sale.setPaymentMethod(req.paymentMethod().trim().toUpperCase());
        sale.setPaymentStatus("SUCCESS");
        sale.setOrderStatus("CONFIRMED");
        saleRepository.save(sale);

        // Award loyalty points (1 point per ₹100)
        if (sale.getCustomer() != null) {
            int earned = sale.getTotalAmount().divide(BigDecimal.valueOf(100), 0, RoundingMode.DOWN).intValue();
            if (earned > 0) {
                Customer c = sale.getCustomer();
                c.setLoyaltyPoints(c.getLoyaltyPoints() + earned);
                customerRepository.save(c);
            }
        }

        // Clear cart for online customer checkout
        if ("ONLINE".equalsIgnoreCase(sale.getSaleChannel()) && !privileged) {
            cartService.clearCart(actor);
        }

        auditService.log(actor, "PAYMENT_SUCCESS", "SALE", sale.getId(),
                "Payment confirmed for " + sale.getInvoiceNumber() + " • ₹" + sale.getTotalAmount());
        return toSaleResponse(sale);
    }

    public List<SaleResponse> getCustomerOrders(User user) {
        Customer customer = customerRepository.findByUserId(user.getId()).orElse(null);
        if (customer == null) return List.of();
        return saleRepository.findByCustomerIdOrderByCreatedAtDesc(customer.getId())
                .stream().map(this::toSaleResponse).toList();
    }

    public List<SaleResponse> getAllSales() {
        return saleRepository.findAllByOrderByCreatedAtDesc().stream().map(this::toSaleResponse).toList();
    }

    public SaleResponse getSaleById(Long saleId, User actor) {
        Sale sale = saleRepository.findById(saleId)
                .orElseThrow(() -> new ResourceNotFoundException("Order not found."));
        boolean privileged = actor.hasRole("ADMIN") || actor.hasRole("STAFF");
        if (!privileged && (sale.getCustomer() == null || !sale.getCustomer().getUser().getId().equals(actor.getId()))) {
            throw new ApiException(HttpStatus.FORBIDDEN, "You are not authorized to view this order.");
        }
        return toSaleResponse(sale);
    }

    public SaleResponse toSaleResponse(Sale s) {
        List<SaleItemResponse> items = s.getItems().stream()
                .map(si -> new SaleItemResponse(
                        si.getProduct().getId(), si.getProductName(), si.getSku(),
                        si.getQuantity(), si.getUnitPrice(), si.getDiscountPercent(),
                        si.getDiscountAmount(), si.getLineTotal()))
                .toList();
        return new SaleResponse(
                s.getId(),
                s.getInvoiceNumber(),
                s.getCustomer() != null ? s.getCustomer().getUser().getFullName() : "Walk-in Customer",
                s.getCustomer() != null ? s.getCustomer().getUser().getEmail() : null,
                s.getProcessedByUser() != null ? s.getProcessedByUser().getFullName() : "System",
                s.getSaleChannel(),
                s.getSubtotal(),
                s.getDiscountTotal(),
                s.getTaxTotal(),
                s.getTotalAmount(),
                s.getPaymentMethod(),
                s.getPaymentStatus(),
                s.getOrderStatus(),
                s.getShippingAddress(),
                s.getCreatedAt(),
                items
        );
    }

    private String generateInvoiceNumber() {
        long ts = System.currentTimeMillis() % 10000000L;
        int rand = new Random().nextInt(900) + 100;
        return "PM-" + ts + "-" + rand;
    }
}
