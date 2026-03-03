package dev.localcliagent.tool;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Map;

public class CreateNoteTool implements BaseTool {

    private final Path notesDir;

    public CreateNoteTool(Path notesDir) {
        this.notesDir = notesDir;
    }

    @Override
    public String name() {
        return "create_note";
    }

    @Override
    public String description() {
        return "Create a new markdown note with a title, content, and optional tags. "
                + "Notes are saved to the configured notes directory.";
    }

    @Override
    public Map<String, Object> parameters() {
        return Map.of(
                "type", "object",
                "properties", Map.of(
                        "title", Map.of("type", "string", "description", "The title of the note."),
                        "content", Map.of("type", "string", "description", "The markdown body of the note (title heading is added automatically)."),
                        "tags", Map.of("type", "array", "items", Map.of("type", "string"), "description", "Optional list of tags for the note.")
                ),
                "required", List.of("title", "content")
        );
    }

    @Override
    public String execute(Map<String, Object> arguments) {
        String title = (String) arguments.get("title");
        String content = (String) arguments.get("content");

        if (title == null || title.isBlank()) {
            return "Error: 'title' is required.";
        }
        if (content == null || content.isBlank()) {
            return "Error: 'content' is required.";
        }

        @SuppressWarnings("unchecked")
        List<String> tags = (List<String>) arguments.get("tags");

        String date = LocalDate.now().format(DateTimeFormatter.ISO_LOCAL_DATE);
        String slug = title.toLowerCase()
                .replaceAll("[^a-z0-9]+", "-")
                .replaceAll("^-|-$", "");
        String prefix = LocalDate.now().format(DateTimeFormatter.BASIC_ISO_DATE);
        String filename = prefix + "-" + slug + ".md";
        Path filePath = notesDir.resolve(filename);

        StringBuilder md = new StringBuilder();
        md.append("# ").append(title).append("\n\n");
        md.append("**Date:** ").append(date).append("\n");
        if (tags != null && !tags.isEmpty()) {
            md.append("**Tags:** ").append(String.join(", ", tags)).append("\n");
        }
        md.append("\n---\n\n");
        md.append(content).append("\n");

        try {
            Files.createDirectories(notesDir);
            Files.writeString(filePath, md.toString());
        } catch (IOException e) {
            return "Error creating note: " + e.getMessage();
        }

        return "Note created: " + filePath;
    }
}
