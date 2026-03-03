package dev.localcliagent.tool;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.List;
import java.util.Map;

public class HttpRequestTool implements BaseTool {

    private static final ObjectMapper MAPPER = new ObjectMapper()
            .enable(SerializationFeature.INDENT_OUTPUT);
    private static final int MAX_RESPONSE_LENGTH = 5000;

    @Override
    public String name() {
        return "http_request";
    }

    @Override
    public String description() {
        return "Make an HTTP request to a URL and return the response.";
    }

    @Override
    public Map<String, Object> parameters() {
        return Map.of(
                "type", "object",
                "properties", Map.of(
                        "url", Map.of(
                                "type", "string",
                                "description", "The URL to send the request to"
                        ),
                        "method", Map.of(
                                "type", "string",
                                "description", "HTTP method (default GET)",
                                "enum", List.of("GET", "POST")
                        ),
                        "headers", Map.of(
                                "type", "object",
                                "description", "Optional HTTP headers as key-value pairs"
                        ),
                        "body", Map.of(
                                "type", "string",
                                "description", "Request body (used with POST)"
                        )
                ),
                "required", List.of("url")
        );
    }

    @Override
    @SuppressWarnings("unchecked")
    public String execute(Map<String, Object> arguments) {
        String url = (String) arguments.get("url");
        if (url == null || url.isBlank()) {
            return "Error: 'url' parameter is required.";
        }
        if (!url.startsWith("http://") && !url.startsWith("https://")) {
            return "Error: URL must start with http:// or https://";
        }

        String method = ((String) arguments.getOrDefault("method", "GET")).toUpperCase();
        String body = (String) arguments.getOrDefault("body", null);
        Map<String, String> headers = (Map<String, String>) arguments.getOrDefault("headers", Map.of());

        try {
            HttpClient client = HttpClient.newBuilder()
                    .connectTimeout(Duration.ofSeconds(15))
                    .followRedirects(HttpClient.Redirect.NORMAL)
                    .build();

            HttpRequest.Builder reqBuilder = HttpRequest.newBuilder()
                    .uri(URI.create(url))
                    .timeout(Duration.ofSeconds(15));

            headers.forEach(reqBuilder::header);

            if ("POST".equals(method)) {
                if (body != null && !body.isBlank()) {
                    if (!headers.containsKey("Content-Type")) {
                        reqBuilder.header("Content-Type", "application/json");
                    }
                    reqBuilder.POST(HttpRequest.BodyPublishers.ofString(body));
                } else {
                    reqBuilder.POST(HttpRequest.BodyPublishers.noBody());
                }
            } else {
                reqBuilder.GET();
            }

            HttpResponse<String> response = client.send(reqBuilder.build(), HttpResponse.BodyHandlers.ofString());

            String contentType = response.headers()
                    .firstValue("content-type")
                    .orElse("unknown");

            String responseBody = response.body();
            responseBody = prettyPrintIfJson(responseBody, contentType);

            if (responseBody.length() > MAX_RESPONSE_LENGTH) {
                responseBody = responseBody.substring(0, MAX_RESPONSE_LENGTH) + "\n... [truncated]";
            }

            return "HTTP " + response.statusCode() + " | " + contentType + "\n\n" + responseBody;
        } catch (Exception e) {
            return "Error making HTTP request: " + e.getMessage();
        }
    }

    private String prettyPrintIfJson(String body, String contentType) {
        if (contentType.contains("json") || body.stripLeading().startsWith("{") || body.stripLeading().startsWith("[")) {
            try {
                Object json = MAPPER.readValue(body, Object.class);
                return MAPPER.writeValueAsString(json);
            } catch (Exception ignored) {
            }
        }
        return body;
    }
}
