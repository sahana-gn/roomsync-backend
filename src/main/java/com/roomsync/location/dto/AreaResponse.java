package com.roomsync.location.dto;

import java.util.UUID;

public record AreaResponse(
        UUID id,
        String city,
        String name
) {
}