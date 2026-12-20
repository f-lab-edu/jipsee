package kr.jipsee.batch.law;

import java.util.List;
import org.springframework.batch.infrastructure.item.support.AbstractItemCountingItemStreamItemReader;

public class LawCollectReader extends AbstractItemCountingItemStreamItemReader<String> {
    private final String oc;
    private final List<String> lawIds;

    public LawCollectReader(String oc, List<String> lawIds) {
        this.oc = oc;
        this.lawIds = lawIds;
        setName("lawCollectReader");
    }

    @Override
    protected String doRead() {
        int index = getCurrentItemCount() - 1;
        return index < lawIds.size() ? lawIds.get(index) : null;
    }

    @Override
    protected void doOpen() {
        if (oc == null || oc.isBlank()) {
            throw new IllegalStateException("LAW_OC가 설정되지 않아 법제처를 호출하지 않음");
        }
    }

    @Override
    protected void doClose() {}
}
