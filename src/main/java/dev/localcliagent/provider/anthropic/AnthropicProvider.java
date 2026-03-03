package dev.localcliagent.provider.anthropic;

import com.anthropic.client.AnthropicClient;
import com.anthropic.client.okhttp.AnthropicOkHttpClient;
import com.anthropic.core.JsonValue;
import com.anthropic.models.messages.ContentBlock;
import com.anthropic.models.messages.ContentBlockParam;
import com.anthropic.models.messages.MessageCreateParams;
import com.anthropic.models.messages.MessageParam;
import com.anthropic.models.messages.Model;
import com.anthropic.models.messages.Tool;
import com.anthropic.models.messages.ToolResultBlockParam;
import com.anthropic.models.messages.ToolUseBlockParam;
import com.anthropic.models.messages.TextBlockParam;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import dev.localcliagent.provider.LLMProvider;
import dev.localcliagent.provider.LLMResponse;
import dev.localcliagent.provider.Message;
import dev.localcliagent.provider.ToolCall;
import dev.localcliagent.tool.BaseTool;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * Anthropic Messages API provider backed by the official Java SDK.
 *
 */
public class AnthropicProvider implements LLMProvider {

    private final AnthropicClient client;
    private final String model;
    private final ObjectMapper mapper = new ObjectMapper();

    public AnthropicProvider(String apiKey, String model) {
        this.client = AnthropicOkHttpClient.builder()
                .apiKey(apiKey)
                .build();
        this.model = model;
    }

    @Override
    public LLMResponse chat(List<Message> conversation, List<BaseTool> tools) {
        String systemPrompt = null;
        List<MessageParam> sdkMessages = new ArrayList<>();

        for (Message msg : conversation) {
            switch (msg) {
                case Message.SystemMessage m -> systemPrompt = m.content();
                case Message.UserMessage m -> sdkMessages.add(
                        MessageParam.builder()
                                .role(MessageParam.Role.USER)
                                .content(m.content())
                                .build());
                case Message.AssistantMessage m -> sdkMessages.add(buildAssistantParam(m));
                case Message.ToolResultMessage m -> mergeToolResult(sdkMessages, m);
            }
        }

        MessageCreateParams.Builder builder = MessageCreateParams.builder()
                .model(Model.of(model))
                .maxTokens(4096)
                .messages(sdkMessages);

        if (systemPrompt != null) {
            builder.system(systemPrompt);
        }
        for (BaseTool tool : tools) {
            builder.addTool(toSdkTool(tool));
        }

        var response = client.messages().create(builder.build());

        List<String> textParts = new ArrayList<>();
        List<ToolCall> toolCalls = new ArrayList<>();

        for (ContentBlock block : response.content()) {
            if (block.isText()) {
                textParts.add(block.asText().text());
            } else if (block.isToolUse()) {
                var toolUse = block.asToolUse();
                toolCalls.add(new ToolCall(
                        toolUse.id(),
                        toolUse.name(),
                        parseJsonValue(toolUse._input())
                ));
            }
        }

        String text = textParts.isEmpty() ? null : String.join("\n", textParts);
        return new LLMResponse(text, toolCalls);
    }

    // --- SDK type conversions -----------------------------------------------

    private MessageParam buildAssistantParam(Message.AssistantMessage m) {
        List<ContentBlockParam> blocks = new ArrayList<>();
        if (m.content() != null) {
            blocks.add(ContentBlockParam.ofText(
                    TextBlockParam.builder().text(m.content()).build()));
        }
        if (m.toolCalls() != null) {
            for (ToolCall tc : m.toolCalls()) {
                blocks.add(ContentBlockParam.ofToolUse(
                        ToolUseBlockParam.builder()
                                .id(tc.id())
                                .name(tc.name())
                                .input(JsonValue.from(tc.arguments()))
                                .build()));
            }
        }
        return MessageParam.builder()
                .role(MessageParam.Role.ASSISTANT)
                .contentOfBlockParams(blocks)
                .build();
    }

    /**
     * Anthropic requires all tool results for a turn to be in a single
     * {@code user} message. If the last message is already a user message
     * carrying tool results, append to it; otherwise create a new one.
     */
    private void mergeToolResult(List<MessageParam> messages, Message.ToolResultMessage m) {
        var resultBlock = ContentBlockParam.ofToolResult(
                ToolResultBlockParam.builder()
                        .toolUseId(m.toolCallId())
                        .content(m.content())
                        .build());

        if (!messages.isEmpty()) {
            MessageParam last = messages.getLast();
            if (last.role() == MessageParam.Role.USER && hasToolResultBlocks(last)) {
                List<ContentBlockParam> merged = new ArrayList<>(extractContentBlocks(last));
                merged.add(resultBlock);
                messages.set(messages.size() - 1,
                        MessageParam.builder()
                                .role(MessageParam.Role.USER)
                                .contentOfBlockParams(merged)
                                .build());
                return;
            }
        }
        messages.add(MessageParam.builder()
                .role(MessageParam.Role.USER)
                .contentOfBlockParams(List.of(resultBlock))
                .build());
    }

    private boolean hasToolResultBlocks(MessageParam msg) {
        try {
            var content = msg._content();
            return content != null && content.asKnown().isPresent();
        } catch (Exception e) {
            return false;
        }
    }

    private List<ContentBlockParam> extractContentBlocks(MessageParam msg) {
        try {
            var content = msg._content();
            if (content != null && content.asKnown().isPresent()) {
                return new ArrayList<>(content.asKnown().get().asBlockParams());
            }
        } catch (Exception e) {
            // fall through
        }
        return new ArrayList<>();
    }

    private Tool toSdkTool(BaseTool tool) {
        Map<String, Object> params = tool.parameters();
        Tool.InputSchema.Builder schemaBuilder = Tool.InputSchema.builder();
        params.forEach((key, value) -> {
            if ("type".equals(key)) {
                schemaBuilder.type(JsonValue.from(value));
            } else {
                schemaBuilder.putAdditionalProperty(key, JsonValue.from(value));
            }
        });

        return Tool.builder()
                .name(tool.name())
                .description(tool.description())
                .inputSchema(schemaBuilder.build())
                .build();
    }

    @SuppressWarnings("unchecked")
    private Map<String, Object> parseJsonValue(JsonValue jsonValue) {
        try {
            String json = mapper.writeValueAsString(jsonValue);
            return mapper.readValue(json, new TypeReference<>() {
            });
        } catch (Exception e) {
            return Map.of();
        }
    }
}
