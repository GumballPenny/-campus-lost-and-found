package com.example.lostfound.handler;

import com.example.lostfound.config.FoundItemService;
import com.example.lostfound.config.LostItemService;
import com.example.lostfound.domain.LostItem.LostItemId;
import com.example.lostfound.domain.LostItem.LostItemKey;
import com.example.lostfound.dto.ApiDtos.CreateLostItemRequest;
import com.example.lostfound.dto.ApiDtos.LostItemResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import jakarta.validation.Valid;
import java.util.UUID;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

@RestController
@RequestMapping("/api/v1/lost-items")
public class LostItemController {
    private final LostItemService service;
    private final FoundItemService foundService;

    public LostItemController(LostItemService service, FoundItemService foundService) {
        this.service = service;
        this.foundService = foundService;
    }

    @ApiResponse(responseCode = "201", description = "Item created")
    @ApiResponse(responseCode = "400", description = "Validation failed")
    @ApiResponse(responseCode = "409", description = "Business key already exists")
    @PostMapping
    public ResponseEntity<LostItemResponse> create(@Valid @RequestBody CreateLostItemRequest request) {
        var key = new LostItemKey(request.businessKey());
        var item = service.register(LostItemId.newId(), key, request.title());
        var location = ServletUriComponentsBuilder.fromCurrentRequest().path("/{id}")
                .buildAndExpand(item.id().value()).toUri();
        return ResponseEntity.created(location).body(LostItemResponse.from(item));
    }

    @ApiResponse(responseCode = "200", description = "Item found")
    @ApiResponse(responseCode = "404", description = "Item not found")
    @GetMapping("/{id}")
    public LostItemResponse get(@PathVariable UUID id) {
        return LostItemResponse.from(service.find(new LostItemId(id)));
    }

    @ApiResponse(responseCode = "200", description = "Status changed to FOUND")
    @ApiResponse(responseCode = "401", description = "Valid token required")
    @ApiResponse(responseCode = "403", description = "Custodian role required")
    @ApiResponse(responseCode = "404", description = "Item not found")
    @ApiResponse(responseCode = "409", description = "Transition forbidden")
    @ApiResponse(responseCode = "422", description = "Downstream rejected the check")
    @ApiResponse(responseCode = "503", description = "Downstream unavailable")
    @PostMapping("/{id}/found")
    public LostItemResponse markFound(@PathVariable UUID id, Authentication auth) {
        return LostItemResponse.from(foundService.markFound(new LostItemId(id), auth.getName()));
    }
}
