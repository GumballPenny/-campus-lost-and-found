import com.sun.net.httpserver.HttpServer;

import java.net.InetSocketAddress;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicInteger;

/** Local demonstration fixture for the external verification API. Run with Java 21. */
public class FoundItemCheckDemo {
    public static void main(String[] args) throws Exception {
        String mode = args.length == 0 ? "ok" : args[0];
        int status = switch (mode) {
            case "ok", "slow" -> 204;
            case "reject" -> 400;
            case "unavailable" -> 503;
            default -> throw new IllegalArgumentException("Use ok, slow, reject, or unavailable");
        };
        int delayMillis = mode.equals("slow") ? 3000 : 0;
        AtomicInteger calls = new AtomicInteger();

        HttpServer peer = HttpServer.create(new InetSocketAddress("127.0.0.1", 9090), 0);
        peer.setExecutor(Executors.newVirtualThreadPerTaskExecutor());
        peer.createContext("/found-item-checks", exchange -> {
            try (exchange) {
                if (!"POST".equals(exchange.getRequestMethod())) {
                    exchange.sendResponseHeaders(405, -1);
                    return;
                }
                exchange.getRequestBody().readAllBytes();
                String id = exchange.getRequestHeaders().getFirst("X-Correlation-Id");
                String safeId = id != null && id.matches("[A-Za-z0-9._:-]{1,64}") ? id : "-";
                System.out.printf("POST #%d correlationId=%s plannedStatus=%d%n",
                        calls.incrementAndGet(), safeId, status);
                try {
                    Thread.sleep(delayMillis);
                } catch (InterruptedException exception) {
                    Thread.currentThread().interrupt();
                    return;
                }
                exchange.sendResponseHeaders(status, -1);
            }
        });
        Runtime.getRuntime().addShutdownHook(new Thread(() -> peer.stop(0)));
        peer.start();
        System.out.printf("Demo peer on 127.0.0.1:9090, mode=%s. Stop with Ctrl+C.%n", mode);
    }
}
