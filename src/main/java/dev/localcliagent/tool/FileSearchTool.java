package dev.localcliagent.tool;

import java.io.IOException;
import java.nio.file.*;
import java.nio.file.attribute.BasicFileAttributes;
import java.util.*;

public class FileSearchTool implements BaseTool {

    private static final Set<String> SKIP_DIRS = Set.of(
            ".gradle", "build", ".git", "__pycache__", "node_modules", ".venv", "venv", ".idea"
    );
    private static final int MAX_RESULTS = 50;

    private final Path workspaceDir;

    public FileSearchTool(Path workspaceDir) {
        this.workspaceDir = workspaceDir;
    }

    @Override
    public String name() {
        return "search_files";
    }

    @Override
    public String description() {
        return "Search for files by glob pattern and optionally by content. "
                + "Returns matching file paths relative to the workspace.";
    }

    @Override
    public Map<String, Object> parameters() {
        return Map.of(
                "type", "object",
                "properties", Map.of(
                        "pattern", Map.of(
                                "type", "string",
                                "description", "Glob pattern for filename matching (default: \"*\")"
                        ),
                        "content", Map.of(
                                "type", "string",
                                "description", "Case-insensitive text to search for inside files"
                        ),
                        "directory", Map.of(
                                "type", "string",
                                "description", "Subdirectory to scope the search to"
                        )
                ),
                "required", List.of()
        );
    }

    @Override
    public String execute(Map<String, Object> arguments) {
        String pattern = (String) arguments.getOrDefault("pattern", "*");
        String content = (String) arguments.getOrDefault("content", null);
        String directory = (String) arguments.getOrDefault("directory", null);

        Path searchRoot = workspaceDir;
        if (directory != null && !directory.isEmpty()) {
            searchRoot = workspaceDir.resolve(directory);
        }

        if (!Files.isDirectory(searchRoot)) {
            return "Error: directory not found: " + searchRoot;
        }

        PathMatcher matcher = FileSystems.getDefault().getPathMatcher("glob:" + pattern);
        List<String> results = new ArrayList<>();

        try {
            Files.walkFileTree(searchRoot, new SimpleFileVisitor<>() {
                @Override
                public FileVisitResult preVisitDirectory(Path dir, BasicFileAttributes attrs) {
                    if (SKIP_DIRS.contains(dir.getFileName().toString())) {
                        return FileVisitResult.SKIP_SUBTREE;
                    }
                    return FileVisitResult.CONTINUE;
                }

                @Override
                public FileVisitResult visitFile(Path file, BasicFileAttributes attrs) {
                    if (results.size() >= MAX_RESULTS) {
                        return FileVisitResult.TERMINATE;
                    }
                    if (!matcher.matches(file.getFileName())) {
                        return FileVisitResult.CONTINUE;
                    }
                    if (content != null && !content.isEmpty()) {
                        try {
                            String text = Files.readString(file);
                            if (!text.toLowerCase().contains(content.toLowerCase())) {
                                return FileVisitResult.CONTINUE;
                            }
                        } catch (IOException e) {
                            return FileVisitResult.CONTINUE;
                        }
                    }
                    results.add(workspaceDir.relativize(file).toString());
                    return FileVisitResult.CONTINUE;
                }

                @Override
                public FileVisitResult visitFileFailed(Path file, IOException exc) {
                    return FileVisitResult.CONTINUE;
                }
            });
        } catch (IOException e) {
            return "Error walking file tree: " + e.getMessage();
        }

        if (results.isEmpty()) {
            return "No files found matching pattern: " + pattern;
        }

        StringBuilder sb = new StringBuilder();
        sb.append("Found ").append(results.size()).append(" file(s)");
        if (results.size() >= MAX_RESULTS) {
            sb.append(" (capped at ").append(MAX_RESULTS).append(")");
        }
        sb.append(":\n");
        for (String r : results) {
            sb.append(r).append("\n");
        }
        return sb.toString().stripTrailing();
    }
}
