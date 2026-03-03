package dev.localcliagent.agent;

import java.util.Map;

/**
 * Observer callback for tool execution lifecycle events.
 * <p>
 * Decouples the {@link Agent} from any particular UI or logging
 * framework - the agent notifies the listener, and the listener
 * decides how (or whether) to render the event.
 */
public interface ToolExecutionListener {

    void onToolCall(String toolName, Map<String, Object> arguments);

    void onToolSuccess(String toolName);

    void onToolError(String toolName, String error);

    /**
     * A listener that does nothing - useful for tests or headless runs.
     */
    static ToolExecutionListener silent() {
        return new ToolExecutionListener() {
            @Override
            public void onToolCall(String toolName, Map<String, Object> arguments) {
            }

            @Override
            public void onToolSuccess(String toolName) {
            }

            @Override
            public void onToolError(String toolName, String error) {
            }
        };
    }
}
