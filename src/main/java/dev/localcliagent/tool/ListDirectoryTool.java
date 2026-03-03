package dev.localcliagent.tool;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import java.util.stream.Stream;

public class ListDirectoryTool implements BaseTool {

    private final Path workspaceDir;

    public ListDirectoryTool(Path workspaceDir) {
        this.workspaceDir = workspaceDir;
    }

    @Override
    public String name() {
        return "list_directory";
    }

    @Override
    public String description() {
        return "List the contents of a directory, showing [dir] or [file] prefixes.";
    }

    @Override
    public Map<String, Object> parameters() {
        return Map.of(
                "type", "object",
                "properties", Map.of(
                        "path", Map.of(
                                "type", "string",
                                "description", "Directory path to list (relative to workspace)"
                        ),
                        "show_hidden", Map.of(
                                "type", "boolean",
                                "description", "Include hidden files/directories (default: false)"
                        )
                ),
                "required", List.of("path")
        );
    }

    @Override
    public String execute(Map<String, Object> arguments) {
        String dirPath = (String) arguments.get("path");
        if (dirPath == null || dirPath.isEmpty()) {
            return "Error: path is required";
        }

        boolean showHidden = Boolean.TRUE.equals(arguments.get("show_hidden"));
        Path resolved = workspaceDir.resolve(dirPath);

        if (!Files.exists(resolved)) {
            return "Error: directory not found: " + dirPath;
        }
        if (!Files.isDirectory(resolved)) {
            return "Error: not a directory: " + dirPath;
        }

        try (Stream<Path> entries = Files.list(resolved)) {
            List<String> lines = entries
                    .filter(p -> showHidden || !p.getFileName().toString().startsWith("."))
                    .sorted()
                    .map(p -> {
                        String prefix = Files.isDirectory(p) ? "[dir]  " : "[file] ";
                        return prefix + p.getFileName().toString();
                    })
                    .collect(Collectors.toList());

            if (lines.isEmpty()) {
                return "Directory is empty: " + dirPath;
            }
            return String.join("\n", lines);
        } catch (IOException e) {
            return "Error listing directory: " + e.getMessage();
        }
    }
}
