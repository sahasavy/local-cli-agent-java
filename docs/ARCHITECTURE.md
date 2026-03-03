# Architecture Deep Dive

A closer look at how the project is structured, the design patterns in play, and how data flows
through the system.

---

## Layered Architecture

The project is split into four packages, each with a clear responsibility:

### `cli/` - CLI Interface

Handles all user interaction - parsing CLI arguments via Picocli, running the REPL loop, and
rendering coloured output through `ConsoleHelper`. This layer doesn't know or care about LLM APIs
or tool implementations. It wires everything together by creating the `Agent` via the builder
pattern.

### `agent/` - Agent Core

The orchestrator. `Agent` maintains a typed conversation history (`List<Message>`), sends it to
the LLM provider, interprets tool-call requests, dispatches tools via the `ToolRegistry`, notifies
the `ToolExecutionListener`, and feeds results back. This is where the "agentic" behaviour lives.

Key classes:

| Class                   | Pattern  | Responsibility                       |
|-------------------------|----------|--------------------------------------|
| `Agent`                 | -        | The agent loop (core business logic) |
| `AgentBuilder`          | Builder  | Fluent, validated agent construction |
| `ToolRegistry`          | Registry | Tool storage and lookup by name      |
| `ToolExecutionListener` | Observer | Decouples agent from UI/logging      |

### `provider/` - LLM Providers

Abstracts the differences between LLM APIs behind a single `LLMProvider` interface (Strategy
pattern). Each provider translates the shared `Message` types into its API's wire format, makes the
SDK call, and normalises the response back into an `LLMResponse`.

| Class                | Pattern      | Purpose                                  |
|----------------------|--------------|------------------------------------------|
| `LLMProvider`        | Strategy     | Common interface for all LLM backends    |
| `LLMProviderFactory` | Factory      | Creates the right provider from config   |
| `Message`            | Sealed Types | Type-safe conversation representation    |
| `OpenAIProvider`     | -            | OpenAI Chat Completions via official SDK |
| `AnthropicProvider`  | -            | Anthropic Messages API via official SDK  |

### `tool/` - Tool Implementations

Each tool implements `BaseTool` - a focused interface with 4 methods (`name`, `description`,
`parameters`, `execute`). Tools don't know anything about the LLM or the agent loop; they receive
arguments and return strings. The project includes 12 tools covering file operations, shell
execution, web search, math, Git, HTTP, and database queries.

---

## Message Flow

The conversation is modelled as a `List<Message>` using a sealed type hierarchy:

```java
sealed interface Message {
    record SystemMessage(String content) implements Message {
    }

    record UserMessage(String content) implements Message {
    }

    record AssistantMessage(String content, List<ToolCall> toolCalls) implements Message {
    }

    record ToolResultMessage(String toolCallId, String content) implements Message {
    }
}
```

Each provider's `chat()` method converts this list into whatever wire format its API expects:

**OpenAI** maps to `ChatCompletionSystemMessageParam`, `ChatCompletionUserMessageParam`,
`ChatCompletionAssistantMessageParam`, and `ChatCompletionToolMessageParam`.

**Anthropic** extracts the system message as a separate parameter, maps user and assistant messages
to `MessageParam` objects, and groups consecutive `ToolResultMessage` entries into a single
`user` message with `tool_result` content blocks.

---

## Tool Schema Design

Tools expose their interface via **JSON Schema**, returned as a `Map<String, Object>`. Each tool
provides:

```java

@Override
public Map<String, Object> parameters() {
    return Map.of(
            "type", "object",
            "properties", Map.of(
                    "pattern", Map.of(
                            "type", "string",
                            "description", "Filename glob pattern"
                    )
            ),
            "required", List.of("pattern")
    );
}
```

The `description` fields matter a lot - they're the LLM's only way to figure out *when* and *how*
to use a tool. Think of it like writing Javadoc for someone who can't see the implementation.

---

## Error Handling Strategy

Tool errors are caught by the `Agent` and returned as plain text to the LLM rather than crashing.
The `ToolExecutionListener` is notified of failures so the UI can render them, but the agent loop
continues. This lets the LLM reason about what went wrong and try a different approach - a key part
of what makes the agent useful.

```java
try {
    String result = tool.execute(arguments);
    listener.onToolSuccess(name);
    return result;
} catch (Exception e) {
    String error = "Tool error (" + e.getClass().getSimpleName() + "): " + e.getMessage();
    listener.onToolError(name, error);
    return error;
}
```

The LLM might then respond with: "The file wasn't found. Could you double-check the filename?" -
graceful degradation powered by the model's reasoning.
