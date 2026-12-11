package com.example.lostfound.support;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.net.InetSocketAddress;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicInteger;

public final class DownstreamStub implements AutoCloseable {
    public record Request(String method, String correlationId, String body) {}
    private record Reply(int status, long delayMillis) {}

    private final HttpServer server;
    private final ExecutorService executor = Executors.newVirtualThreadPerTaskExecutor();
    private final AtomicInteger calls = new AtomicInteger();
    private volatile Reply reply = new Reply(204, 0);
    private volatile Request lastRequest;

    public DownstreamStub() {
        try {
            server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        } catch (IOException exception) {
            throw new UncheckedIOException(exception);
        }
        server.createContext("/found-item-checks", this::handle);
        server.setExecutor(executor);
        server.start();
    }

    public URI baseUrl() {
        return URI.create("http://127.0.0.1:" + server.getAddress().getPort());
    }

    public void respond(int status, long delayMillis) {
        calls.set(0);
        lastRequest = null;
        reply = new Reply(status, delayMillis);
    }

    public int calls() {
        return calls.get();
    }

    public Request lastRequest() {
        return lastRequest;
    }

    private void handle(HttpExchange exchange) throws IOException {
        try (exchange) {
            var currentReply = reply;
            lastRequest = new Request(exchange.getRequestMethod(),
                    exchange.getRequestHeaders().getFirst("X-Correlation-Id"),
                    new String(exchange.getRequestBody().readAllBytes(), StandardCharsets.UTF_8));
            calls.incrementAndGet();
            try {
                Thread.sleep(currentReply.delayMillis());
            } catch (InterruptedException exception) {
                Thread.currentThread().interrupt();
                return;
            }
            exchange.sendResponseHeaders(currentReply.status(), -1);
        }
    }

    @Override
    public void close() {
        server.stop(0);
        executor.shutdownNow();
    }
}
