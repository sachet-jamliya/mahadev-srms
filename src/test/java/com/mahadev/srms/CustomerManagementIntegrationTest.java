package com.mahadev.srms;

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

import java.time.LocalDate;
import java.util.concurrent.atomic.AtomicInteger;

import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.startsWith;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
class CustomerManagementIntegrationTest {

    private static final AtomicInteger SEQ = new AtomicInteger(100);

    @Autowired
    WebApplicationContext context;

    MockMvc mvc;

    /** Every request runs as a logged-in admin with a valid CSRF token; login itself is covered by AuthIntegrationTest. */
    @BeforeEach
    void setUp() {
        mvc = MockMvcBuilders.webAppContextSetup(context)
                .apply(springSecurity())
                .defaultRequest(get("/").with(user("admin").roles("ADMIN")).with(csrf()))
                .build();
    }

    @Test
    void createsSearchesAndUpdatesCustomers() throws Exception {
        String mobile = nextMobile();
        String created = postJson("/api/customers", """
                {"fullName":"Rahul Sharma","primaryMobile":"%s","email":"Rahul@Gmail.com",
                 "relationType":"FATHER","relativeName":" Suresh Sharma ",
                 "address":{"line1":"12 MG Road","city":"Indore","state":"Madhya Pradesh","pinCode":"452001"}}
                """.formatted(mobile))
                .andExpect(status().isCreated())
                .andExpect(header().string("Location", startsWith("/api/customers/")))
                .andExpect(jsonPath("$.customerCode").value(startsWith("CUST-")))
                .andExpect(jsonPath("$.email").value("rahul@gmail.com"))
                .andExpect(jsonPath("$.relationType").value("FATHER"))
                .andExpect(jsonPath("$.relativeName").value("Suresh Sharma"))
                .andExpect(jsonPath("$.status").value("ACTIVE"))
                .andExpect(jsonPath("$.primaryAddress.city").value("Indore"))
                .andExpect(jsonPath("$.primaryAddress.primary").value(true))
                .andReturn().getResponse().getContentAsString();
        long id = id(created);

        // A father's/husband's name needs the relation.
        postJson("/api/customers", """
                {"fullName":"No Relation","primaryMobile":"%s","relativeName":"Someone"}""".formatted(nextMobile()))
                .andExpect(status().isUnprocessableContent());

        // Duplicate mobile is rejected.
        postJson("/api/customers", """
                {"fullName":"Someone Else","primaryMobile":"%s"}""".formatted(mobile))
                .andExpect(status().isConflict());

        // Validation errors list the bad fields.
        postJson("/api/customers", """
                {"fullName":"","primaryMobile":"12345","gstin":"bad"}""")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.fullName").exists())
                .andExpect(jsonPath("$.errors.primaryMobile").exists())
                .andExpect(jsonPath("$.errors.gstin").exists());

        mvc.perform(get("/api/customers").param("q", mobile))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements").value(1))
                .andExpect(jsonPath("$.content[0].primaryAddress.city").value("Indore"));
        mvc.perform(get("/api/customers/lookup").param("mobile", mobile))
                .andExpect(jsonPath("$.id").value(id));

        mvc.perform(put("/api/customers/" + id).contentType(MediaType.APPLICATION_JSON).content("""
                        {"fullName":"Rahul K Sharma","primaryMobile":"%s","customerType":"BUSINESS",
                         "businessName":"Sharma Traders","gstin":"23ABCDE1234F1Z5","customerSince":"%s"}
                        """.formatted(mobile, LocalDate.now())))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.fullName").value("Rahul K Sharma"))
                .andExpect(jsonPath("$.gstin").value("23ABCDE1234F1Z5"));

        // A second primary address replaces the first as primary.
        postJson("/api/customers/" + id + "/addresses", """
                {"addressType":"OFFICE","line1":"5 AB Road","city":"Bhopal","state":"Madhya Pradesh","pinCode":"462001","primary":true}
                """).andExpect(status().isCreated());
        mvc.perform(get("/api/customers/" + id + "/addresses"))
                .andExpect(jsonPath("$", hasSize(2)))
                .andExpect(jsonPath("$[0].city").value("Bhopal"))
                .andExpect(jsonPath("$[0].primary").value(true))
                .andExpect(jsonPath("$[1].primary").value(false));

        mvc.perform(patch("/api/customers/" + id + "/status").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"status\":\"INACTIVE\",\"reason\":\"Moved away\"}"))
                .andExpect(jsonPath("$.status").value("INACTIVE"));

        mvc.perform(get("/api/customers/999999")).andExpect(status().isNotFound());
    }

    @Test
    void managesAddressesNotesAndTimeline() throws Exception {
        long customerId = createCustomer("Priya Verma");
        String base = "/api/customers/" + customerId;

        // The first address becomes primary automatically.
        long home = id(postJson(base + "/addresses", """
                {"addressType":"HOME","line1":"12 MG Road","city":"Indore","state":"Madhya Pradesh","pinCode":"452001"}""")
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.primary").value(true))
                .andReturn().getResponse().getContentAsString());

        // A new primary address takes over from the old one.
        long office = id(postJson(base + "/addresses", """
                {"addressType":"OFFICE","line1":"5 AB Road","city":"Indore","state":"Madhya Pradesh","pinCode":"452010","primary":true}""")
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString());
        mvc.perform(get(base))
                .andExpect(jsonPath("$.primaryAddress.id").value(office));
        mvc.perform(get(base + "/addresses"))
                .andExpect(jsonPath("$", hasSize(2)));

        postJson(base + "/addresses", """
                {"line1":"x","city":"y","state":"z","pinCode":"012345"}""")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.pinCode").exists());

        mvc.perform(delete(base + "/addresses/" + home)).andExpect(status().isNoContent());

        long note = id(postJson(base + "/notes", """
                {"content":"Interested in a test ride"}""")
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString());
        mvc.perform(get(base + "/notes")).andExpect(jsonPath("$", hasSize(1)));
        mvc.perform(delete(base + "/notes/" + note)).andExpect(status().isNoContent());

        mvc.perform(get(base + "/timeline").param("size", "100"))
                .andExpect(jsonPath("$.content[0].activityType").value("NOTE_ADDED"))
                .andExpect(jsonPath("$.content[-1].activityType").value("CUSTOMER_REGISTERED"));
    }

    @Test
    void managesPurchasedScooters() throws Exception {
        long customerId = createCustomer("Scooter Owner");
        String base = "/api/customers/" + customerId + "/vehicles";
        String today = LocalDate.now().toString();
        long nexusIot = modelId("Ampere Nexus IoT");
        String scooter = """
                {"vehicleModelId":%d,"color":"Zanskar Aqua","category":"RTO","speedModes":["POWER","ECONOMY","CITY"],
                 "chassisNumber":"md9 nx-100001","motorNumber":"MTR100001","registrationNumber":"mp 09 ab 1234",
                 "batteryNumber":"BAT100001","batteryType":"LFP","batteryCapacityKwh":3.0,"batteryVoltage":51,
                 "motorPowerWatts":4000,"rangeKm":136,"topSpeedKmph":93,
                 "purchaseDate":"%s","exShowroomPrice":119900,"batteryWarrantyUntil":"2031-12-01"}""".formatted(nexusIot, today);

        // Identity numbers are stored upper-case without spaces or hyphens.
        long vehicleId = id(postJson(base, scooter)
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.chassisNumber").value("MD9NX100001"))
                .andExpect(jsonPath("$.registrationNumber").value("MP09AB1234"))
                .andExpect(jsonPath("$.owner.id").value(customerId))
                .andExpect(jsonPath("$.modelName").value("Ampere Nexus IoT"))
                .andExpect(jsonPath("$.speedModes[0]").value("ECONOMY"))
                .andExpect(jsonPath("$.speedModes", hasSize(3)))
                .andExpect(jsonPath("$.status").value("ACTIVE"))
                .andReturn().getResponse().getContentAsString());

        // The same chassis cannot be sold twice, even to someone else.
        long other = createCustomer("Someone Else");
        postJson("/api/customers/" + other + "/vehicles", scooter.replace("MTR100001", "MTR100002")
                .replace("mp 09 ab 1234", "MP09AB9999").replace("BAT100001", "BAT100002"))
                .andExpect(status().isConflict());

        // Required fields and formats are validated.
        postJson(base, """
                {"chassisNumber":"x","registrationNumber":"12345"}""")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.vehicleModelId").exists())
                .andExpect(jsonPath("$.errors.category").exists())
                .andExpect(jsonPath("$.errors.chassisNumber").exists())
                .andExpect(jsonPath("$.errors.registrationNumber").exists())
                .andExpect(jsonPath("$.errors.purchaseDate").exists());

        // Delivery before purchase is a business-rule error.
        mvc.perform(put(base + "/" + vehicleId).contentType(MediaType.APPLICATION_JSON)
                        .content(scooter.replace("\"purchaseDate\"", "\"deliveryDate\":\"2020-01-01\",\"purchaseDate\"")))
                .andExpect(status().isUnprocessableContent());

        // A Non-RTO scooter cannot have a registration number.
        mvc.perform(put(base + "/" + vehicleId).contentType(MediaType.APPLICATION_JSON)
                        .content(scooter.replace("\"RTO\"", "\"NON_RTO\"")))
                .andExpect(status().isUnprocessableContent());

        mvc.perform(put(base + "/" + vehicleId).contentType(MediaType.APPLICATION_JSON)
                        .content(scooter.replace("Zanskar Aqua", "Red")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.color").value("Red"));

        mvc.perform(get(base)).andExpect(jsonPath("$", hasSize(1)));
        mvc.perform(get("/api/customers/" + other + "/vehicles/" + vehicleId)).andExpect(status().isNotFound());

        // Global lookup by registration (any spacing) or owner name.
        mvc.perform(get("/api/vehicles").param("q", "MP09 AB"))
                .andExpect(jsonPath("$.totalElements").value(1))
                .andExpect(jsonPath("$.content[0].owner.fullName").value("Scooter Owner"));
        mvc.perform(get("/api/vehicles").param("q", "scooter owner"))
                .andExpect(jsonPath("$.totalElements").value(1));
        mvc.perform(get("/api/vehicles").param("q", "nexus iot"))
                .andExpect(jsonPath("$.content[?(@.id == %d)]".formatted(vehicleId), hasSize(1)));
        mvc.perform(get("/api/vehicles").param("q", "magnus"))
                .andExpect(jsonPath("$.content[?(@.id == %d)]".formatted(vehicleId), hasSize(0)));
        mvc.perform(get("/api/vehicle-models/" + nexusIot))
                .andExpect(jsonPath("$.scootersSold").value(org.hamcrest.Matchers.greaterThanOrEqualTo(1)));

        mvc.perform(get("/api/customers/" + customerId + "/timeline"))
                .andExpect(jsonPath("$.content[0].activityType").value("VEHICLE_UPDATED"));

        mvc.perform(delete(base + "/" + vehicleId)).andExpect(status().isNoContent());
        mvc.perform(get(base)).andExpect(jsonPath("$", hasSize(0)));
    }

    @Test
    void onboardsVehicleModels() throws Exception {
        // The six starting models are onboarded on first run.
        mvc.perform(get("/api/vehicle-models"))
                .andExpect(jsonPath("$[?(@.name == 'Reo')].category").value("NON_RTO"))
                .andExpect(jsonPath("$[?(@.name == 'Ampere Nexus IoT')].colours[0]").value("Zanskar Aqua"));

        String body = """
                {"name":"  Test   Model X ","category":"RTO","colours":["Red"," red ","Blue",""],
                 "speedModes":["POWER","ECONOMY"],"batteryType":"LFP","batteryCapacityKwh":3.0,"rangeKm":120,
                 "exShowroomPrice":99000,"vehicleWarrantyMonths":36,"batteryWarrantyMonths":60}""";
        long id = id(postJson("/api/vehicle-models", body)
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.name").value("Test Model X"))
                .andExpect(jsonPath("$.colours", hasSize(2)))
                .andExpect(jsonPath("$.speedModes[0]").value("ECONOMY"))
                .andExpect(jsonPath("$.active").value(true))
                .andReturn().getResponse().getContentAsString());

        postJson("/api/vehicle-models", body.replace("Test   Model X", "test model x"))
                .andExpect(status().isConflict());
        postJson("/api/vehicle-models", "{}")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.name").exists())
                .andExpect(jsonPath("$.errors.category").exists());

        // A scooter sold earlier keeps its model name when the model is renamed.
        long customerId = createCustomer("Model Buyer");
        String scooter = """
                {"vehicleModelId":%d,"category":"RTO","chassisNumber":"TMX000001","motorNumber":"TMXM000001",
                 "purchaseDate":"%s"}""".formatted(id, LocalDate.now());
        long vehicleId = id(postJson("/api/customers/" + customerId + "/vehicles", scooter)
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.modelName").value("Test Model X"))
                .andReturn().getResponse().getContentAsString());
        mvc.perform(put("/api/vehicle-models/" + id).contentType(MediaType.APPLICATION_JSON)
                        .content(body.replace("Test   Model X", "Test Model X2")))
                .andExpect(status().isOk());
        mvc.perform(get("/api/customers/" + customerId + "/vehicles/" + vehicleId))
                .andExpect(jsonPath("$.modelName").value("Test Model X"));

        // Inactive models are hidden from new sales but existing scooters can still be edited.
        mvc.perform(patch("/api/vehicle-models/" + id + "/status").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"active\":false}"))
                .andExpect(jsonPath("$.active").value(false));
        mvc.perform(get("/api/vehicle-models").param("activeOnly", "true"))
                .andExpect(jsonPath("$[?(@.name == 'Test Model X2')]", hasSize(0)));
        postJson("/api/customers/" + customerId + "/vehicles", scooter.replace("TMX000001", "TMX000002")
                .replace("TMXM000001", "TMXM000002"))
                .andExpect(status().isUnprocessableContent());
        mvc.perform(put("/api/customers/" + customerId + "/vehicles/" + vehicleId).contentType(MediaType.APPLICATION_JSON)
                        .content(scooter.replace("\"RTO\",", "\"RTO\",\"color\":\"Blue\",")))
                .andExpect(status().isOk());
    }

    private long modelId(String name) throws Exception {
        String json = mvc.perform(get("/api/vehicle-models")).andReturn().getResponse().getContentAsString();
        java.util.List<Number> ids = JsonPath.read(json, "$[?(@.name == '" + name + "')].id");
        return ids.getFirst().longValue();
    }

    @Test
    void issuesDownloadsAndCancelsInvoices() throws Exception {
        long customerId = createCustomer("Invoice Buyer");
        postJson("/api/customers/" + customerId + "/addresses", """
                {"line1":"12 MG Road","city":"Indore","state":"Madhya Pradesh","pinCode":"452001"}""")
                .andExpect(status().isCreated());
        long vehicleId = id(postJson("/api/customers/" + customerId + "/vehicles", """
                {"vehicleModelId":%d,"category":"RTO","color":"Lunar White","chassisNumber":"INV0000001",
                 "motorNumber":"INVM000001","batteryType":"LFP","batteryCapacityKwh":3,"purchaseDate":"%s",
                 "insuranceProvider":"Acko","insurancePolicyNumber":"AVO/2369/20255805"}"""
                .formatted(modelId("Ampere Nexus IoT"), LocalDate.now()))
                .andExpect(status().isCreated()).andReturn().getResponse().getContentAsString());
        String base = "/api/customers/" + customerId + "/vehicles/" + vehicleId + "/invoices";
        String body = """
                {"invoiceDate":"%s","exShowroomPrice":119900,"onRoadPrice":125500,"paymentMode":"UPI"}"""
                .formatted(LocalDate.now());

        // Both prices are required; nothing is issued (or numbered) without them.
        postJson(base, body.replace(",\"onRoadPrice\":125500", ""))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.onRoadPrice").exists());

        String issued = postJson(base, body)
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.invoiceNumber").value(startsWith("MEV/")))
                .andExpect(jsonPath("$.status").value("ISSUED"))
                .andExpect(jsonPath("$.taxableValue").value(114190.48))
                .andExpect(jsonPath("$.cgstAmount").value(2854.76))
                .andExpect(jsonPath("$.sgstAmount").value(2854.76))
                .andExpect(jsonPath("$.grandTotal").value(125500.00))
                .andExpect(jsonPath("$.onRoadPrice").value(125500.00))
                .andExpect(jsonPath("$.registrationCharges").value(0))
                .andExpect(jsonPath("$.rtoPdfUrl").value(org.hamcrest.Matchers.endsWith("/pdf?copy=RTO")))
                .andExpect(jsonPath("$.customerPdfUrl").value(org.hamcrest.Matchers.endsWith("/pdf?copy=CUSTOMER")))
                .andExpect(jsonPath("$.customerName").value("Invoice Buyer"))
                .andExpect(jsonPath("$.billingAddress").value(startsWith("12 MG Road, Indore")))
                .andExpect(jsonPath("$.chassisNumber").value("INV0000001"))
                .andExpect(jsonPath("$.batteryDescription").value("LFP, 3 kWh"))
                .andReturn().getResponse().getContentAsString();
        long invoiceId = id(issued);
        String number = JsonPath.read(issued, "$.invoiceNumber");

        // One issued invoice per scooter.
        postJson(base, body).andExpect(status().isConflict());

        // Each copy downloads with the invoice number and the copy in its file name; the customer copy is the default.
        for (String[] copy : new String[][]{{"RTO", "-RTO.pdf"}, {"CUSTOMER", "-Customer.pdf"}, {null, "-Customer.pdf"}}) {
            var request = get("/api/invoices/" + invoiceId + "/pdf");
            if (copy[0] != null) {
                request.param("copy", copy[0]);
            }
            byte[] pdf = mvc.perform(request)
                    .andExpect(status().isOk())
                    .andExpect(content().contentType("application/pdf"))
                    .andExpect(header().string("Content-Disposition", startsWith("attachment")))
                    .andExpect(header().string("Content-Disposition",
                            org.hamcrest.Matchers.containsString(number.replace('/', '-') + copy[1])))
                    .andReturn().getResponse().getContentAsByteArray();
            org.junit.jupiter.api.Assertions.assertEquals("%PDF", new String(pdf, 0, 4));
        }
        mvc.perform(get("/api/invoices/" + invoiceId + "/pdf").param("copy", "OFFICE")).andExpect(status().isBadRequest());

        // Editing the customer later doesn't change the issued invoice.
        mvc.perform(put("/api/customers/" + customerId).contentType(MediaType.APPLICATION_JSON).content("""
                        {"fullName":"Renamed Buyer","primaryMobile":"%s","customerType":"INDIVIDUAL","customerSince":"%s"}"""
                        .formatted(JsonPath.read(mvc.perform(get("/api/customers/" + customerId)).andReturn().getResponse()
                                .getContentAsString(), "$.primaryMobile"), LocalDate.now())))
                .andExpect(status().isOk());
        mvc.perform(get("/api/invoices/" + invoiceId)).andExpect(jsonPath("$.customerName").value("Invoice Buyer"));

        mvc.perform(get("/api/invoices").param("q", "INV00000"))
                .andExpect(jsonPath("$.content[0].id").value(invoiceId));
        mvc.perform(get("/api/invoices/by-customers").param("customerIds", customerId + ",999999"))
                .andExpect(jsonPath("$['" + customerId + "'][0].invoiceNumber").value(number))
                .andExpect(jsonPath("$['" + customerId + "'][0].rtoPdfUrl").value(org.hamcrest.Matchers.endsWith("copy=RTO")))
                .andExpect(jsonPath("$['" + customerId + "'][0].customerPdfUrl").value(org.hamcrest.Matchers.endsWith("copy=CUSTOMER")))
                .andExpect(jsonPath("$['999999']").doesNotExist());
        mvc.perform(get("/api/customers/" + customerId + "/timeline"))
                .andExpect(jsonPath("$.content[1].activityType").value("INVOICE_GENERATED"));

        // Cancelling frees the scooter for a new invoice with the next number.
        postJson("/api/invoices/" + invoiceId + "/cancel", "{}").andExpect(status().isBadRequest());
        postJson("/api/invoices/" + invoiceId + "/cancel", """
                {"reason":"Wrong insurance amount"}""")
                .andExpect(jsonPath("$.status").value("CANCELLED"));
        postJson("/api/invoices/" + invoiceId + "/cancel", """
                {"reason":"again"}""").andExpect(status().isUnprocessableContent());
        mvc.perform(get("/api/invoices/" + invoiceId + "/pdf").param("copy", "RTO")).andExpect(status().isOk());
        mvc.perform(get("/api/invoices/by-customers").param("customerIds", String.valueOf(customerId)))
                .andExpect(jsonPath("$['" + customerId + "']").doesNotExist());
        int sequence = Integer.parseInt(number.substring(number.lastIndexOf('/') + 1));
        postJson(base, body.replace("125500", "125000"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.invoiceNumber").value(number.substring(0, number.lastIndexOf('/') + 1)
                        + "%04d".formatted(sequence + 1)))
                .andExpect(jsonPath("$.grandTotal").value(125000.00));
        mvc.perform(get(base)).andExpect(jsonPath("$", hasSize(2)));
    }

    @Test
    void attachesInsuranceCopyPdfToScooter() throws Exception {
        long customerId = createCustomer("Insured Owner");
        long vehicleId = id(postJson("/api/customers/" + customerId + "/vehicles", """
                {"vehicleModelId":%d,"category":"RTO","chassisNumber":"INS0000001","motorNumber":"INSM000001",
                 "insuranceProvider":"HDFC Ergo","insurancePolicyNumber":"POL-1","purchaseDate":"%s"}"""
                .formatted(modelId("Magnus Neo"), LocalDate.now()))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.insuranceCopy").doesNotExist())
                .andReturn().getResponse().getContentAsString());
        String url = "/api/customers/" + customerId + "/vehicles/" + vehicleId + "/insurance-copy";
        byte[] pdf = "%PDF-1.7 policy".getBytes();

        mvc.perform(multipart(url).file(new MockMultipartFile("file", "policy.pdf", "application/pdf", pdf)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.insuranceProvider").value("HDFC Ergo"))
                .andExpect(jsonPath("$.insuranceCopy.fileName").value(org.hamcrest.Matchers.matchesPattern(
                        "CUST-\\d{4}_Insured-Owner_Insurance_INS0000001_\\d{8}-\\d{6}\\.pdf")))
                .andExpect(jsonPath("$.insuranceCopy.originalFileName").value("policy.pdf"))
                .andExpect(jsonPath("$.insuranceCopy.size").value(pdf.length))
                .andExpect(jsonPath("$.insuranceCopy.url").value(url));
        mvc.perform(get(url).param("inline", "true"))
                .andExpect(status().isOk())
                .andExpect(content().contentType("application/pdf"))
                .andExpect(header().string("Content-Disposition", startsWith("inline")))
                .andExpect(header().string("Content-Disposition", org.hamcrest.Matchers.containsString("_Insured-Owner_Insurance_INS0000001_")))
                .andExpect(content().bytes(pdf));

        // Only real PDFs: wrong type, or a non-PDF file sent as application/pdf.
        mvc.perform(multipart(url).file(new MockMultipartFile("file", "photo.png", "image/png", new byte[]{1, 2, 3})))
                .andExpect(status().isUnprocessableContent());
        mvc.perform(multipart(url).file(new MockMultipartFile("file", "fake.pdf", "application/pdf", "hello".getBytes())))
                .andExpect(status().isUnprocessableContent());

        // Replacing keeps one copy per scooter.
        byte[] renewed = "%PDF-1.7 renewed".getBytes();
        mvc.perform(multipart(url).file(new MockMultipartFile("file", "renewed.pdf", "application/pdf", renewed)))
                .andExpect(jsonPath("$.insuranceCopy.originalFileName").value("renewed.pdf"));
        mvc.perform(get(url)).andExpect(content().bytes(renewed));
        mvc.perform(get("/api/vehicles/insurance-copies").param("customerIds", customerId + ",999999"))
                .andExpect(jsonPath("$['" + customerId + "'][0].vehicleId").value(vehicleId))
                .andExpect(jsonPath("$['" + customerId + "'][0].fileName").value(org.hamcrest.Matchers.matchesPattern(
                        "CUST-\\d{4}_Insured-Owner_Insurance_INS0000001_\\d{8}-\\d{6}(-\\d)?\\.pdf")))
                .andExpect(jsonPath("$['" + customerId + "'][0].url").value(url))
                .andExpect(jsonPath("$['999999']").doesNotExist());

        mvc.perform(delete(url)).andExpect(status().isNoContent());
        mvc.perform(get("/api/customers/" + customerId + "/vehicles/" + vehicleId))
                .andExpect(jsonPath("$.insuranceCopy").doesNotExist());
        mvc.perform(get("/api/vehicles/insurance-copies").param("customerIds", String.valueOf(customerId)))
                .andExpect(jsonPath("$['" + customerId + "']").doesNotExist());
        mvc.perform(get(url)).andExpect(status().isNotFound());
    }

    @Test
    void storesAadhaarAndPanPhotos() throws Exception {
        long customerId = createCustomer("Kyc Owner");
        String url = "/api/customers/" + customerId + "/documents";
        byte[] png = {(byte) 0x89, 'P', 'N', 'G', 13, 10, 26, 10};
        byte[] jpeg = {(byte) 0xFF, (byte) 0xD8, (byte) 0xFF, (byte) 0xE0, 0, 16};

        mvc.perform(multipart(url).file(new MockMultipartFile("file", "aadhaar-front.png", "image/png", png))
                        .param("documentType", "AADHAAR_FRONT"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.documentType").value("AADHAAR_FRONT"));
        mvc.perform(multipart(url).file(new MockMultipartFile("file", "aadhaar-back.jpg", "image/jpg", jpeg))
                        .param("documentType", "AADHAAR_BACK"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.contentType").value("image/jpeg"));
        mvc.perform(multipart(url).file(new MockMultipartFile("file", "pan.jpeg", "image/jpeg", jpeg))
                        .param("documentType", "PAN_FRONT"))
                .andExpect(status().isCreated());

        // Images only for these: a PDF, or a non-image named .png, is rejected.
        mvc.perform(multipart(url).file(new MockMultipartFile("file", "pan.pdf", "application/pdf", "%PDF-1.7".getBytes()))
                        .param("documentType", "PAN_FRONT"))
                .andExpect(status().isUnprocessableContent());
        mvc.perform(multipart(url).file(new MockMultipartFile("file", "fake.png", "image/png", "hello".getBytes()))
                        .param("documentType", "AADHAAR_FRONT"))
                .andExpect(status().isUnprocessableContent());

        // Uploading the same side again replaces it: still one of each.
        mvc.perform(multipart(url).file(new MockMultipartFile("file", "aadhaar-front-new.png", "image/png", png))
                        .param("documentType", "AADHAAR_FRONT"))
                .andExpect(status().isCreated());
        mvc.perform(get(url))
                .andExpect(jsonPath("$", hasSize(3)))
                .andExpect(jsonPath("$[?(@.documentType == 'AADHAAR_FRONT')].originalFileName").value("aadhaar-front-new.png"))
                .andExpect(jsonPath("$[?(@.documentType == 'AADHAAR_FRONT')].fileName").value(org.hamcrest.Matchers.contains(
                        org.hamcrest.Matchers.matchesPattern("CUST-\\d{4}_Kyc-Owner_Aadhaar-Front_\\d{8}-\\d{6}(-2)?\\.png"))))
                .andExpect(jsonPath("$[?(@.documentType == 'PAN_FRONT')].fileName").value(org.hamcrest.Matchers.contains(
                        org.hamcrest.Matchers.matchesPattern("CUST-\\d{4}_Kyc-Owner_PAN-Card_\\d{8}-\\d{6}\\.jpg"))));

        // The replacement was uploaded within the same second as the first: it must still be the file on disk.
        String docs = mvc.perform(get(url)).andReturn().getResponse().getContentAsString();
        java.util.List<String> fronts = JsonPath.read(docs, "$[?(@.documentType == 'AADHAAR_FRONT')].downloadUrl");
        mvc.perform(get(fronts.getFirst()))
                .andExpect(status().isOk())
                .andExpect(content().bytes(png))
                .andExpect(header().string("Content-Disposition", org.hamcrest.Matchers.containsString("_Kyc-Owner_Aadhaar-Front_")));
    }

    @Autowired
    com.mahadev.srms.vehicle.service.StoredFileNameMigration fileNameMigration;

    @Autowired
    com.mahadev.srms.customer.repository.CustomerDocumentRepository documentRepository;

    @Autowired
    org.springframework.jdbc.core.JdbcTemplate jdbc;

    @org.springframework.beans.factory.annotation.Value("${srms.storage.customer-documents-dir}")
    String storageDir;

    @Test
    void renamesFilesUploadedBeforeMeaningfulNames() throws Exception {
        long customerId = createCustomer("Old Upload");
        java.nio.file.Path root = java.nio.file.Path.of(storageDir).toAbsolutePath();
        java.nio.file.Files.createDirectories(root);

        // A document stored the old way: random name in the storage root.
        long docId = id(mvc.perform(multipart("/api/customers/" + customerId + "/documents")
                        .file(new MockMultipartFile("file", "dl.pdf", "application/pdf", "%PDF-1.7 dl".getBytes()))
                        .param("documentType", "DRIVING_LICENCE"))
                .andReturn().getResponse().getContentAsString());
        var doc = documentRepository.findById(docId).orElseThrow();
        java.nio.file.Files.move(root.resolve(doc.getStoredFileName()), root.resolve("0b6a1c1e-old.pdf"));
        doc.setStoredFileName("0b6a1c1e-old.pdf");
        documentRepository.save(doc);

        // An insurance copy recorded in the old 60-character column.
        long vehicleId = id(postJson("/api/customers/" + customerId + "/vehicles", """
                {"vehicleModelId":%d,"category":"RTO","chassisNumber":"OLD0000001","motorNumber":"OLDM000001",
                 "purchaseDate":"%s"}""".formatted(modelId("Reo"), LocalDate.now()))
                .andReturn().getResponse().getContentAsString());
        java.nio.file.Files.writeString(root.resolve("7f3e-old-policy.pdf"), "%PDF-1.7 policy");
        jdbc.execute("alter table customer_vehicles add column insurance_copy_stored_name varchar(60)");
        try {
            jdbc.update("update customer_vehicles set insurance_copy_stored_name = ?, insurance_copy_file_name = ?,"
                    + " insurance_copy_file_size = 15, insurance_copy_uploaded_at = current_timestamp where id = ?",
                    "7f3e-old-policy.pdf", "policy.pdf", vehicleId);

            fileNameMigration.run(null);
            fileNameMigration.run(null); // running again changes nothing

            mvc.perform(get("/api/customers/" + customerId + "/documents"))
                    .andExpect(jsonPath("$[0].fileName").value(org.hamcrest.Matchers.matchesPattern(
                            "CUST-\\d{4}_Old-Upload_Driving-Licence_\\d{8}-\\d{6}\\.pdf")));
            mvc.perform(get("/api/customers/" + customerId + "/documents/" + docId + "/download"))
                    .andExpect(content().bytes("%PDF-1.7 dl".getBytes()));
            mvc.perform(get("/api/customers/" + customerId + "/vehicles/" + vehicleId))
                    .andExpect(jsonPath("$.insuranceCopy.fileName").value(org.hamcrest.Matchers.matchesPattern(
                            "CUST-\\d{4}_Old-Upload_Insurance_OLD0000001_\\d{8}-\\d{6}\\.pdf")))
                    .andExpect(jsonPath("$.insuranceCopy.originalFileName").value("policy.pdf"));
            mvc.perform(get("/api/customers/" + customerId + "/vehicles/" + vehicleId + "/insurance-copy"))
                    .andExpect(content().string("%PDF-1.7 policy"));
            org.junit.jupiter.api.Assertions.assertFalse(java.nio.file.Files.exists(root.resolve("0b6a1c1e-old.pdf")));
            org.junit.jupiter.api.Assertions.assertFalse(java.nio.file.Files.exists(root.resolve("7f3e-old-policy.pdf")));
            org.junit.jupiter.api.Assertions.assertNull(jdbc.queryForObject(
                    "select insurance_copy_stored_name from customer_vehicles where id = ?", String.class, vehicleId));
        } finally {
            jdbc.execute("alter table customer_vehicles drop column insurance_copy_stored_name");
        }
    }

    @Test
    void uploadsDownloadsAndDeletesDocuments() throws Exception {
        long customerId = createCustomer("Doc Owner");
        byte[] pdf = "%PDF-1.4 test".getBytes();

        String doc = mvc.perform(multipart("/api/customers/" + customerId + "/documents")
                        .file(new MockMultipartFile("file", "licence.pdf", "application/pdf", pdf))
                        .param("documentType", "DRIVING_LICENCE"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.originalFileName").value("licence.pdf"))
                .andReturn().getResponse().getContentAsString();
        long docId = id(doc);

        mvc.perform(get("/api/customers/" + customerId + "/documents/" + docId + "/download"))
                .andExpect(status().isOk())
                .andExpect(content().contentType("application/pdf"))
                .andExpect(content().bytes(pdf));

        // Other file types are rejected.
        mvc.perform(multipart("/api/customers/" + customerId + "/documents")
                        .file(new MockMultipartFile("file", "x.exe", "application/octet-stream", new byte[]{1}))
                        .param("documentType", "OTHER"))
                .andExpect(status().isUnprocessableContent());

        mvc.perform(delete("/api/customers/" + customerId + "/documents/" + docId)).andExpect(status().isNoContent());
        mvc.perform(get("/api/customers/" + customerId + "/documents")).andExpect(jsonPath("$", hasSize(0)));
    }

    private long createCustomer(String name) throws Exception {
        return id(postJson("/api/customers", """
                {"fullName":"%s","primaryMobile":"%s"}""".formatted(name, nextMobile()))
                .andExpect(status().isCreated()).andReturn().getResponse().getContentAsString());
    }

    private ResultActions postJson(String url, String body) throws Exception {
        return mvc.perform(post(url).contentType(MediaType.APPLICATION_JSON).content(body));
    }

    private static long id(String json) {
        return ((Number) JsonPath.read(json, "$.id")).longValue();
    }

    private static String nextMobile() {
        return "98765%05d".formatted(SEQ.incrementAndGet());
    }
}
