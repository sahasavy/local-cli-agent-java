package dev.localcliagent.tool;

import java.util.List;
import java.util.Map;

public class WordCountTool implements BaseTool {

    @Override
    public String name() {
        return "word_count";
    }

    @Override
    public String description() {
        return "Count the number of words in the given text.";
    }

    @Override
    public Map<String, Object> parameters() {
        return Map.of(
                "type", "object",
                "properties", Map.of(
                        "text", Map.of("type", "string", "description", "The text to count words in.")
                ),
                "required", List.of("text")
        );
    }

    @Override
    public String execute(Map<String, Object> arguments) {
        String text = (String) arguments.get("text");
        if (text == null || text.isBlank()) {
            return "Word count: 0";
        }
        int count = text.trim().split("\\s+").length;
        return "Word count: " + count;
    }
}
