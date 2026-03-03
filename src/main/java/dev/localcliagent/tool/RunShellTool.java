package dev.localcliagent.tool;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import java.util.concurrent.TimeUnit;
import java.util.stream.Collectors;

public class RunShellTool implements BaseTool {

    private final Path workspaceDir;

    public RunShellTool(Path workspaceDir) {
        this.workspaceDir = workspaceDir;
    }

    @Override
    public String name() {
        return "run_shell";
    }

    @Override
    public String description() {
        return "Execute a shell command in the workspace directory and return its output.";
    }

    @Override
    public Map<String, Object> parameters() {
        return Map.of(
                "type", "object",
                "properties", Map.of(
                        "command", Map.of(
                                "type", "string",
                                "description", "The shell command to execute."
                        ),
                        "timeout", Map.of(
                                "type", "integer",
                                "description", "Maximum seconds to wait for the command to finish (default 30)."
                        )
                ),
                "required", List.of("command")
        );
    }

    @Override
    public String execute(Map<String, Object> arguments) {
        String command = (String) arguments.get("command");
        if (command == null || command.isBlank()) {
            return "Error: 'command' argument is required and must not be blank.";
        }

        int timeout = 30;
        Object timeoutArg = arguments.get("timeout");
        if (timeoutArg instanceof Number n) {
            timeout = n.intValue();
        }

        try {
            ProcessBuilder pb = new ProcessBuilder("/bin/sh", "-c", command);
            pb.directory(workspaceDir.toFile());
            pb.redirectErrorStream(false);

            Process process = pb.start();

            String stdout;
            String stderr;
            try (
                    BufferedReader outReader = new BufferedReader(new InputStreamReader(process.getInputStream()));
                    BufferedReader errReader = new BufferedReader(new InputStreamReader(process.getErrorStream()))
            ) {
                stdout = outReader.lines().collect(Collectors.joining("\n"));
                stderr = errReader.lines().collect(Collectors.joining("\n"));
            }

            boolean finished = process.waitFor(timeout, TimeUnit.SECONDS);
            if (!finished) {
                process.destroyForcibly();
                return "Error: Command timed out after " + timeout + " seconds and was killed.";
            }

            int exitCode = process.exitValue();
            return "Exit code: " + exitCode + "\n\nSTDOUT:\n" + stdout + "\n\nSTDERR:\n" + stderr;

        } catch (Exception e) {
            return "Error executing command: " + e.getMessage();
        }
    }
}
