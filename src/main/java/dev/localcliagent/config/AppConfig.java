package dev.localcliagent.config;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.dataformat.yaml.YAMLFactory;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;

/**
 * Typed, immutable application configuration built from three sources
 * (highest priority first):
 * <ol>
 *   <li>Environment variables</li>
 *   <li>{@code application.yml} in the working directory</li>
 *   <li>Hard-coded defaults</li>
 * </ol>
 */
public record AppConfig(LlmConfig llm, AgentConfig agent, ToolsConfig tools) {

    public record LlmConfig(
            String provider,
            String openaiApiKey, String openaiModel,
            String anthropicApiKey, String anthropicModel
    ) {
    }

    public record AgentConfig(Path workspaceDir, Path notesDir, int maxToolIterations) {
    }

    public record ToolsConfig(String tavilyApiKey, String databasePath) {
    }

    public static AppConfig load() {
        Map<String, Object> yaml = loadYamlFile();

        Map<String, Object> llmYaml = nested(yaml, "llm");
        Map<String, Object> openaiYaml = nested(llmYaml, "openai");
        Map<String, Object> anthropicYaml = nested(llmYaml, "anthropic");
        Map<String, Object> agentYaml = nested(yaml, "agent");
        Map<String, Object> toolsYaml = nested(yaml, "tools");

        LlmConfig llm = new LlmConfig(
                resolve("LLM_PROVIDER", str(llmYaml, "provider"), "openai"),
                resolve("OPENAI_API_KEY", str(openaiYaml, "api-key"), ""),
                resolve("OPENAI_MODEL", str(openaiYaml, "model"), "gpt-4o-mini"),
                resolve("ANTHROPIC_API_KEY", str(anthropicYaml, "api-key"), ""),
                resolve("ANTHROPIC_MODEL", str(anthropicYaml, "model"), "claude-sonnet-4-20250514")
        );

        String home = System.getProperty("user.home");
        AgentConfig agent = new AgentConfig(
                Path.of(resolve("WORKSPACE_DIR", str(agentYaml, "workspace-dir"), home)),
                Path.of(resolve("NOTES_DIR", str(agentYaml, "notes-dir"), home + "/notes")),
                Integer.parseInt(resolve("MAX_TOOL_ITERATIONS", str(agentYaml, "max-tool-iterations"), "10"))
        );

        ToolsConfig tools = new ToolsConfig(
                resolve("TAVILY_API_KEY", str(toolsYaml, "tavily-api-key"), ""),
                resolve("DATABASE_PATH", str(toolsYaml, "database-path"), "")
        );

        return new AppConfig(llm, agent, tools);
    }

    // --- internal helpers ---------------------------------------------------

    @SuppressWarnings("unchecked")
    private static Map<String, Object> loadYamlFile() {
        Path configFile = Path.of("application.yml");
        if (!Files.exists(configFile)) {
            return Map.of();
        }
        try {
            var yamlMapper = new ObjectMapper(new YAMLFactory());
            Map<String, Object> result = yamlMapper.readValue(configFile.toFile(), Map.class);
            return result != null ? result : Map.of();
        } catch (Exception e) {
            System.err.println("Warning: failed to parse application.yml - " + e.getMessage());
            return Map.of();
        }
    }

    @SuppressWarnings("unchecked")
    private static Map<String, Object> nested(Map<String, Object> map, String key) {
        Object value = map.get(key);
        return value instanceof Map ? (Map<String, Object>) value : Map.of();
    }

    private static String str(Map<String, Object> map, String key) {
        Object value = map.get(key);
        return value != null ? value.toString() : null;
    }

    /**
     * Environment variable > YAML value > default.
     */
    private static String resolve(String envVar, String yamlValue, String defaultValue) {
        String env = System.getenv(envVar);
        if (env != null && !env.isBlank()) return env;
        if (yamlValue != null && !yamlValue.isBlank()) return yamlValue;
        return defaultValue;
    }
}
