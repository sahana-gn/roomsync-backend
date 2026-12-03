package com.roomsync.auth.controller;

import com.roomsync.auth.repository.UserRepository;
import com.roomsync.auth.repository.UserRoleRepository;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import java.util.Locale;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class SignupApiTest {

    private static final String SIGNUP_URL = "/api/v1/auth/signup";
    private static final String TEST_PASSWORD =
            "RoomSync automated test passphrase!";

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private UserRoleRepository userRoleRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Autowired
    private EntityManager entityManager;

    @Test
    void createsUserWithHashedPasswordAndUserRole() throws Exception {
        String email = "Signup-" + UUID.randomUUID() + "@EXAMPLE.TEST";
        String normalizedEmail = email.toLowerCase(Locale.ROOT);

        mockMvc.perform(post(SIGNUP_URL)
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(signupBody(email)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").isNotEmpty())
                .andExpect(jsonPath("$.email").value(normalizedEmail))
                .andExpect(jsonPath("$.accountStatus").value("ACTIVE"))
                .andExpect(jsonPath("$.createdAt").isNotEmpty())
                .andExpect(jsonPath("$.password").doesNotExist())
                .andExpect(jsonPath("$.passwordHash").doesNotExist());

        entityManager.flush();
        entityManager.clear();

        var user = userRepository.findByEmail(normalizedEmail)
                .orElseThrow();

        assertThat(user.getPasswordHash()).isNotEqualTo(TEST_PASSWORD);
        assertThat(passwordEncoder.matches(
                TEST_PASSWORD, user.getPasswordHash())).isTrue();

        var assignments = userRoleRepository.findAllByUser_Id(user.getId());

        assertThat(assignments).hasSize(1);
        assertThat(assignments.getFirst().getRole().getName())
                .isEqualTo("USER");
    }

    @Test
    void rejectsDuplicateEmailIgnoringCase() throws Exception {
        String email = "duplicate-" + UUID.randomUUID() + "@example.test";

        mockMvc.perform(post(SIGNUP_URL)
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(signupBody(email)))
                .andExpect(status().isCreated());

        mockMvc.perform(post(SIGNUP_URL)
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(signupBody(email.toUpperCase(Locale.ROOT))))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code")
                        .value("EMAIL_ALREADY_REGISTERED"));
    }

    @Test
    void rejectsInvalidEmailAndShortPassword() throws Exception {
        mockMvc.perform(post(SIGNUP_URL)
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "email": "not-an-email",
                                  "password": "short"
                                }
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("VALIDATION_FAILED"))
                .andExpect(jsonPath("$.fieldErrors.email").isArray())
                .andExpect(jsonPath("$.fieldErrors.email").isNotEmpty())
                .andExpect(jsonPath("$.fieldErrors.password").isArray())
                .andExpect(jsonPath("$.fieldErrors.password").isNotEmpty());
    }

    private static String signupBody(String email) {
        return """
                {
                  "email": "%s",
                  "password": "%s"
                }
                """.formatted(email, TEST_PASSWORD);
    }
}