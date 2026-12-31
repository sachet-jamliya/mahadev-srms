package com.mahadev.srms.auth;

import com.mahadev.srms.auth.entity.AppUser;
import com.mahadev.srms.auth.entity.UserRole;
import com.mahadev.srms.auth.repository.AppUserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;

import java.util.concurrent.atomic.AtomicInteger;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
class AuthIntegrationTest {

    private static final AtomicInteger SEQ = new AtomicInteger();

    @Autowired
    WebApplicationContext context;

    @Autowired
    AppUserRepository userRepository;

    @Autowired
    PasswordEncoder passwordEncoder;

    MockMvc mvc;

    @BeforeEach
    void setUp() {
        mvc = MockMvcBuilders.webAppContextSetup(context).apply(springSecurity()).build();
    }

    @Test
    void firstAdminIsCreatedOnStartupWithHashedPassword() {
        AppUser admin = userRepository.findByUsernameIgnoreCase("admin").orElseThrow();
        assertThat(admin.getPasswordHash()).startsWith("{bcrypt}");
    }

    @Test
    void apiNeedsLoginButScreensDoNot() throws Exception {
        mvc.perform(get("/api/customers"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.title").value("Not logged in"));
        mvc.perform(get("/api/auth/me")).andExpect(status().isUnauthorized());
        mvc.perform(get("/api/invoices/1/pdf")).andExpect(status().isUnauthorized());
        // No index.html in tests, so a screen route is a plain 404, not a 401.
        mvc.perform(get("/customers")).andExpect(status().isNotFound());
    }

    @Test
    void loginWithoutCsrfTokenIsRejected() throws Exception {
        String username = newUser("secret-pass-1");
        mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                        .content(credentials(username, "secret-pass-1")))
                .andExpect(status().isForbidden());
    }

    @Test
    void loginSessionMeAndLogout() throws Exception {
        String username = newUser("secret-pass-1");

        MvcResult login = mvc.perform(post("/api/auth/login").with(csrf()).contentType(MediaType.APPLICATION_JSON)
                        .content(credentials(username.toUpperCase(), "secret-pass-1")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.username").value(username))
                .andExpect(jsonPath("$.fullName").value("Test User"))
                .andExpect(jsonPath("$.role").value("ADMIN"))
                .andReturn();
        MockHttpSession session = (MockHttpSession) login.getRequest().getSession(false);
        assertThat(session).isNotNull();

        mvc.perform(get("/api/auth/me").session(session))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.username").value(username));
        mvc.perform(get("/api/customers").session(session)).andExpect(status().isOk());
        assertThat(userRepository.findByUsernameIgnoreCase(username).orElseThrow().getLastLoginAt()).isNotNull();

        // Changes without the CSRF header are refused even when logged in.
        mvc.perform(post("/api/customers").session(session).contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isForbidden());

        mvc.perform(post("/api/auth/logout").session(session).with(csrf())).andExpect(status().isNoContent());
        assertThat(session.isInvalid()).isTrue();
    }

    @Test
    void wrongPasswordIsRejectedAndRepeatedFailuresLockTheAccount() throws Exception {
        String username = newUser("secret-pass-1");

        mvc.perform(post("/api/auth/login").with(csrf()).contentType(MediaType.APPLICATION_JSON)
                        .content(credentials("nobody-" + username, "whatever")))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.detail").value("Wrong username or password."));

        for (int i = 0; i < 5; i++) {
            mvc.perform(post("/api/auth/login").with(csrf()).contentType(MediaType.APPLICATION_JSON)
                            .content(credentials(username, "wrong-password")))
                    .andExpect(status().isUnauthorized());
        }
        // Even the right password is refused while locked.
        mvc.perform(post("/api/auth/login").with(csrf()).contentType(MediaType.APPLICATION_JSON)
                        .content(credentials(username, "secret-pass-1")))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.detail").value("Too many wrong passwords. This account is locked for 15 minutes."));
    }

    @Test
    void changePassword() throws Exception {
        String username = newUser("secret-pass-1");
        MockHttpSession session = login(username, "secret-pass-1");

        mvc.perform(post("/api/auth/change-password").session(session).with(csrf()).contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"currentPassword":"bad-current","newPassword":"new-secret-2"}"""))
                .andExpect(status().isUnprocessableContent());
        mvc.perform(post("/api/auth/change-password").session(session).with(csrf()).contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"currentPassword":"secret-pass-1","newPassword":"short"}"""))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.newPassword").exists());
        mvc.perform(post("/api/auth/change-password").session(session).with(csrf()).contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"currentPassword":"secret-pass-1","newPassword":"new-secret-2"}"""))
                .andExpect(status().isNoContent());

        login(username, "new-secret-2");
    }

    private MockHttpSession login(String username, String password) throws Exception {
        MvcResult result = mvc.perform(post("/api/auth/login").with(csrf()).contentType(MediaType.APPLICATION_JSON)
                        .content(credentials(username, password)))
                .andExpect(status().isOk())
                .andReturn();
        return (MockHttpSession) result.getRequest().getSession(false);
    }

    private String newUser(String password) {
        AppUser user = new AppUser();
        user.setUsername("user" + SEQ.incrementAndGet() + "-" + System.nanoTime() % 100000);
        user.setFullName("Test User");
        user.setRole(UserRole.ADMIN);
        user.setPasswordHash(passwordEncoder.encode(password));
        return userRepository.save(user).getUsername();
    }

    private static String credentials(String username, String password) {
        return """
                {"username":"%s","password":"%s"}""".formatted(username, password);
    }

}
