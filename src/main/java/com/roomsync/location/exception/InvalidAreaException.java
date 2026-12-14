package com.roomsync.location.exception;

public class InvalidAreaException extends RuntimeException {

    public InvalidAreaException() {
        super("The selected work area does not exist.");
    }
}