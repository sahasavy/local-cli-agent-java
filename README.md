# Local CLI Agent

A natural-language powered CLI agent built with Java 21 that demonstrates the core concepts of **agentic AI**
development. The agent uses LLM APIs (OpenAI or Anthropic) with **tool calling** to execute local tasks - file
operations, shell commands, web search, math, Git, HTTP requests, database queries, and more.

I built this from scratch using the official OpenAI and Anthropic Java SDKs, Picocli for the CLI, and YAML-based
configuration. The project is structured around SOLID principles and common design patterns (Strategy, Factory,
Registry, Builder) to keep things clean and extensible.

---

## Table of Contents

- [Architecture](#architecture)
- [Project Structure](#project-structure)
- [Prerequisites](#prerequisites)
- [Setup](#setup)
- [Usage](#usage)
- [How It Works](#how-it-works)
- [Adding New Tools](#adding-new-tools)
- [Configuration Reference](#configuration-reference)
- [Design Decisions](#design-decisions)
- [Next Steps](#next-steps)

---

## Architecture

```
┌──────────────────────────────────────────────────────────┐
│                  CLI Interface (cli/)                    │
│              Main.java · ConsoleHelper.java              │
└────────────────────────┬─────────────────────────────────┘
                         │
                         ▼
┌──────────────────────────────────────────────────────────┐
│                  Agent Layer (agent/)                    │
│                                                          │
│   Agent.java          ← core loop                        │
│   AgentBuilder.java   ← fluent construction              │
│   ToolRegistry.java   ← tool lookup                      │
│   ToolExecutionListener.java ← event callbacks           │
│                                                          │
│   1. User input  ──▶  LLM                                │
│   2. LLM decides:  respond  OR  call tool(s)             │
│   3. If tool call  ──▶  execute  ──▶  feed result back   │
│   4. Repeat until final text response                    │
└──────────┬───────────────────────────┬───────────────────┘
           │                           │
           ▼                           ▼
┌────────────────────────┐   ┌─────────────────────────────────┐
│  Providers (provider/) │   │         Tools (tool/)           │
│                        │   │                                 │
│  LLMProvider           │   │  search_files · create_note     │
│  ├─ openai/            │   │  read_file · write_file         │
│  │  OpenAIProvider     │   │  list_directory · word_count    │
│  └─ anthropic/         │   │  run_shell · git_status         │
│     AnthropicProvider  │   │  calculator · web_search        │
│                        │   │  http_request · database_query  │
└────────────────────────┘   └─────────────────────────────────┘
```

**Design principles:**

- **Strategy pattern** - `LLMProvider` interface lets providers be swapped with a single config flag
- **Factory pattern** - `LLMProviderFactory` creates the right provider from configuration
- **Registry pattern** - `ToolRegistry` manages tool lookup; adding new tools is just `.register()`
- **Builder pattern** - `Agent.builder()` provides fluent, validated construction
- **Observer pattern** - `ToolExecutionListener` decouples the agent from UI rendering
- **Official SDKs** - OpenAI and Anthropic Java SDKs for type-safe, production-grade API calls
- **YAML config** - hierarchical `application.yml` with environment variable overrides

---

## Project Structure

```
local-cli-agent-java/
├── build.gradle                           ← dependencies & build config
├── settings.gradle
├── application.yml                        ← config file
├── .gitignore
├── README.md
├── docs/
│   ├── CONCEPTS.md                        ← what agents are and how they work
│   ├── ARCHITECTURE.md                    ← architecture deep-dive
│   └── ADDING_TOOLS.md                    ← guide for writing custom tools
└── src/main/java/dev/localcliagent/
    ├── cli/                               ← CLI layer
    │   ├── Main.java                      ← Picocli entry point & REPL
    │   └── ConsoleHelper.java             ← ANSI coloured terminal output
    ├── config/                            ← Configuration
    │   └── AppConfig.java                 ← typed records, YAML + env loading
    ├── agent/                             ← Core agent logic
    │   ├── Agent.java                     ← the agent loop
    │   ├── AgentBuilder.java              ← builder pattern
    │   ├── ToolRegistry.java              ← registry pattern
    │   └── ToolExecutionListener.java     ← observer callback
    ├── provider/                          ← LLM provider abstraction
    │   ├── LLMProvider.java               ← strategy interface
    │   ├── LLMProviderFactory.java        ← factory pattern
    │   ├── Message.java                   ← sealed conversation types
    │   ├── LLMResponse.java               ← response record
    │   ├── ToolCall.java                  ← tool call record
    │   ├── ToolResult.java                ← tool result record
    │   ├── openai/
    │   │   └── OpenAIProvider.java        ← OpenAI SDK implementation
    │   └── anthropic/
    │       └── AnthropicProvider.java     ← Anthropic SDK implementation
    └── tool/                              ← Tool implementations
        ├── BaseTool.java                  ← tool interface
        ├── FileSearchTool.java
        ├── CreateNoteTool.java
        ├── ReadFileTool.java
        ├── WriteFileTool.java
        ├── ListDirectoryTool.java
        ├── WordCountTool.java
        ├── RunShellTool.java
        ├── WebSearchTool.java
        ├── CalculatorTool.java
        ├── GitStatusTool.java
        ├── HttpRequestTool.java
        └── DatabaseQueryTool.java
```

---

## Prerequisites

- **Java 21+** (the project uses records, sealed types, text blocks, and pattern matching)
- **Gradle** (or use the Gradle wrapper if one is added later)
- An API key for at least one provider:
    - [OpenAI API key](https://platform.openai.com/api-keys)
    - [Anthropic API key](https://console.anthropic.com/settings/keys)

---

## Setup

### 1. Navigate to the project

```bash
cd /path/to/local-cli-agent-java
```

### 2. Update the configuration file

Edit `application.yml` to set workspace directory, model preferences, etc. API keys should be set as
**environment variables** rather than stored in the YAML file:

```bash
export OPENAI_API_KEY=sk-...
export ANTHROPIC_API_KEY=sk-ant-...
export TAVILY_API_KEY=tvly-...
```

### 3. Build the project

```bash
gradle build
```

### 4. Run the agent

```bash
# Interactive mode (REPL)
gradle run --console=plain

# Single query mode
gradle run --console=plain --args='--query "Find all Java files in my workspace"'

# Use a specific provider
gradle run --console=plain --args='--provider anthropic'
```

---

## Usage

### Interactive Mode

```
$ gradle run --console=plain

╭─ Welcome ─────────────────────────────────────────────────────────╮
│ Local CLI Agent                                                   │
│ Provider: openai  |  Workspace: /Users/sahasavy/Sourav/Projects   │
│ Type help for usage, quit to exit.                                │
╰───────────────────────────────────────────────────────────────────╯

You > Find all Java files that contain "import java.util"

  tool → search_files {pattern=*.java, content=import java.util}
  ✓ done

╭─ Agent ──────────────────────────────────────────────────╮
│ I found 4 Java files that import java.util:              │
│   - src/Main.java (line 3)                               │
│   - src/Agent.java (line 5)                              │
│   ...                                                    │
╰──────────────────────────────────────────────────────────╯

You > Calculate sqrt(144) + 2^10

  tool → calculator {expression=sqrt(144) + 2^10}
  ✓ done

╭─ Agent ──────────────────────────────────────────────────╮
│ sqrt(144) + 2^10 = 1036                                  │
╰──────────────────────────────────────────────────────────╯
```

### In-Session Commands

| Command | Action                                      |
|---------|---------------------------------------------|
| `help`  | Show available commands and example queries |
| `clear` | Reset conversation history (start fresh)    |
| `quit`  | Exit the agent (also: `exit`, `q`)          |

---

## How It Works

Here's what happens under the hood when a query is typed:

### Step 1 - User Input

Type: `"Summarise the file report.txt"`

### Step 2 - LLM Reasoning

The agent sends the message along with tool definitions (JSON schemas) to the LLM via the SDK.
The LLM doesn't respond with plain text - instead it fires back a **tool call request**:

```json
{
  "tool": "read_file",
  "arguments": {
    "file_path": "report.txt"
  }
}
```

### Step 3 - Tool Execution

The agent looks up `read_file` in the `ToolRegistry`, calls `tool.execute(arguments)`, and notifies
the `ToolExecutionListener`. The file contents come back as a string.

### Step 4 - Result Feedback

The agent adds a `ToolResultMessage` to the conversation and sends it back to the LLM.

### Step 5 - Final Response

Now the LLM has the file contents in context. It generates a human-friendly summary and returns plain
text, which the agent displays.

If the LLM needs *multiple* tools (say, search for a file first, then read it), it loops through
steps 2–4 until it has everything it needs.

---

## Adding New Tools

Check out [docs/ADDING_TOOLS.md](docs/ADDING_TOOLS.md) for the full guide.

---

## Configuration Reference

Configuration loads from three sources, highest priority first:

1. **Environment variables** (always use for secrets)
2. **`application.yml`** in the working directory
3. **Built-in defaults**

| Env Variable          | YAML Path                   | Default                    | Description                                               |
|-----------------------|-----------------------------|----------------------------|-----------------------------------------------------------|
| `LLM_PROVIDER`        | `llm.provider`              | `openai`                   | `openai` or `anthropic`                                   |
| `OPENAI_API_KEY`      | `llm.openai.api-key`        | -                          | OpenAI API key                                            |
| `OPENAI_MODEL`        | `llm.openai.model`          | `gpt-4o-mini`              | OpenAI model name                                         |
| `ANTHROPIC_API_KEY`   | `llm.anthropic.api-key`     | -                          | Anthropic API key                                         |
| `ANTHROPIC_MODEL`     | `llm.anthropic.model`       | `claude-sonnet-4-20250514` | Anthropic model name                                      |
| `WORKSPACE_DIR`       | `agent.workspace-dir`       | `$HOME`                    | Root directory the agent operates on                      |
| `NOTES_DIR`           | `agent.notes-dir`           | `$HOME/notes`              | Where created notes are saved                             |
| `MAX_TOOL_ITERATIONS` | `agent.max-tool-iterations` | `10`                       | Safety limit on consecutive tool calls                    |
| `TAVILY_API_KEY`      | `tools.tavily-api-key`      | -                          | API key for web_search ([tavily.com](https://tavily.com)) |
| `DATABASE_PATH`       | `tools.database-path`       | -                          | Default SQLite database path                              |
