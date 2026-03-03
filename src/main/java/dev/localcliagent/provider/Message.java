package dev.localcliagent.provider;

import java.util.List;

/**
 * Sealed type hierarchy representing every kind of message in a conversation.
 * Each LLM provider converts these into its own wire format internally.
 */
public sealed interface Message {

    record SystemMessage(String content) implements Message {
    }

    record UserMessage(String content) implements Message {
    }

    record AssistantMessage(String content, List<ToolCall> toolCalls) implements Message {
    }

    record ToolResultMessage(String toolCallId, String content) implements Message {
    }
}
