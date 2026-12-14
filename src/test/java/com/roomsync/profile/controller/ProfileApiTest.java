package com.roomsync.profile.controller;

import com.roomsync.auth.entity.User;
import com.roomsync.auth.repository.UserRepository;
import com.roomsync.location.entity.Area;
import com.roomsync.profile.repository.ProfileRepository;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class ProfileApiTest {

    private static final String URL = "/api/v1/profile/me";

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private ProfileRepository profileRepository;

    @Autowired
    private EntityManager entityManager;

    @Test
    void requiresAuthentication() throws Exception {
        mockMvc.perform(get(URL)).andExpect(status().isUnauthorized());
        mockMvc.perform(put(URL).with(csrf()).contentType(MediaType.APPLICATION_JSON)
                        .content(basicBody("Test Profile")))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void returnsNotFoundBeforeProfileCreation() throws Exception {
        var owner = createUser();
        mockMvc.perform(get(URL).with(user(owner.getId().toString())))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("PROFILE_NOT_FOUND"));
    }

    @Test
    void createsPersistsAndReadsProfileWithWorkArea() throws Exception {
        var owner = createUser();
        var area = new Area("Bengaluru", "Test Area " + UUID.randomUUID());
        entityManager.persist(area);
        entityManager.flush();

        mockMvc.perform(put(URL).with(user(owner.getId().toString())).with(csrf())
                        .contentType(MediaType.APPLICATION_JSON).content("""
                                {"displayName":"  Test Profile  ","bio":"  Test bio  ",
                                 "age":27,"hometown":"  Test Town  ","techPark":"  Test Park  ",
                                 "workAreaId":"%s","searchIntent":"NEED_ROOM"}
                                """.formatted(area.getId())))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.userId").value(owner.getId().toString()))
                .andExpect(jsonPath("$.displayName").value("Test Profile"))
                .andExpect(jsonPath("$.bio").value("Test bio"))
                .andExpect(jsonPath("$.searchStatus").value("PAUSED"))
                .andExpect(jsonPath("$.createdAt").isNotEmpty())
                .andExpect(jsonPath("$.updatedAt").isNotEmpty())
                .andExpect(jsonPath("$.lastActiveAt").isNotEmpty())
                .andExpect(jsonPath("$.passwordHash").doesNotExist())
                .andExpect(jsonPath("$.email").doesNotExist());

        entityManager.clear();
        var persisted = profileRepository.findById(owner.getId()).orElseThrow();
        assertThat(persisted.getWorkArea().getId()).isEqualTo(area.getId());
        assertThat(persisted.getAge()).isEqualTo((short) 27);

        mockMvc.perform(get(URL).with(user(owner.getId().toString())))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.workArea.id").value(area.getId().toString()))
                .andExpect(jsonPath("$.workArea.city").value("Bengaluru"));
    }

    @Test
    void replacesOptionalDetailsWithoutCreatingAnotherProfile() throws Exception {
        var owner = createUser();
        mockMvc.perform(put(URL).with(user(owner.getId().toString())).with(csrf())
                        .contentType(MediaType.APPLICATION_JSON).content("""
                                {"displayName":"Original","bio":"Test bio","age":27,
                                 "hometown":"Test Town","techPark":"Test Park","searchIntent":"NEED_ROOM"}
                                """))
                .andExpect(status().isOk());
        entityManager.clear();
        var original = profileRepository.findById(owner.getId()).orElseThrow();
        var originalCreatedAt = original.getCreatedAt();
        entityManager.clear();

        mockMvc.perform(put(URL).with(user(owner.getId().toString())).with(csrf())
                        .contentType(MediaType.APPLICATION_JSON).content("""
                                {"displayName":"Updated","searchIntent":"HAVE_ROOM"}
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.userId").value(owner.getId().toString()))
                .andExpect(jsonPath("$.searchIntent").value("HAVE_ROOM"));
        entityManager.clear();
        var updated = profileRepository.findById(owner.getId()).orElseThrow();
        assertThat(updated.getDisplayName()).isEqualTo("Updated");
        assertThat(updated.getCreatedAt()).isEqualTo(originalCreatedAt);
        assertThat(updated.getBio()).isNull();
        assertThat(updated.getAge()).isNull();
        assertThat(updated.getHometown()).isNull();
        assertThat(updated.getWorkArea()).isNull();
        assertThat(updated.getTechPark()).isNull();
    }

    @Test
    void rejectsInvalidAreaWithoutCreatingProfile() throws Exception {
        var owner = createUser();
        mockMvc.perform(put(URL).with(user(owner.getId().toString())).with(csrf())
                        .contentType(MediaType.APPLICATION_JSON).content("""
                                {"displayName":"Test Profile","searchIntent":"NEED_ROOM","workAreaId":"%s"}
                                """.formatted(UUID.randomUUID())))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("INVALID_AREA"))
                .andExpect(jsonPath("$.fieldErrors.workAreaId").isNotEmpty());
        assertThat(profileRepository.findById(owner.getId())).isEmpty();
    }

    @Test
    void validatesRequiredFieldsAndRequiresCsrf() throws Exception {
        var owner = createUser();
        mockMvc.perform(put(URL).with(user(owner.getId().toString())).with(csrf())
                        .contentType(MediaType.APPLICATION_JSON).content("""
                                {"displayName":" ","age":0}
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors.displayName").isNotEmpty())
                .andExpect(jsonPath("$.fieldErrors.age").isNotEmpty())
                .andExpect(jsonPath("$.fieldErrors.searchIntent").isNotEmpty());
        mockMvc.perform(put(URL).with(user(owner.getId().toString()))
                        .contentType(MediaType.APPLICATION_JSON).content(basicBody("Test Profile")))
                .andExpect(status().isForbidden());
    }

    @Test
    void keepsEachUsersProfileSeparate() throws Exception {
        var first = createUser();
        var second = createUser();
        mockMvc.perform(put(URL).with(user(first.getId().toString())).with(csrf())
                        .contentType(MediaType.APPLICATION_JSON).content(basicBody("First Profile")))
                .andExpect(status().isOk());
        mockMvc.perform(get(URL).with(user(second.getId().toString())))
                .andExpect(status().isNotFound());
        mockMvc.perform(put(URL).with(user(second.getId().toString())).with(csrf())
                        .contentType(MediaType.APPLICATION_JSON).content(basicBody("Second Profile")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.userId").value(second.getId().toString()));
        entityManager.clear();
        assertThat(profileRepository.findById(first.getId()).orElseThrow().getDisplayName())
                .isEqualTo("First Profile");
        assertThat(profileRepository.findById(second.getId()).orElseThrow().getDisplayName())
                .isEqualTo("Second Profile");
    }

    private User createUser() {
        return userRepository.saveAndFlush(new User(
                "profile-" + UUID.randomUUID() + "@example.test", "unused-test-hash"));
    }

    private static String basicBody(String displayName) {
        return """
                {"displayName":"%s","searchIntent":"NEED_ROOM"}
                """.formatted(displayName);
    }
}
