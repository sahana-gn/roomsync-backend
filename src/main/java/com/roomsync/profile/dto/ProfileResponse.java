package com.roomsync.profile.dto;

import com.roomsync.location.dto.AreaResponse;
import com.roomsync.profile.entity.SearchIntent;
import com.roomsync.profile.entity.SearchStatus;

import java.time.Instant;
import java.util.UUID;

public record ProfileResponse(
        UUID userId,
        String displayName,
        String bio,
        Short age,
        String hometown,
        AreaResponse workArea,
        String techPark,
        SearchIntent searchIntent,
        SearchStatus searchStatus,
        Instant completedAt,
        Instant lastActiveAt,
        Instant createdAt,
        Instant updatedAt
) {
}