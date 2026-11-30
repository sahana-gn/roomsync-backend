package com.roomsync.auth.repository;

import com.roomsync.auth.entity.AccountStatus;
import com.roomsync.auth.entity.User;
import com.roomsync.auth.entity.UserRole;
import com.roomsync.auth.entity.UserRoleId;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;

import java.util.Locale;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest
@Transactional
class UserRoleRepositoryTest {

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private RoleRepository roleRepository;

    @Autowired
    private UserRoleRepository userRoleRepository;

    @PersistenceContext
    private EntityManager entityManager;

    @Test
    void savesUserAndReadsAssignedRole() {
        String email = "  Person-" + UUID.randomUUID() + "@EXAMPLE.TEST  ";
        String normalizedEmail = email.trim().toLowerCase(Locale.ROOT);

        // Persistence test fixture, not a usable login password hash.
        User user = userRepository.saveAndFlush(
                new User(email, "persistence-test-placeholder")
        );

        var role = roleRepository.findByName("USER").orElseThrow();

        userRoleRepository.saveAndFlush(new UserRole(user, role));

        UUID userId = user.getId();
        Short roleId = role.getId();

        entityManager.clear();

        User storedUser = userRepository.findByEmail(normalizedEmail)
                .orElseThrow();

        assertThat(storedUser.getId()).isEqualTo(userId);
        assertThat(storedUser.getAccountStatus())
                .isEqualTo(AccountStatus.ACTIVE);
        assertThat(storedUser.getCreatedAt()).isNotNull();
        assertThat(storedUser.getUpdatedAt()).isNotNull();

        var assignments = userRoleRepository.findAllByUser_Id(userId);

        assertThat(assignments).hasSize(1);

        UserRole assignment = assignments.getFirst();

        assertThat(assignment.getId())
                .isEqualTo(new UserRoleId(userId, roleId));
        assertThat(assignment.getRole().getName()).isEqualTo("USER");
        assertThat(assignment.getAssignedAt()).isNotNull();
    }
}