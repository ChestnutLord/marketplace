package com.dimidev.marketplace.advice;

import com.dimidev.marketplace.exception.ApiException;
import com.dimidev.marketplace.exception.DuplicateResourceException;
import com.dimidev.marketplace.exception.ErrorResponse;
import com.dimidev.marketplace.exception.ImageDeleteException;
import com.dimidev.marketplace.exception.ImageUploadException;
import com.dimidev.marketplace.exception.NotFoundException;
import jakarta.validation.ConstraintViolationException;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

@Slf4j
@RestControllerAdvice
public class GlobalExceptionHandler {

    @ExceptionHandler(NotFoundException.class)
    public ResponseEntity<ErrorResponse> handleNotFound(NotFoundException ex) {
        log.warn("exception not found: reason={}", ex.getReason(), ex);
        return buildApiErrorResponse(ex);
    }

    @ExceptionHandler(DuplicateResourceException.class)
    public ResponseEntity<ErrorResponse> handleDuplicateResource(DuplicateResourceException ex) {
        log.warn("exception duplicate resource: reason={}", ex.getReason(), ex);
        return buildApiErrorResponse(ex);
    }

    @ExceptionHandler(ImageUploadException.class)
    public ResponseEntity<ErrorResponse> handleImageUpload(ImageUploadException ex) {
        log.warn("exception image upload: reason={}", ex.getReason(), ex);
        return buildApiErrorResponse(ex);
    }

    @ExceptionHandler(ImageDeleteException.class)
    public ResponseEntity<ErrorResponse> handleImageDelete(ImageDeleteException ex) {
        log.warn("exception image delete: reason={}", ex.getReason(), ex);
        return buildApiErrorResponse(ex);
    }

    @ExceptionHandler(ApiException.class)
    public ResponseEntity<ErrorResponse> handleApiException(ApiException ex) {
        if (ex.getStatusCode().is4xxClientError()) {
            log.warn("exception api: reason={}", ex.getReason(), ex);
        } else {
            log.error("exception api: reason={}", ex.getReason(), ex);
        }
        return buildApiErrorResponse(ex);
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ErrorResponse> handleValidation(MethodArgumentNotValidException ex) {
        var errors = ErrorResponse.FieldError.fromBindingResult(ex.getBindingResult());
        log.warn("exception validation failed: errors={}", errors);
        return ResponseEntity
                .status(HttpStatus.BAD_REQUEST)
                .body(ErrorResponse.validationFailed(errors));
    }

    @ExceptionHandler(ConstraintViolationException.class)
    public ResponseEntity<ErrorResponse> handleConstraintViolation(ConstraintViolationException ex) {
        var errors = ex.getConstraintViolations().stream()
                .map(v -> new ErrorResponse.FieldError(
                        v.getPropertyPath().toString(),
                        v.getMessage()))
                .toList();
        log.warn("exception constraint validation failed: errors={}", errors);
        return ResponseEntity
                .status(HttpStatus.BAD_REQUEST)
                .body(ErrorResponse.validationFailed(errors));
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<ErrorResponse> handleGenericException(Exception ex) {
        log.error("exception unexpected: message={}", ex.getMessage(), ex);
        return ResponseEntity
                .status(HttpStatus.INTERNAL_SERVER_ERROR)
                .body(ErrorResponse.of(HttpStatus.INTERNAL_SERVER_ERROR, "Internal server error"));
    }

    private ResponseEntity<ErrorResponse> buildApiErrorResponse(ApiException ex) {
        var statusCode = ex.getStatusCode();
        var httpStatus = HttpStatus.resolve(statusCode.value());
        var status = httpStatus != null ? httpStatus : HttpStatus.INTERNAL_SERVER_ERROR;
        return ResponseEntity
                .status(statusCode)
                .body(ErrorResponse.of(status, ex.getReason()));
    }
}
