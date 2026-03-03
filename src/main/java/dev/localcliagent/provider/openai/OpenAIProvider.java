package dev.localcliagent.provider.openai;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.openai.client.OpenAIClient;
import com.openai.client.okhttp.OpenAIOkHttpClient;
import com.openai.core.JsonValue;
import com.openai.models.ChatModel;
import com.openai.models.FunctionDefinition;
import com.openai.models.FunctionParameters;
import com.openai.models.chat.completions.ChatCompletion;
import com.openai.models.chat.completions.ChatCompletionAssistantMessageParam;
import com.openai.models.chat.completions.ChatCompletionCreateParams;
import com.openai.models.chat.completions.ChatCompletionMessageParam;
import com.openai.models.chat.completions.ChatCompletionFunctionTool;
import com.openai.models.chat.completions.ChatCompletionMessageFunctionToolCall;
import com.openai.models.chat.completions.ChatCompletionMessageToolCall;
import com.openai.models.chat.completions.ChatCompletionSystemMessageParam;
import com.openai.models.chat.completions.ChatCompletionTool;
import com.openai.models.chat.completions.ChatCompletionToolMessageParam;
import com.openai.models.chat.completions.ChatCompletionUserMessageParam;
import dev.localcliagent.provider.LLMProvider;
import dev.localcliagent.provider.LLMResponse;
import dev.localcliagent.provider.Message;
import dev.localcliagent.provider.ToolCall;
import dev.localcliagent.tool.BaseTool;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * OpenAI Chat Completions provider backed by the official Java SDK.
 */
public class OpenAIProvider implements LLMProvider {

    private final OpenAIClient client;
    private final String model;
    private final ObjectMapper mapper = new ObjectMapper();

    public OpenAIProvider(String apiKey, String model) {
        this.client = OpenAIOkHttpClient.builder()
                .apiKey(apiKey)
                .build();
        this.model = model;
    }

    @Override
    public LLMResponse chat(List<Message> conversation, List<BaseTool> tools) {
        ChatCompletionCreateParams.Builder builder = ChatCompletionCreateParams.builder()
                .model(ChatModel.of(model));

        for (Message msg : conversation) {
            builder.addMessage(toSdkMessage(msg));
        }
        for (BaseTool tool : tools) {
            builder.addTool(toSdkTool(tool));
        }

        ChatCompletion completion = client.chat().completions().create(builder.build());
        var message = completion.choices().getFirst().message();

        String text = message.content().orElse(null);
        List<ToolCall> toolCalls = message.toolCalls().orElse(List.of()).stream()
                .map(this::fromSdkToolCall)
                .toList();

        return new LLMResponse(text, toolCalls);
    }

    // --- SDK type conversions -----------------------------------------------

    private ChatCompletionMessageParam toSdkMessage(Message msg) {
        return switch (msg) {
            case Message.SystemMessage m -> ChatCompletionMessageParam.ofSystem(
                    ChatCompletionSystemMessageParam.builder()
                            .content(m.content())
                            .build());

            case Message.UserMessage m -> ChatCompletionMessageParam.ofUser(
                    ChatCompletionUserMessageParam.builder()
                            .content(m.content())
                            .build());

            case Message.AssistantMessage m -> {
                var b = ChatCompletionAssistantMessageParam.builder();
                if (m.content() != null) {
                    b.content(m.content());
                }
                if (m.toolCalls() != null) {
                    for (ToolCall tc : m.toolCalls()) {
                        b.addToolCall(ChatCompletionMessageToolCall.ofFunction(
                                ChatCompletionMessageFunctionToolCall.builder()
                                        .id(tc.id())
                                        .function(ChatCompletionMessageFunctionToolCall.Function.builder()
                                                .name(tc.name())
                                                .arguments(toJson(tc.arguments()))
                                                .build())
                                        .build()));
                    }
                }
                yield ChatCompletionMessageParam.ofAssistant(b.build());
            }

            case Message.ToolResultMessage m -> ChatCompletionMessageParam.ofTool(
                    ChatCompletionToolMessageParam.builder()
                            .toolCallId(m.toolCallId())
                            .content(m.content())
                            .build());
        };
    }

    private ChatCompletionTool toSdkTool(BaseTool tool) {
        Map<String, Object> params = tool.parameters();
        FunctionParameters.Builder fpBuilder = FunctionParameters.builder();
        params.forEach((key, value) -> fpBuilder.putAdditionalProperty(key, JsonValue.from(value)));

        return ChatCompletionTool.ofFunction(
                ChatCompletionFunctionTool.builder()
                        .function(FunctionDefinition.builder()
                                .name(tool.name())
                                .description(tool.description())
                                .parameters(fpBuilder.build())
                                .build())
                        .build());
    }

    private ToolCall fromSdkToolCall(ChatCompletionMessageToolCall tc) {
        var fn = tc.asFunction();
        return new ToolCall(
                fn.id(),
                fn.function().name(),
                parseJson(fn.function().arguments())
        );
    }

    @SuppressWarnings("unchecked")
    private Map<String, Object> parseJson(String json) {
        try {
            return mapper.readValue(json, new TypeReference<>() {
            });
        } catch (Exception e) {
            return Map.of();
        }
    }

    private String toJson(Map<String, Object> map) {
        try {
            return mapper.writeValueAsString(map);
        } catch (Exception e) {
            return "{}";
        }
    }
}
