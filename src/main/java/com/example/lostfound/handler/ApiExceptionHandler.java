package com.example.lostfound.handler;

import com.example.lostfound.config.CorrelationFilter;
import com.example.lostfound.domain.DownstreamRejected;
import com.example.lostfound.domain.DownstreamUnavailable;
import com.example.lostfound.domain.DuplicateLostItem;
import com.example.lostfound.domain.LostItemNotFound;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.HttpMediaTypeNotSupportedException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.servlet.resource.NoResourceFoundException;

import java.util.Map;

@RestControllerAdvice
public class ApiExceptionHandler {
    private static final Logger LOG = LoggerFactory.getLogger(ApiExceptionHandler.class);
    private static final Map<String, String> FIELD_NAMES = Map.of(
            "businessKey", "business key",
            "title", "title"
    );

    @ExceptionHandler(MethodArgumentNotValidException.class)
    ResponseEntity<ApiError> validation(MethodArgumentNotValidException exception) {
        String message = exception.getBindingResult().getFieldErrors().stream()
                .findFirst()
                .map(error -> FIELD_NAMES.getOrDefault(error.getField(), error.getField())
                        + " " + error.getDefaultMessage())
                .orElse("request is invalid");
        return error(HttpStatus.BAD_REQUEST, "VALIDATION", message);
    }

    @ExceptionHandler(LostItemNotFound.class)
    ResponseEntity<ApiError> notFound() {
        return error(HttpStatus.NOT_FOUND, "NOT_FOUND", "lost item not found");
    }

    @ExceptionHandler(DuplicateLostItem.class)
    ResponseEntity<ApiError> duplicate() {
        return error(HttpStatus.CONFLICT, "DUPLICATE", "business key already exists");
    }

    @ExceptionHandler(MethodArgumentTypeMismatchException.class)
    ResponseEntity<ApiError> invalidId() {
        return error(HttpStatus.BAD_REQUEST, "VALIDATION", "id must be a UUID");
    }

    @ExceptionHandler(HttpMessageNotReadableException.class)
    ResponseEntity<ApiError> invalidJson() {
        return error(HttpStatus.BAD_REQUEST, "VALIDATION", "body must be JSON");
    }

    @ExceptionHandler(HttpMediaTypeNotSupportedException.class)
    ResponseEntity<ApiError> unsupported() {
        return error(HttpStatus.UNSUPPORTED_MEDIA_TYPE, "UNSUPPORTED", "content type is not supported");
    }

    @ExceptionHandler(NoResourceFoundException.class)
    ResponseEntity<ApiError> missingEndpoint() {
        return error(HttpStatus.NOT_FOUND, "NOT_FOUND", "resource not found");
    }

    @ExceptionHandler(Exception.class)
    ResponseEntity<ApiError> internal(Exception exception) {
        String correlationId = CorrelationFilter.currentId();
        LOG.error("Unexpected error, correlationId={}", correlationId, exception);
        return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                .body(new ApiError("INTERNAL", "unexpected error", correlationId));
    }

    @ExceptionHandler(org.springframework.security.core.AuthenticationException.class)
    ResponseEntity<ApiError> badLogin() {
        return error(HttpStatus.UNAUTHORIZED, "UNAUTHENTICATED", "bad username or password");
    }

    @ExceptionHandler(org.springframework.security.access.AccessDeniedException.class)
    ResponseEntity<ApiError> forbidden() {
        return error(HttpStatus.FORBIDDEN, "FORBIDDEN", "not allowed for your role");
    }

    @ExceptionHandler(com.example.lostfound.domain.InvalidLostItemTransition.class)
    ResponseEntity<ApiError> invalidTransition() {
        return error(HttpStatus.CONFLICT, "INVALID_TRANSITION", "lost item cannot move to this status");
    }

    @ExceptionHandler(DownstreamUnavailable.class)
    ResponseEntity<ApiError> downstreamUnavailable() {
        LOG.info("downstream unavailable");
        return error(HttpStatus.SERVICE_UNAVAILABLE, "DOWNSTREAM", "downstream unavailable");
    }

    @ExceptionHandler(DownstreamRejected.class)
    ResponseEntity<ApiError> downstreamRejected() {
        LOG.info("downstream rejected the request");
        return error(HttpStatus.UNPROCESSABLE_ENTITY, "DOWNSTREAM_REJECTED",
                "downstream rejected the request");
    }

    private ResponseEntity<ApiError> error(HttpStatus status, String code, String message) {
        return ResponseEntity.status(status)
                .body(new ApiError(code, message, CorrelationFilter.currentId()));
    }
}
