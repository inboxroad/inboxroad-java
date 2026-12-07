package com.inboxroad.sdk;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;

import java.io.IOException;
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

public final class Inboxroad {
    private static final String LISTS = "/api/v2/contacts-lists/";
    private static final String TEMPLATES = "/api/v2/email-templates/";
    private static final ObjectMapper JSON = new ObjectMapper();
    private final String key;
    private final URI baseUri;
    private final HttpClient http;

    public Inboxroad(String apiKey) {
        this(apiKey, URI.create("https://webapi.inboxroad.com"));
    }

    public Inboxroad(String apiKey, URI baseUri) {
        if (apiKey == null || apiKey.isBlank()) {
            throw new IllegalArgumentException("An Inboxroad API key is required.");
        }
        this.key = apiKey;
        this.baseUri = baseUri;
        this.http = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(10))
                .followRedirects(HttpClient.Redirect.NEVER).build();
    }

    public JsonNode send(Map<String, ?> message) throws IOException, InterruptedException {
        return request("POST", "/api/v1/messages", Map.of(), message);
    }

    public JsonNode bounces(Map<String, ?> query) throws IOException, InterruptedException {
        return get("/api/v1/bounces", query);
    }

    public JsonNode complaints(Map<String, ?> query) throws IOException, InterruptedException {
        return get("/api/v1/fbl", query);
    }

    public JsonNode contactLists(Map<String, ?> query) throws IOException, InterruptedException {
        return get(LISTS, query);
    }

    public JsonNode contactList(String listId) throws IOException, InterruptedException {
        return get(LISTS + encode(listId) + "/", Map.of());
    }

    public JsonNode createContactList(Map<String, ?> list) throws IOException, InterruptedException {
        return request("POST", LISTS, Map.of(), list);
    }

    public JsonNode contacts(String listId, Map<String, ?> query) throws IOException, InterruptedException {
        return get(LISTS + encode(listId) + "/contacts/", query);
    }

    public JsonNode createContact(String listId, Map<String, ?> contact) throws IOException, InterruptedException {
        return request("POST", LISTS + encode(listId) + "/contacts/", Map.of(), contact);
    }

    public JsonNode emailTemplates(Map<String, ?> query) throws IOException, InterruptedException {
        return get(TEMPLATES, query);
    }

    public JsonNode emailTemplateUsage(String id) throws IOException, InterruptedException {
        return get(TEMPLATES + encode(id) + "/usage/", Map.of());
    }

    private JsonNode get(String path, Map<String, ?> query) throws IOException, InterruptedException {
        return request("GET", path, query, null);
    }

    private JsonNode request(String method, String path, Map<String, ?> query, Map<String, ?> body)
            throws IOException, InterruptedException {
        var request = HttpRequest.newBuilder(baseUri.resolve(path + queryString(query)))
                .timeout(Duration.ofSeconds(30)).header("X-API-Key", key).header("Accept", "application/json");
        if (body != null) {
            request.header("Content-Type", "application/json");
        }
        request.method(method, body == null ? HttpRequest.BodyPublishers.noBody()
                : HttpRequest.BodyPublishers.ofString(JSON.writeValueAsString(body)));
        var response = http.send(request.build(), HttpResponse.BodyHandlers.ofString());
        if (response.statusCode() < 200 || response.statusCode() >= 300) {
            throw new ApiException(response.statusCode(), response.body(),
                    response.headers().firstValue("Retry-After").orElse(null));
        }
        return response.body().isBlank() ? JSON.nullNode() : JSON.readTree(response.body());
    }

    private static String queryString(Map<String, ?> query) {
        List<String> pairs = new ArrayList<>();
        query.forEach((key, value) -> {
            if (value instanceof Iterable<?> values) {
                for (Object item : values) {
                    if (item != null) pairs.add(encode(key) + "=" + encode(item.toString()));
                }
            } else if (value != null) {
                pairs.add(encode(key) + "=" + encode(value.toString()));
            }
        });
        return pairs.isEmpty() ? "" : "?" + String.join("&", pairs);
    }

    private static String encode(String value) {
        return URLEncoder.encode(value, StandardCharsets.UTF_8).replace("+", "%20");
    }
}
