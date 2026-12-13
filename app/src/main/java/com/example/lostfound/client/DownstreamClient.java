package com.example.lostfound.client;

import com.example.lostfound.domain.LostItem.DownstreamRejected;
import com.example.lostfound.domain.LostItem.DownstreamUnavailable;
import com.example.lostfound.domain.LostItem.FoundItemCheck;
import com.example.lostfound.domain.LostItem.LostItemId;
import org.springframework.http.MediaType;
import org.springframework.web.client.*;
import java.util.Map;

public record DownstreamClient(RestClient client) implements FoundItemCheck {
    @Override
    public void verify(LostItemId id) {
        try {
            var result = client.post().uri("/found-item-checks")
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(Map.of("itemId", id.value()))
                    .retrieve().toBodilessEntity();
            if (!result.getStatusCode().is2xxSuccessful()) {
                throw new DownstreamUnavailable("unexpected downstream status");
            }
        } catch (ResourceAccessException exception) {
            throw new DownstreamUnavailable("downstream connection or read failed");
        } catch (RestClientResponseException exception) {
            int status = exception.getStatusCode().value();
            if (status == 429 || status >= 500) {
                throw new DownstreamUnavailable("downstream HTTP " + status);
            }
            throw new DownstreamRejected("downstream HTTP " + status);
        }
    }
}
