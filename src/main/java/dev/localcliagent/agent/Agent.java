package dev.localcliagent.agent;

import dev.localcliagent.provider.LLMProvider;
import dev.localcliagent.provider.LLMResponse;
import dev.localcliagent.provider.Message;
import dev.localcliagent.provider.ToolCall;
import dev.localcliagent.tool.BaseTool;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * The core agent loop.
 *
 * <pre>
 *  1. Receive natural-language input from the user
 *  2. Send it (along with tool definitions) to the LLM
 *  3. The LLM either:
 *       a) returns a final text response  →  done
 *       b) requests one or more tool calls
 *  4. Execute the requested tools locally
 *  5. Feed the tool results back to the LLM
 *  6. Go to step 3
 * </pre>
 */
public class Agent {

    private static final String SYSTEM_PROMPT = """
            You are a helpful CLI assistant with access to local tools.
            Your job is to understand the user's natural language requests and use the
            available tools to fulfil them.
            
            Capabilities:
            - File Search - find files by name pattern or text content in the workspace.
            - Note Creation - generate and save well-structured markdown notes.
            - File Reading - read file contents for summarisation or analysis.
            - File Writing - create or overwrite files.
            - Shell Commands - execute shell commands in the workspace.
            - Git Status - show current git branch and working tree status.
            - Calculator - evaluate mathematical expressions.
            - Web Search - search the web for current information.
            - HTTP Requests - call REST APIs or fetch web content.
            - Database Queries - execute SQL against SQLite databases.
            
            Guidelines:
            - Use tools whenever the task involves the filesystem.
            - For summarisation, first read the file with read_file, then write a clear,
              concise summary in your response.
            - For note creation, generate high-quality markdown and pass it to create_note.
            - Explain what you did and present results clearly.
            - If a request is ambiguous, ask for clarification rather than guessing.
            """;

    private final LLMProvider provider;
    private final ToolRegistry toolRegistry;
    private final int maxIterations;
    private final ToolExecutionListener listener;
    private final List<Message> conversation;

    Agent(LLMProvider provider, ToolRegistry toolRegistry,
          int maxIterations, ToolExecutionListener listener) {
        this.provider = provider;
        this.toolRegistry = toolRegistry;
        this.maxIterations = maxIterations;
        this.listener = listener;
        this.conversation = new ArrayList<>();
        this.conversation.add(new Message.SystemMessage(SYSTEM_PROMPT));
    }

    public static AgentBuilder builder() {
        return new AgentBuilder();
    }

    /**
     * Execute a single user turn through the agent loop.
     * Conversation history is preserved across calls for in-session memory.
     */
    public String run(String userInput) {
        conversation.add(new Message.UserMessage(userInput));

        for (int i = 0; i < maxIterations; i++) {
            LLMResponse response = provider.chat(conversation, toolRegistry.asList());
            conversation.add(new Message.AssistantMessage(response.text(), response.toolCalls()));

            if (!response.hasToolCalls()) {
                return response.text() != null ? response.text() : "(No response from the model.)";
            }

            for (ToolCall tc : response.toolCalls()) {
                String output = executeTool(tc.name(), tc.arguments());
                conversation.add(new Message.ToolResultMessage(tc.id(), output));
            }
        }

        return "Reached the maximum number of tool iterations. Try a simpler request.";
    }

    /**
     * Reset conversation history while keeping the system prompt.
     */
    public void clearHistory() {
        conversation.clear();
        conversation.add(new Message.SystemMessage(SYSTEM_PROMPT));
    }

    private String executeTool(String name, Map<String, Object> arguments) {
        Optional<BaseTool> maybeTool = toolRegistry.find(name);
        if (maybeTool.isEmpty()) {
            return "Error: unknown tool '" + name + "'.";
        }

        BaseTool tool = maybeTool.get();
        listener.onToolCall(name, arguments);

        try {
            String result = tool.execute(arguments);
            listener.onToolSuccess(name);
            return result;
        } catch (Exception e) {
            String error = "Tool error (" + e.getClass().getSimpleName() + "): " + e.getMessage();
            listener.onToolError(name, error);
            return error;
        }
    }
}
