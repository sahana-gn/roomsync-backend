package com.roomsync.auth.controller;

import com.roomsync.auth.dto.LoginRequest;
import com.roomsync.auth.dto.LoginResponse;
import com.roomsync.auth.dto.SignupRequest;
import com.roomsync.auth.dto.SignupResponse;
import com.roomsync.auth.service.LoginService;
import com.roomsync.auth.service.SignupService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/auth")
public class AuthController {

    private final SignupService signupService;
    private final LoginService loginService;

    public AuthController(
            SignupService signupService,
            LoginService loginService
    ) {
        this.signupService = signupService;
        this.loginService = loginService;
    }

    @PostMapping("/signup")
    public ResponseEntity<SignupResponse> signup(
            @Valid @RequestBody SignupRequest request
    ) {
        SignupResponse response = signupService.signup(request);

        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(response);
    }

    @PostMapping("/login")
    public ResponseEntity<LoginResponse> login(
            @Valid @RequestBody LoginRequest request
    ) {
        LoginResponse response = loginService.login(request);

        return ResponseEntity.ok(response);
    }
}