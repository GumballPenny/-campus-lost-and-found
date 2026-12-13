package com.example.lostfound.handler;

import org.slf4j.LoggerFactory;
import com.example.lostfound.domain.LostItem.DownstreamRejected;
import com.example.lostfound.domain.LostItem.DownstreamUnavailable;
import com.example.lostfound.domain.LostItem.DuplicateLostItem;
import com.example.lostfound.domain.LostItem.InvalidLostItemTransition;
import com.example.lostfound.domain.LostItem.LostItemNotFound;
import org.slf4j.Logger;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.AuthenticationException;
import org.springframework.web.HttpMediaTypeNotSupportedException;
import org.springframework.web.HttpRequestMethodNotSupportedException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.servlet.resource.NoResourceFoundException;
import com.example.lostfound.config.CorrelationFilter;
import com.example.lostfound.dto.ApiDtos.ApiError;
import org.springframework.http.*;
import org.springframework.web.bind.annotation.*;

@RestControllerAdvice
public class ApiExceptionHandler {
    private static final Logger LOG = LoggerFactory.getLogger(ApiExceptionHandler.class);

    @ExceptionHandler(MethodArgumentNotValidException.class)
    ResponseEntity<ApiError> validation(MethodArgumentNotValidException exception) {
        var field = exception.getBindingResult().getFieldError();
        if (field == null) return error(HttpStatus.BAD_REQUEST, "VALIDATION", "request is invalid");
        String name = field.getField().equals("businessKey") ? "business key" : field.getField();
        return error(HttpStatus.BAD_REQUEST, "VALIDATION", name + " " + field.getDefaultMessage());
    }

    @ExceptionHandler(MethodArgumentTypeMismatchException.class)
    ResponseEntity<ApiError> invalidId() {
        return error(HttpStatus.BAD_REQUEST, "VALIDATION", "id must be a UUID");
    }

    @ExceptionHandler(HttpMessageNotReadableException.class)
    ResponseEntity<ApiError> invalidJson() {
        return error(HttpStatus.BAD_REQUEST, "VALIDATION", "body must be JSON");
    }

    @ExceptionHandler(HttpRequestMethodNotSupportedException.class)
    ResponseEntity<ApiError> unsupportedMethod(HttpRequestMethodNotSupportedException exception) {
        var body = body("METHOD_NOT_ALLOWED", "method is not supported");
        return new ResponseEntity<>(body, exception.getHeaders(), HttpStatus.METHOD_NOT_ALLOWED);
    }

    @ExceptionHandler(NoResourceFoundException.class)
    ResponseEntity<ApiError> missingEndpoint() {
        return error(HttpStatus.NOT_FOUND, "NOT_FOUND", "resource not found");
    }

    @ExceptionHandler(HttpMediaTypeNotSupportedException.class)
    ResponseEntity<ApiError> unsupported() {
        return error(HttpStatus.UNSUPPORTED_MEDIA_TYPE, "UNSUPPORTED", "content type is not supported");
    }

    @ExceptionHandler(AuthenticationException.class)
    ResponseEntity<ApiError> badLogin() {
        return error(HttpStatus.UNAUTHORIZED, "UNAUTHENTICATED", "bad username or password");
    }

    @ExceptionHandler(AccessDeniedException.class)
    ResponseEntity<ApiError> forbidden() {
        return error(HttpStatus.FORBIDDEN, "FORBIDDEN", "not allowed for your role");
    }

    @ExceptionHandler(LostItemNotFound.class)
    ResponseEntity<ApiError> notFound() {
        return error(HttpStatus.NOT_FOUND, "NOT_FOUND", "lost item not found");
    }

    @ExceptionHandler(DuplicateLostItem.class)
    ResponseEntity<ApiError> duplicate() {
        return error(HttpStatus.CONFLICT, "DUPLICATE", "business key already exists");
    }

    @ExceptionHandler(InvalidLostItemTransition.class)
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

    @ExceptionHandler(Exception.class)
    ResponseEntity<ApiError> internal(Exception exception) {
        LOG.error("Unexpected error, correlationId={}", CorrelationFilter.currentId(), exception);
        return error(HttpStatus.INTERNAL_SERVER_ERROR, "INTERNAL", "unexpected error");
    }

    private static ResponseEntity<ApiError> error(HttpStatus status, String code, String message) {
        return ResponseEntity.status(status).body(body(code, message));
    }

    private static ApiError body(String code, String message) {
        return new ApiError(code, message, CorrelationFilter.currentId());
    }
}
