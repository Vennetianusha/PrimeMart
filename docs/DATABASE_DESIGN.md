# PrimeMart – Database Design

Database Name: `primemart` (MySQL 8, InnoDB, `utf8mb4_unicode_ci`)

## Core Tables (11)
- `roles` – `ADMIN`, `STAFF`, `CUSTOMER`
- `users` – Auth credentials (`password_hash` stored via BCrypt)
- `user_roles` – Many-to-many mapping
- `categories` – Supermarket departments
- `suppliers` – Product vendor directory
- `products` – SKU, brand, prices (`DECIMAL`), stock levels, shelf status
- `customers` – Loyalty points and delivery address
- `sales` – Online and in-store orders/invoices
- `sale_items` – Snapshot line items with applied discounts
- `inventory_transactions` – Immutable stock movement ledger
- `audit_logs` – Security and admin activity audit trail

## Additional Tables (12)
- `store_locations` – Physical hierarchy (`Floor`, `Aisle`, `Side`, `Rack`, `Shelf`)
- `product_locations` – Product-to-shelf assignment with `shelf_status`
- `carts`, `cart_items` – Persistent customer cart and budget amount
- `shopping_lists`, `shopping_list_items` – Personal smart checklists
- `wishlists`, `recently_viewed` – Customer engagement features
- `product_offers` – Date-bounded percentage discounts
- `product_reports` – Missing/wrong-location shelf reports
- `payment_transactions` – Simulated payment ledger with unique `idempotency_key`
- `stock_replenishment_requests` – Staff-to-Admin restock workflow
