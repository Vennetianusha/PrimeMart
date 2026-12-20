-- =====================================================================
-- PrimeMart Database Verification Queries
-- Run in MySQL Workbench or mysql CLI after schema.sql & sample-data.sql
-- =====================================================================

USE primemart;

-- 1. List all tables and approximate row counts
SELECT table_name, table_rows
FROM information_schema.tables
WHERE table_schema = 'primemart'
ORDER BY table_name;

-- 2. Verify users and assigned roles
SELECT u.id, u.email, u.full_name, u.active, GROUP_CONCAT(r.name) AS roles
FROM users u
LEFT JOIN user_roles ur ON ur.user_id = u.id
LEFT JOIN roles r ON r.id = ur.role_id
GROUP BY u.id, u.email, u.full_name, u.active
ORDER BY u.id;

-- 3. Verify products with category, supplier, and primary location
SELECT p.sku, p.name, p.brand, c.name AS category, p.selling_price,
       p.current_stock, p.min_stock,
       CONCAT(sl.floor_name, ' | ', sl.aisle_code, ' | ', sl.side, ' | ', sl.rack_code, ' | ', sl.shelf_code) AS location
FROM products p
JOIN categories c ON c.id = p.category_id
LEFT JOIN product_locations pl ON pl.product_id = p.id AND pl.is_primary = 1
LEFT JOIN store_locations sl ON sl.id = pl.store_location_id
ORDER BY c.display_order, p.name;

-- 4. Low-stock products alert list
SELECT sku, name, brand, current_stock, min_stock, shelf_available
FROM products
WHERE active = 1 AND current_stock <= min_stock
ORDER BY current_stock ASC;

-- 5. Active vs expired product offers
SELECT p.name, o.title, o.discount_percent, o.start_date, o.end_date, o.active,
       CASE
           WHEN o.active = 1 AND CURDATE() BETWEEN o.start_date AND o.end_date THEN 'ACTIVE_NOW'
           WHEN o.end_date < CURDATE() THEN 'EXPIRED'
           ELSE 'INACTIVE_OR_UPCOMING'
       END AS effective_status
FROM product_offers o
JOIN products p ON p.id = o.product_id
ORDER BY o.end_date DESC;

-- 6. Sales summary and revenue check
SELECT COUNT(*) AS total_sales,
       SUM(CASE WHEN payment_status = 'SUCCESS' THEN total_amount ELSE 0 END) AS confirmed_revenue,
       SUM(CASE WHEN payment_status = 'FAILED' THEN 1 ELSE 0 END) AS failed_payments
FROM sales;

-- 7. Top 5 selling products
SELECT si.product_name, SUM(si.quantity) AS units_sold, SUM(si.line_total) AS revenue
FROM sale_items si
JOIN sales s ON s.id = si.sale_id
WHERE s.payment_status = 'SUCCESS'
GROUP BY si.product_id, si.product_name
ORDER BY units_sold DESC
LIMIT 5;

-- 8. Verify missing product reports
SELECT pr.id, p.name AS product_name, pr.report_type, pr.status, pr.expected_location, pr.created_at
FROM product_reports pr
JOIN products p ON p.id = pr.product_id
ORDER BY pr.created_at DESC;
