package com.example.lostfound.client;

import com.example.lostfound.config.CorrelationFilter;
import com.example.lostfound.domain.LostItem.DownstreamRejected;
import com.example.lostfound.domain.LostItem.DownstreamUnavailable;
import com.example.lostfound.domain.LostItem.FoundItemCheck;
import com.example.lostfound.domain.LostItem.LostItemId;
import org.slf4j.MDC;
import org.springframework.http.MediaType;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.*;
import java.util.Map;

@Component
public class DownstreamClient implements FoundItemCheck {
    private final RestClient client;

    public DownstreamClient(RestClient.Builder builder, DownstreamProperties properties) {
        var factory = new SimpleClientHttpRequestFactory();
        factory.setConnectTimeout(properties.timeout());
        factory.setReadTimeout(properties.timeout());
        client = builder.baseUrl(properties.baseUrl().toString()).requestFactory(factory)
                .requestInterceptor((request, body, execution) -> {
                    String id = MDC.get(CorrelationFilter.MDC_KEY);
                    if (id != null) request.getHeaders().set(CorrelationFilter.HEADER, id);
                    return execution.execute(request, body);
                })
                .build();
    }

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
