package com.roomsync.auth.controller;

import com.jayway.jsonpath.JsonPath;
import com.roomsync.auth.dto.SignupRequest;
import com.roomsync.auth.service.SignupService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class SessionApiTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private SignupService signupService;

    @Test
    void rejectsCurrentUserWithoutLogin() throws Exception {
        mockMvc.perform(get("/api/v1/auth/me"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code")
                        .value("AUTHENTICATION_REQUIRED"));
    }

    @Test
    void rejectsLoginWithoutCsrfToken() throws Exception {
        mockMvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "email": "person@example.test",
                                  "password": "A test password for RoomSync!"
                                }
                                """))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value("CSRF_SESSION_REQUIRED"));
    }

    @Test
    void remembersLoginAndInvalidatesSessionOnLogout() throws Exception {
        String email = "session-" + UUID.randomUUID() + "@example.test";
        String password = "RoomSync session test passphrase!";

        signupService.signup(new SignupRequest(email, password));

        // Fetch a real CSRF token and its anonymous session.
        var csrfResult = mockMvc.perform(get("/api/v1/auth/csrf"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.token").isNotEmpty())
                .andReturn();

        var session = (MockHttpSession) csrfResult
                .getRequest()
                .getSession(false);

        assertThat(session).isNotNull();

        String originalSessionId = session.getId();

        String loginToken = JsonPath.read(
                csrfResult.getResponse().getContentAsString(),
                "$.token"
        );

        // Simulate a client returning a valid existing session.
        mockMvc.perform(post("/api/v1/auth/login")
                        .session(session)
                        .with(request -> {
                            request.setRequestedSessionId(originalSessionId);
                            request.setRequestedSessionIdValid(true);
                            return request;
                        })
                        .header("X-CSRF-TOKEN", loginToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "email": "%s",
                                  "password": "%s"
                                }
                                """.formatted(email, password)))
                .andExpect(status().isOk());

        // Successful login must rotate the existing session ID.
        assertThat(session.getId()).isNotEqualTo(originalSessionId);

        // A separate request recognizes the logged-in user.
        mockMvc.perform(get("/api/v1/auth/me")
                        .session(session))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.email").value(email))
                .andExpect(jsonPath("$.roles[0]").value("USER"));

        // Login cleared the previous CSRF token.
        mockMvc.perform(post("/api/v1/auth/logout")
                        .session(session)
                        .header("X-CSRF-TOKEN", loginToken))
                .andExpect(status().isForbidden());

        // Rejected logout must leave the user logged in.
        mockMvc.perform(get("/api/v1/auth/me")
                        .session(session))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.email").value(email));

        // Fetch a fresh CSRF token after login.
        var freshCsrfResult = mockMvc.perform(get("/api/v1/auth/csrf")
                        .session(session))
                .andExpect(status().isOk())
                .andReturn();

        String logoutToken = JsonPath.read(
                freshCsrfResult.getResponse().getContentAsString(),
                "$.token"
        );

        // Log out using the fresh token.
        mockMvc.perform(post("/api/v1/auth/logout")
                        .session(session)
                        .header("X-CSRF-TOKEN", logoutToken))
                .andExpect(status().isNoContent());

        assertThat(session.isInvalid()).isTrue();

        // Without the invalidated session, authentication is required.
        mockMvc.perform(get("/api/v1/auth/me"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code")
                        .value("AUTHENTICATION_REQUIRED"));
    }
}
