package com.roomsync.auth.service;

import com.roomsync.auth.dto.LoginRequest;
import com.roomsync.auth.dto.LoginResponse;
import com.roomsync.auth.entity.AccountStatus;
import com.roomsync.auth.entity.User;
import com.roomsync.auth.exception.InvalidCredentialsException;
import com.roomsync.auth.repository.UserRepository;
import com.roomsync.auth.repository.UserRoleRepository;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Locale;
import java.util.UUID;

@Service
public class LoginService {

    private final UserRepository userRepository;
    private final UserRoleRepository userRoleRepository;
    private final PasswordEncoder passwordEncoder;
    private final String dummyPasswordHash;

    public LoginService(
            UserRepository userRepository,
            UserRoleRepository userRoleRepository,
            PasswordEncoder passwordEncoder
    ) {
        this.userRepository = userRepository;
        this.userRoleRepository = userRoleRepository;
        this.passwordEncoder = passwordEncoder;

        this.dummyPasswordHash =
                passwordEncoder.encode(UUID.randomUUID().toString());
    }

    @Transactional(readOnly = true)
    public LoginResponse login(LoginRequest request) {
        String email = request.email()
                .trim()
                .toLowerCase(Locale.ROOT);

        var existingUser = userRepository.findByEmail(email);

        String storedHash = existingUser
                .map(User::getPasswordHash)
                .orElse(dummyPasswordHash);

        boolean passwordMatches = passwordEncoder.matches(
                request.password(),
                storedHash
        );

        if (existingUser.isEmpty() || !passwordMatches) {
            throw new InvalidCredentialsException();
        }

        User user = existingUser.orElseThrow();

        if (user.getAccountStatus() != AccountStatus.ACTIVE) {
            throw new InvalidCredentialsException();
        }

        var roles = userRoleRepository.findAllByUser_Id(user.getId())
                .stream()
                .map(assignment -> assignment.getRole().getName())
                .sorted()
                .toList();

        return new LoginResponse(
                user.getId(),
                user.getEmail(),
                roles
        );
    }
}