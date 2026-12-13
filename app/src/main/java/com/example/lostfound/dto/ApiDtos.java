package com.example.lostfound.dto;

import com.example.lostfound.domain.LostItem;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import java.util.UUID;

public final class ApiDtos {
    private ApiDtos() {}

    public record CreateLostItemRequest(
            @NotBlank String businessKey,
            @NotBlank @Size(max = 120) String title
    ) {
    }

    public record LostItemResponse(
            UUID id,
            String businessKey,
            String status,
            String title
    ) {
        public static LostItemResponse from(LostItem item) {
            return new LostItemResponse(
                    item.id().value(),
                    item.key().value(),
                    item.status().name(),
                    item.title()
            );
        }
    }

    public record LoginRequest(@NotBlank String username, @NotBlank String password) {}

    public record TokenResponse(String accessToken, String tokenType, long expiresIn) {}

    public record ApiError(String code, String message, String correlationId) {
    }
}
