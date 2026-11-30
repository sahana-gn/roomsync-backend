package com.roomsync.auth.repository;

import com.roomsync.auth.entity.Role;
import org.springframework.data.repository.Repository;

import java.util.List;
import java.util.Optional;

public interface RoleRepository extends Repository<Role, Short> {

    Optional<Role> findById(Short id);

    Optional<Role> findByName(String name);

    List<Role> findAll();
}