# PrimeMart – REST API Documentation

All mutating endpoints (except `/api/auth/login`, `/api/auth/register`, `/api/auth/logout`) require the `X-XSRF-TOKEN` header matching the `XSRF-TOKEN` cookie (`GET /api/csrf`).

## Authentication
| Method | Endpoint | Access | Description |
|---|---|---|---|
| GET | `/api/csrf` | Public | Fetch CSRF token |
| GET | `/api/auth/setup-status` | Public | Check whether initial Admin setup is required |
| POST | `/api/auth/setup-admin` | Public (one-time) | Create initial Admin when none exists (`409` afterwards) |
| POST | `/api/auth/register` | Public | Self-register customer & start session |
| POST | `/api/auth/login` | Public | Login (Customer / Staff / Admin) |
| POST | `/api/auth/logout` | Public | Invalidate session |
| GET | `/api/auth/me` | Authenticated | Current user profile |
| PUT | `/api/customer/profile` | Customer+ | Update profile & address |

## Public Catalog
| Method | Endpoint | Access | Description |
|---|---|---|---|
| GET | `/api/products` | Public | Search/filter products (`categoryId`, `search`, `minPrice`, `maxPrice`, `inStockOnly`) |
| GET | `/api/products/{id}` | Public | Product details with location & active offer |
| GET | `/api/categories` | Public | Active categories |
| GET | `/api/offers/active` | Public | Active date-valid offers |
| GET | `/api/store-locations` | Public | Store location hierarchy |

## Cart, Budget & Checkout
| Method | Endpoint | Access | Description |
|---|---|---|---|
| GET | `/api/cart` | Authenticated | Get server-recalculated cart & budget |
| POST | `/api/cart/items` | Authenticated | Add item to cart |
| PUT | `/api/cart/items/{productId}?quantity=N` | Authenticated | Update quantity |
| DELETE | `/api/cart/items/{productId}` | Authenticated | Remove item |
| POST | `/api/cart/sync` | Authenticated | Merge guest `localStorage` cart |
| PUT | `/api/cart/budget` | Authenticated | Set shopping budget |
| POST | `/api/checkout/orders` | Authenticated | Create pending order |
| POST | `/api/checkout/pay` | Authenticated | Confirm simulated payment (`simulateSuccess`, `idempotencyKey`) |
| GET | `/api/customer/orders` | Authenticated | Customer order history |

## Staff Operations (`/api/staff/**` – `STAFF` or `ADMIN`)
- `GET /api/staff/dashboard`
- `GET /api/staff/products`, `GET /api/staff/customers`
- `POST /api/staff/sales`, `GET /api/staff/sales`
- `PUT /api/staff/inventory/{productId}/stock`
- `PUT /api/staff/inventory/{productId}/shelf`
- `GET /api/staff/inventory/transactions`
- `GET /api/staff/reports`, `PATCH /api/staff/reports/{id}`
- `GET /api/staff/replenishment`, `POST /api/staff/replenishment`

## Admin Management (`/api/admin/**` – `ADMIN` only)
- `GET /api/admin/dashboard`
- `GET/POST/PUT/DELETE /api/admin/products`
- `GET/POST/PUT /api/admin/categories`
- `GET/POST/PUT /api/admin/suppliers`
- `GET/POST /api/admin/locations`
- `GET/POST /api/admin/offers`, `PATCH /api/admin/offers/{id}/toggle`
- `GET/POST /api/admin/staff`, `PATCH /api/admin/users/{id}/toggle`, `GET /api/admin/customers`
- `GET /api/admin/sales`, `PATCH /api/admin/replenishment/{id}`, `GET /api/admin/audit-logs`
