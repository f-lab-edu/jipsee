package kr.jipsee.api.config;

import io.sentry.Hint;
import io.sentry.ITransportFactory;
import io.sentry.RequestDetails;
import io.sentry.SentryEnvelope;
import io.sentry.SentryEnvelopeItem;
import io.sentry.SentryEvent;
import io.sentry.SentryItemType;
import io.sentry.SentryOptions;
import io.sentry.transport.ITransport;
import io.sentry.transport.RateLimiter;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.atomic.AtomicInteger;

class RecordingTransportFactory implements ITransportFactory {

    private final List<SentryEvent> events = new CopyOnWriteArrayList<>();
    private final AtomicInteger transactions = new AtomicInteger();
    private final AtomicInteger created = new AtomicInteger();

    @Override
    public ITransport create(SentryOptions options, RequestDetails requestDetails) {
        created.incrementAndGet();
        return new ITransport() {
            @Override
            public void send(SentryEnvelope envelope, Hint hint) {
                for (SentryEnvelopeItem item : envelope.getItems()) {
                    if (item.getHeader().getType() == SentryItemType.Transaction) {
                        transactions.incrementAndGet();
                    }
                    if (item.getHeader().getType() == SentryItemType.Event) {
                        events.add(readEvent(item, options));
                    }
                }
            }

            @Override
            public void flush(long timeoutMillis) {}

            @Override
            public RateLimiter getRateLimiter() {
                return null;
            }

            @Override
            public void close(boolean isRestarting) {}

            @Override
            public void close() {}
        };
    }

    List<SentryEvent> events() {
        return List.copyOf(events);
    }

    int transactionCount() {
        return transactions.get();
    }

    int createdCount() {
        return created.get();
    }

    void reset() {
        events.clear();
        transactions.set(0);
    }

    private static SentryEvent readEvent(SentryEnvelopeItem item, SentryOptions options) {
        try {
            return item.getEvent(options.getSerializer());
        } catch (Exception exception) {
            throw new IllegalStateException(exception);
        }
    }
}
