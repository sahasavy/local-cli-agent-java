package dev.localcliagent.cli;

import dev.localcliagent.agent.Agent;
import dev.localcliagent.agent.ToolExecutionListener;
import dev.localcliagent.agent.ToolRegistry;
import dev.localcliagent.config.AppConfig;
import dev.localcliagent.provider.LLMProvider;
import dev.localcliagent.provider.LLMProviderFactory;
import dev.localcliagent.tool.*;
import picocli.CommandLine;
import picocli.CommandLine.Command;
import picocli.CommandLine.Option;

import java.util.Map;
import java.util.Scanner;
import java.util.concurrent.Callable;

/**
 * CLI entry point - supports interactive (REPL) and single-query modes.
 */
@Command(
        name = "local-cli-agent",
        description = "Local CLI Agent - a natural-language powered assistant.",
        mixinStandardHelpOptions = true,
        version = "0.2.0"
)
public class Main implements Callable<Integer> {

    @Option(names = {"-p", "--provider"},
            description = "LLM provider: openai or anthropic (overrides config)")
    private String provider;

    @Option(names = {"-q", "--query"},
            description = "Run a single query and exit (non-interactive mode)")
    private String query;

    @Override
    public Integer call() {
        AppConfig config = AppConfig.load();
        String providerName = (provider != null) ? provider : config.llm().provider();

        ConsoleHelper.printPanel("Welcome",
                ConsoleHelper.bold("Local CLI Agent") + "\n"
                        + "Provider: " + ConsoleHelper.cyan(providerName) + "  |  "
                        + "Workspace: " + ConsoleHelper.cyan(config.agent().workspaceDir().toString()) + "\n"
                        + "Type " + ConsoleHelper.green("help") + " for usage, "
                        + ConsoleHelper.red("quit") + " to exit.",
                "blue");

        Agent agent;
        try {
            agent = buildAgent(config, providerName);
        } catch (IllegalArgumentException e) {
            ConsoleHelper.error(e.getMessage());
            return 1;
        }

        if (query != null) {
            String response = agent.run(query);
            System.out.println();
            ConsoleHelper.printPanel("Agent", response, "blue");
            return 0;
        }

        return runRepl(agent);
    }

    private Agent buildAgent(AppConfig config, String providerName) {
        LLMProvider llmProvider = LLMProviderFactory.create(config.llm(), providerName);
        ToolRegistry registry = buildToolRegistry(config);

        return Agent.builder()
                .provider(llmProvider)
                .toolRegistry(registry)
                .maxIterations(config.agent().maxToolIterations())
                .listener(consoleListener())
                .build();
    }

    private ToolRegistry buildToolRegistry(AppConfig config) {
        return new ToolRegistry()
                .register(new FileSearchTool(config.agent().workspaceDir()))
                .register(new CreateNoteTool(config.agent().notesDir()))
                .register(new ReadFileTool(config.agent().workspaceDir()))
                .register(new WriteFileTool(config.agent().workspaceDir()))
                .register(new ListDirectoryTool(config.agent().workspaceDir()))
                .register(new WordCountTool())
                .register(new RunShellTool(config.agent().workspaceDir()))
                .register(new WebSearchTool(config.tools().tavilyApiKey()))
                .register(new CalculatorTool())
                .register(new GitStatusTool(config.agent().workspaceDir()))
                .register(new HttpRequestTool())
                .register(new DatabaseQueryTool(config.tools().databasePath()));
    }

    private ToolExecutionListener consoleListener() {
        return new ToolExecutionListener() {
            @Override
            public void onToolCall(String toolName, Map<String, Object> arguments) {
                ConsoleHelper.toolCall(toolName, arguments);
            }

            @Override
            public void onToolSuccess(String toolName) {
                ConsoleHelper.toolDone();
            }

            @Override
            public void onToolError(String toolName, String error) {
                ConsoleHelper.toolError(error);
            }
        };
    }

    private int runRepl(Agent agent) {
        Scanner scanner = new Scanner(System.in);
        while (true) {
            System.out.print("\n" + ConsoleHelper.green(ConsoleHelper.bold("You >")) + " ");
            System.out.flush();

            if (!scanner.hasNextLine()) {
                ConsoleHelper.dim("Goodbye!");
                break;
            }

            String userInput = scanner.nextLine().strip();
            if (userInput.isEmpty()) continue;

            if (userInput.equalsIgnoreCase("quit")
                    || userInput.equalsIgnoreCase("exit")
                    || userInput.equalsIgnoreCase("q")) {
                ConsoleHelper.dim("Goodbye!");
                break;
            }

            if (userInput.equalsIgnoreCase("help")) {
                printHelp();
                continue;
            }

            if (userInput.equalsIgnoreCase("clear")) {
                agent.clearHistory();
                ConsoleHelper.dim("Conversation history cleared.");
                continue;
            }

            System.out.println();
            String response = agent.run(userInput);
            System.out.println();
            ConsoleHelper.printPanel("Agent", response, "blue");
        }
        return 0;
    }

    private void printHelp() {
        ConsoleHelper.printPanel("Help",
                ConsoleHelper.bold("Commands") + "\n\n"
                        + "  " + ConsoleHelper.green("help") + "    Show this message\n"
                        + "  " + ConsoleHelper.green("clear") + "   Reset conversation history\n"
                        + "  " + ConsoleHelper.green("quit") + "    Exit the agent  (also: exit, q)\n\n"
                        + ConsoleHelper.bold("Example queries") + "\n\n"
                        + "  \"Find all Java files in my workspace\"\n"
                        + "  \"Create a note about Docker best practices\"\n"
                        + "  \"Summarise the file report.txt\"\n"
                        + "  \"Search for files containing TODO\"\n"
                        + "  \"Run ls -la in my workspace\"\n"
                        + "  \"What is the current git status?\"\n"
                        + "  \"Calculate sqrt(144) + 2^10\"\n"
                        + "  \"Search the web for Java 21 new features\"\n"
                        + "  \"Write a hello.java file with a Hello World program\"\n"
                        + "  \"Fetch the JSON from https://api.example.com/data\"\n",
                "green");
    }

    public static void main(String[] args) {
        int exitCode = new CommandLine(new Main()).execute(args);
        System.exit(exitCode);
    }
}
