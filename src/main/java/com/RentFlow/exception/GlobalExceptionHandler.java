package com.RentFlow.exception;

import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.Map;

import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import com.RentFlow.response.ErrorResponse;

@RestControllerAdvice
public class GlobalExceptionHandler {

    // =========================================================
    // 403 - CUSTOM BUSINESS ACCESS DENIED
    // =========================================================

    @ExceptionHandler(AccessDeniedException.class)
    public ResponseEntity<ErrorResponse>
            handleCustomAccessDeniedException(
                    AccessDeniedException ex) {

        return buildErrorResponse(
                ex.getMessage(),
                HttpStatus.FORBIDDEN);
    }

    // =========================================================
    // 403 - SPRING SECURITY ACCESS DENIED
    // =========================================================

    @ExceptionHandler(
            org.springframework.security.access.AccessDeniedException.class)
    public ResponseEntity<ErrorResponse>
            handleSpringSecurityAccessDenied(
                    org.springframework.security.access.AccessDeniedException ex) {

        return buildErrorResponse(
                "Access denied",
                HttpStatus.FORBIDDEN);
    }

    // =========================================================
    // 409 - EMAIL ALREADY EXISTS
    // =========================================================

    @ExceptionHandler(EmailAlreadyExistsException.class)
    public ResponseEntity<ErrorResponse>
            handleEmailAlreadyExists(
                    EmailAlreadyExistsException ex) {

        return buildErrorResponse(
                ex.getMessage(),
                HttpStatus.CONFLICT);
    }

    // =========================================================
    // 409 - PHONE ALREADY EXISTS
    // =========================================================

    @ExceptionHandler(PhoneAlreadyExistsException.class)
    public ResponseEntity<ErrorResponse>
            handlePhoneAlreadyExists(
                    PhoneAlreadyExistsException ex) {

        return buildErrorResponse(
                ex.getMessage(),
                HttpStatus.CONFLICT);
    }

    // =========================================================
    // 404 - RESOURCE NOT FOUND
    // =========================================================

    @ExceptionHandler(ResourceNotFoundException.class)
    public ResponseEntity<ErrorResponse>
            handleResourceNotFound(
                    ResourceNotFoundException ex) {

        return buildErrorResponse(
                ex.getMessage(),
                HttpStatus.NOT_FOUND);
    }

    // =========================================================
    // 400 - BAD REQUEST
    // =========================================================

    @ExceptionHandler(BadRequestException.class)
    public ResponseEntity<ErrorResponse>
            handleBadRequestException(
                    BadRequestException ex) {

        return buildErrorResponse(
                ex.getMessage(),
                HttpStatus.BAD_REQUEST);
    }

    // =========================================================
    // 400 - BUSINESS RULE VIOLATION
    // =========================================================

    @ExceptionHandler(BusinessException.class)
    public ResponseEntity<ErrorResponse>
            handleBusinessException(
                    BusinessException ex) {

        return buildErrorResponse(
                ex.getMessage(),
                HttpStatus.BAD_REQUEST);
    }

    // =========================================================
    // 401 - INVALID CREDENTIALS
    // =========================================================

    @ExceptionHandler(BadCredentialsException.class)
    public ResponseEntity<ErrorResponse>
            handleBadCredentials(
                    BadCredentialsException ex) {

        return buildErrorResponse(
                "Invalid email or password",
                HttpStatus.UNAUTHORIZED);
    }

    // =========================================================
    // 401 - CUSTOM INVALID CREDENTIALS
    // =========================================================

    @ExceptionHandler(InvalidCredentialsException.class)
    public ResponseEntity<ErrorResponse>
            handleInvalidCredentials(
                    InvalidCredentialsException ex) {

        return buildErrorResponse(
                "Invalid email or password",
                HttpStatus.UNAUTHORIZED);
    }

    // =========================================================
    // 400 - VALIDATION ERROR
    // =========================================================

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ErrorResponse>
            handleValidationException(
                    MethodArgumentNotValidException ex) {

        Map<String, String> errors =
                new LinkedHashMap<>();

        ex.getBindingResult()
                .getFieldErrors()
                .forEach(error ->
                        errors.put(
                                error.getField(),
                                error.getDefaultMessage()
                        )
                );

        ErrorResponse response =
                new ErrorResponse(
                        false,
                        "Validation failed",
                        HttpStatus.BAD_REQUEST.value(),
                        LocalDateTime.now(),
                        errors
                );

        return ResponseEntity
                .status(HttpStatus.BAD_REQUEST)
                .body(response);
    }

    // =========================================================
    // 400 - SUBSCRIPTION LIMIT
    // =========================================================

    @ExceptionHandler(SubscriptionLimitExceededException.class)
    public ResponseEntity<ErrorResponse>
            handleSubscriptionLimitExceeded(
                    SubscriptionLimitExceededException ex) {

        return buildErrorResponse(
                ex.getMessage(),
                HttpStatus.BAD_REQUEST);
    }

    // =========================================================
    // 409 - DUPLICATE RESOURCE
    // =========================================================

    @ExceptionHandler(DuplicateResourceException.class)
    public ResponseEntity<ErrorResponse>
            handleDuplicateResourceException(
                    DuplicateResourceException ex) {

        return buildErrorResponse(
                ex.getMessage(),
                HttpStatus.CONFLICT);
    }

    // =========================================================
    // 500 - UNEXPECTED ERROR
    // =========================================================

    @ExceptionHandler(Exception.class)
    public ResponseEntity<ErrorResponse>
            handleGenericException(
                    Exception ex) {

        /*
         * Never expose internal exception details
         * to the client.
         */

        return buildErrorResponse(
                "An unexpected error occurred.",
                HttpStatus.INTERNAL_SERVER_ERROR);
    }

    // =========================================================
    // COMMON ERROR BUILDER
    // =========================================================

    private ResponseEntity<ErrorResponse>
            buildErrorResponse(
                    String message,
                    HttpStatus status) {

        ErrorResponse error =
                new ErrorResponse(
                        false,
                        message,
                        status.value(),
                        LocalDateTime.now());

        return ResponseEntity
                .status(status)
                .body(error);
    }
    

    // =========================================================
    // 409 - DATABASE INTEGRITY CONFLICT
    // =========================================================

    @ExceptionHandler(DataIntegrityViolationException.class)
    public ResponseEntity<ErrorResponse>
            handleDataIntegrityViolation(
                    DataIntegrityViolationException ex) {

        return buildErrorResponse(
                "The operation conflicts with existing data "
                + "or violates a data integrity rule.",
                HttpStatus.CONFLICT);
    }

}