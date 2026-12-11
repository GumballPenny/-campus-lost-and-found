package com.example.lostfound.security;

import com.example.lostfound.config.Application;
import com.example.lostfound.support.DownstreamStub;
import com.fasterxml.jackson.databind.ObjectMapper;
import io.micrometer.core.instrument.MeterRegistry;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest(classes = Application.class)
@AutoConfigureMockMvc
@ActiveProfiles("dev")
@ExtendWith(OutputCaptureExtension.class)
class AuthenticatedFlowTest {
    private static final DownstreamStub DOWNSTREAM = new DownstreamStub();

    @Autowired MockMvc mvc;
    @Autowired ObjectMapper json;
    @Autowired JdbcTemplate jdbc;
    @Autowired MeterRegistry metrics;

    @DynamicPropertySource
    static void pointAtPeer(DynamicPropertyRegistry properties) {
        properties.add("app.downstream.base-url", () -> DOWNSTREAM.baseUrl().toString());
    }

    @BeforeEach
    void succeedsByDefault() {
        DOWNSTREAM.respond(204, 0);
    }

    @AfterAll
    static void stopPeer() {
        DOWNSTREAM.close();
    }

    @Test
    void realTokensProtectStatusAndRepeatDoesNotCallPeer() throws Exception {
        String junior = login("finder");
        String senior = login("custodian");
        String key = "FLOW-" + UUID.randomUUID();
        String id = create(junior, key);

        createRequest(junior, key).andExpect(status().isConflict());
        assertEquals(1, jdbc.queryForObject(
                "select count(*) from lost_item where business_key=?", Integer.class, key));

        found(junior, id, "campus-junior").andExpect(status().isForbidden());
        assertEquals("REPORTED", storedStatus(id));
        assertEquals(0, DOWNSTREAM.calls());

        found(senior, id, "campus-found").andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("FOUND"));
        assertEquals("FOUND", storedStatus(id));
        assertEquals("custodian", jdbc.queryForObject(
                "select actor from lost_item_event where item_id=?::uuid", String.class, id));
        assertEquals("campus-found", DOWNSTREAM.lastRequest().correlationId());

        found(senior, id, "campus-repeat").andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("FOUND"));
        assertEquals(1, DOWNSTREAM.calls());
        assertEquals(1, eventCount(id));
        assertNotNull(metrics.find("http.client.requests").timer(), "Boot must observe the outbound call");
    }

    @ParameterizedTest
    @CsvSource({
            "503,503,DOWNSTREAM,downstream unavailable",
            "429,503,DOWNSTREAM,downstream unavailable",
            "400,422,DOWNSTREAM_REJECTED,downstream rejected the request"
    })
    void failedRequiredCheckIsObservableAndPreservesRow(
            int peerStatus, int apiStatus, String code, String message, CapturedOutput output) throws Exception {
        DOWNSTREAM.respond(peerStatus, 0);
        String senior = login("custodian");
        String id = create(senior, "FLOW-" + UUID.randomUUID());
        String correlationId = "campus-peer-" + peerStatus;

        assertFailure(senior, id, correlationId, apiStatus, code, message);
        assertTrue(output.getOut().contains("correlationId=" + correlationId + " "));
        assertTrue(output.getOut().lines().anyMatch(line ->
                line.contains("correlationId=" + correlationId + " ") && line.endsWith(message)
                        && !line.contains("Flow phone") && !line.contains(senior)));
    }

    @Test
    void timeoutOfRequiredCheckPreservesRow() throws Exception {
        DOWNSTREAM.respond(204, 3000);
        String senior = login("custodian");
        String id = create(senior, "FLOW-" + UUID.randomUUID());

        assertFailure(senior, id, "campus-slow-peer", 503, "DOWNSTREAM", "downstream unavailable");
    }

    @Test
    void twoConcurrentRequestsSendOneExternalCheck() throws Exception {
        DOWNSTREAM.respond(204, 250);
        String senior = login("custodian");
        String id = create(senior, "FLOW-" + UUID.randomUUID());
        var start = new CountDownLatch(1);
        try (var workers = Executors.newVirtualThreadPerTaskExecutor()) {
            var first = workers.submit(() -> {
                start.await();
                found(senior, id, "campus-parallel-1").andExpect(status().isOk());
                return null;
            });
            var second = workers.submit(() -> {
                start.await();
                found(senior, id, "campus-parallel-2").andExpect(status().isOk());
                return null;
            });
            start.countDown();
            first.get(10, TimeUnit.SECONDS);
            second.get(10, TimeUnit.SECONDS);
        }
        assertEquals(1, DOWNSTREAM.calls());
        assertEquals(1, eventCount(id));
        assertEquals("FOUND", storedStatus(id));
    }

    private void assertFailure(String token, String id, String correlationId, int statusCode,
                               String code, String message) throws Exception {
        found(token, id, correlationId).andExpect(status().is(statusCode))
                .andExpect(header().string("X-Correlation-Id", correlationId))
                .andExpect(jsonPath("$.correlationId").value(correlationId))
                .andExpect(jsonPath("$.code").value(code))
                .andExpect(jsonPath("$.message").value(message));

        assertEquals(correlationId, DOWNSTREAM.lastRequest().correlationId());
        assertEquals(1, DOWNSTREAM.calls());
        assertEquals("REPORTED", storedStatus(id));
        assertEquals(0, eventCount(id));
    }

    private String login(String name) throws Exception {
        var body = json.writeValueAsString(Map.of("username", name, "password", "campus-dev"));
        var response = mvc.perform(post("/api/v1/auth/login").contentType("application/json").content(body))
                .andExpect(status().isOk()).andReturn().getResponse();
        return json.readTree(response.getContentAsString()).get("accessToken").asText();
    }

    private ResultActions createRequest(String token, String key) throws Exception {
        var body = json.writeValueAsString(Map.of("businessKey", key, "title", "Flow phone"));
        return mvc.perform(post("/api/v1/lost-items").contentType("application/json")
                .header("Authorization", "Bearer " + token).content(body));
    }

    private String create(String token, String key) throws Exception {
        var response = createRequest(token, key).andExpect(status().isCreated()).andReturn().getResponse();
        return json.readTree(response.getContentAsString()).get("id").asText();
    }

    private ResultActions found(String token, String id, String correlationId) throws Exception {
        return mvc.perform(post("/api/v1/lost-items/{id}/found", id)
                .header("Authorization", "Bearer " + token).header("X-Correlation-Id", correlationId));
    }

    private String storedStatus(String id) {
        return jdbc.queryForObject("select status from lost_item where id=?::uuid", String.class, id);
    }

    private int eventCount(String id) {
        return jdbc.queryForObject("select count(*) from lost_item_event where item_id=?::uuid", Integer.class, id);
    }
}
