# PrimeMart – Testing Report

## Automated Test Suite
Location: `src/test/java/com/primemart/PrimeMartIntegrationTest.java`

Test Profile: `application-test.properties` (H2 in MySQL compatibility mode so tests execute deterministically without mutating local MySQL).

### Covered Scenarios
1. **Public Homepage & Catalogue (`publicHomepageAndCatalogueWorkWithoutLogin`)**
   - `GET /` returns HTTP 200 without authentication.
   - `GET /api/categories` returns seeded categories.
   - `GET /api/products?search=Aashirvaad` returns product, store location (`Ground Floor`), and active offer discount calculation.
2. **Initial Admin Setup, Staff Creation & Role-Based Access Control (`initialAdminSetupWorksOnceAndStaffCreationAndRbacEnforced`)**
   - Confirms zero hardcoded users are seeded (`userRepository.count() == 0`).
   - `GET /api/auth/setup-status` returns `adminSetupRequired: true`.
   - Anonymous users receive `401 Unauthorized` on `/api/admin/**` and `/api/staff/**`.
   - `POST /api/auth/setup-admin` creates the initial Admin; a second call returns `409 Conflict`.
   - Admin creates a Staff account via `POST /api/admin/staff`.
   - `STAFF` can access `/api/staff/dashboard` (`200 OK`) and is blocked from `/api/admin/dashboard` (`403 Forbidden`).
   - `ADMIN` can access `/api/admin/dashboard` (`200 OK`) and sees live seeded KPIs (`totalProducts = 28`, `totalStaff = 1`).
3. **Customer Self-Registration, Checkout & Payment Safety (`customerSelfRegistrationCheckoutPaymentIdempotencyAndFailureSafety`)**
   - Customer self-registers with their own password and is blocked (`403`) from Admin and Staff APIs.
   - Cart add & Smart Budget update work with CSRF protection.
   - Failed simulated payment marks `paymentStatus = FAILED` and **does not deduct stock**.
   - Successful simulated payment marks `paymentStatus = SUCCESS`, `orderStatus = CONFIRMED`, deducts stock **exactly once**, and writes an `InventoryTransaction`.
   - Re-submitting payment with the same idempotency key does **not** deduct stock a second time.
   - Logout invalidates session.

## Verification Status
See the final assistant summary for exact local build/test execution output in this environment (note: `mvn` CLI was not found on PATH during environment check).
