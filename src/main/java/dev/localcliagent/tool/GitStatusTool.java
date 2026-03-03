package dev.localcliagent.tool;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import java.util.concurrent.TimeUnit;
import java.util.stream.Collectors;

public class GitStatusTool implements BaseTool {

    private final Path workspaceDir;

    public GitStatusTool(Path workspaceDir) {
        this.workspaceDir = workspaceDir;
    }

    @Override
    public String name() {
        return "git_status";
    }

    @Override
    public String description() {
        return "Show the current git branch and working-tree status for the workspace.";
    }

    @Override
    public Map<String, Object> parameters() {
        return Map.of(
                "type", "object",
                "properties", Map.of(
                        "directory", Map.of(
                                "type", "string",
                                "description", "Optional subdirectory to scope the status to."
                        ),
                        "short", Map.of(
                                "type", "boolean",
                                "description", "If true, use the short-format output (default false)."
                        )
                ),
                "required", List.of()
        );
    }

    @Override
    public String execute(Map<String, Object> arguments) {
        Path targetDir = workspaceDir;
        Object dirArg = arguments.get("directory");
        if (dirArg instanceof String sub && !sub.isBlank()) {
            targetDir = workspaceDir.resolve(sub);
        }

        boolean shortFormat = false;
        Object shortArg = arguments.get("short");
        if (shortArg instanceof Boolean b) {
            shortFormat = b;
        }

        String branch = runGitCommand(targetDir, "git", "branch", "--show-current");
        if (branch.startsWith("Error:")) {
            return branch;
        }

        String statusCommand = shortFormat ? "git status --short" : "git status";
        String[] statusArgs = shortFormat
                ? new String[]{"git", "status", "--short"}
                : new String[]{"git", "status"};
        String status = runGitCommand(targetDir, statusArgs);
        if (status.startsWith("Error:")) {
            return status;
        }

        return "Branch: " + branch.strip() + "\n\n" + status;
    }

    private String runGitCommand(Path directory, String... command) {
        try {
            ProcessBuilder pb = new ProcessBuilder(command);
            pb.directory(directory.toFile());
            pb.redirectErrorStream(true);

            Process process = pb.start();

            String output;
            try (BufferedReader reader = new BufferedReader(new InputStreamReader(process.getInputStream()))) {
                output = reader.lines().collect(Collectors.joining("\n"));
            }

            boolean finished = process.waitFor(10, TimeUnit.SECONDS);
            if (!finished) {
                process.destroyForcibly();
                return "Error: Git command timed out.";
            }

            if (process.exitValue() != 0) {
                return "Error: " + output;
            }

            return output;

        } catch (Exception e) {
            String msg = e.getMessage();
            if (msg != null && msg.contains("No such file")) {
                return "Error: git is not installed or not found on PATH.";
            }
            return "Error running git: " + msg;
        }
    }
}
