package com.example.lostfound.security;

import com.example.lostfound.config.CorrelationFilter;
import com.example.lostfound.dto.ApiDtos.ApiError;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.servlet.http.*;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.AuthenticationException;
import org.springframework.stereotype.Component;
import java.io.IOException;

@Component
public record SecurityErrors(ObjectMapper mapper) {
    void unauthorized(HttpServletRequest request, HttpServletResponse response, AuthenticationException error)
            throws IOException {
        write(response, 401, "UNAUTHENTICATED", "valid token required");
    }

    void forbidden(HttpServletRequest request, HttpServletResponse response, AccessDeniedException error)
            throws IOException {
        write(response, 403, "FORBIDDEN", "not allowed for your role");
    }

    private void write(HttpServletResponse response, int status, String code, String message) throws IOException {
        response.setStatus(status);
        response.setContentType("application/json");
        response.setCharacterEncoding("UTF-8");
        mapper.writeValue(response.getOutputStream(), new ApiError(code, message, CorrelationFilter.currentId()));
    }
}
