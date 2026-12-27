package kr.jipsee.api.chat.llm;

import java.util.ArrayList;
import java.util.List;
import org.springframework.ai.chat.messages.AssistantMessage;
import org.springframework.ai.chat.model.ChatModel;
import org.springframework.ai.chat.model.ChatResponse;
import org.springframework.ai.chat.model.Generation;
import org.springframework.ai.chat.prompt.Prompt;
import reactor.core.publisher.Flux;

public class StubChatModel implements ChatModel {

    private final List<Prompt> prompts = new ArrayList<>();
    private String answer = "";
    private Flux<ChatResponse> chunks = Flux.empty();

    public StubChatModel answering(String answer) {
        this.answer = answer;
        return this;
    }

    public StubChatModel streaming(Flux<ChatResponse> chunks) {
        this.chunks = chunks;
        return this;
    }

    public StubChatModel streaming(String... texts) {
        return streaming(Flux.fromArray(texts)
                .map(text -> new ChatResponse(List.of(new Generation(new AssistantMessage(text))))));
    }

    public List<Prompt> prompts() {
        return List.copyOf(prompts);
    }

    @Override
    public ChatResponse call(Prompt prompt) {
        prompts.add(prompt);
        return new ChatResponse(List.of(new Generation(new AssistantMessage(answer))));
    }

    @Override
    public Flux<ChatResponse> stream(Prompt prompt) {
        prompts.add(prompt);
        return chunks;
    }
}
