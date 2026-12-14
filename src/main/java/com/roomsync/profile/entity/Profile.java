package com.roomsync.profile.entity;

import com.roomsync.auth.entity.User;
import com.roomsync.location.entity.Area;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.MapsId;
import jakarta.persistence.OneToOne;
import jakarta.persistence.PrePersist;
import jakarta.persistence.PreUpdate;
import jakarta.persistence.Table;

import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

@Entity
@Table(name = "profiles")
public class Profile {

    @Id
    @Column(name = "user_id", nullable = false, updatable = false)
    private UUID userId;

    @MapsId
    @OneToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id", nullable = false, updatable = false)
    private User user;

    @Column(name = "display_name", nullable = false, length = 80)
    private String displayName;

    @Column(name = "bio", length = 1000)
    private String bio;

    @Column(name = "age")
    private Short age;

    @Column(name = "hometown", length = 120)
    private String hometown;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "work_area_id")
    private Area workArea;

    @Column(name = "tech_park", length = 150)
    private String techPark;

    @Enumerated(EnumType.STRING)
    @Column(name = "search_intent", nullable = false, length = 16)
    private SearchIntent searchIntent;

    @Enumerated(EnumType.STRING)
    @Column(name = "search_status", nullable = false, length = 16)
    private SearchStatus searchStatus = SearchStatus.PAUSED;

    @Column(name = "completed_at")
    private Instant completedAt;

    @Column(name = "last_active_at", nullable = false)
    private Instant lastActiveAt;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    protected Profile() {
    }

    public Profile(
            User user,
            String displayName,
            SearchIntent searchIntent
    ) {
        this.user = Objects.requireNonNull(user, "user is required");

        updateDetails(
                displayName,
                null,
                null,
                null,
                null,
                null,
                searchIntent
        );
    }

    public void updateDetails(
            String displayName,
            String bio,
            Short age,
            String hometown,
            Area workArea,
            String techPark,
            SearchIntent searchIntent
    ) {
        String normalizedName = Objects.requireNonNull(
                displayName,
                "displayName is required"
        ).trim();

        if (normalizedName.isEmpty()) {
            throw new IllegalArgumentException(
                    "displayName must not be blank"
            );
        }

        if (age != null && (age < 1 || age > 120)) {
            throw new IllegalArgumentException(
                    "age must be between 1 and 120"
            );
        }

        SearchIntent requiredIntent = Objects.requireNonNull(
                searchIntent,
                "searchIntent is required"
        );

        this.displayName = normalizedName;
        this.bio = normalizeOptional(bio);
        this.age = age;
        this.hometown = normalizeOptional(hometown);
        this.workArea = workArea;
        this.techPark = normalizeOptional(techPark);
        this.searchIntent = requiredIntent;
    }

    @PrePersist
    private void onCreate() {
        Instant now = Instant.now();

        this.createdAt = now;
        this.updatedAt = now;
        this.lastActiveAt = now;
    }

    @PreUpdate
    private void onUpdate() {
        this.updatedAt = Instant.now();
    }

    private static String normalizeOptional(String value) {
        if (value == null) {
            return null;
        }

        String normalized = value.trim();

        return normalized.isEmpty() ? null : normalized;
    }

    public UUID getUserId() {
        return userId;
    }

    public User getUser() {
        return user;
    }

    public String getDisplayName() {
        return displayName;
    }

    public String getBio() {
        return bio;
    }

    public Short getAge() {
        return age;
    }

    public String getHometown() {
        return hometown;
    }

    public Area getWorkArea() {
        return workArea;
    }

    public String getTechPark() {
        return techPark;
    }

    public SearchIntent getSearchIntent() {
        return searchIntent;
    }

    public SearchStatus getSearchStatus() {
        return searchStatus;
    }

    public Instant getCompletedAt() {
        return completedAt;
    }

    public Instant getLastActiveAt() {
        return lastActiveAt;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public Instant getUpdatedAt() {
        return updatedAt;
    }
}