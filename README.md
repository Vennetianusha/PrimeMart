# PrimeMart – Smart Hypermarket Management & Shopping Platform

**Tagline:** *Smart Shopping. Great Savings.*

PrimeMart is a complete, independent, monolithic full-stack **Java 17 + Spring Boot 3 + MySQL 8 + Bootstrap 5** web application built from scratch for hypermarket operations and customer shopping.

> **Important Note on Payments:** PrimeMart uses a **backend-driven simulated payment workflow** for portfolio demonstration. **No real payment gateway is integrated and no real money is transferred.** All payment confirmations, failures, invoices, and inventory deductions are verified and processed on the Spring Boot backend using `@Transactional` and pessimistic locking.

---

## Features

### 1. Public Customer Shopping Website (`/`)
- Opens immediately with **no login required**.
- Real-time search, category strip, price range & availability filtering.
- Product cards with original price, active offer discounts, recorded inventory stock, and **in-store shelf location** (`Floor • Aisle • Side • Rack • Shelf`).
- **Guest Shopping Cart** persisted in `localStorage` and automatically synced to MySQL after login.
- **Smart Budget Shopping Assistant** with live progress bar, remaining amount, and over-budget warnings (never forces item removal).
- Customer Registration, Login, Profile, Order History, Wishlist, Smart Shopping Lists, Recently Viewed, and Missing Product / Wrong Location reporting.
- Checkout with simulated **Pay Now** / **Pay ₹Amount**, duplicate-payment protection (idempotency key), and safe failure handling.

### 2. Admin Management Dashboard (`/admin/index.html`)
- KPI cards backed by live MySQL queries (Products, Customers, Staff, Sales, Revenue, Low Stock Alerts).
- **Chart.js** analytics: Monthly Revenue, Category-wise Sales, Top 5 Selling Products.
- Product CRUD, Categories, Suppliers, Customers, Staff Management, Inventory & Quick Restock, Offers & Discounts, Store Locations, Product Reports, Sales History, and Audit Logs.

### 3. Staff Store Operations Dashboard (`/staff/index.html`)
- Today's Sales, Today's Revenue, Available Products, Low Stock Items.
- Product Lookup, Customers, **New In-Store Sale (POS)**, Sales History, Inventory Adjustments, **Shelf Availability Toggles**, Missing Product Reports review, and Stock Replenishment Requests.

---

## Technology Stack

- **Frontend:** HTML5, CSS3, Bootstrap 5, Bootstrap Icons, Vanilla JavaScript (ES6+), Chart.js, Fetch API (served from Spring Boot static resources)
- **Backend:** Java 17, Spring Boot 3.3.5, Spring Web, Spring Data JPA, Hibernate 6, Spring Security 6 (BCrypt + Session Auth + Cookie CSRF), Jakarta Validation, Maven
- **Database:** MySQL 8 (InnoDB, `utf8mb4`), 23 normalized tables with foreign keys, indexes, and `CHECK` constraints
- **Testing:** JUnit 5, Mockito, Spring Boot Test, Spring Security Test, MockMvc, H2 (test profile)

---

## Accounts & Initial Setup (No Hardcoded Passwords)

PrimeMart does **not** seed hardcoded passwords or sample customer accounts.

| Role | How to Set Up | Portal |
|---|---|---|
| **Initial Admin** | On first launch, open `/admin/index.html` to create your own Admin account (or set `PRIMEMART_ADMIN_EMAIL` & `PRIMEMART_ADMIN_PASSWORD` env vars before startup). Once created, the setup endpoint is permanently disabled (`409 Conflict`). | `/admin/index.html` |
| **Staff** | Created by the Admin inside **Admin Dashboard → Staff Management**. | `/staff/index.html` |
| **Customer** | Self-register on `/` via **Account → Customer Registration** with your own PrimeMart password. | `/` |

---

## Quick Start (Local MySQL 8)

1. **Create database & schema (`primemart`):**
   ```powershell
   & "C:\Program Files\MySQL\MySQL Server 8.0\bin\mysql.exe" -u root -p -e "SOURCE c:/projects/PrimeMart/database/schema.sql;"
   ```
   *(On startup, `DataSeeder` automatically populates the 3 roles, 8 categories, 6 suppliers, 10 store locations, 28 products, and active/expired offers — with **no hardcoded user passwords**.)*

2. **Set environment variables (see `.env.example`):**
   ```powershell
   $env:DB_URL="jdbc:mysql://localhost:3306/primemart?useSSL=false&allowPublicKeyRetrieval=true&serverTimezone=Asia/Kolkata&characterEncoding=UTF-8"
   $env:DB_USERNAME="root"
   $env:DB_PASSWORD="your_mysql_password"
   ```

3. **Run tests & start the application:**
   ```powershell
   cd c:\projects\PrimeMart
   mvn test
   mvn spring-boot:run
   ```

4. **Open in browser:**
   - Public Storefront: `http://localhost:8080/`
   - Initial Admin Setup / Login: `http://localhost:8080/admin/index.html`
   - Staff Dashboard: `http://localhost:8080/staff/index.html`

---

## Screenshots

### Customer Storefront
![PrimeMart Customer Storefront](screenshots/01-customer-storefront.jpg)

### Customer Hypermarket Catalogue
![PrimeMart Customer Catalogue](screenshots/04-customer-catalogue.jpg)

### Admin Dashboard
![PrimeMart Admin Dashboard](screenshots/02-admin-dashboard.png)

### Staff Product Lookup
![PrimeMart Staff Product Lookup](screenshots/03-staff-products.png)

---

## Documentation

- [docs/PROJECT_OVERVIEW.md](docs/PROJECT_OVERVIEW.md)
- [docs/ARCHITECTURE.md](docs/ARCHITECTURE.md)
- [docs/DATABASE_DESIGN.md](docs/DATABASE_DESIGN.md)
- [docs/ER_DIAGRAM.md](docs/ER_DIAGRAM.md)
- [docs/API_DOCUMENTATION.md](docs/API_DOCUMENTATION.md)
- [docs/SETUP_GUIDE.md](docs/SETUP_GUIDE.md)
- [docs/TESTING_REPORT.md](docs/TESTING_REPORT.md)
- [docs/FUTURE_ENHANCEMENTS.md](docs/FUTURE_ENHANCEMENTS.md)
