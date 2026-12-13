package com.example.lostfound.handler;

import com.example.lostfound.dto.ApiDtos.ApiError;
import org.springframework.core.annotation.Order;
import org.springframework.http.*;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.AuthenticationException;
import org.springframework.web.*;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.servlet.resource.NoResourceFoundException;
import static com.example.lostfound.handler.ApiExceptionHandler.error;

@RestControllerAdvice
@Order(0)
public class RequestErrors {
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
        var body = ApiExceptionHandler.body("METHOD_NOT_ALLOWED", "method is not supported");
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
}
