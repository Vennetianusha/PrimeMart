# PrimeMart – System Architecture

PrimeMart follows a clean **Layered Monolithic Spring Boot Architecture**:

```text
Browser (HTML5 / Bootstrap 5 / Vanilla JS / Chart.js)
        │  Fetch API + Session Cookie + X-XSRF-TOKEN
        ▼
Spring Security Filter Chain (BCrypt, Role Authorization, Cookie CSRF)
        │
        ▼
REST Controllers (Auth, PublicCatalog, CartCheckout, CustomerFeature, Staff, Admin)
        │  Jakarta Validation + Record DTOs
        ▼
Service Layer (@Transactional, Pessimistic Locking, BigDecimal Money Math)
        │
        ▼
Spring Data JPA Repositories (Hibernate 6, ddl-auto=validate)
        │
        ▼
MySQL 8 (primemart, InnoDB, utf8mb4)
```

## Key Design Decisions
- **Single Deployable Process:** Static frontend assets live under `src/main/resources/static/` and are served directly by Spring Boot.
- **Financial Precision:** All prices, discounts, taxes, and totals use `BigDecimal` on the backend and `DECIMAL(12,2)` in MySQL. Client-side totals are never trusted.
- **Concurrency & Idempotency:** Order payment confirmation acquires `PESSIMISTIC_WRITE` locks on the `Sale` and `Product` rows, checks `idempotency_key`, and verifies no duplicate `SALE` entry exists in `inventory_transactions`.
