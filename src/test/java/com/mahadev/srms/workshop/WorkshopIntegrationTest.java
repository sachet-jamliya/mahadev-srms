package com.mahadev.srms.workshop;

import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.openpdf.text.pdf.PdfReader;
import org.openpdf.text.pdf.parser.PdfTextExtractor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;

import java.time.LocalDate;
import java.time.ZoneId;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.matchesPattern;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** Job cards: free services, statuses, walk-in scooters bought outside, and the job card PDF. */
@SpringBootTest
class WorkshopIntegrationTest {

    private static final LocalDate TODAY = LocalDate.now(ZoneId.of("Asia/Kolkata"));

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
    void freeServicesOfAScooterSoldByMahadevEv() throws Exception {
        long customerId = id(postJson("/api/customers", """
                {"fullName":"Workshop Buyer","primaryMobile":"9765510001"}""").andExpect(status().isCreated()));
        // Bought two months ago: free service 1 (1 month) is due, 2 (3 months) and 3 (6 months) are upcoming.
        long vehicleId = id(postJson("/api/customers/" + customerId + "/vehicles", """
                {"vehicleModelId":%d,"category":"RTO","chassisNumber":"WKS0000001","motorNumber":"WKSM000001",
                 "purchaseDate":"%s","batteryWarrantyUntil":"%s"}""".formatted(modelId(), TODAY.minusMonths(2), TODAY.plusYears(2)))
                .andExpect(status().isCreated()).andExpect(jsonPath("$.soldBy").value("MAHADEV_EV")));
        String base = "/api/customers/" + customerId + "/vehicles/" + vehicleId;

        mvc.perform(get(base + "/service-status"))
                .andExpect(jsonPath("$.soldBy").value("MAHADEV_EV"))
                .andExpect(jsonPath("$.freeServices.length()").value(3))
                .andExpect(jsonPath("$.freeServices[0].status").value("DUE"))
                .andExpect(jsonPath("$.freeServices[1].status").value("UPCOMING"))
                .andExpect(jsonPath("$.nextFreeService").value(1))
                .andExpect(jsonPath("$.freeServiceLabourCharge").value(450.0))
                .andExpect(jsonPath("$.batteryWarranty.valid").value(true))
                .andExpect(jsonPath("$.vehicleWarranty.valid").value(false));

        // Free service: the next unused number is taken and a blank labour charge starts at the usual 450.
        long job1 = id(postJson(base + "/service-jobs", """
                {"type":"FREE_SERVICE","dateIn":"%s","odometerKm":650,"complaints":"First service"}"""
                .formatted(TODAY))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.jobNumber").value(matchesPattern("SRV/\\d{4}-\\d{2}/\\d{4}")))
                .andExpect(jsonPath("$.freeServiceNumber").value(1))
                .andExpect(jsonPath("$.labourCharge").value(450.0))
                .andExpect(jsonPath("$.status").value("OPEN")));

        // Only one job at a time for a scooter.
        postJson(base + "/service-jobs", """
                {"type":"REPAIR","dateIn":"%s","complaints":"Brake noise"}""".formatted(TODAY))
                .andExpect(status().isUnprocessableContent());

        // Work notes, then OPEN -> READY -> DELIVERED; nothing after delivery.
        // Labour can be changed on a free service too. Parts: 2 × 120 brake shoes + a warranty controller at 0
        // -> total 500 + 240 = 740. No GST.
        putJson("/api/service-jobs/" + job1, """
                {"odometerKm":652,"complaints":"First service","workDone":"Checked brakes, updated firmware","mechanicName":"Ravi",
                 "labourCharge":500,"parts":[{"name":"Brake shoe","partNumber":"BS-01","quantity":2,"unitPrice":120},
                          {"name":"Controller","quantity":1,"unitPrice":3500,"underWarranty":true}]}""")
                .andExpect(status().isOk()).andExpect(jsonPath("$.workDone").value("Checked brakes, updated firmware"))
                .andExpect(jsonPath("$.labourCharge").value(500.0))
                .andExpect(jsonPath("$.parts.length()").value(2))
                .andExpect(jsonPath("$.parts[0].amount").value(240.0))
                .andExpect(jsonPath("$.parts[1].amount").value(0.0))
                .andExpect(jsonPath("$.partsTotal").value(240.0))
                .andExpect(jsonPath("$.totalAmount").value(740.0));
        // Leaving parts out keeps them; a bad line is refused.
        putJson("/api/service-jobs/" + job1, """
                {"odometerKm":652,"complaints":"First service","workDone":"Checked brakes, updated firmware","mechanicName":"Ravi",
                 "labourCharge":500}""")
                .andExpect(status().isOk()).andExpect(jsonPath("$.parts.length()").value(2));
        putJson("/api/service-jobs/" + job1, """
                {"complaints":"First service","parts":[{"name":"","quantity":0,"unitPrice":-1}]}""")
                .andExpect(status().isBadRequest());
        moveTo(job1, "DELIVERED").andExpect(status().isUnprocessableContent());
        moveTo(job1, "READY").andExpect(status().isOk()).andExpect(jsonPath("$.readyAt").isNotEmpty());
        moveTo(job1, "DELIVERED").andExpect(status().isOk()).andExpect(jsonPath("$.nextStatuses.length()").value(0));
        moveTo(job1, "OPEN").andExpect(status().isUnprocessableContent());
        putJson("/api/service-jobs/" + job1, """
                {"complaints":"Changed later"}""").andExpect(status().isUnprocessableContent());

        // Free service 1 is used; asking for it again is refused, the next one is 2.
        postJson(base + "/service-jobs", """
                {"type":"FREE_SERVICE","freeServiceNumber":1,"dateIn":"%s","complaints":"Again"}""".formatted(TODAY))
                .andExpect(status().isUnprocessableContent());
        long job2 = id(postJson(base + "/service-jobs", """
                {"type":"FREE_SERVICE","dateIn":"%s","complaints":"Second service"}""".formatted(TODAY))
                .andExpect(status().isCreated()).andExpect(jsonPath("$.freeServiceNumber").value(2)));

        // Cancelling needs a reason, and gives the free service back.
        postJson("/api/service-jobs/" + job2 + "/status", """
                {"status":"CANCELLED"}""").andExpect(status().isUnprocessableContent());
        postJson("/api/service-jobs/" + job2 + "/status", """
                {"status":"CANCELLED","reason":"Customer came too early"}""")
                .andExpect(status().isOk()).andExpect(jsonPath("$.cancelReason").value("Customer came too early"))
                .andExpect(jsonPath("$.billPdfUrl").isEmpty());
        mvc.perform(get("/api/service-jobs/" + job2 + "/bill")).andExpect(status().isUnprocessableContent());
        mvc.perform(get(base + "/service-status"))
                .andExpect(jsonPath("$.freeServices[0].status").value("USED"))
                .andExpect(jsonPath("$.freeServices[0].job.id").value(job1))
                .andExpect(jsonPath("$.nextFreeService").value(2))
                .andExpect(jsonPath("$.activeJob").isEmpty());
        mvc.perform(get(base + "/service-jobs")).andExpect(jsonPath("$.length()").value(2));

        // Job card: scooter and complaints, no prices.
        byte[] card = mvc.perform(get("/api/service-jobs/" + job1 + "/pdf")).andExpect(status().isOk())
                .andReturn().getResponse().getContentAsByteArray();
        String cardText = new PdfTextExtractor(new PdfReader(card)).getTextFromPage(1);
        assertThat(cardText).contains("SERVICE JOB CARD", "FREE SERVICE 1", "WKS0000001", "Workshop Buyer", "First service",
                "given on the service bill");
        assertThat(cardText).doesNotContain("500.00", "Brake shoe", "Checked brakes", "Total");

        // Service bill: work done, labour, parts and total.
        byte[] pdf = mvc.perform(get("/api/service-jobs/" + job1 + "/bill")).andExpect(status().isOk())
                .andReturn().getResponse().getContentAsByteArray();
        String text = new PdfTextExtractor(new PdfReader(pdf)).getTextFromPage(1);
        assertThat(text).contains("SERVICE BILL", "Bill date", "Brake shoe (BS-01)", "Controller", "Warranty", "240.00",
                "Total paid", "740.00", "FREE SERVICE 1", "WKS0000001", "Workshop Buyer", "652 km",
                "Labour charge (free service 1)", "500.00", "Checked brakes, updated firmware", "Ravi");

        // A scooter with service history cannot be removed.
        mvc.perform(delete(base)).andExpect(status().isUnprocessableContent());

        // The dashboard counts the delivered job's labour + parts (500 + 240) in this month's service revenue.
        mvc.perform(get("/api/dashboard"))
                .andExpect(jsonPath("$.service.revenue").value(org.hamcrest.Matchers.greaterThanOrEqualTo(740.0)))
                .andExpect(jsonPath("$.service.delivered").value(org.hamcrest.Matchers.greaterThanOrEqualTo(1)));

        // Board search and counts.
        mvc.perform(get("/api/service-jobs").param("q", "wks0000001"))
                .andExpect(jsonPath("$.content.length()").value(2));
        mvc.perform(get("/api/service-jobs/counts")).andExpect(jsonPath("$.DELIVERED").isNumber());
    }

    @Test
    void walkInScooterBoughtOutside() throws Exception {
        String dashboardBefore = mvc.perform(get("/api/dashboard")).andReturn().getResponse().getContentAsString();

        String job = postJson("/api/service-jobs/quick-open", """
                {"customer":{"fullName":"Walk-in Rider","primaryMobile":"9765510002"},
                 "vehicle":{"vehicleModelId":%d,"category":"RTO","chassisNumber":"WKS0000002","motorNumber":"WKSM000002",
                            "registrationNumber":"MP09ZZ1234","purchaseDate":"%s","soldBy":"OUTSIDE"},
                 "job":{"type":"REPAIR","dateIn":"%s","complaints":"Charger not working","labourCharge":300}}"""
                .formatted(modelId(), TODAY.minusYears(1), TODAY))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.vehicle.soldBy").value("OUTSIDE"))
                .andExpect(jsonPath("$.customer.fullName").value("Walk-in Rider"))
                .andExpect(jsonPath("$.labourCharge").value(300.0))
                .andReturn().getResponse().getContentAsString();
        long customerId = ((Number) JsonPath.read(job, "$.customer.id")).longValue();
        long vehicleId = ((Number) JsonPath.read(job, "$.vehicle.id")).longValue();
        String base = "/api/customers/" + customerId + "/vehicles/" + vehicleId;

        // No free services and no purchase bill for a scooter bought outside.
        mvc.perform(get(base + "/service-status"))
                .andExpect(jsonPath("$.freeServices.length()").value(0))
                .andExpect(jsonPath("$.nextFreeService").isEmpty())
                .andExpect(jsonPath("$.activeJob.id").value(((Number) JsonPath.read(job, "$.id")).longValue()));
        moveTo(((Number) JsonPath.read(job, "$.id")).longValue(), "DELIVERED").andExpect(status().isUnprocessableContent());
        postJson(base + "/invoices", """
                {"invoiceDate":"%s","exShowroomPrice":100000,"onRoadPrice":108000}""".formatted(TODAY))
                .andExpect(status().isUnprocessableContent());

        // It does not count as a scooter sold by the showroom.
        String dashboardAfter = mvc.perform(get("/api/dashboard")).andReturn().getResponse().getContentAsString();
        // The dashboard's service section counts the walk-in job as open in the workshop.
        assertThat(((Number) JsonPath.read(dashboardAfter, "$.service.open")).longValue())
                .isGreaterThan(((Number) JsonPath.read(dashboardBefore, "$.service.open")).longValue());
        assertThat(((Number) JsonPath.read(dashboardAfter, "$.kpis.vehiclesOnRoad")).longValue())
                .isEqualTo(((Number) JsonPath.read(dashboardBefore, "$.kpis.vehiclesOnRoad")).longValue());

        // A duplicate chassis rolls the whole quick-open back: no second customer is left behind.
        postJson("/api/service-jobs/quick-open", """
                {"customer":{"fullName":"Second Rider","primaryMobile":"9765510003"},
                 "vehicle":{"vehicleModelId":%d,"category":"RTO","chassisNumber":"WKS0000002","motorNumber":"WKSM000003",
                            "purchaseDate":"%s","soldBy":"OUTSIDE"},
                 "job":{"type":"PAID_SERVICE","dateIn":"%s","complaints":"Service"}}"""
                .formatted(modelId(), TODAY.minusYears(1), TODAY))
                .andExpect(status().isConflict());
        mvc.perform(get("/api/customers").param("q", "9765510003")).andExpect(jsonPath("$.content.length()").value(0));
    }

    private ResultActions moveTo(long jobId, String status) throws Exception {
        return postJson("/api/service-jobs/" + jobId + "/status", "{\"status\":\"" + status + "\"}");
    }

    private long modelId() throws Exception {
        String json = mvc.perform(get("/api/vehicle-models")).andReturn().getResponse().getContentAsString();
        List<Number> ids = JsonPath.read(json, "$[?(@.name == 'Ampere Nexus IoT')].id");
        return ids.getFirst().longValue();
    }

    private ResultActions postJson(String url, String body) throws Exception {
        return mvc.perform(post(url).contentType(MediaType.APPLICATION_JSON).content(body));
    }

    private ResultActions putJson(String url, String body) throws Exception {
        return mvc.perform(put(url).contentType(MediaType.APPLICATION_JSON).content(body));
    }

    private static long id(ResultActions result) throws Exception {
        return ((Number) JsonPath.read(result.andReturn().getResponse().getContentAsString(), "$.id")).longValue();
    }
}
