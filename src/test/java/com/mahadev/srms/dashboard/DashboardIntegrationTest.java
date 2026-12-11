package com.mahadev.srms.dashboard;

import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.hasSize;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** The test database is shared with other test classes, so figures are checked as changes, not absolute values. */
@SpringBootTest
class DashboardIntegrationTest {

    private static final AtomicInteger SEQ = new AtomicInteger(500);

    @Autowired
    WebApplicationContext context;

    MockMvc mvc;

    @BeforeEach
    void setUp() {
        mvc = MockMvcBuilders.webAppContextSetup(context)
                .apply(springSecurity())
                .defaultRequest(get("/").with(user("admin").roles("ADMIN")).with(csrf()))
                .build();
    }

    @Test
    void countsSalesAttentionItemsAndActivity() throws Exception {
        LocalDate today = LocalDate.now(ZoneId.of("Asia/Kolkata"));
        String before = dashboard("THIS_MONTH");

        long customerId = createCustomer("Dashboard Buyer");
        long modelId = modelId();
        // Sold today and invoiced; insurance runs out in 10 days and battery warranty in 20.
        long invoiced = id(postJson("/api/customers/" + customerId + "/vehicles", """
                {"vehicleModelId":%d,"category":"RTO","chassisNumber":"DSH0000001","motorNumber":"DSHM000001",
                 "purchaseDate":"%s","insuranceValidUntil":"%s","batteryWarrantyUntil":"%s"}"""
                .formatted(modelId, today, today.plusDays(10), today.plusDays(20)))
                .andExpect(status().isCreated()).andReturn().getResponse().getContentAsString());
        postJson("/api/customers/" + customerId + "/vehicles/" + invoiced + "/invoices", """
                {"invoiceDate":"%s","exShowroomPrice":100000,"onRoadPrice":108000,"paymentMode":"CASH"}""".formatted(today))
                .andExpect(status().isCreated());
        // Sold today but not invoiced yet; insurance far in the future.
        postJson("/api/customers/" + customerId + "/vehicles", """
                {"vehicleModelId":%d,"category":"RTO","chassisNumber":"DSH0000002","motorNumber":"DSHM000002",
                 "purchaseDate":"%s","insuranceValidUntil":"%s"}""".formatted(modelId, today, today.plusYears(1)))
                .andExpect(status().isCreated());

        String after = dashboard("THIS_MONTH");
        assertThat(delta(before, after, "$.kpis.vehiclesSold")).isEqualTo(1);
        assertThat(new BigDecimal(JsonPath.read(after, "$.kpis.salesValue").toString())
                .subtract(new BigDecimal(JsonPath.read(before, "$.kpis.salesValue").toString())))
                .isEqualByComparingTo("108000");
        assertThat(delta(before, after, "$.kpis.newCustomers")).isEqualTo(1);
        assertThat(delta(before, after, "$.kpis.vehiclesOnRoad")).isEqualTo(2);
        assertThat(delta(before, after, "$.attention.insuranceExpiring.count")).isEqualTo(1);
        assertThat(delta(before, after, "$.attention.warrantyEnding.count")).isEqualTo(1);
        assertThat(delta(before, after, "$.attention.notInvoiced.count")).isEqualTo(1);
        assertThat(delta(before, after, "$.attention.missingKyc.count")).isEqualTo(1);

        List<String> insured = JsonPath.read(after, "$.attention.insuranceExpiring.items[?(@.customerId == " + customerId + ")].vehicle");
        assertThat(insured).containsExactly("Ampere Nexus IoT · DSH0000001");
        List<String> warranty = JsonPath.read(after, "$.attention.warrantyEnding.items[?(@.customerId == " + customerId + ")].detail");
        assertThat(warranty).containsExactly("Battery warranty");
        List<String> kyc = JsonPath.read(after, "$.attention.missingKyc.items[?(@.customerId == " + customerId + ")].detail");
        assertThat(kyc).containsExactly("Aadhaar and PAN missing");

        // Newest activity first: the second scooter was the last thing added.
        mvc.perform(get("/api/dashboard"))
                .andExpect(jsonPath("$.range").value("THIS_MONTH"))
                .andExpect(jsonPath("$.period.from").value(today.withDayOfMonth(1).toString()))
                .andExpect(jsonPath("$.monthlySales", hasSize(12)))
                .andExpect(jsonPath("$.recentActivity[0].customerId").value(customerId))
                .andExpect(jsonPath("$.recentActivity[0].activityType").value("VEHICLE_ADDED"));

        // Aadhaar and PAN photos take the customer off the KYC list.
        byte[] png = {(byte) 0x89, 'P', 'N', 'G', 1, 2, 3};
        for (String type : List.of("AADHAAR_FRONT", "PAN_FRONT")) {
            mvc.perform(multipart("/api/customers/" + customerId + "/documents")
                            .file(new MockMultipartFile("file", "kyc.png", "image/png", png))
                            .param("documentType", type))
                    .andExpect(status().isCreated());
        }
        assertThat(delta(after, dashboard("THIS_MONTH"), "$.attention.missingKyc.count")).isEqualTo(-1);
    }

    @Test
    void rejectsAnUnknownRange() throws Exception {
        mvc.perform(get("/api/dashboard").param("range", "FOREVER")).andExpect(status().isBadRequest());
    }

    private String dashboard(String range) throws Exception {
        return mvc.perform(get("/api/dashboard").param("range", range))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
    }

    private static long delta(String before, String after, String path) {
        return ((Number) JsonPath.read(after, path)).longValue() - ((Number) JsonPath.read(before, path)).longValue();
    }

    private long modelId() throws Exception {
        String json = mvc.perform(get("/api/vehicle-models")).andReturn().getResponse().getContentAsString();
        List<Number> ids = JsonPath.read(json, "$[?(@.name == 'Ampere Nexus IoT')].id");
        return ids.getFirst().longValue();
    }

    private long createCustomer(String name) throws Exception {
        return id(postJson("/api/customers", """
                {"fullName":"%s","primaryMobile":"%s"}""".formatted(name, "97654%05d".formatted(SEQ.incrementAndGet())))
                .andExpect(status().isCreated()).andReturn().getResponse().getContentAsString());
    }

    private ResultActions postJson(String url, String body) throws Exception {
        return mvc.perform(post(url).contentType(MediaType.APPLICATION_JSON).content(body));
    }

    private static long id(String json) {
        return ((Number) JsonPath.read(json, "$.id")).longValue();
    }
}
