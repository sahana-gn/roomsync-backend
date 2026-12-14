package com.roomsync.common.exception;

import com.roomsync.auth.exception.EmailAlreadyRegisteredException;
import com.roomsync.auth.exception.InvalidCredentialsException;
import com.roomsync.location.exception.InvalidAreaException;
import com.roomsync.profile.exception.ProfileNotFoundException;
import org.hibernate.exception.ConstraintViolationException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import java.time.Instant;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@RestControllerAdvice
public class ApiExceptionHandler {

    private static final Logger log =
            LoggerFactory.getLogger(ApiExceptionHandler.class);

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ApiError> handleValidation(
            MethodArgumentNotValidException exception
    ) {
        Map<String, List<String>> fieldErrors = new LinkedHashMap<>();

        for (var error : exception.getBindingResult().getFieldErrors()) {
            String message = error.getDefaultMessage();

            fieldErrors
                    .computeIfAbsent(
                            error.getField(),
                            field -> new ArrayList<>()
                    )
                    .add(message != null ? message : "Invalid value");
        }

        return buildError(
                HttpStatus.BAD_REQUEST,
                "VALIDATION_FAILED",
                "Please check the submitted fields.",
                fieldErrors
        );
    }

    @ExceptionHandler(EmailAlreadyRegisteredException.class)
    public ResponseEntity<ApiError> handleDuplicateEmail() {
        return buildError(
                HttpStatus.CONFLICT,
                "EMAIL_ALREADY_REGISTERED",
                "An account with this email already exists.",
                Map.of()
        );
    }

    @ExceptionHandler(InvalidCredentialsException.class)
    public ResponseEntity<ApiError> handleInvalidCredentials() {
        return buildError(
                HttpStatus.UNAUTHORIZED,
                "INVALID_CREDENTIALS",
                "Invalid email or password.",
                Map.of()
        );
    }

    @ExceptionHandler(ProfileNotFoundException.class)
    public ResponseEntity<ApiError> handleProfileNotFound() {
        return buildError(
                HttpStatus.NOT_FOUND,
                "PROFILE_NOT_FOUND",
                "Your profile has not been created yet.",
                Map.of()
        );
    }

    @ExceptionHandler(InvalidAreaException.class)
    public ResponseEntity<ApiError> handleInvalidArea() {
        return buildError(
                HttpStatus.BAD_REQUEST,
                "INVALID_AREA",
                "The selected work area does not exist.",
                Map.of(
                        "workAreaId",
                        List.of("Select an existing work area.")
                )
        );
    }

    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ResponseEntity<ApiError> handleMalformedBody() {
        return buildError(
                HttpStatus.BAD_REQUEST,
                "INVALID_REQUEST_BODY",
                "Request body must be valid JSON with the expected field types.",
                Map.of()
        );
    }

    @ExceptionHandler(DataIntegrityViolationException.class)
    public ResponseEntity<ApiError> handleDatabaseConstraint(
            DataIntegrityViolationException exception
    ) {
        for (
                Throwable cause = exception;
                cause != null;
                cause = cause.getCause()
        ) {
            if (cause instanceof ConstraintViolationException violation
                    && "23505".equals(violation.getSQLState())
                    && "uq_users_email".equals(violation.getConstraintName())) {
                return handleDuplicateEmail();
            }
        }

        log.error("Unexpected database integrity error", exception);

        return buildError(
                HttpStatus.INTERNAL_SERVER_ERROR,
                "INTERNAL_ERROR",
                "The request could not be completed.",
                Map.of()
        );
    }

    private ResponseEntity<ApiError> buildError(
            HttpStatus status,
            String code,
            String message,
            Map<String, List<String>> fieldErrors
    ) {
        ApiError error = new ApiError(
                Instant.now(),
                status.value(),
                code,
                message,
                fieldErrors
        );

        return ResponseEntity.status(status).body(error);
    }
}