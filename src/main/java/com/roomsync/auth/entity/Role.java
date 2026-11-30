package com.roomsync.auth.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Table(name = "roles")
public class Role {

    @Id
    @Column(name = "id", nullable = false, updatable = false)
    private Short id;

    @Column(
            name = "name",
            nullable = false,
            unique = true,
            length = 20,
            updatable = false
    )
    private String name;

    protected Role() {
    }

    public Short getId() {
        return id;
    }

    public String getName() {
        return name;
    }
}