package com.example.lostfound.handler;

import com.example.lostfound.domain.LostItem.DownstreamRejected;
import com.example.lostfound.domain.LostItem.DownstreamUnavailable;
import com.example.lostfound.domain.LostItem.DuplicateLostItem;
import com.example.lostfound.domain.LostItem.InvalidLostItemTransition;
import com.example.lostfound.domain.LostItem.LostItemNotFound;
import com.example.lostfound.dto.ApiDtos.ApiError;
import org.slf4j.LoggerFactory;
import org.springframework.core.annotation.Order;
import org.springframework.http.*;
import org.springframework.web.bind.annotation.*;
import static com.example.lostfound.handler.ApiExceptionHandler.error;

@RestControllerAdvice
@Order(0)
public class ItemErrors {
    private static final org.slf4j.Logger LOG = LoggerFactory.getLogger(ItemErrors.class);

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
}
