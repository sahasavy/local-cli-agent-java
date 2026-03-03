package dev.localcliagent.tool;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

public class ReadFileTool implements BaseTool {

    private static final int DEFAULT_MAX_LINES = 200;

    private final Path workspaceDir;

    public ReadFileTool(Path workspaceDir) {
        this.workspaceDir = workspaceDir;
    }

    @Override
    public String name() {
        return "read_file";
    }

    @Override
    public String description() {
        return "Read the contents of a file. Returns up to max_lines lines from the file.";
    }

    @Override
    public Map<String, Object> parameters() {
        return Map.of(
                "type", "object",
                "properties", Map.of(
                        "file_path", Map.of(
                                "type", "string",
                                "description", "Path to the file (relative to workspace)"
                        ),
                        "max_lines", Map.of(
                                "type", "integer",
                                "description", "Maximum number of lines to return (default: 200)"
                        )
                ),
                "required", List.of("file_path")
        );
    }

    @Override
    public String execute(Map<String, Object> arguments) {
        String filePath = (String) arguments.get("file_path");
        if (filePath == null || filePath.isEmpty()) {
            return "Error: file_path is required";
        }

        int maxLines = DEFAULT_MAX_LINES;
        Object maxLinesObj = arguments.get("max_lines");
        if (maxLinesObj instanceof Number) {
            maxLines = ((Number) maxLinesObj).intValue();
        }

        Path resolved = workspaceDir.resolve(filePath);
        if (!Files.exists(resolved)) {
            return "Error: file not found: " + filePath;
        }
        if (!Files.isRegularFile(resolved)) {
            return "Error: not a regular file: " + filePath;
        }

        try {
            List<String> allLines = Files.readAllLines(resolved);
            int totalLines = allLines.size();
            boolean truncated = totalLines > maxLines;
            List<String> lines = truncated ? allLines.subList(0, maxLines) : allLines;

            String content = lines.stream().collect(Collectors.joining("\n"));
            if (truncated) {
                content += "\n\n... truncated (" + totalLines + " total lines, showing first " + maxLines + ")";
            }
            return content;
        } catch (IOException e) {
            return "Error reading file: " + e.getMessage();
        }
    }
}
