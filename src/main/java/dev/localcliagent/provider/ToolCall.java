package dev.localcliagent.provider;

import java.util.Map;

/**
 * An LLM-requested invocation of a tool.
 */
public record ToolCall(String id, String name, Map<String, Object> arguments) {
}
