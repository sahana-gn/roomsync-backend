package com.roomsync.profile.service;

import com.roomsync.auth.entity.AccountStatus;
import com.roomsync.auth.entity.User;
import com.roomsync.auth.repository.UserRepository;
import com.roomsync.location.dto.AreaResponse;
import com.roomsync.location.entity.Area;
import com.roomsync.location.exception.InvalidAreaException;
import com.roomsync.location.repository.AreaRepository;
import com.roomsync.profile.dto.ProfileResponse;
import com.roomsync.profile.dto.UpsertProfileRequest;
import com.roomsync.profile.entity.Profile;
import com.roomsync.profile.exception.ProfileNotFoundException;
import com.roomsync.profile.repository.ProfileRepository;
import org.springframework.security.authentication.AuthenticationCredentialsNotFoundException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

@Service
@Transactional(readOnly = true)
public class ProfileService {

    private final UserRepository userRepository;
    private final ProfileRepository profileRepository;
    private final AreaRepository areaRepository;

    public ProfileService(
            UserRepository userRepository,
            ProfileRepository profileRepository,
            AreaRepository areaRepository
    ) {
        this.userRepository = userRepository;
        this.profileRepository = profileRepository;
        this.areaRepository = areaRepository;
    }

    public ProfileResponse getMyProfile(UUID authenticatedUserId) {
        User user = requireActiveUser(authenticatedUserId, false);

        Profile profile = profileRepository.findById(user.getId())
                .orElseThrow(ProfileNotFoundException::new);

        return toResponse(profile);
    }

    @Transactional
    public ProfileResponse upsertMyProfile(
            UUID authenticatedUserId,
            UpsertProfileRequest request
    ) {
        // Lock the always-present owner row, including when no profile exists yet.
        User user = requireActiveUser(authenticatedUserId, true);
        Area workArea = resolveWorkArea(request.workAreaId());

        Profile profile = profileRepository.findById(user.getId())
                .orElseGet(() -> new Profile(
                        user,
                        request.displayName(),
                        request.searchIntent()
                ));

        profile.updateDetails(
                request.displayName(),
                request.bio(),
                request.age(),
                request.hometown(),
                workArea,
                request.techPark(),
                request.searchIntent()
        );

        Profile savedProfile = profileRepository.saveAndFlush(profile);

        return toResponse(savedProfile);
    }

    private User requireActiveUser(UUID userId, boolean forUpdate) {
        if (userId == null) {
            throw authenticationRequired();
        }

        User user = (forUpdate
                ? userRepository.findByIdForUpdate(userId)
                : userRepository.findById(userId))
                .orElseThrow(ProfileService::authenticationRequired);

        if (user.getAccountStatus() != AccountStatus.ACTIVE) {
            throw authenticationRequired();
        }

        return user;
    }

    private Area resolveWorkArea(UUID workAreaId) {
        if (workAreaId == null) {
            return null;
        }

        return areaRepository.findById(workAreaId)
                .orElseThrow(InvalidAreaException::new);
    }

    private static AuthenticationCredentialsNotFoundException
    authenticationRequired() {
        return new AuthenticationCredentialsNotFoundException(
                "Please log in to access this resource."
        );
    }

    private static ProfileResponse toResponse(Profile profile) {
        Area workArea = profile.getWorkArea();

        AreaResponse workAreaResponse = workArea == null
                ? null
                : new AreaResponse(
                        workArea.getId(),
                        workArea.getCity(),
                        workArea.getName()
                );

        return new ProfileResponse(
                profile.getUserId(),
                profile.getDisplayName(),
                profile.getBio(),
                profile.getAge(),
                profile.getHometown(),
                workAreaResponse,
                profile.getTechPark(),
                profile.getSearchIntent(),
                profile.getSearchStatus(),
                profile.getCompletedAt(),
                profile.getLastActiveAt(),
                profile.getCreatedAt(),
                profile.getUpdatedAt()
        );
    }
}
