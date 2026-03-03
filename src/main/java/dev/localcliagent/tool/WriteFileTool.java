package dev.localcliagent.tool;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.util.List;
import java.util.Map;

public class WriteFileTool implements BaseTool {

    private final Path workspaceDir;

    public WriteFileTool(Path workspaceDir) {
        this.workspaceDir = workspaceDir;
    }

    @Override
    public String name() {
        return "write_file";
    }

    @Override
    public String description() {
        return "Write or append content to a file. Creates parent directories if needed.";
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
                        "content", Map.of(
                                "type", "string",
                                "description", "Content to write to the file"
                        ),
                        "append", Map.of(
                                "type", "boolean",
                                "description", "If true, append to file instead of overwriting (default: false)"
                        )
                ),
                "required", List.of("file_path", "content")
        );
    }

    @Override
    public String execute(Map<String, Object> arguments) {
        String filePath = (String) arguments.get("file_path");
        String content = (String) arguments.get("content");

        if (filePath == null || filePath.isEmpty()) {
            return "Error: file_path is required";
        }
        if (content == null) {
            return "Error: content is required";
        }

        boolean append = Boolean.TRUE.equals(arguments.get("append"));
        Path resolved = workspaceDir.resolve(filePath);

        try {
            Path parent = resolved.getParent();
            if (parent != null && !Files.exists(parent)) {
                Files.createDirectories(parent);
            }

            byte[] bytes = content.getBytes();
            if (append) {
                Files.write(resolved, bytes,
                        StandardOpenOption.CREATE, StandardOpenOption.APPEND);
                return "Appended to: " + filePath + " (" + bytes.length + " bytes)";
            } else {
                Files.write(resolved, bytes,
                        StandardOpenOption.CREATE, StandardOpenOption.TRUNCATE_EXISTING);
                return "Written: " + filePath + " (" + bytes.length + " bytes)";
            }
        } catch (IOException e) {
            return "Error writing file: " + e.getMessage();
        }
    }
}
