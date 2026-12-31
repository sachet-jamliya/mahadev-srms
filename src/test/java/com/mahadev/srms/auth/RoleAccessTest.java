package com.mahadev.srms.auth;

import com.jayway.jsonpath.JsonPath;
import com.mahadev.srms.auth.entity.AppUser;
import com.mahadev.srms.auth.entity.UserRole;
import com.mahadev.srms.auth.repository.AppUserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;
import org.springframework.web.servlet.mvc.method.annotation.RequestMappingHandlerMapping;

import java.util.Set;
import java.util.TreeSet;
import java.util.concurrent.atomic.AtomicInteger;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.request;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** What each role may do, and managing the logins that have those roles. */
@SpringBootTest
class RoleAccessTest {

    private static final AtomicInteger SEQ = new AtomicInteger();
    private static final String PASSWORD = "secret-pass-1";

    private static final Set<String> EVERYONE = Set.of(
            "GET /api/auth/csrf", "GET /api/auth/me", "POST /api/auth/change-password",
            "GET /api/service-jobs", "GET /api/service-jobs/counts", "GET /api/service-jobs/{jobId}",
            "GET /api/service-jobs/{jobId}/pdf", "GET /api/service-jobs/{jobId}/bill", "POST /api/service-jobs/quick-open",
            "GET /api/customers/lookup",
            "GET /api/customers/{customerId}/vehicles/{vehicleId}",
            "GET /api/customers/{customerId}/vehicles/{vehicleId}/service-status",
            "GET /api/customers/{customerId}/vehicles/{vehicleId}/service-jobs",
            "POST /api/customers/{customerId}/vehicles/{vehicleId}/service-jobs",
            "GET /api/vehicles", "GET /api/vehicle-models", "GET /api/vehicle-models/{modelId}",
            "GET /api/employees/active");

    private static final Set<String> SALES_ONLY = Set.of(
            "GET /api/customers", "POST /api/customers", "GET /api/customers/{customerId}", "PUT /api/customers/{customerId}",
            "GET /api/customers/{customerId}/timeline",
            "GET /api/customers/{customerId}/addresses", "POST /api/customers/{customerId}/addresses",
            "PUT /api/customers/{customerId}/addresses/{addressId}",
            "GET /api/customers/{customerId}/notes", "POST /api/customers/{customerId}/notes",
            "GET /api/customers/{customerId}/documents", "POST /api/customers/{customerId}/documents",
            "GET /api/customers/{customerId}/documents/{documentId}/download",
            "GET /api/customers/{customerId}/vehicles", "POST /api/customers/{customerId}/vehicles",
            "PUT /api/customers/{customerId}/vehicles/{vehicleId}",
            "GET /api/customers/{customerId}/vehicles/{vehicleId}/insurance-copy",
            "POST /api/customers/{customerId}/vehicles/{vehicleId}/insurance-copy",
            "GET /api/vehicles/insurance-copies",
            "GET /api/customers/{customerId}/vehicles/{vehicleId}/invoices",
            "POST /api/customers/{customerId}/vehicles/{vehicleId}/invoices",
            "GET /api/customers/{customerId}/invoices", "GET /api/invoices", "GET /api/invoices/by-customers",
            "GET /api/invoices/{invoiceId}", "GET /api/invoices/{invoiceId}/pdf");

    private static final Set<String> MECHANIC_ONLY = Set.of(
            "PUT /api/service-jobs/{jobId}", "POST /api/service-jobs/{jobId}/status");

    @Autowired
    WebApplicationContext context;

    @Autowired
    @Qualifier("requestMappingHandlerMapping")
    RequestMappingHandlerMapping mappings;

    @Autowired
    AppUserRepository userRepository;

    @Autowired
    PasswordEncoder passwordEncoder;

    MockMvc mvc;

    @BeforeEach
    void setUp() {
        mvc = MockMvcBuilders.webAppContextSetup(context).apply(springSecurity()).build();
    }

    /** Calls every address the app has; one added later without a decision about staff fails here if it is open. */
    @Test
    void eachRoleReachesExactlyItsOwnAddresses() throws Exception {
        assertThat(reachableBy("SALES")).isEqualTo(union(EVERYONE, SALES_ONLY));
        assertThat(reachableBy("MECHANIC")).isEqualTo(union(EVERYONE, MECHANIC_ONLY));
        assertThat(reachableBy("ADMIN")).isEqualTo(allAddresses());
    }

    @Test
    void refusalExplainsItself() throws Exception {
        mvc.perform(get("/api/dashboard").with(user("s").roles("SALES")))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.detail").value(containsString("not allowed")));
    }

    @Test
    void mechanicSeesNoSalePriceInsuranceOrPersonalDetails() throws Exception {
        MockHttpSession owner = login(newUser(UserRole.ADMIN));
        String mobile = "98222" + "%05d".formatted(System.nanoTime() % 100000);
        long customer = id(send(owner, post("/api/customers"), """
                {"fullName":"Price Test","primaryMobile":"%s","email":"p@example.com","dateOfBirth":"1990-01-01"}""".formatted(mobile)));
        long model = ((Number) JsonPath.read(mvc.perform(get("/api/vehicle-models").session(owner)).andReturn()
                .getResponse().getContentAsString(), "$[0].id")).longValue();
        String chassis = "ROLE" + System.nanoTime() % 1000000;
        long vehicle = id(send(owner, post("/api/customers/" + customer + "/vehicles"), """
                {"vehicleModelId":%d,"category":"RTO","chassisNumber":"%s","motorNumber":"M%s","purchaseDate":"2026-01-05",
                 "exShowroomPrice":100000,"onRoadPrice":110000,"insurancePolicyNumber":"POL-1"}""".formatted(model, chassis, chassis)));

        MockHttpSession mechanic = login(newUser(UserRole.MECHANIC));
        mvc.perform(get("/api/customers/" + customer + "/vehicles/" + vehicle).session(mechanic))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.chassisNumber").value(chassis))
                .andExpect(jsonPath("$.onRoadPrice").doesNotExist())
                .andExpect(jsonPath("$.exShowroomPrice").doesNotExist())
                .andExpect(jsonPath("$.insurancePolicyNumber").doesNotExist());
        mvc.perform(get("/api/vehicles").param("q", chassis).session(mechanic))
                .andExpect(jsonPath("$.content[0].chassisNumber").value(chassis))
                .andExpect(jsonPath("$.content[0].onRoadPrice").doesNotExist());
        mvc.perform(get("/api/customers/lookup").param("mobile", mobile).session(mechanic))
                .andExpect(jsonPath("$.fullName").value("Price Test"))
                .andExpect(jsonPath("$.email").doesNotExist())
                .andExpect(jsonPath("$.dateOfBirth").doesNotExist());

        MockHttpSession sales = login(newUser(UserRole.SALES));
        mvc.perform(get("/api/customers/" + customer + "/vehicles/" + vehicle).session(sales))
                .andExpect(jsonPath("$.onRoadPrice").value(110000));
    }

    @Test
    void ownerAddsAndChangesLogins() throws Exception {
        String ownerName = newUser(UserRole.ADMIN);
        MockHttpSession owner = login(ownerName);
        String username = "Sales.New" + SEQ.incrementAndGet();
        String body = """
                {"username":"%s","fullName":"New Sales","role":"SALES","password":"%s"}""".formatted(username, PASSWORD);

        long id = id(send(owner, post("/api/users"), body)
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.username").value(username.toLowerCase()))
                .andExpect(jsonPath("$.passwordHash").doesNotExist()));
        send(owner, post("/api/users"), body).andExpect(status().isConflict());
        send(owner, post("/api/users"), """
                {"username":"a b","fullName":"","role":null,"password":"short"}""")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.username").exists())
                .andExpect(jsonPath("$.errors.role").exists())
                .andExpect(jsonPath("$.errors.password").exists());

        // Changing the role logs the person out; the next login has the new access.
        MockHttpSession staff = login(username);
        mvc.perform(get("/api/customers").session(staff)).andExpect(status().isOk());
        send(owner, put("/api/users/" + id), """
                {"fullName":"New Sales","role":"MECHANIC","active":true}""").andExpect(status().isOk());
        mvc.perform(get("/api/service-jobs").session(staff)).andExpect(status().isUnauthorized());
        staff = login(username);
        mvc.perform(get("/api/customers").session(staff)).andExpect(status().isForbidden());

        // A password reset logs them out too.
        send(owner, post("/api/users/" + id + "/reset-password"), "{\"newPassword\":\"another-pass-2\"}")
                .andExpect(status().isNoContent());
        mvc.perform(get("/api/service-jobs").session(staff)).andExpect(status().isUnauthorized());
        tryLogin(username, PASSWORD).andExpect(status().isUnauthorized());
        tryLogin(username, "another-pass-2").andExpect(status().isOk());

        // The owner can't lock themselves out.
        long ownerId = userRepository.findByUsernameIgnoreCase(ownerName).orElseThrow().getId();
        send(owner, put("/api/users/" + ownerId), """
                {"fullName":"Me","role":"SALES","active":true}""").andExpect(status().isUnprocessableContent());
        send(owner, put("/api/users/" + ownerId), """
                {"fullName":"Me","role":"ADMIN","active":false}""").andExpect(status().isUnprocessableContent());
    }

    @Test
    void leavingSwitchesTheLoginOffAndRejoiningDoesNotSwitchItOn() throws Exception {
        MockHttpSession owner = login(newUser(UserRole.ADMIN));
        String mobile = "98333" + "%05d".formatted(System.nanoTime() % 100000);
        long employee = id(send(owner, post("/api/employees"), """
                {"fullName":"Leaving Mechanic","primaryMobile":"%s","designation":"MECHANIC","joiningDate":"2026-01-01"}""".formatted(mobile)));
        String username = "leaver" + SEQ.incrementAndGet();
        long userId = id(send(owner, post("/api/users"), """
                {"username":"%s","fullName":"Leaving Mechanic","role":"MECHANIC","employeeId":%d,"password":"%s"}"""
                .formatted(username, employee, PASSWORD)).andExpect(jsonPath("$.employeeName").value("Leaving Mechanic")));
        // One login per employee.
        send(owner, post("/api/users"), """
                {"username":"%s-2","fullName":"X","role":"MECHANIC","employeeId":%d,"password":"%s"}"""
                .formatted(username, employee, PASSWORD)).andExpect(status().isConflict());
        MockHttpSession staff = login(username);

        send(owner, patch("/api/employees/" + employee + "/status"), """
                {"status":"LEFT","leavingDate":"2026-02-01"}""").andExpect(status().isOk());
        mvc.perform(get("/api/service-jobs").session(staff)).andExpect(status().isUnauthorized());
        tryLogin(username, PASSWORD).andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.detail").value("This account is disabled."));
        String active = """
                {"fullName":"Leaving Mechanic","role":"MECHANIC","employeeId":%d,"active":true}""".formatted(employee);
        send(owner, put("/api/users/" + userId), active).andExpect(status().isUnprocessableContent());

        send(owner, patch("/api/employees/" + employee + "/status"), "{\"status\":\"ACTIVE\"}").andExpect(status().isOk());
        tryLogin(username, PASSWORD).andExpect(status().isUnauthorized());
        send(owner, put("/api/users/" + userId), active).andExpect(status().isOk());
        tryLogin(username, PASSWORD).andExpect(status().isOk());
    }

    private Set<String> reachableBy(String role) throws Exception {
        Set<String> reachable = new TreeSet<>();
        for (String address : allAddresses()) {
            String[] parts = address.split(" ");
            // An id that doesn't exist and no body: an allowed call fails later with 400/404, a refused one with 403.
            int status = mvc.perform(request(HttpMethod.valueOf(parts[0]), parts[1].replaceAll("\\{[^}]+}", "999999999"))
                    .with(user("someone").roles(role)).with(csrf())).andReturn().getResponse().getStatus();
            assertThat(status).as(address).isNotEqualTo(401);
            if (status != 403) {
                reachable.add(address);
            }
        }
        return reachable;
    }

    private Set<String> allAddresses() {
        Set<String> all = new TreeSet<>();
        mappings.getHandlerMethods().keySet().forEach(info -> info.getPatternValues().stream()
                .filter(p -> p.startsWith("/api/") && !p.equals("/api/auth/login"))
                .forEach(p -> info.getMethodsCondition().getMethods().forEach(m -> all.add(m + " " + p))));
        assertThat(all).hasSizeGreaterThan(60);
        return all;
    }

    private static Set<String> union(Set<String> a, Set<String> b) {
        Set<String> all = new TreeSet<>(a);
        all.addAll(b);
        return all;
    }

    private ResultActions send(MockHttpSession session,
                               org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder call,
                               String body) throws Exception {
        return mvc.perform(call.session(session).with(csrf()).contentType(MediaType.APPLICATION_JSON).content(body));
    }

    private static long id(ResultActions result) throws Exception {
        return ((Number) JsonPath.read(result.andReturn().getResponse().getContentAsString(), "$.id")).longValue();
    }

    private String newUser(UserRole role) {
        AppUser user = new AppUser();
        user.setUsername(role.name().toLowerCase() + SEQ.incrementAndGet() + "-" + System.nanoTime() % 100000);
        user.setFullName("Test " + role);
        user.setRole(role);
        user.setPasswordHash(passwordEncoder.encode(PASSWORD));
        return userRepository.save(user).getUsername();
    }

    private ResultActions tryLogin(String username, String password) throws Exception {
        return mvc.perform(post("/api/auth/login").with(csrf()).contentType(MediaType.APPLICATION_JSON).content("""
                {"username":"%s","password":"%s"}""".formatted(username, password)));
    }

    private MockHttpSession login(String username) throws Exception {
        return (MockHttpSession) tryLogin(username, PASSWORD).andExpect(status().isOk()).andReturn().getRequest().getSession(false);
    }
}
