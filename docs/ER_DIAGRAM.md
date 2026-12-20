# PrimeMart – ER Diagram

```mermaid
erDiagram
    USERS ||--o{ USER_ROLES : has
    ROLES ||--o{ USER_ROLES : assigned_to
    USERS ||--o| CUSTOMERS : profile
    CATEGORIES ||--o{ PRODUCTS : contains
    SUPPLIERS ||--o{ PRODUCTS : supplies
    PRODUCTS ||--o{ PRODUCT_LOCATIONS : placed_at
    STORE_LOCATIONS ||--o{ PRODUCT_LOCATIONS : holds
    PRODUCTS ||--o{ PRODUCT_OFFERS : discounted_by
    CUSTOMERS ||--o| CARTS : owns
    CARTS ||--o{ CART_ITEMS : contains
    PRODUCTS ||--o{ CART_ITEMS : added_to
    CUSTOMERS ||--o{ SALES : places
    SALES ||--o{ SALE_ITEMS : includes
    PRODUCTS ||--o{ SALE_ITEMS : sold_as
    SALES ||--o{ PAYMENT_TRANSACTIONS : paid_by
    PRODUCTS ||--o{ INVENTORY_TRANSACTIONS : tracked_in
    CUSTOMERS ||--o{ WISHLISTS : saves
    CUSTOMERS ||--o{ SHOPPING_LISTS : creates
    SHOPPING_LISTS ||--o{ SHOPPING_LIST_ITEMS : contains
    PRODUCTS ||--o{ PRODUCT_REPORTS : reported_in
    PRODUCTS ||--o{ STOCK_REPLENISHMENT_REQUESTS : restocked_via
```
