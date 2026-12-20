package com.primemart.service;

import com.primemart.dto.Dtos.*;
import com.primemart.entity.*;
import com.primemart.exception.ApiException;
import com.primemart.exception.ResourceNotFoundException;
import com.primemart.repository.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class InventoryService {

    private final ProductRepository productRepository;
    private final ProductLocationRepository productLocationRepository;
    private final InventoryTransactionRepository inventoryTransactionRepository;
    private final StockReplenishmentRequestRepository replenishmentRepository;
    private final AuditService auditService;

    public InventoryService(
            ProductRepository productRepository,
            ProductLocationRepository productLocationRepository,
            InventoryTransactionRepository inventoryTransactionRepository,
            StockReplenishmentRequestRepository replenishmentRepository,
            AuditService auditService) {
        this.productRepository = productRepository;
        this.productLocationRepository = productLocationRepository;
        this.inventoryTransactionRepository = inventoryTransactionRepository;
        this.replenishmentRepository = replenishmentRepository;
        this.auditService = auditService;
    }

    @Transactional
    public Product updateStock(Long productId, StockUpdateRequest req, User actor) {
        Product p = productRepository.findByIdForUpdate(productId)
                .orElseThrow(() -> new ResourceNotFoundException("Product not found."));
        int prev = p.getCurrentStock();
        int next = prev + req.quantityChange();
        if (next < 0) {
            throw new ApiException("Stock cannot go below zero. Current stock: " + prev);
        }
        p.setCurrentStock(next);
        if (next > 0 && !Boolean.TRUE.equals(p.getShelfAvailable())) {
            p.setShelfAvailable(true);
        } else if (next == 0) {
            p.setShelfAvailable(false);
        }
        productRepository.save(p);

        productLocationRepository.findFirstByProductIdAndIsPrimaryTrue(p.getId()).ifPresent(pl -> {
            pl.setShelfStatus(next == 0 ? "OUT_OF_STOCK" : next <= p.getMinStock() ? "LOW_STOCK" : "IN_STOCK");
            pl.setUpdatedByUser(actor);
            productLocationRepository.save(pl);
        });

        String type = req.transactionType().trim().toUpperCase();
        InventoryTransaction it = new InventoryTransaction();
        it.setProduct(p);
        it.setUser(actor);
        it.setTransactionType(type);
        it.setQuantityChange(req.quantityChange());
        it.setPreviousStock(prev);
        it.setNewStock(next);
        it.setReferenceType("MANUAL_UPDATE");
        it.setNotes(req.notes() != null ? req.notes() : "Manual inventory update");
        inventoryTransactionRepository.save(it);

        auditService.log(actor, "STOCK_UPDATED", "PRODUCT", p.getId(),
                p.getSku() + " stock changed " + prev + " -> " + next + " (" + type + ")");
        return p;
    }

    @Transactional
    public Product updateShelfAvailability(Long productId, ShelfUpdateRequest req, User actor) {
        Product p = productRepository.findById(productId)
                .orElseThrow(() -> new ResourceNotFoundException("Product not found."));
        p.setShelfAvailable(req.shelfAvailable());
        productRepository.save(p);

        productLocationRepository.findFirstByProductIdAndIsPrimaryTrue(p.getId()).ifPresent(pl -> {
            if (req.shelfStatus() != null && !req.shelfStatus().isBlank()) {
                pl.setShelfStatus(req.shelfStatus().trim().toUpperCase());
            } else {
                pl.setShelfStatus(Boolean.TRUE.equals(req.shelfAvailable()) ? "IN_STOCK" : "OUT_OF_STOCK");
            }
            if (req.notes() != null) pl.setNotes(req.notes());
            pl.setUpdatedByUser(actor);
            productLocationRepository.save(pl);
        });

        auditService.log(actor, "SHELF_UPDATED", "PRODUCT", p.getId(),
                "Shelf availability for " + p.getSku() + " set to " + req.shelfAvailable());
        return p;
    }

    public List<InventoryTransaction> getTransactions(Long productId) {
        return productId != null
                ? inventoryTransactionRepository.findByProductIdOrderByCreatedAtDesc(productId)
                : inventoryTransactionRepository.findAllByOrderByCreatedAtDesc();
    }

    @Transactional
    public StockReplenishmentRequest createReplenishmentRequest(ReplenishmentRequestDto req, User actor) {
        Product p = productRepository.findById(req.productId())
                .orElseThrow(() -> new ResourceNotFoundException("Product not found."));
        StockReplenishmentRequest sr = new StockReplenishmentRequest();
        sr.setProduct(p);
        sr.setRequestedByUser(actor);
        sr.setRequestedQuantity(req.requestedQuantity());
        sr.setCurrentStockSnapshot(p.getCurrentStock());
        sr.setPriority(req.priority() != null ? req.priority().trim().toUpperCase() : "MEDIUM");
        sr.setStatus("PENDING");
        sr.setNotes(req.notes());
        sr = replenishmentRepository.save(sr);
        auditService.log(actor, "REPLENISHMENT_REQUESTED", "REPLENISHMENT", sr.getId(),
                "Requested " + sr.getRequestedQuantity() + " units of " + p.getSku());
        return sr;
    }

    public List<StockReplenishmentRequest> getAllReplenishmentRequests() {
        return replenishmentRepository.findAllByOrderByCreatedAtDesc();
    }

    @Transactional
    public StockReplenishmentRequest updateReplenishmentStatus(Long id, StatusUpdateRequest req, User actor) {
        StockReplenishmentRequest sr = replenishmentRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Replenishment request not found."));
        String newStatus = req.status().trim().toUpperCase();
        sr.setStatus(newStatus);
        sr.setReviewedByUser(actor);
        if (req.notes() != null && !req.notes().isBlank()) sr.setNotes(req.notes());
        sr = replenishmentRepository.save(sr);

        if ("FULFILLED".equals(newStatus)) {
            updateStock(sr.getProduct().getId(),
                    new StockUpdateRequest(sr.getRequestedQuantity(), "RESTOCK", "Replenishment request #" + sr.getId() + " fulfilled"),
                    actor);
        }
        return sr;
    }
}
