package com.mahadev.srms;

import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

import java.time.LocalDate;
import java.util.concurrent.atomic.AtomicInteger;

import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.startsWith;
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
@AutoConfigureMockMvc
class CustomerManagementIntegrationTest {

    private static final AtomicInteger SEQ = new AtomicInteger(100);

    @Autowired
    MockMvc mvc;

    @Test
    void createsSearchesAndUpdatesCustomers() throws Exception {
        String mobile = nextMobile();
        String created = postJson("/api/customers", """
                {"fullName":"Rahul Sharma","primaryMobile":"%s","email":"Rahul@Gmail.com",
                 "address":{"line1":"12 MG Road","city":"Indore","state":"Madhya Pradesh","pinCode":"452001"}}
                """.formatted(mobile))
                .andExpect(status().isCreated())
                .andExpect(header().string("Location", startsWith("/api/customers/")))
                .andExpect(jsonPath("$.customerCode").value(startsWith("CUST-")))
                .andExpect(jsonPath("$.email").value("rahul@gmail.com"))
                .andExpect(jsonPath("$.status").value("ACTIVE"))
                .andExpect(jsonPath("$.primaryAddress.city").value("Indore"))
                .andExpect(jsonPath("$.primaryAddress.primary").value(true))
                .andReturn().getResponse().getContentAsString();
        long id = id(created);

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
