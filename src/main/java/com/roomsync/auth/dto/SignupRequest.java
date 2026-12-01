package com.roomsync.auth.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record SignupRequest(

        @NotBlank(message = "Email is required")
        @Email(message = "Enter a valid email address")
        @Size(max = 254, message = "Email must not exceed 254 characters")
        String email,

        @NotBlank(message = "Password is required")
        @Size(
                min = 15,
                max = 128,
                message = "Password must be between 15 and 128 characters"
        )
        String password

) {

    @Override
    public String toString() {
        return "SignupRequest[password=REDACTED]";
    }
}