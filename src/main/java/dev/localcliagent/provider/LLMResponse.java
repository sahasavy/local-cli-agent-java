package dev.localcliagent.provider;

import java.util.List;

/**
 * Normalised response from any LLM provider.
 */
public record LLMResponse(String text, List<ToolCall> toolCalls) {

    public boolean hasToolCalls() {
        return toolCalls != null && !toolCalls.isEmpty();
    }
}
