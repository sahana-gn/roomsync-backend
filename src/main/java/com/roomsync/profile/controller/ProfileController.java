package com.roomsync.profile.controller;

import com.roomsync.profile.dto.ProfileResponse;
import com.roomsync.profile.dto.UpsertProfileRequest;
import com.roomsync.profile.service.ProfileService;
import jakarta.validation.Valid;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;

@RestController
@RequestMapping("/api/v1/profile")
public class ProfileController {

    private final ProfileService profileService;

    public ProfileController(ProfileService profileService) {
        this.profileService = profileService;
    }

    @GetMapping("/me")
    public ProfileResponse getMyProfile(
            Authentication authentication
    ) {
        UUID authenticatedUserId =
                UUID.fromString(authentication.getName());

        return profileService.getMyProfile(authenticatedUserId);
    }

    @PutMapping("/me")
    public ProfileResponse upsertMyProfile(
            Authentication authentication,
            @Valid @RequestBody UpsertProfileRequest request
    ) {
        UUID authenticatedUserId =
                UUID.fromString(authentication.getName());

        return profileService.upsertMyProfile(
                authenticatedUserId,
                request
        );
    }
}