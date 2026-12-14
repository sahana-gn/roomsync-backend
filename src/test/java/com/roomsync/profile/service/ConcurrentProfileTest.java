package com.roomsync.profile.service;

import com.roomsync.auth.entity.User;
import com.roomsync.auth.repository.UserRepository;
import com.roomsync.profile.dto.ProfileResponse;
import com.roomsync.profile.dto.UpsertProfileRequest;
import com.roomsync.profile.entity.SearchIntent;
import com.roomsync.profile.repository.ProfileRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import java.util.UUID;
import java.util.concurrent.Callable;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest
class ConcurrentProfileTest {

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private ProfileRepository profileRepository;

    @Autowired
    private ProfileService profileService;

    @Test
    void simultaneousFirstSavesBothSucceedForTheSameOwner() throws Exception {
        var owner = userRepository.saveAndFlush(new User(
                "concurrent-profile-" + UUID.randomUUID() + "@example.test", "unused-test-hash"));
        try {
            var ready = new CountDownLatch(2);
            var start = new CountDownLatch(1);
            try (var workers = Executors.newFixedThreadPool(2)) {
                Callable<ProfileResponse> save = () -> {
                    ready.countDown();
                    if (!start.await(10, TimeUnit.SECONDS)) {
                        throw new IllegalStateException("Concurrent save did not start");
                    }
                    return profileService.upsertMyProfile(owner.getId(), new UpsertProfileRequest(
                            "Concurrent Profile", null, null, null, null, null, SearchIntent.NEED_ROOM));
                };
                var first = workers.submit(save);
                var second = workers.submit(save);
                boolean bothReady = ready.await(10, TimeUnit.SECONDS);
                start.countDown();
                assertThat(bothReady).isTrue();
                assertThat(first.get(15, TimeUnit.SECONDS).userId()).isEqualTo(owner.getId());
                assertThat(second.get(15, TimeUnit.SECONDS).userId()).isEqualTo(owner.getId());
            }
            assertThat(profileRepository.findById(owner.getId())).isPresent();
        } finally {
            userRepository.deleteById(owner.getId());
        }
    }
}
