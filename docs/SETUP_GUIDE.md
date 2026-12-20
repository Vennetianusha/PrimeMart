# PrimeMart – Local Setup Guide

## Prerequisites
- **Java 17+** (`java -version`)
- **Apache Maven 3.8+** (`mvn -version`) or IntelliJ IDEA bundled Maven
- **MySQL 8.0** running on `localhost:3306`

## Step 1: Initialize MySQL Database
Open MySQL Workbench or CLI and run:
```sql
SOURCE c:/projects/PrimeMart/database/schema.sql;
```
Optionally verify created tables with:
```sql
SOURCE c:/projects/PrimeMart/database/verification-queries.sql;
```

## Step 2: Configure Database Credentials
Set environment variables (never hardcode real passwords in Git):
```powershell
$env:DB_URL="jdbc:mysql://localhost:3306/primemart?useSSL=false&allowPublicKeyRetrieval=true&serverTimezone=Asia/Kolkata&characterEncoding=UTF-8"
$env:DB_USERNAME="root"
$env:DB_PASSWORD="your_mysql_password"
```

## Step 3: Build, Test & Run
```powershell
mvn clean test
mvn spring-boot:run
```
On first startup, `DataSeeder` automatically creates:
- Roles (`ADMIN`, `STAFF`, `CUSTOMER`)
- 8 Categories, 6 Suppliers, 10 Store Locations, 28 Products, Active & Expired Offers, and sample shelf reports.
- **No hardcoded passwords or sample customer accounts are created.** Complete initial Admin setup at `/admin/index.html` (or via `PRIMEMART_ADMIN_EMAIL` / `PRIMEMART_ADMIN_PASSWORD` env vars), create Staff accounts in **Admin Dashboard → Staff Management**, and let Customers self-register on `/`.

## Step 4: Verify URLs
- Customer Storefront: `http://localhost:8080/`
- Admin Dashboard: `http://localhost:8080/admin/index.html`
- Staff Dashboard: `http://localhost:8080/staff/index.html`
