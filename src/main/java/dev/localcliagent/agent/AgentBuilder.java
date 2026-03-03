package dev.localcliagent.agent;

import dev.localcliagent.provider.LLMProvider;

import java.util.Objects;

/**
 * Fluent builder for constructing an {@link Agent}.
 *
 * <pre>{@code
 * Agent agent = Agent.builder()
 *     .provider(llmProvider)
 *     .toolRegistry(registry)
 *     .maxIterations(10)
 *     .listener(myListener)
 *     .build();
 * }</pre>
 */
public class AgentBuilder {

    private LLMProvider provider;
    private ToolRegistry toolRegistry;
    private int maxIterations = 10;
    private ToolExecutionListener listener = ToolExecutionListener.silent();

    AgentBuilder() {
    }

    public AgentBuilder provider(LLMProvider provider) {
        this.provider = provider;
        return this;
    }

    public AgentBuilder toolRegistry(ToolRegistry toolRegistry) {
        this.toolRegistry = toolRegistry;
        return this;
    }

    public AgentBuilder maxIterations(int maxIterations) {
        this.maxIterations = maxIterations;
        return this;
    }

    public AgentBuilder listener(ToolExecutionListener listener) {
        this.listener = listener;
        return this;
    }

    public Agent build() {
        Objects.requireNonNull(provider, "LLM provider is required");
        Objects.requireNonNull(toolRegistry, "Tool registry is required");
        return new Agent(provider, toolRegistry, maxIterations, listener);
    }
}
