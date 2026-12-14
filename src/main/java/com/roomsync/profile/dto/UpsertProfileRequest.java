package com.roomsync.profile.dto;

import com.roomsync.profile.entity.SearchIntent;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.util.UUID;

public record UpsertProfileRequest(

        @NotBlank(message = "Display name is required")
        @Size(
                max = 80,
                message = "Display name must not exceed 80 characters"
        )
        String displayName,

        @Size(
                max = 1000,
                message = "Bio must not exceed 1000 characters"
        )
        String bio,

        @Min(value = 1, message = "Age must be at least 1")
        @Max(value = 120, message = "Age must not exceed 120")
        Short age,

        @Size(
                max = 120,
                message = "Hometown must not exceed 120 characters"
        )
        String hometown,

        UUID workAreaId,

        @Size(
                max = 150,
                message = "Tech park must not exceed 150 characters"
        )
        String techPark,

        @NotNull(message = "Search intent is required")
        SearchIntent searchIntent

) {
}