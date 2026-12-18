package com.mahadev.srms.employee;

import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.openpdf.text.pdf.PdfReader;
import org.openpdf.text.pdf.parser.PdfTextExtractor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;

import java.time.LocalDate;
import java.time.ZoneId;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.matchesPattern;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** Employees: records, KYC images, joining/relieving letters, and the seller/mechanic links. */
@SpringBootTest
class EmployeeIntegrationTest {

    private static final LocalDate TODAY = LocalDate.now(ZoneId.of("Asia/Kolkata"));
    private static final byte[] PNG = {(byte) 0x89, 'P', 'N', 'G', 0x0D, 0x0A, 0x1A, 0x0A, 0, 0, 0, 0};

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
    void employeeRecordKycAndLetters() throws Exception {
        long id = id(postJson("/api/employees", """
                {"fullName":"Ravi Kumar","relationType":"FATHER","relativeName":"Mohan Kumar","gender":"MALE",
                 "primaryMobile":"9811100001","addressLine1":"12, Station Road","city":"Dewas","state":"Madhya Pradesh",
                 "pinCode":"455001","designation":"MECHANIC","joiningDate":"2026-04-01","monthlySalary":15000}""")
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.employeeCode").value(matchesPattern("EMP-\\d{4}")))
                .andExpect(jsonPath("$.status").value("ACTIVE"))
                .andExpect(jsonPath("$.joiningLetterUrl").value(matchesPattern("/api/employees/\\d+/joining-letter")))
                .andExpect(jsonPath("$.relievingLetterUrl").doesNotExist()));
        String code = JsonPath.read(mvc.perform(get("/api/employees/" + id)).andReturn().getResponse().getContentAsString(),
                "$.employeeCode");

        // Same mobile twice is refused; a relative's name needs the relation.
        postJson("/api/employees", """
                {"fullName":"Other","primaryMobile":"9811100001","designation":"HELPER","joiningDate":"2026-04-01"}""")
                .andExpect(status().isConflict());
        postJson("/api/employees", """
                {"fullName":"Other","primaryMobile":"9811100002","relativeName":"X","designation":"HELPER","joiningDate":"2026-04-01"}""")
                .andExpect(status().isUnprocessableContent());
        postJson("/api/employees", """
                {"fullName":"","primaryMobile":"123","designation":null,"joiningDate":null}""")
                .andExpect(status().isBadRequest());

        // Search and the dropdown list.
        mvc.perform(get("/api/employees").param("q", "ravi"))
                .andExpect(jsonPath("$.content[0].fullName").value("Ravi Kumar"));
        mvc.perform(get("/api/employees").param("designation", "SALES_EXECUTIVE").param("q", "ravi"))
                .andExpect(jsonPath("$.totalElements").value(0));
        assertThat(activeIds()).contains(id);

        // KYC images: images only, named after the employee, one of each type.
        mvc.perform(multipart("/api/employees/" + id + "/documents").file(image("photo.png"))
                        .param("documentType", "PHOTO"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.fileName").value(matchesPattern(code + "_Ravi-Kumar_Photo_\\d{8}-\\d{6}\\.png")));
        mvc.perform(multipart("/api/employees/" + id + "/documents").file(image("again.png"))
                        .param("documentType", "PHOTO"))
                .andExpect(status().isCreated());
        mvc.perform(multipart("/api/employees/" + id + "/documents")
                        .file(new MockMultipartFile("file", "aadhaar.png", "image/png", "%PDF-1.4".getBytes()))
                        .param("documentType", "AADHAAR_FRONT"))
                .andExpect(status().isUnprocessableContent());
        mvc.perform(get("/api/employees/" + id + "/documents"))
                .andExpect(jsonPath("$.length()").value(1));
        mvc.perform(get("/api/employees/" + id)).andExpect(jsonPath("$.photoUrl").value("/api/employees/" + id + "/photo"));
        mvc.perform(get("/api/employees/" + id + "/photo")).andExpect(status().isOk())
                .andExpect(header().string("Content-Type", "image/png"));

        // Joining letter: name, relation, designation, joining date and salary in figures and words.
        String joining = pdfText(mvc.perform(get("/api/employees/" + id + "/joining-letter"))
                .andExpect(status().isOk())
                .andExpect(header().string("Content-Disposition", containsString(code + "_Ravi-Kumar_Joining-Letter.pdf"))));
        assertThat(joining).contains("APPOINTMENT AND JOINING LETTER", "Ravi Kumar", "S/O Mohan Kumar", "Mechanic",
                "01 April 2026", "Rs. 15,000.00", "Rupees Fifteen Thousand Only", code);

        // Relieving letter only after leaving; the leaving date cannot be before joining.
        mvc.perform(get("/api/employees/" + id + "/relieving-letter")).andExpect(status().isUnprocessableContent());
        patchJson("/api/employees/" + id + "/status", """
                {"status":"LEFT"}""").andExpect(status().isUnprocessableContent());
        patchJson("/api/employees/" + id + "/status", """
                {"status":"LEFT","leavingDate":"2026-03-01"}""").andExpect(status().isUnprocessableContent());
        patchJson("/api/employees/" + id + "/status", """
                {"status":"LEFT","leavingDate":"2026-11-30","reason":"Moved city"}""")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("LEFT"))
                .andExpect(jsonPath("$.relievingLetterUrl").value("/api/employees/" + id + "/relieving-letter"));
        String relieving = pdfText(mvc.perform(get("/api/employees/" + id + "/relieving-letter")).andExpect(status().isOk()));
        assertThat(relieving).contains("RELIEVING LETTER", "Ravi Kumar", "01 April 2026", "30 November 2026", "Mechanic");
        assertThat(activeIds()).doesNotContain(id);

        // Rejoining clears the leaving details.
        patchJson("/api/employees/" + id + "/status", """
                {"status":"ACTIVE"}""")
                .andExpect(jsonPath("$.leavingDate").doesNotExist())
                .andExpect(jsonPath("$.relievingLetterUrl").doesNotExist());
    }

    @Test
    void sellerAndMechanicAreLinkedToEmployees() throws Exception {
        long seller = id(postJson("/api/employees", """
                {"fullName":"Sunita Sales","gender":"FEMALE","primaryMobile":"9811100011","designation":"SALES_EXECUTIVE",
                 "joiningDate":"2026-01-10"}""").andExpect(status().isCreated()));
        long mechanic = id(postJson("/api/employees", """
                {"fullName":"Arjun Mechanic","primaryMobile":"9811100012","designation":"MECHANIC","joiningDate":"2026-01-10"}""")
                .andExpect(status().isCreated()));

        long customerId = id(postJson("/api/customers", """
                {"fullName":"Employee Link Buyer","primaryMobile":"9811100013"}""").andExpect(status().isCreated()));
        long vehicleId = id(postJson("/api/customers/" + customerId + "/vehicles", """
                {"vehicleModelId":%d,"category":"RTO","chassisNumber":"EMP0000001","motorNumber":"EMPM000001",
                 "purchaseDate":"%s"}""".formatted(modelId(), TODAY.minusDays(3))).andExpect(status().isCreated()));
        String vehicleBase = "/api/customers/" + customerId + "/vehicles/" + vehicleId;

        postJson(vehicleBase + "/invoices", """
                {"invoiceDate":"%s","exShowroomPrice":110000,"onRoadPrice":118000,"soldById":%d}"""
                .formatted(TODAY, seller))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.soldById").value(seller))
                .andExpect(jsonPath("$.soldByName").value("Sunita Sales"));

        long job = id(postJson(vehicleBase + "/service-jobs", """
                {"type":"REPAIR","dateIn":"%s","complaints":"Horn not working","mechanicId":%d}""".formatted(TODAY, mechanic))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.mechanicId").value(mechanic))
                .andExpect(jsonPath("$.mechanicName").value("Arjun Mechanic")));

        mvc.perform(get("/api/employees/" + seller + "/work"))
                .andExpect(jsonPath("$.scootersSold").value(1))
                .andExpect(jsonPath("$.recentSales[0].customerName").value("Employee Link Buyer"));
        mvc.perform(get("/api/employees/" + mechanic + "/work"))
                .andExpect(jsonPath("$.serviceJobs").value(1))
                .andExpect(jsonPath("$.recentJobs[0].status").value("OPEN"));

        // After leaving, the mechanic stays on the job being edited but cannot be picked for new work.
        patchJson("/api/employees/" + mechanic + "/status", """
                {"status":"LEFT","leavingDate":"%s"}""".formatted(TODAY)).andExpect(status().isOk());
        putJson("/api/service-jobs/" + job, """
                {"complaints":"Horn not working","workDone":"Replaced horn","mechanicId":%d}""".formatted(mechanic))
                .andExpect(status().isOk()).andExpect(jsonPath("$.mechanicId").value(mechanic));
        long otherVehicle = id(postJson("/api/customers/" + customerId + "/vehicles", """
                {"vehicleModelId":%d,"category":"RTO","chassisNumber":"EMP0000002","motorNumber":"EMPM000002",
                 "purchaseDate":"%s"}""".formatted(modelId(), TODAY.minusDays(3))).andExpect(status().isCreated()));
        postJson("/api/customers/" + customerId + "/vehicles/" + otherVehicle + "/service-jobs", """
                {"type":"REPAIR","dateIn":"%s","complaints":"Noise","mechanicId":%d}""".formatted(TODAY, mechanic))
                .andExpect(status().isUnprocessableContent());

        // A typed name without an employee still works, as on older jobs.
        putJson("/api/service-jobs/" + job, """
                {"complaints":"Horn not working","mechanicName":"Outside helper"}""")
                .andExpect(jsonPath("$.mechanicId").doesNotExist())
                .andExpect(jsonPath("$.mechanicName").value("Outside helper"));
    }

    private List<Long> activeIds() throws Exception {
        List<Number> ids = JsonPath.read(mvc.perform(get("/api/employees/active")).andReturn().getResponse()
                .getContentAsString(), "$[*].id");
        return ids.stream().map(Number::longValue).toList();
    }

    private static MockMultipartFile image(String name) {
        return new MockMultipartFile("file", name, "image/png", PNG);
    }

    private static String pdfText(ResultActions result) throws Exception {
        PdfReader reader = new PdfReader(result.andReturn().getResponse().getContentAsByteArray());
        StringBuilder text = new StringBuilder();
        PdfTextExtractor extractor = new PdfTextExtractor(reader);
        for (int page = 1; page <= reader.getNumberOfPages(); page++) {
            text.append(extractor.getTextFromPage(page)).append('\n');
        }
        return text.toString();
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

    private ResultActions patchJson(String url, String body) throws Exception {
        return mvc.perform(patch(url).contentType(MediaType.APPLICATION_JSON).content(body));
    }

    private static long id(ResultActions result) throws Exception {
        return ((Number) JsonPath.read(result.andReturn().getResponse().getContentAsString(), "$.id")).longValue();
    }
}
