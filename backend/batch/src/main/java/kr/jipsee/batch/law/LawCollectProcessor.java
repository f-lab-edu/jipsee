package kr.jipsee.batch.law;

import kr.jipsee.batch.law.client.LawApiClient;
import kr.jipsee.law.dto.LawDocument;
import lombok.RequiredArgsConstructor;
import org.springframework.batch.infrastructure.item.ItemProcessor;

@RequiredArgsConstructor
public class LawCollectProcessor implements ItemProcessor<String, LawDocument> {
    private final LawApiClient client;

    @Override
    public LawDocument process(String lawId) {
        return client.fetch(lawId);
    }
}
