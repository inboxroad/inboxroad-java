package com.inboxroad.sdk;

import com.sun.net.httpserver.HttpServer;
import org.junit.jupiter.api.Test;

import java.net.InetSocketAddress;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.*;

class InboxroadTest {
    @Test
    void encodesRepeatedQueryFiltersAndExposesRateLimits() throws Exception {
        var request = new AtomicReference<String>();
        var server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        server.createContext("/api/v2/email-templates/", exchange -> {
            request.set(exchange.getRequestURI().getRawQuery() + "|" + exchange.getRequestHeaders().getFirst("X-API-Key"));
            byte[] body = "{}".getBytes(StandardCharsets.UTF_8);
            exchange.getResponseHeaders().set("Retry-After", "8");
            exchange.sendResponseHeaders(429, body.length);
            try (var stream = exchange.getResponseBody()) {
                stream.write(body);
            }
        });
        server.start();
        try {
            var client = new Inboxroad("test", URI.create("http://127.0.0.1:" + server.getAddress().getPort()));
            var error = assertThrows(ApiException.class,
                    () -> client.emailTemplates(Map.of("categories", List.of("transactional", "newsletters"))));
            assertEquals(429, error.status());
            assertEquals("8", error.retryAfter());
            assertEquals("categories=transactional&categories=newsletters|test", request.get());
        } finally {
            server.stop(0);
        }
    }
}
