package com.example.lostfound.client;

import com.example.lostfound.config.CorrelationFilter;
import com.example.lostfound.config.DownstreamConfiguration;
import com.example.lostfound.config.DownstreamProperties;
import com.example.lostfound.domain.DownstreamRejected;
import com.example.lostfound.domain.DownstreamUnavailable;
import com.example.lostfound.domain.LostItemId;
import com.example.lostfound.support.DownstreamStub;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.slf4j.MDC;
import org.springframework.web.client.RestClient;

import java.time.Duration;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class DownstreamClientTest {
    @Test
    void socketReadTimesOutAt200msWithOneAttempt() {
        try (var stub = new DownstreamStub()) {
            stub.respond(204, 1000);
            var client = create(stub, Duration.ofMillis(200));

            assertThrows(DownstreamUnavailable.class, () -> client.verify(LostItemId.newId()));
            assertEquals(1, stub.calls());
        }
    }

    @ParameterizedTest
    @ValueSource(ints = {429, 503})
    void unavailableStatusesAreNotRetried(int status) {
        try (var stub = new DownstreamStub()) {
            stub.respond(status, 0);
            var client = create(stub, Duration.ofSeconds(2));

            assertThrows(DownstreamUnavailable.class, () -> client.verify(LostItemId.newId()));
            assertEquals(1, stub.calls());
        }
    }

    @Test
    void badRequestIsRejectedAndForwardsOnlyTheExpectedPayload() {
        try (var stub = new DownstreamStub();
             var requestId = MDC.putCloseable(CorrelationFilter.MDC_KEY, "campus-check-400")) {
            stub.respond(400, 0);
            var id = LostItemId.newId();
            var client = create(stub, Duration.ofSeconds(2));

            assertThrows(DownstreamRejected.class, () -> client.verify(id));
            assertEquals(1, stub.calls());
            assertEquals("POST", stub.lastRequest().method());
            assertEquals("campus-check-400", stub.lastRequest().correlationId());
            assertEquals("{\"itemId\":\"" + id.value() + "\"}", stub.lastRequest().body());
        }
    }

    private DownstreamClient create(DownstreamStub stub, Duration timeout) {
        return DownstreamConfiguration.createClient(RestClient.builder(),
                new DownstreamProperties(stub.baseUrl(), timeout));
    }
}
