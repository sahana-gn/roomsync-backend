package com.roomsync.location.repository;

import com.roomsync.location.entity.Area;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.repository.Repository;

import java.util.Optional;
import java.util.UUID;

public interface AreaRepository extends Repository<Area, UUID> {

    Optional<Area> findById(UUID id);

    Page<Area> findByCityIgnoreCaseAndNameStartingWithIgnoreCase(
            String city,
            String name,
            Pageable pageable
    );
}