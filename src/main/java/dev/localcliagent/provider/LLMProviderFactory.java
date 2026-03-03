package dev.localcliagent.provider;

import dev.localcliagent.config.AppConfig;
import dev.localcliagent.provider.anthropic.AnthropicProvider;
import dev.localcliagent.provider.openai.OpenAIProvider;

/**
 * Factory that creates the appropriate {@link LLMProvider} based on configuration.
 */
public final class LLMProviderFactory {

    private LLMProviderFactory() {
    }

    public static LLMProvider create(AppConfig.LlmConfig config) {
        return create(config, config.provider());
    }

    public static LLMProvider create(AppConfig.LlmConfig config, String providerName) {
        return switch (providerName.toLowerCase()) {
            case "openai" -> {
                if (config.openaiApiKey().isBlank()) {
                    throw new IllegalArgumentException(
                            "OPENAI_API_KEY is not set. Add it as an environment variable or in application.yml.");
                }
                yield new OpenAIProvider(config.openaiApiKey(), config.openaiModel());
            }
            case "anthropic" -> {
                if (config.anthropicApiKey().isBlank()) {
                    throw new IllegalArgumentException(
                            "ANTHROPIC_API_KEY is not set. Add it as an environment variable or in application.yml.");
                }
                yield new AnthropicProvider(config.anthropicApiKey(), config.anthropicModel());
            }
            default -> throw new IllegalArgumentException(
                    "Unknown provider '" + providerName + "'. Supported: openai, anthropic.");
        };
    }
}
