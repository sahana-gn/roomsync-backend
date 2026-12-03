package com.roomsync.auth.service;

import com.roomsync.auth.dto.LoginResponse;
import com.roomsync.auth.entity.AccountStatus;
import com.roomsync.auth.exception.InvalidCredentialsException;
import com.roomsync.auth.repository.UserRepository;
import com.roomsync.auth.repository.UserRoleRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

@Service
public class CurrentUserService {

    private final UserRepository userRepository;
    private final UserRoleRepository userRoleRepository;

    public CurrentUserService(
            UserRepository userRepository,
            UserRoleRepository userRoleRepository
    ) {
        this.userRepository = userRepository;
        this.userRoleRepository = userRoleRepository;
    }

    @Transactional(readOnly = true)
    public LoginResponse getCurrentUser(UUID userId) {
        var user = userRepository.findById(userId)
                .orElseThrow(InvalidCredentialsException::new);

        if (user.getAccountStatus() != AccountStatus.ACTIVE) {
            throw new InvalidCredentialsException();
        }

        var roles = userRoleRepository.findAllByUser_Id(userId)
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