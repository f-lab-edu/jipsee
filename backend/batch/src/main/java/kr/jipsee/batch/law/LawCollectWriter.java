package kr.jipsee.batch.law;

import java.time.Clock;
import java.time.LocalDateTime;
import kr.jipsee.law.dto.LawDocument;
import kr.jipsee.law.service.LawService;
import lombok.RequiredArgsConstructor;
import org.springframework.batch.infrastructure.item.Chunk;
import org.springframework.batch.infrastructure.item.ItemWriter;

@RequiredArgsConstructor
public class LawCollectWriter implements ItemWriter<LawDocument> {
    private final LawService lawService;
    private final Clock clock;

    @Override
    public void write(Chunk<? extends LawDocument> chunk) {
        for (LawDocument document : chunk) {
            boolean unchanged = lawService
                    .findStored(document.lawId())
                    .filter(stored -> stored.lawKey().equals(document.lawKey())
                            && stored.effectiveDate().equals(document.effectiveDate()))
                    .isPresent();

            if (!unchanged) {
                lawService.replace(document, LocalDateTime.now(clock));
            }
        }
    }
}
