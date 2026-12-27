package kr.jipsee.api.chat.service;

import java.util.ArrayList;
import java.util.List;
import org.springframework.ai.chat.client.ChatClientRequest;
import org.springframework.ai.chat.client.ChatClientResponse;
import org.springframework.ai.chat.client.advisor.ToolCallingAdvisor;
import org.springframework.ai.chat.client.advisor.api.CallAdvisor;
import org.springframework.ai.chat.client.advisor.api.CallAdvisorChain;
import org.springframework.ai.chat.client.advisor.api.StreamAdvisor;
import org.springframework.ai.chat.client.advisor.api.StreamAdvisorChain;
import org.springframework.ai.chat.messages.AssistantMessage;
import org.springframework.ai.chat.messages.Message;
import org.springframework.ai.chat.messages.MessageType;
import org.springframework.ai.chat.messages.ToolResponseMessage;
import org.springframework.ai.chat.messages.UserMessage;
import org.springframework.ai.chat.prompt.ChatOptions;
import org.springframework.ai.chat.prompt.Prompt;
import org.springframework.ai.model.tool.ToolCallingChatOptions;
import org.springframework.ai.openai.OpenAiChatOptions;
import reactor.core.publisher.Flux;

public class ChatLimitAdvisor implements CallAdvisor, StreamAdvisor {

    private static final int MAX_TOOL_ROUNDS = 3;
    private static final int MAX_INPUT_TOKENS = 90_000;
    private static final double TOKENS_PER_CHAR = 1.4;

    @Override
    public String getName() {
        return "ChatLimitAdvisor";
    }

    @Override
    public int getOrder() {
        return ToolCallingAdvisor.DEFAULT_ORDER + 1;
    }

    @Override
    public ChatClientResponse adviseCall(ChatClientRequest request, CallAdvisorChain chain) {
        return chain.nextCall(limit(request));
    }

    @Override
    public Flux<ChatClientResponse> adviseStream(ChatClientRequest request, StreamAdvisorChain chain) {
        return chain.nextStream(limit(request));
    }

    private static ChatClientRequest limit(ChatClientRequest request) {
        Prompt prompt = request.prompt();
        List<Message> messages = trimHistory(prompt);
        ChatOptions options = prompt.getOptions();
        long rounds =
                messages.stream().filter(ToolResponseMessage.class::isInstance).count();
        if (rounds >= MAX_TOOL_ROUNDS && options instanceof OpenAiChatOptions openAiOptions) {
            options = openAiOptions.mutate().toolChoice("none").build();
        }
        return request.mutate().prompt(new Prompt(messages, options)).build();
    }

    private static List<Message> trimHistory(Prompt prompt) {
        List<Message> messages = new ArrayList<>(prompt.getInstructions());
        int oldest = 0;
        while (oldest < messages.size() && messages.get(oldest).getMessageType() == MessageType.SYSTEM) {
            oldest++;
        }
        int question = messages.size() - 1;
        while (question >= 0 && !(messages.get(question) instanceof UserMessage)) {
            question--;
        }
        long length = messages.stream().mapToLong(ChatLimitAdvisor::length).sum() + toolLength(prompt);
        while (oldest < question && length * TOKENS_PER_CHAR > MAX_INPUT_TOKENS) {
            length -= length(messages.remove(oldest));
            question--;
        }
        return messages;
    }

    private static long length(Message message) {
        long length = message.getText() == null ? 0 : message.getText().length();
        if (message instanceof AssistantMessage assistant) {
            length += assistant.getToolCalls().stream()
                    .mapToLong(call -> call.arguments().length())
                    .sum();
        }
        if (message instanceof ToolResponseMessage toolResponse) {
            length += toolResponse.getResponses().stream()
                    .mapToLong(response -> response.responseData().length())
                    .sum();
        }
        return length;
    }

    private static long toolLength(Prompt prompt) {
        if (!(prompt.getOptions() instanceof ToolCallingChatOptions options) || options.getToolCallbacks() == null) {
            return 0;
        }
        return options.getToolCallbacks().stream()
                .map(callback -> callback.getToolDefinition())
                .mapToLong(definition -> definition.description().length()
                        + definition.inputSchema().length())
                .sum();
    }
}
