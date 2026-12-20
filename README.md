# 🛒 PrimeMart – Smart Hypermarket Management & Shopping Platform

**Find Products Faster. Shop Smarter. Stay Within Your Budget.**

![Java 17](https://img.shields.io/badge/Java-17-ED8B00?logo=openjdk&logoColor=white)
![Spring Boot](https://img.shields.io/badge/Spring%20Boot-3.3.5-6DB33F?logo=springboot&logoColor=white)
![MySQL 8](https://img.shields.io/badge/MySQL-8.0-4479A1?logo=mysql&logoColor=white)
![Bootstrap 5](https://img.shields.io/badge/Bootstrap-5.3-7952B3?logo=bootstrap&logoColor=white)
![Chart.js](https://img.shields.io/badge/Chart.js-4.4-FF6384?logo=chartdotjs&logoColor=white)

PrimeMart is a full-stack Smart Hypermarket Management and Shopping Platform designed to improve the everyday supermarket shopping experience while simplifying store operations.

Inspired by the shopping experience of large Indian hypermarkets such as DMart and Reliance Smart, PrimeMart addresses common problems customers face inside physical supermarkets — searching for products across multiple aisles, checking product availability, managing shopping expenses and keeping track of purchases.

The platform connects customers, store staff and administrators through a centralized application backed by a MySQL database.

---


## 💡 1. The Real-Life Problem

Imagine visiting a large supermarket like DMart or Reliance Smart to purchase groceries and household essentials.

You have a shopping list:

- Aashirvaad Atta
- Amul Butter
- Fortune Sunflower Oil
- Britannia Biscuits
- Colgate Toothpaste
- Surf Excel Detergent

Now consider the everyday challenges:

| Real-Life Shopping Problem | How PrimeMart Helps |
|---|---|
| Spending time searching for products across multiple aisles | Search for a product and view its exact store location. |
| Not knowing whether a product is available | Check product availability before searching for it physically. |
| Walking through multiple sections to find one item | View floor, aisle, side, rack and shelf information. |
| Forgetting items on a shopping list | Create a shopping list and manage products to purchase. |
| Adding unnecessary products to the shopping basket | View the live cart total before making a purchase. |
| Exceeding the planned shopping budget | Set a shopping budget and monitor remaining balance. |
| Missing discounts and promotional offers | Explore available offers and discounted products. |
| Losing track of previous purchases | Access order history and purchase details. |

**The main idea:** Customers should spend less time searching for products and more time shopping conveniently.

---

## 🎯 2. Project Objectives

- Improve product discovery in large supermarkets.
- Reduce the time customers spend locating products.
- Display product availability and store shelf locations.
- Help customers plan shopping expenses.
- Provide transparent cart totals before checkout.
- Simplify inventory and stock management for store staff.
- Help administrators monitor sales, inventory and store performance.
- Maintain centralized and consistent information across customer, staff and admin modules.

---

## ⭐ 3. Key Features

### A. Customer Module

The Customer Storefront provides a convenient supermarket shopping experience.

**1. Product Discovery and Search**
- Browse all available supermarket products.
- Search using product names and keywords.
- Explore products by category.
- View product photographs, brand, price and description.
- Discover featured products, popular products and offers.

**2. Smart Store Location Finder**

One of PrimeMart's key features.

Customers can search for a product and view its physical location inside the supermarket.

Example:

Product: Aashirvaad Atta 5 KG

Store Location:
- Floor: Ground Floor
- Aisle: Aisle 03
- Side: Left
- Rack: Rack 02
- Shelf: Shelf 04

Customers can use this information to locate products without walking through the entire store.

*Store location details are maintained by authorized staff through the inventory management module.*

**3. Product Availability Checker**
- Check whether a product is available in the store.
- View available or unavailable status.
- Avoid searching physically for products that are currently unavailable.
- Availability reflects the latest stock information recorded in the system.

**4. Smart Shopping Cart**
- Add products to the cart.
- Increase or decrease product quantities.
- Remove unwanted products.
- Calculate subtotal and applicable discounts.
- Automatically update the total whenever cart quantities change.

**5. Shopping Budget Manager**

Customers can set their planned shopping budget.

Example:

| Shopping Details | Amount |
|---|---:|
| Planned Budget | ₹2,000 |
| Current Cart Total | ₹1,450 |
| Remaining Budget | ₹550 |

When the cart total approaches or exceeds the budget, the application displays an appropriate indication.

This helps customers make informed purchasing decisions and avoid unnecessary spending.

**6. Offers and Discounts**
- View discounted products.
- Explore promotional offers.
- View applicable prices and savings.
- Identify products that provide better value.

**7. Wishlist and Recently Viewed**
- Save products for future purchases.
- Access recently viewed products.
- Easily return to previously explored items.

**8. Shopping List**
- Maintain a list of products to purchase.
- Track required shopping items.
- Add selected products to the shopping cart.

**9. Checkout and Order History**
- Complete purchases through the application's simulated payment flow. *(No real money is transferred.)*
- Review order details.
- View purchase history.
- Access order and invoice information.

---

### B. Staff Module

The Staff Dashboard helps supermarket employees maintain accurate product and inventory information.

**Staff Operations:**
- Access the protected Staff Dashboard.
- View assigned staff information.
- View permitted product and customer information.
- Update product stock information.
- Maintain product availability.
- Update product floor, aisle, side, rack and shelf details.
- Monitor inventory status.
- View sales history and transaction information according to assigned permissions.

**Real-Life Scenario:**

Suppose a supermarket employee refills the Amul Butter shelf.

The employee updates the inventory information through the Staff Dashboard.

The updated availability is stored in the central database and reflected in the Customer Storefront.

This helps customers access the latest recorded product information.

---

### C. Admin Module

The Admin Dashboard provides centralized management and monitoring of supermarket operations.

**1. Dashboard Overview**
- Total products.
- Total customers.
- Total staff.
- Sales and revenue information.
- Inventory statistics.
- Low-stock information.
- Sales performance charts.

**2. Product Management**
- Add new products.
- Update product details.
- Manage product prices.
- Assign product categories and brands.
- Manage product images.
- Update product availability.

**3. Category Management**
- Create product categories.
- Edit category information.
- Organize supermarket products.

**4. Staff Management**
- View staff records.
- Manage staff accounts and roles.
- Maintain staff information.

**5. Customer Management**
- View registered customers.
- Access permitted customer information.
- Monitor customer purchase activity.

**6. Inventory Management**
- Monitor product stock.
- View low-stock products.
- Track inventory changes.
- Monitor product availability and store locations.

**7. Sales Management**
- View completed sales.
- Access transaction information.
- Monitor revenue.
- View purchase and invoice records.

**8. Offers and Discounts**
- Manage promotional offers.
- Configure product discounts.
- Maintain offer information.

**9. Reports and Analytics**
- View sales summaries.
- Analyze product performance.
- Monitor inventory.
- Review dashboard charts and business statistics.

**10. Audit Information**
- Review supported administrative and inventory activities.
- Maintain visibility into important system operations.

---

## 🔄 4. How PrimeMart Works – End-to-End Workflow

### Scenario 1: A Customer Visits a Hypermarket

1. The customer opens PrimeMart.
2. Searches for a required product, such as Amul Butter.
3. The application displays matching product details.
4. The customer checks the product price and availability.
5. The application displays its floor, aisle, rack and shelf location.
6. The customer visits the indicated location inside the store.
7. The customer adds the product to the digital shopping cart.
8. The cart automatically calculates the total amount.
9. The customer checks the remaining shopping budget.
10. The customer completes checkout through the application's simulated payment process.

**Result:** Less time spent searching, better shopping visibility and improved budget awareness.

### Scenario 2: A Customer Wants to Stay Within ₹2,000

1. The customer sets a shopping budget of ₹2,000.
2. Adds groceries and household products to the cart.
3. PrimeMart calculates the total automatically.
4. The customer sees the remaining balance.
5. If the total exceeds ₹2,000, the application displays an overspending warning.
6. The customer can review the cart and remove unnecessary items before checkout.

**Result:** Customers can make better purchasing decisions before reaching the billing counter.

### Scenario 3: Staff Updates Product Availability

1. Staff logs into the Staff Dashboard.
2. Opens inventory management.
3. Selects the relevant product.
4. Updates its stock information.
5. Updates its store location if required.
6. Saves the changes.
7. The backend updates the central database.
8. Customers can view the updated availability and location.

**Result:** Customer-facing product information stays connected to store inventory records.

### Scenario 4: Admin Monitors Supermarket Operations

1. Admin logs into the Admin Dashboard.
2. Reviews dashboard KPIs.
3. Manages products, categories and staff.
4. Monitors inventory and low-stock products.
5. Reviews completed sales and revenue.
6. Checks reports and analytics.
7. Uses the available information to monitor supermarket operations.

**Result:** Centralized visibility and easier management of supermarket activities.

### Scenario 5: A Completed Customer Purchase

1. Customer adds products to the cart.
2. Proceeds to checkout.
3. Backend validates product prices and available stock.
4. Customer completes simulated payment.
5. The system creates the order and corresponding sale records.
6. Inventory is updated after successful purchase.
7. Customer can access the order history.
8. Admin and authorized staff can view the corresponding sales information.
9. Dashboard statistics reflect the recorded transaction.

**Result:** Customer purchases, sales history and inventory information remain connected through the same database.

---

## 🏗️ 5. System Architecture

PrimeMart follows a layered full-stack architecture.

```mermaid
flowchart TD
    C["Customer Storefront (/)"] --> API["REST APIs (Spring Web)"]
    S["Staff Dashboard (/staff/index.html)"] --> API
    A["Admin Dashboard (/admin/index.html)"] --> API
    API --> SEC["Spring Security (BCrypt, Roles, Session + CSRF)"]
    SEC --> SVC["Service Layer (@Transactional, BigDecimal, Locking)"]
    SVC --> JPA["Spring Data JPA / Hibernate 6 (ddl-auto=validate)"]
    JPA --> DB[("MySQL 8 Database (primemart - 23 tables)")]
```

**Architecture Highlights:**
- Frontend communicates with backend APIs.
- Spring Boot handles business logic.
- Spring Security handles authentication and authorization.
- Spring Data JPA and Hibernate manage database interactions.
- MySQL stores application data centrally.
- Role-based access separates Customer, Staff and Admin operations.

---

## 🛠️ 6. Technology Stack

### Backend

| Technology | Purpose |
|---|---|
| Java 17 | Core programming language (compiled with release 17) |
| Spring Boot 3.3.5 | Backend application framework |
| Spring Web | REST API development |
| Spring Data JPA | Database operations |
| Hibernate | ORM and entity management |
| Spring Security | Authentication and authorization |
| BCrypt | Password hashing |
| Maven | Dependency management and build automation |

### Frontend

| Technology | Purpose |
|---|---|
| HTML5 | Web page structure |
| CSS3 | Styling and responsive layouts |
| Bootstrap 5 | UI components and responsive design |
| JavaScript (ES6+) | Client-side functionality |
| Chart.js | Dashboard charts and analytics |

### Database

| Technology | Purpose |
|---|---|
| MySQL 8 | Relational database |
| MySQL Workbench | Database management and inspection |

### Development Tools

- IntelliJ IDEA / Visual Studio Code
- Git
- GitHub
- Postman
- MySQL Workbench

---

## 🔐 7. Security and Data Management

- Role-based access for Customer, Staff and Admin.
- Secure password storage using BCrypt.
- Protected administrative and staff operations.
- Backend validation for important business operations.
- Centralized database for products, users, inventory and sales.
- Stock and price validation during checkout.
- Inventory updates only after successful simulated payment.
- Prevention of duplicate stock deduction for the same completed transaction.

---

## 📊 8. Database and Data Flow

PrimeMart uses a centralized MySQL 8 database named `primemart` (**23 tables**, InnoDB, `utf8mb4`):

- **Auth & Access:** `users`, `roles`, `user_roles`, `customers`
- **Catalog & Locations:** `categories`, `suppliers`, `products`, `store_locations`, `product_locations`, `product_offers`
- **Shopping:** `carts`, `cart_items`, `wishlists`, `recently_viewed`, `shopping_lists`, `shopping_list_items`
- **Sales & Payments:** `sales`, `sale_items`, `payment_transactions`
- **Inventory & Operations:** `inventory_transactions`, `product_reports`, `stock_replenishment_requests`, `audit_logs`

Customer, Staff and Admin modules interact with shared backend services and database records according to their role permissions.

---

## 🚀 9. Real-World Benefits

| Beneficiary | Benefits |
|---|---|
| Customers | Faster product discovery and easier shopping |
| Customers | Better visibility into product availability |
| Customers | Less time spent searching supermarket aisles |
| Customers | Better budget planning and spending awareness |
| Staff | Easier stock and shelf-location updates |
| Staff | Better access to permitted inventory and sales information |
| Admin | Centralized supermarket management |
| Admin | Improved visibility into sales and inventory |
| Business | More organized product and transaction records |

---

## 🔮 10. Future Enhancements

Potential future improvements include:

- QR-code and barcode-based product identification.
- Interactive digital store maps and aisle navigation.
- Real-time shelf-level stock tracking.
- Smart product recommendations.
- Low-stock alerts and automatic reorder suggestions.
- Real payment gateway integration.
- Digital receipts and downloadable invoices.
- Mobile application for customers.
- Multiple supermarket branch management.
- Analytics-based demand forecasting.

These are future enhancements and are not claimed as currently implemented features.

---

## ⚙️ 11. Installation and Setup

### Prerequisites

- Java 17
- MySQL 8
- Maven
- Git
- Modern web browser

### Clone the Repository

```bash
git clone https://github.com/Vennetianusha/PrimeMart.git
cd PrimeMart
```

### Database Setup

1. Start MySQL Server.
2. Create a database named `primemart`.
3. Configure the database connection in the application's configuration.
4. Use the project's existing schema (`database/schema.sql`) and setup instructions.
5. Load sample data if provided.

### Run the Application (Separated `frontend/` & `backend/`)

```text
PrimeMart/
├── frontend/     # Standalone HTML/CSS/JS/Images (deploy to Vercel / Netlify)
├── backend/      # Spring Boot 3.3.5 Maven API + Dockerfile (deploy to Render / Railway)
├── database/     # MySQL 8 schema, sample data & verification queries
├── docs/         # Architecture, DB design, ER diagram, API & setup docs
└── screenshots/  # Application screenshots
```

Start the backend (it also serves `../frontend` locally on port `8080`):

```powershell
cd c:\projects\PrimeMart\backend
mvn spring-boot:run
```

Open the application at `http://localhost:8080/`.

**Separate Deployment:**
- **Frontend (`frontend/`):** Deploy to Vercel or Netlify and set `window.PRIMEMART_API_BASE` in `frontend/js/config.js` to your deployed backend URL.
- **Backend (`backend/`):** Deploy to Render/Railway using `backend/Dockerfile` and set `DB_URL`, `DB_USERNAME`, `DB_PASSWORD`, and `PRIMEMART_ALLOWED_ORIGINS`.

**Note:** Update database credentials through local configuration or environment variables. Never commit passwords, API keys or secrets to GitHub.

---

## 🧪 12. Testing

Verified with `PrimeMartIntegrationTest` (`JUnit 5`, `Spring Boot Test`, `MockMvc`, `Spring Security Test`, H2 test profile):

- `publicHomepageAndCatalogueWorkWithoutLogin` — passed
- `permanentAdminAndStaffAccountsLoginAndRbacEnforced` — passed
- `customerPurchaseUpdatesBothDashboardsRevenueAndInventory` — passed (covers self-registration, cart & budget, failed payment safety, single stock deduction, duplicate payment idempotency, invoice visible in both Admin & Staff Sales History, and revenue update)

Latest executed result: **`Tests run: 3, Failures: 0, Errors: 0, Skipped: 0 — BUILD SUCCESS`**.

---

## 👩‍💻 13. Project Information

**Project Name:** PrimeMart

**Project Type:** Full-Stack Web Application

**Domain:** Retail Technology / Hypermarket Management / E-Commerce

**Core Concept:** Smart supermarket product discovery, store navigation, budget-aware shopping and centralized store management.

**Developer:** Anusha Pavani Venneti

**GitHub:** https://github.com/Vennetianusha

---

## 📸 Screenshots

### Customer Storefront
![PrimeMart Customer Storefront](screenshots/01-customer-storefront.jpg)

### Customer Hypermarket Catalogue
![PrimeMart Customer Catalogue](screenshots/04-customer-catalogue.jpg)

### Admin Dashboard
![PrimeMart Admin Dashboard](screenshots/02-admin-dashboard.png)

### Staff Product Lookup
![PrimeMart Staff Product Lookup](screenshots/03-staff-products.png)

---

## 📌 Conclusion

PrimeMart aims to make traditional supermarket shopping more convenient by connecting product discovery, store-location information, inventory visibility and budget-aware shopping in one platform.

Instead of spending unnecessary time searching for products across a large supermarket, customers can search digitally, check availability, identify where products are located and monitor their shopping expenses before checkout.

At the same time, store staff can maintain inventory information and administrators can monitor products, customers, sales and business operations through centralized dashboards.

**PrimeMart – Making Everyday Supermarket Shopping Smarter, Faster and More Organized.**
