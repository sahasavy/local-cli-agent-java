# Adding New Tools

Here's how to add new tools to the agent.

---

## The Tool Interface

Every tool implements `BaseTool` (in `dev.localcliagent.tool`) and provides four things:

| Member                              | Type     | Purpose                                          |
|-------------------------------------|----------|--------------------------------------------------|
| `name()`                            | `String` | Unique identifier the LLM uses to call this tool |
| `description()`                     | `String` | Natural-language explanation the LLM reads       |
| `parameters()`                      | `Map`    | JSON Schema describing expected arguments        |
| `execute(Map<String, Object> args)` | `String` | Runs the tool, returns a plain-text result       |

---

## Step-by-Step Example: `WordCountTool`

Let's walk through building a simple tool that counts words in text.

### 1. Create the class

```java
// src/main/java/dev/localcliagent/tool/WordCountTool.java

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
        return "Count the number of words in a given text.";
    }

    @Override
    public Map<String, Object> parameters() {
        return Map.of(
            "type", "object",
            "properties", Map.of(
                "text", Map.of(
                    "type", "string",
                    "description", "The text to count words in."
                )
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
        int count = text.strip().split("\\s+").length;
        return "Word count: " + count;
    }
}
```

### 2. Register the tool

In `Main.java`, add it to the `ToolRegistry` inside `buildToolRegistry()`:

```java
private ToolRegistry buildToolRegistry(AppConfig config) {
    return new ToolRegistry()
            .register(new FileSearchTool(config.agent().workspaceDir()))
            .register(new WordCountTool())  // ← add here
            // ...
}
```

### 3. Try it out

```
You > Count the words in "The quick brown fox jumps over the lazy dog"

  tool → word_count {text=The quick brown fox jumps over the lazy dog}
  ✓ done

╭─ Agent ──────────────────────────────────────────────────╮
│ The text contains 9 words.                               │
╰──────────────────────────────────────────────────────────╯
```

---

## Tips for Good Tool Design

### Write clear descriptions

The `description()` and parameter descriptions are the LLM's *only* way to understand a tool. Be
specific:

```java
// Bad - too vague
"Search for stuff"

// Good - specific and actionable
"Search for files in the workspace by filename glob pattern and/or text content. Case-insensitive."
```

### Return structured text

The LLM reads tool output as plain text, so formatting matters:

```java
// Bad
return results.toString();

// Good
return "Found " + results.size() + " items:\n" +
    results.stream().map(r -> "  - " + r).collect(Collectors.joining("\n"));
```

### Handle errors gracefully

Return error messages as strings rather than throwing exceptions. This lets the LLM reason about
what went wrong and potentially recover:

```java
if (!Files.exists(path)) {
    return "Error: file '" + path + "' not found.";
}
```

### Keep tools focused

Each tool should do **one thing well**. Multiple small tools are better than one complex tool - the
LLM is surprisingly good at chaining them together.

---

## Built-in Tools Reference

The project includes 12 tools:

| Tool             | Description                                           |
|------------------|-------------------------------------------------------|
| `search_files`   | Search workspace by filename glob and/or text content |
| `create_note`    | Create a markdown note in the notes directory         |
| `read_file`      | Read file contents for analysis or summarisation      |
| `write_file`     | Create or overwrite a file with given content         |
| `list_directory` | List files and sub-directories                        |
| `word_count`     | Count words in a given text                           |
| `run_shell`      | Execute a shell command and return stdout/stderr      |
| `web_search`     | Search the web using the Tavily API                   |
| `calculator`     | Safely evaluate mathematical expressions              |
| `git_status`     | Show the current Git status of the workspace          |
| `http_request`   | Make an HTTP GET/POST request and return the response |
| `database_query` | Execute SQL queries against a SQLite database         |

---

## More Tool Ideas to Try

| Tool             | Description                                      |
|------------------|--------------------------------------------------|
| `send_email`     | Send an email via JavaMail                       |
| `json_transform` | Parse, query, and transform JSON data            |
| `regex_replace`  | Find and replace with regex across file contents |
| `system_info`    | Return CPU, memory, disk, and OS information     |
| `docker_status`  | List running Docker containers and images        |
