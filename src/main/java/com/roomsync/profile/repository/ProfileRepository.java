package com.roomsync.profile.repository;

import com.roomsync.profile.entity.Profile;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;
import java.util.UUID;

public interface ProfileRepository
        extends JpaRepository<Profile, UUID> {

    @Override
    @EntityGraph(attributePaths = "workArea")
    Optional<Profile> findById(UUID userId);
}