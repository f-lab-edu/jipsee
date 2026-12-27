package kr.jipsee.api.chat.service;

import java.util.concurrent.atomic.AtomicBoolean;
import org.springframework.ai.chat.client.ChatClientRequest;
import org.springframework.ai.chat.client.ChatClientResponse;
import org.springframework.ai.chat.client.advisor.ToolCallingAdvisor;
import org.springframework.ai.chat.client.advisor.api.CallAdvisor;
import org.springframework.ai.chat.client.advisor.api.CallAdvisorChain;
import org.springframework.ai.chat.client.advisor.api.StreamAdvisor;
import org.springframework.ai.chat.client.advisor.api.StreamAdvisorChain;
import org.springframework.ai.chat.metadata.Usage;
import org.springframework.ai.chat.model.ChatResponse;
import reactor.core.publisher.Flux;

public class UsageRecordingAdvisor implements CallAdvisor, StreamAdvisor {

    public static final String USAGE_KEY = "jipsee.chat.usage";

    @Override
    public String getName() {
        return "UsageRecordingAdvisor";
    }

    @Override
    public int getOrder() {
        return ToolCallingAdvisor.DEFAULT_ORDER + 1;
    }

    @Override
    public ChatClientResponse adviseCall(ChatClientRequest request, CallAdvisorChain chain) {
        ChatClientResponse response = chain.nextCall(request);
        if (!record(request, response)) {
            markUnread(request);
        }
        return response;
    }

    @Override
    public Flux<ChatClientResponse> adviseStream(ChatClientRequest request, StreamAdvisorChain chain) {
        return Flux.defer(() -> {
            AtomicBoolean recorded = new AtomicBoolean();
            return chain.nextStream(request)
                    .doOnNext(response -> {
                        if (record(request, response)) {
                            recorded.set(true);
                        }
                    })
                    .doOnComplete(() -> {
                        if (!recorded.get()) {
                            markUnread(request);
                        }
                    });
        });
    }

    private static void markUnread(ChatClientRequest request) {
        if (request.context().get(USAGE_KEY) instanceof ChatUsage collector) {
            collector.markUnread();
        }
    }

    private static boolean record(ChatClientRequest request, ChatClientResponse response) {
        if (!(request.context().get(USAGE_KEY) instanceof ChatUsage collector)) {
            return false;
        }
        ChatResponse chatResponse = response.chatResponse();
        if (chatResponse == null || chatResponse.getMetadata() == null) {
            return false;
        }
        Usage usage = chatResponse.getMetadata().getUsage();
        if (usage == null || usage.getNativeUsage() == null || !(usage.getTotalTokens() > 0)) {
            return false;
        }
        collector.record(usage);
        return true;
    }
}
