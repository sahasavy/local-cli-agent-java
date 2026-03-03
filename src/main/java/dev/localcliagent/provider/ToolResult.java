package dev.localcliagent.provider;

/**
 * The output produced by executing a tool.
 */
public record ToolResult(String toolCallId, String toolName, String output) {
}
