-- =====================================================================
-- PrimeMart Sample Data Script (MySQL 8)
-- Note: PrimeMart's Spring Boot DataSeeder automatically seeds demo
--       users (BCrypt hashed) and full sample data on first startup
--       when the database is empty.
--       This SQL script seeds core reference roles, categories,
--       suppliers, and store locations directly in SQL if desired.
-- =====================================================================

USE primemart;

INSERT IGNORE INTO roles (name, description) VALUES
('ADMIN', 'Full supermarket administration access'),
('STAFF', 'Store operations and sales access'),
('CUSTOMER', 'Customer shopping and checkout access');

INSERT IGNORE INTO categories (name, slug, description, icon, active, display_order) VALUES
('Groceries', 'groceries', 'Staples, rice, atta, dals, cooking oils and spices', 'bi-basket2-fill', 1, 1),
('Fruits and Vegetables', 'fruits-and-vegetables', 'Farm-fresh daily fruits and seasonal vegetables', 'bi-apple', 1, 2),
('Dairy Products', 'dairy-products', 'Milk, curd, paneer, butter, cheese and ghee', 'bi-cup-straw', 1, 3),
('Snacks', 'snacks', 'Biscuits, namkeen, chips, noodles and chocolates', 'bi-box2-heart-fill', 1, 4),
('Beverages', 'beverages', 'Tea, coffee, juices, soft drinks and health drinks', 'bi-cup-hot-fill', 1, 5),
('Personal Care', 'personal-care', 'Soaps, shampoos, skincare and oral care essentials', 'bi-stars', 1, 6),
('Household Essentials', 'household-essentials', 'Detergents, cleaners, dishwash and paper supplies', 'bi-house-heart-fill', 1, 7),
('Bakery', 'bakery', 'Fresh breads, buns, rusks, cakes and pastries', 'bi-cake2-fill', 1, 8);

INSERT IGNORE INTO suppliers (name, contact_person, email, phone, address, city, active) VALUES
('ITC Foods Distribution', 'Anil Kulkarni', 'supply@itcfoods.example', '+91-9820011001', 'MIDC Industrial Area', 'Mumbai', 1),
('Amul Dairy Co-op', 'Meera Patel', 'orders@amulcoop.example', '+91-9820011002', 'Anand Dairy Road', 'Anand', 1),
('HUL Consumer Goods', 'Vikram Nair', 'partner@hulgoods.example', '+91-9820011003', 'Andheri East Hub', 'Mumbai', 1),
('FreshFarm Agro Pvt Ltd', 'Suresh Reddy', 'dispatch@freshfarm.example', '+91-9820011004', 'APMC Market Yard', 'Pune', 1),
('Britannia & Snacks Hub', 'Kavita Menon', 'sales@britanniahub.example', '+91-9820011005', 'Hosur Logistics Park', 'Bengaluru', 1),
('Nestle India Trade', 'Rajesh Verma', 'trade@nestleindia.example', '+91-9820011006', 'DLF Cyber Park', 'Gurugram', 1);

INSERT IGNORE INTO store_locations (code, name, floor_name, aisle_code, side, rack_code, shelf_code, active) VALUES
('GF-A01-L-R1-S2', 'Fresh Produce Zone A', 'Ground Floor', 'Aisle 01', 'LEFT', 'Rack 01', 'Shelf 02', 1),
('GF-A02-R-R1-S1', 'Dairy Cold Section', 'Ground Floor', 'Aisle 02', 'RIGHT', 'Rack 01', 'Shelf 01', 1),
('GF-A03-L-R2-S4', 'Staples & Atta Bay', 'Ground Floor', 'Aisle 03', 'LEFT', 'Rack 02', 'Shelf 04', 1),
('GF-A03-R-R3-S2', 'Rice & Oil Bay', 'Ground Floor', 'Aisle 03', 'RIGHT', 'Rack 03', 'Shelf 02', 1),
('GF-A04-L-R1-S3', 'Snacks & Noodles Bay', 'Ground Floor', 'Aisle 04', 'LEFT', 'Rack 01', 'Shelf 03', 1),
('GF-A05-R-R2-S2', 'Bakery Fresh Counter', 'Ground Floor', 'Aisle 05', 'RIGHT', 'Rack 02', 'Shelf 02', 1),
('FF-A06-L-R1-S3', 'Beverages & Tea Zone', 'First Floor', 'Aisle 06', 'LEFT', 'Rack 01', 'Shelf 03', 1),
('FF-A07-R-R2-S1', 'Personal Care Bay', 'First Floor', 'Aisle 07', 'RIGHT', 'Rack 02', 'Shelf 01', 1),
('FF-A08-L-R3-S2', 'Household Care Bay', 'First Floor', 'Aisle 08', 'LEFT', 'Rack 03', 'Shelf 02', 1),
('FF-A08-R-R1-S4', 'Cleaning Essentials', 'First Floor', 'Aisle 08', 'RIGHT', 'Rack 01', 'Shelf 04', 1);

-- After running database/schema.sql (and optionally this script), start the Spring Boot app
-- with `mvn spring-boot:run`. DataSeeder seeds reference categories, suppliers, locations,
-- and products ONLY (no hardcoded passwords or sample customer accounts).
-- Complete initial Admin setup via /admin/index.html (or PRIMEMART_ADMIN_* env vars),
-- then create Staff accounts inside the Admin Dashboard.
