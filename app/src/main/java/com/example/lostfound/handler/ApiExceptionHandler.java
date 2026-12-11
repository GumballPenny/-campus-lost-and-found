package com.example.lostfound.handler;

import org.slf4j.LoggerFactory;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import com.example.lostfound.config.CorrelationFilter;
import com.example.lostfound.dto.ApiDtos.ApiError;
import org.springframework.http.*;
import org.springframework.web.bind.annotation.*;

@RestControllerAdvice
@Order(Ordered.LOWEST_PRECEDENCE)
public class ApiExceptionHandler {
    private static final org.slf4j.Logger LOG = LoggerFactory.getLogger(ApiExceptionHandler.class);

    @ExceptionHandler(Exception.class)
    ResponseEntity<ApiError> internal(Exception exception) {
        LOG.error("Unexpected error, correlationId={}", CorrelationFilter.currentId(), exception);
        return error(HttpStatus.INTERNAL_SERVER_ERROR, "INTERNAL", "unexpected error");
    }

    static ResponseEntity<ApiError> error(HttpStatus status, String code, String message) {
        return ResponseEntity.status(status).body(body(code, message));
    }

    static ApiError body(String code, String message) {
        return new ApiError(code, message, CorrelationFilter.currentId());
    }
}
