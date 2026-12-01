package com.roomsync.auth.service;

import com.roomsync.auth.dto.SignupRequest;
import com.roomsync.auth.dto.SignupResponse;
import com.roomsync.auth.entity.Role;
import com.roomsync.auth.entity.User;
import com.roomsync.auth.entity.UserRole;
import com.roomsync.auth.exception.EmailAlreadyRegisteredException;
import com.roomsync.auth.repository.RoleRepository;
import com.roomsync.auth.repository.UserRepository;
import com.roomsync.auth.repository.UserRoleRepository;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Locale;

@Service
public class SignupService {

    private final UserRepository userRepository;
    private final RoleRepository roleRepository;
    private final UserRoleRepository userRoleRepository;
    private final PasswordEncoder passwordEncoder;

    public SignupService(
            UserRepository userRepository,
            RoleRepository roleRepository,
            UserRoleRepository userRoleRepository,
            PasswordEncoder passwordEncoder
    ) {
        this.userRepository = userRepository;
        this.roleRepository = roleRepository;
        this.userRoleRepository = userRoleRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @Transactional
    public SignupResponse signup(SignupRequest request) {
        String email = request.email()
                .trim()
                .toLowerCase(Locale.ROOT);

        if (userRepository.existsByEmail(email)) {
            throw new EmailAlreadyRegisteredException();
        }

        Role role = roleRepository.findByName("USER")
                .orElseThrow(() ->
                        new IllegalStateException(
                                "Required USER role is missing"
                        )
                );

        String passwordHash = passwordEncoder.encode(request.password());

        User user = userRepository.save(
                new User(email, passwordHash)
        );

        userRoleRepository.save(
                new UserRole(user, role)
        );

        return new SignupResponse(
                user.getId(),
                user.getEmail(),
                user.getAccountStatus(),
                user.getCreatedAt()
        );
    }
}