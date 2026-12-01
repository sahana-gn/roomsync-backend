package com.roomsync.auth.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.crypto.argon2.Argon2PasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;

@Configuration(proxyBeanMethods = false)
public class PasswordConfig {

    @Bean
    public PasswordEncoder passwordEncoder() {
        return new Argon2PasswordEncoder(
                16,        // Salt length in bytes
                32,        // Hash length in bytes
                1,         // Parallelism
                19 * 1024, // Memory in KiB: 19 MiB
                2          // Iterations
        );
    }
}