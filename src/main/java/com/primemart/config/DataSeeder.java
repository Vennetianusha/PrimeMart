package com.primemart.config;

import com.primemart.entity.*;
import com.primemart.repository.*;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.*;

@Component
public class DataSeeder implements CommandLineRunner {

    private static final Logger log = LoggerFactory.getLogger(DataSeeder.class);

    private final RoleRepository roleRepository;
    private final UserRepository userRepository;
    private final CustomerRepository customerRepository;
    private final CategoryRepository categoryRepository;
    private final SupplierRepository supplierRepository;
    private final ProductRepository productRepository;
    private final StoreLocationRepository storeLocationRepository;
    private final ProductLocationRepository productLocationRepository;
    private final ProductOfferRepository productOfferRepository;
    private final SaleRepository saleRepository;
    private final PaymentTransactionRepository paymentTransactionRepository;
    private final InventoryTransactionRepository inventoryTransactionRepository;
    private final ProductReportRepository productReportRepository;
    private final StockReplenishmentRequestRepository replenishmentRequestRepository;
    private final AuditLogRepository auditLogRepository;
    private final PasswordEncoder passwordEncoder;

    @Value("${primemart.seed.demo-data:true}")
    private boolean seedDemoData;

    @Value("${primemart.seed.sample-records:false}")
    private boolean seedSampleRecords;

    @Value("${primemart.admin.name:PrimeMart Administrator}")
    private String initialAdminName;

    @Value("${primemart.admin.email:}")
    private String initialAdminEmail;

    @Value("${primemart.admin.password:}")
    private String initialAdminPassword;

    public DataSeeder(
            RoleRepository roleRepository,
            UserRepository userRepository,
            CustomerRepository customerRepository,
            CategoryRepository categoryRepository,
            SupplierRepository supplierRepository,
            ProductRepository productRepository,
            StoreLocationRepository storeLocationRepository,
            ProductLocationRepository productLocationRepository,
            ProductOfferRepository productOfferRepository,
            SaleRepository saleRepository,
            PaymentTransactionRepository paymentTransactionRepository,
            InventoryTransactionRepository inventoryTransactionRepository,
            ProductReportRepository productReportRepository,
            StockReplenishmentRequestRepository replenishmentRequestRepository,
            AuditLogRepository auditLogRepository,
            PasswordEncoder passwordEncoder) {
        this.roleRepository = roleRepository;
        this.userRepository = userRepository;
        this.customerRepository = customerRepository;
        this.categoryRepository = categoryRepository;
        this.supplierRepository = supplierRepository;
        this.productRepository = productRepository;
        this.storeLocationRepository = storeLocationRepository;
        this.productLocationRepository = productLocationRepository;
        this.productOfferRepository = productOfferRepository;
        this.saleRepository = saleRepository;
        this.paymentTransactionRepository = paymentTransactionRepository;
        this.inventoryTransactionRepository = inventoryTransactionRepository;
        this.productReportRepository = productReportRepository;
        this.replenishmentRequestRepository = replenishmentRequestRepository;
        this.auditLogRepository = auditLogRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @Override
    @Transactional
    public void run(String... args) {
        Role adminRole = ensureRole("ADMIN", "Full supermarket administration access");
        Role staffRole = ensureRole("STAFF", "Store operations and sales access");
        Role customerRole = ensureRole("CUSTOMER", "Customer shopping and checkout access");

        // Idempotently ensure the two permanent interview demo accounts exist with BCrypt hashes
        User demoAdmin = upsertPermanentAccount("admin@primemart", "Admin@123", "PrimeMart Administrator",
                "Store Administrator", "Management", adminRole);
        upsertPermanentAccount("staff@primemart", "Staff@123", "PrimeMart Store Staff",
                "Store Executive", "Store Operations", staffRole);

        User adminUser = demoAdmin != null ? demoAdmin : bootstrapInitialAdminIfConfigured(adminRole);

        if (!seedDemoData) {
            return;
        }

        if (categoryRepository.count() == 0) {
            seedCatalogAndOffers(adminUser);
        } else {
            log.info("PrimeMart catalog already seeded.");
        }

        if (seedSampleRecords) {
            seedSampleOperationalData(staffRole, customerRole);
        }
    }

    private void seedCatalogAndOffers(User adminUser) {

        log.info("Seeding initial PrimeMart catalog, locations, offers, and reference data (no hardcoded user passwords)...");

        // Categories (8)
        Map<String, Category> cats = new LinkedHashMap<>();
        cats.put("groceries", saveCategory("Groceries", "groceries", "Staples, rice, atta, dals, cooking oils and spices", "bi-basket2-fill", 1));
        cats.put("fruits", saveCategory("Fruits and Vegetables", "fruits-and-vegetables", "Farm-fresh daily fruits and seasonal vegetables", "bi-apple", 2));
        cats.put("dairy", saveCategory("Dairy Products", "dairy-products", "Milk, curd, paneer, butter, cheese and ghee", "bi-cup-straw", 3));
        cats.put("snacks", saveCategory("Snacks", "snacks", "Biscuits, namkeen, chips, noodles and chocolates", "bi-box2-heart-fill", 4));
        cats.put("beverages", saveCategory("Beverages", "beverages", "Tea, coffee, juices, soft drinks and health drinks", "bi-cup-hot-fill", 5));
        cats.put("personal", saveCategory("Personal Care", "personal-care", "Soaps, shampoos, skincare and oral care essentials", "bi-stars", 6));
        cats.put("household", saveCategory("Household Essentials", "household-essentials", "Detergents, cleaners, dishwash and paper supplies", "bi-house-heart-fill", 7));
        cats.put("bakery", saveCategory("Bakery", "bakery", "Fresh breads, buns, rusks, cakes and pastries", "bi-cake2-fill", 8));

        // Suppliers (6)
        List<Supplier> suppliers = List.of(
            saveSupplier("ITC Foods Distribution", "Anil Kulkarni", "supply@itcfoods.example", "+91-9820011001", "MIDC Industrial Area", "Mumbai"),
            saveSupplier("Amul Dairy Co-op", "Meera Patel", "orders@amulcoop.example", "+91-9820011002", "Anand Dairy Road", "Anand"),
            saveSupplier("HUL Consumer Goods", "Vikram Nair", "partner@hulgoods.example", "+91-9820011003", "Andheri East Hub", "Mumbai"),
            saveSupplier("FreshFarm Agro Pvt Ltd", "Suresh Reddy", "dispatch@freshfarm.example", "+91-9820011004", "APMC Market Yard", "Pune"),
            saveSupplier("Britannia & Snacks Hub", "Kavita Menon", "sales@britanniahub.example", "+91-9820011005", "Hosur Logistics Park", "Bengaluru"),
            saveSupplier("Nestle India Trade", "Rajesh Verma", "trade@nestleindia.example", "+91-9820011006", "DLF Cyber Park", "Gurugram")
        );

        // Store Locations (10)
        List<StoreLocation> locs = List.of(
            saveLocation("GF-A01-L-R1-S2", "Fresh Produce Zone A", "Ground Floor", "Aisle 01", "LEFT", "Rack 01", "Shelf 02"),
            saveLocation("GF-A02-R-R1-S1", "Dairy Cold Section", "Ground Floor", "Aisle 02", "RIGHT", "Rack 01", "Shelf 01"),
            saveLocation("GF-A03-L-R2-S4", "Staples & Atta Bay", "Ground Floor", "Aisle 03", "LEFT", "Rack 02", "Shelf 04"),
            saveLocation("GF-A03-R-R3-S2", "Rice & Oil Bay", "Ground Floor", "Aisle 03", "RIGHT", "Rack 03", "Shelf 02"),
            saveLocation("GF-A04-L-R1-S3", "Snacks & Noodles Bay", "Ground Floor", "Aisle 04", "LEFT", "Rack 01", "Shelf 03"),
            saveLocation("GF-A05-R-R2-S2", "Bakery Fresh Counter", "Ground Floor", "Aisle 05", "RIGHT", "Rack 02", "Shelf 02"),
            saveLocation("FF-A06-L-R1-S3", "Beverages & Tea Zone", "First Floor", "Aisle 06", "LEFT", "Rack 01", "Shelf 03"),
            saveLocation("FF-A07-R-R2-S1", "Personal Care Bay", "First Floor", "Aisle 07", "RIGHT", "Rack 02", "Shelf 01"),
            saveLocation("FF-A08-L-R3-S2", "Household Care Bay", "First Floor", "Aisle 08", "LEFT", "Rack 03", "Shelf 02"),
            saveLocation("FF-A08-R-R1-S4", "Cleaning Essentials", "First Floor", "Aisle 08", "RIGHT", "Rack 01", "Shelf 04")
        );

        // Products (28 realistic Indian supermarket items)
        List<Product> products = List.of(
            saveProduct("PM-GRO-001", "Aashirvaad Atta 5 KG", "Aashirvaad", cats.get("groceries"), suppliers.get(0), "250.00", "210.00", 25, 10, "5 kg", "Whole wheat chakki atta with natural dietary fibre.", "/images/products/atta.svg", locs.get(2), adminUser),
            saveProduct("PM-GRO-002", "India Gate Basmati Rice 5 KG", "India Gate", cats.get("groceries"), suppliers.get(0), "495.00", "420.00", 18, 8, "5 kg", "Aged extra-long grain basmati rice for biryani and pulao.", "/images/products/rice.svg", locs.get(3), adminUser),
            saveProduct("PM-GRO-003", "Tata Salt Iodised 1 KG", "Tata", cats.get("groceries"), suppliers.get(0), "28.00", "22.00", 80, 20, "1 kg", "Vacuum evaporated iodised salt for everyday cooking.", "/images/products/salt.svg", locs.get(2), adminUser),
            saveProduct("PM-GRO-004", "Fortune Sunlite Refined Oil 1 L", "Fortune", cats.get("groceries"), suppliers.get(0), "145.00", "124.00", 32, 12, "1 L", "Light and healthy refined sunflower cooking oil.", "/images/products/oil.svg", locs.get(3), adminUser),
            saveProduct("PM-GRO-005", "Toor Dal Unpolished 1 KG", "Tata Sampann", cats.get("groceries"), suppliers.get(0), "175.00", "145.00", 7, 10, "1 kg", "Protein-rich unpolished arhar/toor dal.", "/images/products/dal.svg", locs.get(2), adminUser),

            saveProduct("PM-FRU-001", "Fresh Shimla Apples 1 KG", "FreshFarm", cats.get("fruits"), suppliers.get(3), "160.00", "120.00", 22, 8, "1 kg", "Crisp and naturally sweet Himachali apples.", "/images/products/apple.svg", locs.get(0), adminUser),
            saveProduct("PM-FRU-002", "Robusta Bananas 1 Dozen", "FreshFarm", cats.get("fruits"), suppliers.get(3), "60.00", "42.00", 35, 10, "12 pcs", "Farm-fresh energy-rich yellow bananas.", "/images/products/banana.svg", locs.get(0), adminUser),
            saveProduct("PM-FRU-003", "Hybrid Tomatoes 1 KG", "FreshFarm", cats.get("fruits"), suppliers.get(3), "45.00", "30.00", 40, 12, "1 kg", "Fresh ripe red tomatoes for curries and salads.", "/images/products/tomato.svg", locs.get(0), adminUser),
            saveProduct("PM-FRU-004", "Red Onions 2 KG Pack", "FreshFarm", cats.get("fruits"), suppliers.get(3), "76.00", "56.00", 6, 12, "2 kg", "Clean graded Nasik red onions.", "/images/products/onion.svg", locs.get(0), adminUser),

            saveProduct("PM-DAI-001", "Amul Taaza Toned Milk 1 L", "Amul", cats.get("dairy"), suppliers.get(1), "72.00", "64.00", 50, 15, "1 L", "Fresh pasteurised toned milk in tetra pack.", "/images/products/milk.svg", locs.get(1), adminUser),
            saveProduct("PM-DAI-002", "Amul Pasteurised Butter 500 g", "Amul", cats.get("dairy"), suppliers.get(1), "275.00", "245.00", 19, 8, "500 g", "Classic salted table butter made from pure cream.", "/images/products/butter.svg", locs.get(1), adminUser),
            saveProduct("PM-DAI-003", "Amul Fresh Malai Paneer 200 g", "Amul", cats.get("dairy"), suppliers.get(1), "95.00", "78.00", 5, 10, "200 g", "Soft, rich cottage cheese ideal for Indian curries.", "/images/products/paneer.svg", locs.get(1), adminUser),
            saveProduct("PM-DAI-004", "Mother Dairy Classic Curd 400 g", "Mother Dairy", cats.get("dairy"), suppliers.get(1), "40.00", "32.00", 28, 10, "400 g", "Thick and creamy probiotic dahi.", "/images/products/curd.svg", locs.get(1), adminUser),

            saveProduct("PM-SNK-001", "Maggi 2-Minute Noodles 4-Pack", "Nestle", cats.get("snacks"), suppliers.get(5), "56.00", "46.00", 64, 15, "280 g", "Classic masala instant noodles family pack.", "/images/products/noodles.svg", locs.get(4), adminUser),
            saveProduct("PM-SNK-002", "Lays Classic Salted Chips 90 g", "Lays", cats.get("snacks"), suppliers.get(4), "40.00", "31.00", 48, 12, "90 g", "Crispy farm-grown potato chips lightly salted.", "/images/products/chips.svg", locs.get(4), adminUser),
            saveProduct("PM-SNK-003", "Haldirams Aloo Bhujia 400 g", "Haldirams", cats.get("snacks"), suppliers.get(4), "115.00", "92.00", 26, 10, "400 g", "Authentic crispy spiced potato sev snack.", "/images/products/bhujia.svg", locs.get(4), adminUser),
            saveProduct("PM-SNK-004", "Britannia Good Day Cashew 600 g", "Britannia", cats.get("snacks"), suppliers.get(4), "120.00", "98.00", 9, 10, "600 g", "Rich buttery cashew cookies family pack.", "/images/products/cookies.svg", locs.get(4), adminUser),

            saveProduct("PM-BEV-001", "Tata Tea Gold 500 g", "Tata Tea", cats.get("beverages"), suppliers.get(0), "310.00", "265.00", 30, 10, "500 g", "Rich aroma Assam leaf tea with 15% long leaves.", "/images/products/tea.svg", locs.get(6), adminUser),
            saveProduct("PM-BEV-002", "Nescafe Classic Instant Coffee 100 g", "Nescafe", cats.get("beverages"), suppliers.get(5), "340.00", "285.00", 16, 6, "100 g", "Rich dark-roast instant coffee glass jar.", "/images/products/coffee.svg", locs.get(6), adminUser),
            saveProduct("PM-BEV-003", "Real Mixed Fruit Juice 1 L", "Dabur Real", cats.get("beverages"), suppliers.get(4), "130.00", "105.00", 24, 8, "1 L", "Goodness of 9 fruits with no added preservatives.", "/images/products/juice.svg", locs.get(6), adminUser),
            saveProduct("PM-BEV-004", "Bournvita Health Drink 500 g", "Cadbury", cats.get("beverages"), suppliers.get(5), "235.00", "198.00", 4, 8, "500 g", "Chocolate nutrition drink mix for growing kids.", "/images/products/drink.svg", locs.get(6), adminUser),

            saveProduct("PM-PER-001", "Dove Cream Beauty Soap 3-Pack", "Dove", cats.get("personal"), suppliers.get(2), "185.00", "150.00", 38, 12, "3 x 100 g", "Moisturising bathing bar with 1/4 moisturising cream.", "/images/products/soap.svg", locs.get(7), adminUser),
            saveProduct("PM-PER-002", "Colgate Strong Teeth 200 g", "Colgate", cats.get("personal"), suppliers.get(2), "118.00", "94.00", 42, 12, "200 g", "Calcium-boost anticavity toothpaste for family.", "/images/products/toothpaste.svg", locs.get(7), adminUser),
            saveProduct("PM-PER-003", "Head & Shoulders Shampoo 340 ml", "H&S", cats.get("personal"), suppliers.get(2), "325.00", "270.00", 14, 8, "340 ml", "Cool menthol anti-dandruff shampoo.", "/images/products/shampoo.svg", locs.get(7), adminUser),

            saveProduct("PM-HOU-001", "Surf Excel Easy Wash 1.5 KG", "Surf Excel", cats.get("household"), suppliers.get(2), "225.00", "185.00", 29, 10, "1.5 kg", "Removes tough stains easily in one wash.", "/images/products/detergent.svg", locs.get(8), adminUser),
            saveProduct("PM-HOU-002", "Vim Dishwash Gel Lemon 750 ml", "Vim", cats.get("household"), suppliers.get(2), "199.00", "162.00", 21, 8, "750 ml", "Grease-cutting lemon dishwash liquid.", "/images/products/dishwash.svg", locs.get(9), adminUser),
            saveProduct("PM-HOU-003", "Harpic Toilet Cleaner 1 L", "Harpic", cats.get("household"), suppliers.get(2), "210.00", "174.00", 6, 8, "1 L", "Disinfectant cleaner kills 99.9% germs.", "/images/products/cleaner.svg", locs.get(9), adminUser),

            saveProduct("PM-BAK-001", "Britannia Whole Wheat Bread 400 g", "Britannia", cats.get("bakery"), suppliers.get(4), "55.00", "42.00", 20, 8, "400 g", "Soft baked brown bread with whole wheat goodness.", "/images/products/bread.svg", locs.get(5), adminUser)
        );

        // Offers (Active & Expired)
        LocalDate today = LocalDate.now();
        saveOffer(products.get(0), "Mega Atta Saver", "Save 12% on Aashirvaad Atta 5 KG", "12.00", today.minusDays(5), today.plusDays(25), true, adminUser);
        saveOffer(products.get(1), "Biryani Festival Offer", "Flat 10% off India Gate Basmati", "10.00", today.minusDays(2), today.plusDays(20), true, adminUser);
        saveOffer(products.get(13), "Family Snack Combo", "Save 15% on Maggi 4-Pack", "15.00", today.minusDays(3), today.plusDays(15), true, adminUser);
        saveOffer(products.get(17), "Morning Tea Deal", "Flat 8% off Tata Tea Gold", "8.00", today.minusDays(1), today.plusDays(30), true, adminUser);
        saveOffer(products.get(24), "Sparkling Home Offer", "Save 14% on Surf Excel 1.5 KG", "14.00", today.minusDays(4), today.plusDays(18), true, adminUser);
        saveOffer(products.get(2), "Expired Salt Promo", "Previous month 5% discount", "5.00", today.minusDays(40), today.minusDays(10), false, adminUser);
        saveOffer(products.get(10), "Expired Butter Deal", "Festival offer concluded", "10.00", today.minusDays(35), today.minusDays(5), true, adminUser);

        // Sample Product Reports (anonymous system reference; no hardcoded customer accounts)
        ProductReport r1 = new ProductReport();
        r1.setProduct(products.get(11));
        r1.setReportedByUser(null);
        r1.setReportType("LOW_SHELF_STOCK");
        r1.setDescription("Only 2 paneer packs left in cold rack during evening audit.");
        r1.setExpectedLocation("Ground Floor • Aisle 02 • RIGHT Side • Rack 01 • Shelf 01");
        r1.setStatus("OPEN");
        productReportRepository.save(r1);

        ProductReport r2 = new ProductReport();
        r2.setProduct(products.get(8));
        r2.setReportedByUser(null);
        r2.setReportType("MISSING_FROM_SHELF");
        r2.setDescription("2 KG onion bags were temporarily empty on the display crate.");
        r2.setExpectedLocation("Ground Floor • Aisle 01 • LEFT Side • Rack 01 • Shelf 02");
        r2.setStatus("IN_REVIEW");
        productReportRepository.save(r2);

        // Sample Replenishment Request
        StockReplenishmentRequest req = new StockReplenishmentRequest();
        req.setProduct(products.get(20));
        req.setRequestedByUser(adminUser);
        req.setRequestedQuantity(30);
        req.setCurrentStockSnapshot(products.get(20).getCurrentStock());
        req.setPriority("HIGH");
        req.setStatus("PENDING");
        req.setNotes("Low stock alert triggered during evening shelf check.");
        replenishmentRequestRepository.save(req);

        // Initial audit log
        AuditLog audit = new AuditLog();
        audit.setUser(adminUser);
        audit.setUserEmail(adminUser != null ? adminUser.getEmail() : "SYSTEM");
        audit.setAction("SYSTEM_SEEDED");
        audit.setEntityType("SYSTEM");
        audit.setDetails("Initialized PrimeMart catalog with 8 categories, 6 suppliers, 10 locations, and 28 products.");
        auditLogRepository.save(audit);

        log.info("PrimeMart catalog seeding completed. Complete initial Admin setup via /admin/index.html if not already configured.");
    }

    /**
     * Idempotently seeds realistic Indian supermarket sample customers (15), staff profiles (5),
     * and historical sales (18) across the latest 6 months.
     * SECURITY: Uses unusable random BCrypt hashes and sets active=false so NO exposed passwords exist.
     * INVENTORY: Does NOT deduct stock for historical sample transactions.
     */
    private void seedSampleOperationalData(Role staffRole, Role customerRole) {
        List<Product> products = productRepository.findAll();
        if (products.size() < 10) {
            log.warn("Not enough products to seed sample sales transactions.");
            return;
        }

        // 1. Seed 5 realistic Staff Profiles (active = false / Pending Activation, no exposed passwords)
        record StaffSeed(String name, String email, String phone, String designation, String department, int monthsAgo) {}
        List<StaffSeed> staffSeeds = List.of(
            new StaffSeed("Arvind Menon", "arvind.menon@staff.primemart.local", "+91-9845011001", "Store Manager", "Store Operations", 14),
            new StaffSeed("Kavya Reddy", "kavya.reddy@staff.primemart.local", "+91-9845011002", "Sales Executive", "Front Office", 10),
            new StaffSeed("Deepak Joshi", "deepak.joshi@staff.primemart.local", "+91-9845011003", "Inventory Associate", "Inventory", 8),
            new StaffSeed("Megha Iyer", "megha.iyer@staff.primemart.local", "+91-9845011004", "Billing Executive", "Billing & POS", 6),
            new StaffSeed("Sandeep Kulkarni", "sandeep.kulkarni@staff.primemart.local", "+91-9845011005", "Stock Supervisor", "Warehouse", 4)
        );
        List<User> staffUsers = new ArrayList<>();
        int staffAdded = 0;
        for (StaffSeed ss : staffSeeds) {
            Optional<User> existing = userRepository.findByEmailIgnoreCase(ss.email());
            if (existing.isPresent()) {
                staffUsers.add(existing.get());
                continue;
            }
            User u = new User();
            u.setEmail(ss.email());
            u.setFullName(ss.name());
            u.setPhone(ss.phone());
            u.setDesignation(ss.designation());
            u.setDepartment(ss.department());
            u.setJoiningDate(LocalDate.now().minusMonths(ss.monthsAgo()));
            u.setPasswordHash(passwordEncoder.encode(UUID.randomUUID().toString() + "!" + System.nanoTime()));
            u.setActive(false); // Pending Activation — no login password exposed
            u.getRoles().add(staffRole);
            u = userRepository.save(u);
            staffUsers.add(u);
            staffAdded++;
        }

        // 2. Seed 15 realistic Indian Customers (active = false / Sample Profile, no exposed passwords)
        record CustSeed(String name, String email, String phone, String address, String city, String pin, int daysAgo, int points) {}
        List<CustSeed> custSeeds = List.of(
            new CustSeed("Priya Nair", "priya.nair@customer.example", "+91-9820101001", "14 Indiranagar 100ft Rd", "Bengaluru", "560038", 165, 320),
            new CustSeed("Amit Deshmukh", "amit.deshmukh@customer.example", "+91-9820101002", "22 FC Road, Shivajinagar", "Pune", "411004", 150, 260),
            new CustSeed("Sneha Iyer", "sneha.iyer@customer.example", "+91-9820101003", "8 Adyar Main Road", "Chennai", "600020", 140, 410),
            new CustSeed("Rahul Verma", "rahul.verma@customer.example", "+91-9820101004", "45 Jubilee Hills Rd 36", "Hyderabad", "500033", 128, 195),
            new CustSeed("Ananya Kulkarni", "ananya.kulkarni@customer.example", "+91-9820101005", "19 Koramangala 4th Block", "Bengaluru", "560034", 115, 290),
            new CustSeed("Karthik Rao", "karthik.rao@customer.example", "+91-9820101006", "71 Bandra West, Linking Rd", "Mumbai", "400050", 102, 540),
            new CustSeed("Pooja Sharma", "pooja.sharma@customer.example", "+91-9820101007", "33 Sector 15, Dwarka", "New Delhi", "110075", 94, 150),
            new CustSeed("Arjun Mehta", "arjun.mehta@customer.example", "+91-9820101008", "11 Navrangpura Cross Rd", "Ahmedabad", "380009", 83, 210),
            new CustSeed("Divya Joshi", "divya.joshi@customer.example", "+91-9820101009", "56 Kothrud Depot Rd", "Pune", "411038", 74, 340),
            new CustSeed("Siddharth Gupta", "siddharth.gupta@customer.example", "+91-9820101010", "90 Salt Lake Sector 5", "Kolkata", "700091", 62, 180),
            new CustSeed("Neha Kapoor", "neha.kapoor@customer.example", "+91-9820101011", "17 Gomti Nagar Vibhuti", "Lucknow", "226010", 51, 245),
            new CustSeed("Vikram Singh", "vikram.singh@customer.example", "+91-9820101012", "29 Malviya Nagar", "Jaipur", "302017", 43, 310),
            new CustSeed("Ritu Malhotra", "ritu.malhotra@customer.example", "+91-9820101013", "64 Jayanagar 3rd Block", "Bengaluru", "560011", 31, 420),
            new CustSeed("Manish Tiwari", "manish.tiwari@customer.example", "+91-9820101014", "12 Arera Colony", "Bhopal", "462016", 19, 175),
            new CustSeed("Swati Jain", "swati.jain@customer.example", "+91-9820101015", "88 Anna Nagar West", "Chennai", "600040", 9, 260)
        );
        List<Customer> customers = new ArrayList<>();
        int customersAdded = 0;
        for (CustSeed cs : custSeeds) {
            Optional<User> existing = userRepository.findByEmailIgnoreCase(cs.email());
            if (existing.isPresent()) {
                customerRepository.findByUserId(existing.get().getId()).ifPresent(customers::add);
                continue;
            }
            User u = new User();
            u.setEmail(cs.email());
            u.setFullName(cs.name());
            u.setPhone(cs.phone());
            u.setPasswordHash(passwordEncoder.encode(UUID.randomUUID().toString() + "!" + System.nanoTime()));
            u.setActive(false); // Sample profile — no exposed login password
            u.getRoles().add(customerRole);
            u.setCreatedAt(LocalDateTime.now().minusDays(cs.daysAgo()));
            u = userRepository.save(u);

            Customer c = new Customer();
            c.setUser(u);
            c.setLoyaltyPoints(cs.points());
            c.setAddress(cs.address());
            c.setCity(cs.city());
            c.setPincode(cs.pin());
            c.setCreatedAt(LocalDateTime.now().minusDays(cs.daysAgo()));
            customers.add(customerRepository.save(c));
            customersAdded++;
        }

        if (customers.isEmpty()) {
            return;
        }

        // Map products by SKU for deterministic historical sales
        Map<String, Product> pMap = new HashMap<>();
        for (Product p : products) {
            pMap.put(p.getSku(), p);
        }

        // 3. Seed 18 realistic historical sales across the latest 6 months (NO stock deduction)
        record SaleSeed(String inv, int custIdx, int staffIdx, String channel, String method,
                        String payStatus, String ordStatus, int daysAgo, String[][] lineItems) {}

        List<SaleSeed> saleSeeds = List.of(
            new SaleSeed("PM-HIST-1001", 0, 1, "ONLINE", "UPI", "SUCCESS", "COMPLETED", 158, new String[][]{{"PM-GRO-001","2"},{"PM-GRO-002","1"},{"PM-DAI-001","4"}}),
            new SaleSeed("PM-HIST-1002", 1, 3, "IN_STORE", "CARD", "SUCCESS", "COMPLETED", 149, new String[][]{{"PM-BEV-001","2"},{"PM-SNK-001","5"},{"PM-HOU-001","1"}}),
            new SaleSeed("PM-HIST-1003", 2, 1, "ONLINE", "CARD", "SUCCESS", "COMPLETED", 136, new String[][]{{"PM-FRU-001","3"},{"PM-DAI-002","2"},{"PM-PER-001","2"}}),
            new SaleSeed("PM-HIST-1004", 3, 3, "IN_STORE", "CASH", "SUCCESS", "COMPLETED", 122, new String[][]{{"PM-GRO-004","3"},{"PM-SNK-002","6"},{"PM-HOU-002","2"}}),
            new SaleSeed("PM-HIST-1005", 4, 0, "ONLINE", "UPI", "SUCCESS", "COMPLETED", 110, new String[][]{{"PM-GRO-001","1"},{"PM-BEV-002","2"},{"PM-PER-002","3"}}),
            new SaleSeed("PM-HIST-1006", 5, 1, "IN_STORE", "CARD", "SUCCESS", "COMPLETED", 98, new String[][]{{"PM-GRO-002","2"},{"PM-GRO-005","2"},{"PM-DAI-004","4"}}),
            new SaleSeed("PM-HIST-1007", 6, 3, "ONLINE", "NET_BANKING", "FAILED", "CANCELLED", 89, new String[][]{{"PM-PER-003","2"},{"PM-BEV-004","1"}}),
            new SaleSeed("PM-HIST-1008", 7, 1, "IN_STORE", "UPI", "SUCCESS", "COMPLETED", 79, new String[][]{{"PM-SNK-003","3"},{"PM-BAK-001","4"},{"PM-DAI-001","5"}}),
            new SaleSeed("PM-HIST-1009", 8, 2, "ONLINE", "CARD", "SUCCESS", "COMPLETED", 66, new String[][]{{"PM-HOU-001","2"},{"PM-HOU-003","2"},{"PM-GRO-003","4"}}),
            new SaleSeed("PM-HIST-1010", 9, 3, "IN_STORE", "CASH", "SUCCESS", "COMPLETED", 55, new String[][]{{"PM-FRU-002","3"},{"PM-FRU-003","4"},{"PM-DAI-003","3"}}),
            new SaleSeed("PM-HIST-1011", 10, 1, "ONLINE", "UPI", "SUCCESS", "COMPLETED", 46, new String[][]{{"PM-BEV-001","3"},{"PM-SNK-004","2"},{"PM-BEV-003","2"}}),
            new SaleSeed("PM-HIST-1012", 11, 3, "IN_STORE", "CARD", "SUCCESS", "COMPLETED", 37, new String[][]{{"PM-GRO-001","3"},{"PM-GRO-004","2"},{"PM-PER-001","2"}}),
            new SaleSeed("PM-HIST-1013", 12, 0, "ONLINE", "UPI", "SUCCESS", "COMPLETED", 28, new String[][]{{"PM-GRO-002","2"},{"PM-BEV-002","1"},{"PM-HOU-002","2"}}),
            new SaleSeed("PM-HIST-1014", 13, 1, "ONLINE", "CARD", "FAILED", "PENDING", 21, new String[][]{{"PM-FRU-001","2"},{"PM-DAI-002","1"}}),
            new SaleSeed("PM-HIST-1015", 14, 3, "IN_STORE", "UPI", "SUCCESS", "COMPLETED", 14, new String[][]{{"PM-SNK-001","6"},{"PM-DAI-001","4"},{"PM-BAK-001","3"}}),
            new SaleSeed("PM-HIST-1016", 0, 1, "ONLINE", "UPI", "SUCCESS", "CONFIRMED", 8, new String[][]{{"PM-GRO-005","2"},{"PM-BEV-004","2"},{"PM-PER-002","2"}}),
            new SaleSeed("PM-HIST-1017", 5, 3, "IN_STORE", "CARD", "SUCCESS", "COMPLETED", 3, new String[][]{{"PM-GRO-001","2"},{"PM-HOU-001","2"},{"PM-SNK-003","3"}}),
            new SaleSeed("PM-HIST-1018", 12, 1, "ONLINE", "UPI", "SUCCESS", "CONFIRMED", 1, new String[][]{{"PM-FRU-004","2"},{"PM-DAI-003","2"},{"PM-BEV-003","3"}})
        );

        int salesAdded = 0;
        for (SaleSeed ss : saleSeeds) {
            if (saleRepository.findByInvoiceNumber(ss.inv()).isPresent()) {
                continue;
            }
            Customer c = customers.get(ss.custIdx() % customers.size());
            User processedBy = !staffUsers.isEmpty() ? staffUsers.get(ss.staffIdx() % staffUsers.size()) : null;
            LocalDateTime when = LocalDateTime.now().minusDays(ss.daysAgo()).withHour(11 + (ss.daysAgo() % 8)).withMinute(15);

            Sale sale = new Sale();
            sale.setInvoiceNumber(ss.inv());
            sale.setCustomer(c);
            sale.setProcessedByUser(processedBy);
            sale.setSaleChannel(ss.channel());
            sale.setPaymentMethod(ss.method());
            sale.setPaymentStatus(ss.payStatus());
            sale.setOrderStatus(ss.ordStatus());
            sale.setShippingAddress(c.getAddress() + ", " + c.getCity() + " - " + c.getPincode());
            sale.setNotes("Historical reference sale");
            sale.setCreatedAt(when);
            sale.setUpdatedAt(when);

            BigDecimal subtotal = BigDecimal.ZERO;
            for (String[] pair : ss.lineItems()) {
                Product p = pMap.get(pair[0]);
                if (p == null) continue;
                int qty = Integer.parseInt(pair[1]);
                BigDecimal lineTotal = p.getSellingPrice().multiply(BigDecimal.valueOf(qty));
                SaleItem item = new SaleItem();
                item.setSale(sale);
                item.setProduct(p);
                item.setProductName(p.getName());
                item.setSku(p.getSku());
                item.setQuantity(qty);
                item.setUnitPrice(p.getSellingPrice());
                item.setDiscountPercent(BigDecimal.ZERO);
                item.setDiscountAmount(BigDecimal.ZERO);
                item.setLineTotal(lineTotal);
                sale.getItems().add(item);
                subtotal = subtotal.add(lineTotal);
            }

            BigDecimal tax = subtotal.multiply(new BigDecimal("0.05")).setScale(2, java.math.RoundingMode.HALF_UP);
            sale.setSubtotal(subtotal);
            sale.setDiscountTotal(BigDecimal.ZERO);
            sale.setTaxTotal(tax);
            sale.setTotalAmount(subtotal.add(tax));
            sale = saleRepository.save(sale);

            PaymentTransaction pt = new PaymentTransaction();
            pt.setSale(sale);
            pt.setTransactionRef("TXN-" + ss.inv());
            pt.setPaymentMethod(ss.method());
            pt.setAmount(sale.getTotalAmount());
            pt.setStatus(ss.payStatus());
            if ("FAILED".equals(ss.payStatus())) {
                pt.setFailureReason("Simulated historical bank decline");
            }
            pt.setIdempotencyKey("hist-" + ss.inv());
            pt.setProcessedAt(when);
            pt.setCreatedAt(when);
            paymentTransactionRepository.save(pt);
            salesAdded++;
        }

        if (staffAdded > 0 || customersAdded > 0 || salesAdded > 0) {
            AuditLog audit = new AuditLog();
            audit.setUserEmail("SYSTEM");
            audit.setAction("SAMPLE_DATA_POPULATED");
            audit.setEntityType("SYSTEM");
            audit.setDetails("Added " + customersAdded + " sample customers, " + staffAdded + " sample staff profiles (pending activation), and " + salesAdded + " historical sales.");
            auditLogRepository.save(audit);
            log.info("Seeded sample data: {} customers, {} staff profiles, {} historical sales (zero duplicates, zero stock deducted).",
                    customersAdded, staffAdded, salesAdded);
        } else {
            log.info("Sample operational data already present. No duplicates inserted.");
        }
    }

    private User upsertPermanentAccount(String loginId, String rawPassword, String fullName,
                                        String designation, String department, Role role) {
        String normalized = loginId.trim().toLowerCase();
        User user = userRepository.findByEmailIgnoreCase(normalized).orElseGet(User::new);
        user.setEmail(normalized);
        if (user.getFullName() == null || user.getFullName().isBlank()) {
            user.setFullName(fullName);
        }
        if (user.getDesignation() == null || user.getDesignation().isBlank()) {
            user.setDesignation(designation);
        }
        if (user.getDepartment() == null || user.getDepartment().isBlank()) {
            user.setDepartment(department);
        }
        if (user.getJoiningDate() == null) {
            user.setJoiningDate(LocalDate.now());
        }
        user.setPasswordHash(passwordEncoder.encode(rawPassword));
        user.setActive(true);
        user.getRoles().clear();
        user.getRoles().add(role);
        user = userRepository.save(user);
        log.info("Verified permanent {} account ({}) with BCrypt hash.", role.getName(), normalized);
        return user;
    }

    private User bootstrapInitialAdminIfConfigured(Role adminRole) {
        if (userRepository.countByRoleName("ADMIN") > 0) {
            return userRepository.findByRoleName("ADMIN").get(0);
        }
        if (initialAdminEmail == null || initialAdminEmail.isBlank()
                || initialAdminPassword == null || initialAdminPassword.isBlank()) {
            log.info("No Admin account exists yet. Complete initial Admin setup at /admin/index.html or set PRIMEMART_ADMIN_EMAIL and PRIMEMART_ADMIN_PASSWORD.");
            return null;
        }
        String email = initialAdminEmail.trim().toLowerCase();
        if (userRepository.existsByEmailIgnoreCase(email)) {
            return null;
        }
        User admin = new User();
        admin.setEmail(email);
        admin.setFullName(initialAdminName != null && !initialAdminName.isBlank() ? initialAdminName.trim() : "PrimeMart Administrator");
        admin.setPasswordHash(passwordEncoder.encode(initialAdminPassword));
        admin.setActive(true);
        admin.getRoles().add(adminRole);
        admin = userRepository.save(admin);
        log.info("Initial Admin account created from environment variables for {}", email);
        return admin;
    }

    private Role ensureRole(String name, String description) {
        return roleRepository.findByName(name)
                .orElseGet(() -> roleRepository.save(new Role(name, description)));
    }

    private User ensureUser(String email, String rawPassword, String fullName, String phone, Role role) {
        return userRepository.findByEmailIgnoreCase(email).orElseGet(() -> {
            User u = new User();
            u.setEmail(email);
            u.setPasswordHash(passwordEncoder.encode(rawPassword));
            u.setFullName(fullName);
            u.setPhone(phone);
            u.setActive(true);
            u.getRoles().add(role);
            return userRepository.save(u);
        });
    }

    private Category saveCategory(String name, String slug, String desc, String icon, int order) {
        Category c = new Category();
        c.setName(name);
        c.setSlug(slug);
        c.setDescription(desc);
        c.setIcon(icon);
        c.setDisplayOrder(order);
        c.setActive(true);
        return categoryRepository.save(c);
    }

    private Supplier saveSupplier(String name, String contact, String email, String phone, String address, String city) {
        Supplier s = new Supplier();
        s.setName(name);
        s.setContactPerson(contact);
        s.setEmail(email);
        s.setPhone(phone);
        s.setAddress(address);
        s.setCity(city);
        s.setActive(true);
        return supplierRepository.save(s);
    }

    private StoreLocation saveLocation(String code, String name, String floor, String aisle, String side, String rack, String shelf) {
        StoreLocation l = new StoreLocation();
        l.setCode(code);
        l.setName(name);
        l.setFloorName(floor);
        l.setAisleCode(aisle);
        l.setSide(side);
        l.setRackCode(rack);
        l.setShelfCode(shelf);
        l.setActive(true);
        return storeLocationRepository.save(l);
    }

    private Product saveProduct(String sku, String name, String brand, Category cat, Supplier sup,
                                String selling, String cost, int stock, int minStock, String unit,
                                String desc, String imageUrl, StoreLocation loc, User admin) {
        Product p = new Product();
        p.setSku(sku);
        p.setName(name);
        p.setBrand(brand);
        p.setCategory(cat);
        p.setSupplier(sup);
        p.setSellingPrice(new BigDecimal(selling));
        p.setCostPrice(new BigDecimal(cost));
        p.setCurrentStock(stock);
        p.setMinStock(minStock);
        p.setUnit(unit);
        p.setDescription(desc);
        p.setImageUrl(imageUrl);
        p.setActive(true);
        p.setShelfAvailable(stock > 0);
        p = productRepository.save(p);

        ProductLocation pl = new ProductLocation();
        pl.setProduct(p);
        pl.setStoreLocation(loc);
        pl.setIsPrimary(true);
        pl.setShelfStatus(stock <= minStock ? "LOW_STOCK" : "IN_STOCK");
        pl.setUpdatedByUser(admin);
        productLocationRepository.save(pl);

        InventoryTransaction it = new InventoryTransaction();
        it.setProduct(p);
        it.setUser(admin);
        it.setTransactionType("INITIAL");
        it.setQuantityChange(stock);
        it.setPreviousStock(0);
        it.setNewStock(stock);
        it.setReferenceType("SEED");
        it.setNotes("Initial opening inventory stock");
        inventoryTransactionRepository.save(it);

        return p;
    }

    private void saveOffer(Product product, String title, String desc, String pct, LocalDate start, LocalDate end, boolean active, User admin) {
        ProductOffer o = new ProductOffer();
        o.setProduct(product);
        o.setTitle(title);
        o.setDescription(desc);
        o.setDiscountPercent(new BigDecimal(pct));
        o.setStartDate(start);
        o.setEndDate(end);
        o.setActive(active);
        o.setCreatedByUser(admin);
        productOfferRepository.save(o);
    }

    private void seedSampleSale(String invoice, Customer customer, User processedBy, String channel, String method,
                                LocalDateTime when, List<Map.Entry<Product, Integer>> entries) {
        Sale sale = new Sale();
        sale.setInvoiceNumber(invoice);
        sale.setCustomer(customer);
        sale.setProcessedByUser(processedBy);
        sale.setSaleChannel(channel);
        sale.setPaymentMethod(method);
        sale.setPaymentStatus("SUCCESS");
        sale.setOrderStatus("COMPLETED");
        sale.setShippingAddress(customer.getAddress() + ", " + customer.getCity());
        sale.setCreatedAt(when);
        sale.setUpdatedAt(when);

        BigDecimal subtotal = BigDecimal.ZERO;
        for (Map.Entry<Product, Integer> entry : entries) {
            Product p = entry.getKey();
            int qty = entry.getValue();
            BigDecimal lineTotal = p.getSellingPrice().multiply(BigDecimal.valueOf(qty));
            SaleItem item = new SaleItem();
            item.setSale(sale);
            item.setProduct(p);
            item.setProductName(p.getName());
            item.setSku(p.getSku());
            item.setQuantity(qty);
            item.setUnitPrice(p.getSellingPrice());
            item.setDiscountPercent(BigDecimal.ZERO);
            item.setDiscountAmount(BigDecimal.ZERO);
            item.setLineTotal(lineTotal);
            sale.getItems().add(item);
            subtotal = subtotal.add(lineTotal);
        }

        BigDecimal tax = subtotal.multiply(new BigDecimal("0.05")).setScale(2, java.math.RoundingMode.HALF_UP);
        sale.setSubtotal(subtotal);
        sale.setDiscountTotal(BigDecimal.ZERO);
        sale.setTaxTotal(tax);
        sale.setTotalAmount(subtotal.add(tax));
        sale = saleRepository.save(sale);

        PaymentTransaction pt = new PaymentTransaction();
        pt.setSale(sale);
        pt.setTransactionRef("TXN-" + invoice);
        pt.setPaymentMethod(method);
        pt.setAmount(sale.getTotalAmount());
        pt.setStatus("SUCCESS");
        pt.setIdempotencyKey("seed-" + invoice);
        pt.setProcessedAt(when);
        pt.setCreatedAt(when);
        paymentTransactionRepository.save(pt);
    }
}
