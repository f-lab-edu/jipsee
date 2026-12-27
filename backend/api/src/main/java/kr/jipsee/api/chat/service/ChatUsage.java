package kr.jipsee.api.chat.service;

import com.openai.core.JsonValue;
import com.openai.models.completions.CompletionUsage;
import java.math.BigDecimal;
import org.springframework.ai.chat.metadata.Usage;

public class ChatUsage {

    private boolean recorded;
    private boolean extrasReadable = true;
    private boolean usageMissing;
    private int inputTokens;
    private int outputTokens;
    private long cacheReadTokens;
    private long cacheWriteTokens;
    private BigDecimal cost = BigDecimal.ZERO;

    public synchronized void record(Usage usage) {
        recorded = true;
        inputTokens += usage.getPromptTokens() == null ? 0 : usage.getPromptTokens();
        outputTokens += usage.getCompletionTokens() == null ? 0 : usage.getCompletionTokens();
        cacheReadTokens += usage.getCacheReadInputTokens() == null ? 0 : usage.getCacheReadInputTokens();
        if (!(usage.getNativeUsage() instanceof CompletionUsage nativeUsage)) {
            extrasReadable = false;
            return;
        }
        Long writeTokens = nativeUsage
                .promptTokensDetails()
                .flatMap(details -> details.cacheWriteTokens())
                .orElse(null);
        BigDecimal roundCost = readCost(nativeUsage);
        if (writeTokens == null || roundCost == null) {
            extrasReadable = false;
            return;
        }
        cacheWriteTokens += writeTokens;
        cost = cost.add(roundCost);
    }

    public synchronized void markUnread() {
        usageMissing = true;
    }

    public synchronized Integer inputTokens() {
        return complete() ? inputTokens : null;
    }

    public synchronized Integer outputTokens() {
        return complete() ? outputTokens : null;
    }

    public synchronized Integer cacheReadTokens() {
        return complete() ? Math.toIntExact(cacheReadTokens) : null;
    }

    public synchronized Integer cacheWriteTokens() {
        return complete() && extrasReadable ? Math.toIntExact(cacheWriteTokens) : null;
    }

    public synchronized BigDecimal cost() {
        return complete() && extrasReadable ? cost : null;
    }

    private boolean complete() {
        return recorded && !usageMissing;
    }

    private static BigDecimal readCost(CompletionUsage nativeUsage) {
        Object value = nativeUsage._allProperties().get("cost");
        if (value == null) {
            return null;
        }
        try {
            return ((JsonValue) value).convert(BigDecimal.class);
        } catch (RuntimeException exception) {
            return null;
        }
    }
}
