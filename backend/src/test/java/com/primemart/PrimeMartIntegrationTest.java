package com.primemart;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.primemart.entity.Product;
import com.primemart.repository.InventoryTransactionRepository;
import com.primemart.repository.ProductRepository;
import com.primemart.repository.UserRepository;
import org.junit.jupiter.api.MethodOrderer;
import org.junit.jupiter.api.Order;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestMethodOrder;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import java.math.BigDecimal;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@TestMethodOrder(MethodOrderer.OrderAnnotation.class)
class PrimeMartIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private ProductRepository productRepository;

    @Autowired
    private InventoryTransactionRepository inventoryTransactionRepository;

    @Autowired
    private UserRepository userRepository;

    @Test
    @Order(1)
    void publicHomepageAndCatalogueWorkWithoutLogin() throws Exception {
        mockMvc.perform(get("/"))
                .andExpect(status().isOk());

        mockMvc.perform(get("/api/categories"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].name").exists());

        MvcResult res = mockMvc.perform(get("/api/products").param("search", "Aashirvaad"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].sku").value("PM-GRO-001"))
                .andExpect(jsonPath("$[0].location.floorName").value("Ground Floor"))
                .andReturn();

        JsonNode node = objectMapper.readTree(res.getResponse().getContentAsString());
        assertTrue(node.get(0).get("discountPercent").asDouble() > 0, "Seeded offer should apply to Aashirvaad Atta");
    }

    @Test
    @Order(2)
    void permanentAdminAndStaffAccountsLoginAndRbacEnforced() throws Exception {
        assertTrue(userRepository.existsByEmailIgnoreCase("admin@primemart"));
        assertTrue(userRepository.existsByEmailIgnoreCase("staff@primemart"));

        // Anonymous blocked from admin and staff APIs
        mockMvc.perform(get("/api/admin/dashboard")).andExpect(status().isUnauthorized());
        mockMvc.perform(get("/api/staff/dashboard")).andExpect(status().isUnauthorized());

        // Setup status is false since Admin already exists
        mockMvc.perform(get("/api/auth/setup-status"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.adminSetupRequired").value(false));

        // Admin login using exact login ID admin@primemart / Admin@123
        MockHttpSession adminSession = login("admin@primemart", "Admin@123");
        mockMvc.perform(get("/api/admin/dashboard").session(adminSession))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalProducts").value(28))
                .andExpect(jsonPath("$.totalStaff").value(1));

        // Staff login using exact login ID staff@primemart / Staff@123
        MockHttpSession staffSession = login("staff@primemart", "Staff@123");
        mockMvc.perform(get("/api/staff/dashboard").session(staffSession)).andExpect(status().isOk());
        mockMvc.perform(get("/api/admin/dashboard").session(staffSession)).andExpect(status().isForbidden());
    }

    @Test
    @Order(3)
    void customerPurchaseUpdatesBothDashboardsRevenueAndInventory() throws Exception {
        MockHttpSession adminSession = login("admin@primemart", "Admin@123");
        MockHttpSession staffSession = login("staff@primemart", "Staff@123");

        BigDecimal initialRevenue = new BigDecimal(
                objectMapper.readTree(mockMvc.perform(get("/api/admin/dashboard").session(adminSession))
                        .andExpect(status().isOk()).andReturn().getResponse().getContentAsString())
                        .get("totalRevenue").asText());

        // Customer self-registers with valid email
        String regJson = """
            {
              "fullName": "Test Shopper",
              "email": "shopper@primemart.local",
              "password": "MyCustomerPassword!1",
              "phone": "+91-9900112233",
              "address": "12 Test Lane",
              "city": "Bengaluru",
              "pincode": "560001"
            }
            """;
        MvcResult regResult = mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(regJson))
                .andExpect(status().isCreated())
                .andReturn();
        MockHttpSession session = (MockHttpSession) regResult.getRequest().getSession(false);
        assertNotNull(session);

        // Customer blocked from admin and staff APIs
        mockMvc.perform(get("/api/admin/dashboard").session(session)).andExpect(status().isForbidden());
        mockMvc.perform(get("/api/staff/dashboard").session(session)).andExpect(status().isForbidden());

        Product salt = productRepository.findBySkuIgnoreCase("PM-GRO-003").orElseThrow();
        int initialStock = salt.getCurrentStock();

        // Add 2 units to cart & set budget
        mockMvc.perform(post("/api/cart/items").session(session).with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"productId\":" + salt.getId() + ",\"quantity\":2}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalItems").value(2));

        mockMvc.perform(put("/api/cart/budget").session(session).with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"budgetAmount\":100.00}"))
                .andExpect(status().isOk());

        // 1) Failed payment must NOT deduct stock
        Long failOrderId = createOrder(session, "UPI");
        mockMvc.perform(post("/api/checkout/pay").session(session).with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"saleId\":" + failOrderId + ",\"paymentMethod\":\"UPI\",\"simulateSuccess\":false,\"idempotencyKey\":\"fail-key-1\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.paymentStatus").value("FAILED"));

        assertEquals(initialStock, productRepository.findById(salt.getId()).orElseThrow().getCurrentStock());

        // 2) Successful payment deducts stock EXACTLY ONCE
        Long okOrderId = createOrder(session, "CARD");
        String payOkBody = "{\"saleId\":" + okOrderId + ",\"paymentMethod\":\"CARD\",\"simulateSuccess\":true,\"idempotencyKey\":\"ok-key-1\"}";
        MvcResult okRes = mockMvc.perform(post("/api/checkout/pay").session(session).with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(payOkBody))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.paymentStatus").value("SUCCESS"))
                .andExpect(jsonPath("$.orderStatus").value("CONFIRMED"))
                .andReturn();

        JsonNode saleNode = objectMapper.readTree(okRes.getResponse().getContentAsString());
        String invoiceNumber = saleNode.get("invoiceNumber").asText();
        BigDecimal paidAmount = new BigDecimal(saleNode.get("totalAmount").asText());

        assertEquals(initialStock - 2, productRepository.findById(salt.getId()).orElseThrow().getCurrentStock());

        // 3) Duplicate payment confirmation must NOT deduct stock a second time
        mockMvc.perform(post("/api/checkout/pay").session(session).with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(payOkBody))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.paymentStatus").value("SUCCESS"));

        assertEquals(initialStock - 2, productRepository.findById(salt.getId()).orElseThrow().getCurrentStock());
        assertTrue(inventoryTransactionRepository.existsByReferenceTypeAndReferenceIdAndTransactionType("SALE", okOrderId, "SALE"));

        // 4) Same invoice appears in BOTH Admin and Staff Sales History
        String adminSales = mockMvc.perform(get("/api/admin/sales").session(adminSession))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
        String staffSales = mockMvc.perform(get("/api/staff/sales").session(staffSession))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
        assertTrue(adminSales.contains(invoiceNumber), "Invoice must appear in Admin Sales History");
        assertTrue(staffSales.contains(invoiceNumber), "Invoice must appear in Staff Sales History");

        // 5) Admin revenue updated accurately
        BigDecimal updatedRevenue = new BigDecimal(
                objectMapper.readTree(mockMvc.perform(get("/api/admin/dashboard").session(adminSession))
                        .andExpect(status().isOk()).andReturn().getResponse().getContentAsString())
                        .get("totalRevenue").asText());
        assertEquals(0, initialRevenue.add(paidAmount).compareTo(updatedRevenue));

        mockMvc.perform(post("/api/auth/logout").session(session)).andExpect(status().isOk());
    }

    private MockHttpSession login(String loginId, String password) throws Exception {
        MvcResult result = mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"" + loginId + "\",\"password\":\"" + password + "\"}"))
                .andExpect(status().isOk())
                .andReturn();
        return (MockHttpSession) result.getRequest().getSession(false);
    }

    private Long createOrder(MockHttpSession session, String method) throws Exception {
        MvcResult result = mockMvc.perform(post("/api/checkout/orders").session(session).with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"paymentMethod\":\"" + method + "\",\"shippingAddress\":\"12 Test Lane\"}"))
                .andExpect(status().isCreated())
                .andReturn();
        return objectMapper.readTree(result.getResponse().getContentAsString()).get("id").asLong();
    }
}
