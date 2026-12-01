package com.roomsync.auth.dto;

import com.roomsync.auth.entity.AccountStatus;

import java.time.Instant;
import java.util.UUID;

public record SignupResponse(
        UUID id,
        String email,
        AccountStatus accountStatus,
        Instant createdAt
) {
}