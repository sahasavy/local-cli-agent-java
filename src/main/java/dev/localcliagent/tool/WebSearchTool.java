package dev.localcliagent.tool;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.List;
import java.util.Map;

public class WebSearchTool implements BaseTool {

    private static final ObjectMapper MAPPER = new ObjectMapper();

    private final String apiKey;

    public WebSearchTool(String apiKey) {
        this.apiKey = apiKey;
    }

    @Override
    public String name() {
        return "web_search";
    }

    @Override
    public String description() {
        return "Search the web using Tavily and return a summarised list of results.";
    }

    @Override
    public Map<String, Object> parameters() {
        return Map.of(
                "type", "object",
                "properties", Map.of(
                        "query", Map.of(
                                "type", "string",
                                "description", "The search query"
                        ),
                        "max_results", Map.of(
                                "type", "integer",
                                "description", "Maximum number of results to return (default 5)"
                        )
                ),
                "required", List.of("query")
        );
    }

    @Override
    public String execute(Map<String, Object> arguments) {
        if (apiKey == null || apiKey.isBlank()) {
            return "Error: Tavily API key is not configured.";
        }

        String query = (String) arguments.get("query");
        if (query == null || query.isBlank()) {
            return "Error: 'query' parameter is required.";
        }

        int maxResults = 5;
        Object maxResultsArg = arguments.get("max_results");
        if (maxResultsArg instanceof Number n) {
            maxResults = n.intValue();
        }

        try {
            Map<String, Object> body = Map.of(
                    "api_key", apiKey,
                    "query", query,
                    "max_results", maxResults,
                    "include_answer", true
            );
            String jsonBody = MAPPER.writeValueAsString(body);

            HttpClient client = HttpClient.newBuilder()
                    .connectTimeout(Duration.ofSeconds(15))
                    .build();

            HttpRequest request = HttpRequest.newBuilder()
                    .uri(URI.create("https://api.tavily.com/search"))
                    .header("Content-Type", "application/json")
                    .POST(HttpRequest.BodyPublishers.ofString(jsonBody))
                    .build();

            HttpResponse<String> response = client.send(request, HttpResponse.BodyHandlers.ofString());

            if (response.statusCode() != 200) {
                return "Error: Tavily API returned HTTP " + response.statusCode() + "\n" + response.body();
            }

            return formatResults(response.body());
        } catch (Exception e) {
            return "Error performing web search: " + e.getMessage();
        }
    }

    private String formatResults(String responseBody) {
        try {
            JsonNode root = MAPPER.readTree(responseBody);
            StringBuilder sb = new StringBuilder();

            JsonNode answer = root.get("answer");
            if (answer != null && !answer.asText().isBlank()) {
                sb.append("Summary: ").append(answer.asText()).append("\n\n");
            }

            JsonNode results = root.get("results");
            if (results == null || !results.isArray() || results.isEmpty()) {
                return sb.isEmpty() ? "No results found." : sb.toString().strip();
            }

            int idx = 1;
            for (JsonNode result : results) {
                String title = result.has("title") ? result.get("title").asText() : "No title";
                String url = result.has("url") ? result.get("url").asText() : "";
                String snippet = result.has("content") ? result.get("content").asText() : "";

                sb.append(idx++).append(". ").append(title).append("\n");
                if (!url.isEmpty()) {
                    sb.append("   URL: ").append(url).append("\n");
                }
                if (!snippet.isEmpty()) {
                    sb.append("   ").append(snippet).append("\n");
                }
                sb.append("\n");
            }

            return sb.toString().strip();
        } catch (Exception e) {
            return "Error parsing search results: " + e.getMessage();
        }
    }
}
