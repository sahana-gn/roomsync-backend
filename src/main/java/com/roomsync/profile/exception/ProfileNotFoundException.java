package com.roomsync.profile.exception;

public class ProfileNotFoundException extends RuntimeException {

    public ProfileNotFoundException() {
        super("Your profile has not been created yet.");
    }
}