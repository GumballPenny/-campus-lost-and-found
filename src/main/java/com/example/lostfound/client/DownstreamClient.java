package com.example.lostfound.client;

import com.example.lostfound.domain.DownstreamRejected;
import com.example.lostfound.domain.DownstreamUnavailable;
import com.example.lostfound.domain.FoundItemCheck;
import com.example.lostfound.domain.LostItemId;
import org.springframework.http.MediaType;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientResponseException;

import java.net.URI;
import java.time.Duration;
import java.util.UUID;

public record DownstreamClient(URI baseUrl, Duration timeout, RestClient client)
        implements FoundItemCheck {
    private record FoundItemCheckRequest(UUID itemId) {}

    @Override
    public void verify(LostItemId id) {
        try {
            var result = client.post().uri("/found-item-checks")
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(new FoundItemCheckRequest(id.value()))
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
