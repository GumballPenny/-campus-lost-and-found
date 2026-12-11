package com.example.lostfound.handler;

import com.example.lostfound.dto.ApiDtos.LoginRequest;
import com.example.lostfound.dto.ApiDtos.TokenResponse;
import com.example.lostfound.security.TokenService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.security.authentication.*;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

@RestController
public class AuthController {
    private final AuthenticationManager manager;
    private final TokenService tokens;
    public AuthController(AuthenticationManager manager, TokenService tokens) {
        this.manager = manager;
        this.tokens = tokens;
    }

    @ApiResponse(responseCode = "200", description = "Bearer token valid for 900 seconds")
    @ApiResponse(responseCode = "400", description = "Validation error")
    @ApiResponse(responseCode = "401", description = "Bad username or password")
    @PostMapping("/api/v1/auth/login")
    public TokenResponse login(@Valid @RequestBody LoginRequest request) {
        var authentication = manager.authenticate(
                new UsernamePasswordAuthenticationToken(request.username(), request.password()));
        return new TokenResponse(tokens.issue(authentication), "Bearer", TokenService.LIFETIME_SECONDS);
    }

    public record Me(String username, List<String> authorities) {}
    @Operation(summary = "Current authenticated user")
    @ApiResponse(responseCode = "200", description = "Username and authorities")
    @ApiResponse(responseCode = "401", description = "Valid token required")
    @GetMapping("/api/me")
    public Me me(Authentication auth) {
        return new Me(auth.getName(), auth.getAuthorities().stream().map(a -> a.getAuthority()).toList());
    }
}
