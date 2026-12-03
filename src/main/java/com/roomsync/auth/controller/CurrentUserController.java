package com.roomsync.auth.controller;

import com.roomsync.auth.dto.LoginResponse;
import com.roomsync.auth.service.CurrentUserService;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;

@RestController
@RequestMapping("/api/v1/auth")
public class CurrentUserController {

    private final CurrentUserService currentUserService;

    public CurrentUserController(CurrentUserService currentUserService) {
        this.currentUserService = currentUserService;
    }

    @GetMapping("/me")
    public LoginResponse me(Authentication authentication) {
        UUID userId = UUID.fromString(authentication.getName());

        return currentUserService.getCurrentUser(userId);
    }
}