package t1.llm.api.openai.chat.completions;

import com.openai.client.OpenAIClient;
import com.openai.client.okhttp.OpenAIOkHttpClient;
import com.openai.core.http.StreamResponse;
import com.openai.models.chat.completions.ChatCompletion;
import com.openai.models.chat.completions.ChatCompletionAssistantMessageParam;
import com.openai.models.chat.completions.ChatCompletionChunk;
import com.openai.models.chat.completions.ChatCompletionCreateParams;
import com.openai.models.chat.completions.ChatCompletionMessage;
import commons.model.Message;
import commons.model.Role;
import t1.llm.api.openai.BaseOpenAiClient;

import java.util.List;
import java.util.Optional;

/**
 * OpenAI Chat Completions client using the official OpenAI Java SDK.
 * <p>
 * Demonstrates how the SDK abstracts HTTP and SSE details. Compare with
 * {@link CustomOpenAiChatCompletionsClient} which does the same via raw HTTP.
 */
public class OpenAiChatCompletionsClient extends BaseOpenAiClient {

    private final OpenAIClient client;

    public OpenAiChatCompletionsClient(String endpoint, String modelName, String apiKey, String systemPrompt) {
        super(endpoint, modelName, apiKey, systemPrompt);
        this.client = OpenAIOkHttpClient.builder()
                .apiKey(apiKey)
                .build();
    }

    @Override
    public Message response(List<Message> messages) {
        ChatCompletionCreateParams params = buildParams(messages);
        ChatCompletion chatCompletion = client.chat().completions().create(params);
        String content = Optional.of(chatCompletion)
                .map(ChatCompletion::choices)
                .filter(choices -> !choices.isEmpty())
                .map(List::getFirst)
                .map(ChatCompletion.Choice::message)
                .flatMap(ChatCompletionMessage::content)
                .orElseThrow(() -> new IllegalStateException("OpenAI response content is absent"));

        System.out.println("Assistant: " + content);
        return new Message(Role.ASSISTANT, content);
    }

    @Override
    public Message streamResponse(List<Message> messages) {
        ChatCompletionCreateParams params = buildParams(messages);
        StringBuilder contentBuilder = new StringBuilder();

        try (StreamResponse<ChatCompletionChunk> streamResponse = client.chat().completions().createStreaming(params)) {
            streamResponse.stream().forEach(chunk -> Optional.ofNullable(chunk)
                    .map(ChatCompletionChunk::choices)
                    .filter(choices -> !choices.isEmpty())
                    .map(List::getFirst)
                    .map(ChatCompletionChunk.Choice::delta)
                    .flatMap(ChatCompletionChunk.Choice.Delta::content)
                    .filter(content -> !content.isBlank())
                    .ifPresent(content -> {
                        System.out.print(content);
                        contentBuilder.append(content);
                    }));
        }
        System.out.println();

        return new Message(Role.ASSISTANT, contentBuilder.toString());
    }

    private ChatCompletionCreateParams buildParams(List<Message> messages) {
        var builder = ChatCompletionCreateParams.builder()
                .model(modelName)
                .addSystemMessage(systemPrompt);

        for (Message m : messages) {
            switch (m.role()) {
                case USER -> builder.addUserMessage(m.content());
                case ASSISTANT -> builder.addMessage(
                        ChatCompletionAssistantMessageParam.builder().content(m.content()).build()
                );
            }
        }

        return builder.build();
    }
}
