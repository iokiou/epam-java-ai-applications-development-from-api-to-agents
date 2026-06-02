package t1.llm.api.anthropic;

import com.anthropic.client.AnthropicClient;
import com.anthropic.client.okhttp.AnthropicOkHttpClient;
import com.anthropic.models.messages.ContentBlock;
import com.anthropic.models.messages.MessageCreateParams;
import com.anthropic.models.messages.RawContentBlockDelta;
import com.anthropic.models.messages.RawMessageStreamEvent;
import commons.model.Message;
import commons.model.Role;
import t1.llm.api.AiClient;

import java.util.List;

/**
 * Anthropic Claude client using the official Anthropic Java SDK.
 * <p>
 * Claude's API differs from OpenAI: the system prompt is a separate {@code system} parameter,
 * not a message in the conversation. Max tokens must always be specified.
 * Compare with {@link CustomAnthropicAiClient} for the raw HTTP equivalent.
 */
public class AnthropicAiClient extends AiClient {

    private final AnthropicClient client;

    public AnthropicAiClient(String endpoint, String modelName, String apiKey, String systemPrompt) {
        super(endpoint, modelName, apiKey, systemPrompt);
        this.client = AnthropicOkHttpClient.builder()
                .apiKey(apiKey)
                .build();
    }

    @Override
    public Message response(List<Message> messages) {
        MessageCreateParams params = buildParams(messages);
        com.anthropic.models.messages.Message message = client.messages().create(params);
        var content = message.content().stream()
                .filter(ContentBlock::isText)
                .map(contentBlock -> contentBlock.asText().text())
                .reduce("", String::concat);
        System.out.println("Assistant: " + content);
        return new Message(Role.ASSISTANT, content);
    }

    @Override
    public Message streamResponse(List<Message> messages) {
        var params = buildParams(messages);
        StringBuilder contentSb = new StringBuilder();
        try (var stream = client.messages().createStreaming(params)) {
            stream.stream()
                    .filter(RawMessageStreamEvent::isContentBlockDelta)
                    .map(event -> event.asContentBlockDelta().delta())
                    .filter(RawContentBlockDelta::isText)
                    .map(delta -> delta.asText().text())
                    .forEach(text -> {
                        System.out.print(text);
                        contentSb.append(text);
                    });
        }
        System.out.println();
        return new Message(Role.ASSISTANT, contentSb.toString());
    }

    private MessageCreateParams buildParams(List<Message> messages) {
        var paramsBuilder = MessageCreateParams.builder()
                .model(modelName)
                .system(systemPrompt)
                .maxTokens(1024);

        for (Message m : messages) {
            switch (m.role()) {
                case USER -> paramsBuilder.addUserMessage(m.content());
                case ASSISTANT -> paramsBuilder.addAssistantMessage(m.content());
                default -> {
                }
            }
        }
        return paramsBuilder.build();
    }
}
