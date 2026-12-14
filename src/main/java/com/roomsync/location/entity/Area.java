package com.roomsync.location.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.util.Objects;
import java.util.UUID;

@Entity
@Table(name = "areas")
public class Area {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    @Column(name = "id", nullable = false, updatable = false)
    private UUID id;

    @Column(name = "city", nullable = false, length = 80)
    private String city;

    @Column(name = "name", nullable = false, length = 120)
    private String name;

    protected Area() {
    }

    public Area(String city, String name) {
        this.city = Objects.requireNonNull(city, "city is required")
                .trim();

        this.name = Objects.requireNonNull(name, "name is required")
                .trim();
    }

    public UUID getId() {
        return id;
    }

    public String getCity() {
        return city;
    }

    public String getName() {
        return name;
    }
}