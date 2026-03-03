package dev.localcliagent.agent;

import dev.localcliagent.tool.BaseTool;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * Registry pattern for tool management.
 * <p>
 * Holds the set of tools available to the agent and provides
 * lookup by name.  Insertion order is preserved so the tool
 * list sent to the LLM is deterministic.
 */
public class ToolRegistry {

    private final Map<String, BaseTool> tools = new LinkedHashMap<>();

    public ToolRegistry register(BaseTool tool) {
        tools.put(tool.name(), tool);
        return this;
    }

    public Optional<BaseTool> find(String name) {
        return Optional.ofNullable(tools.get(name));
    }

    public List<BaseTool> asList() {
        return Collections.unmodifiableList(new ArrayList<>(tools.values()));
    }

    public int size() {
        return tools.size();
    }
}
