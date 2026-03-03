package dev.localcliagent.provider;

import dev.localcliagent.tool.BaseTool;

import java.util.List;

/**
 * Strategy interface for LLM providers.
 * <p>
 * Each implementation translates the provider-agnostic {@link Message}
 * conversation into whatever wire format its API expects, makes the
 * call, and normalizes the result back into an {@link LLMResponse}.
 */
public interface LLMProvider {

    /**
     * Send the full conversation to the LLM and return its response.
     */
    LLMResponse chat(List<Message> conversation, List<BaseTool> tools);
}
