package dev.localcliagent.tool;

import java.util.Map;

/**
 * Interface that every tool must implement.
 * <p>
 * Each tool exposes metadata (name, description, JSON Schema parameters)
 * that the LLM uses to decide when and how to invoke it, plus an
 * execute() method that does the actual work.
 */
public interface BaseTool {

    /**
     * Unique identifier the LLM uses to call this tool.
     */
    String name();

    /**
     * Natural-language explanation the LLM reads to decide when to use this tool.
     */
    String description();

    /**
     * JSON Schema object describing this tool's inputs.
     */
    Map<String, Object> parameters();

    /**
     * Run the tool and return a plain-text result string.
     */
    String execute(Map<String, Object> arguments);
}
