package ru.miet.geopopularity.web;

import ru.miet.geopopularity.util.MarketplaceCsvRepository;

import java.util.List;

public final class GeneratedBatchStore {
    private static final GeneratedBatchStore INSTANCE = new GeneratedBatchStore();

    private volatile MarketplaceCsvRepository.BatchData currentBatch = new MarketplaceCsvRepository.BatchData(
            List.of(), List.of(), List.of()
    );
    private volatile long version;

    public static GeneratedBatchStore getInstance() {
        return INSTANCE;
    }

    public MarketplaceCsvRepository.BatchData getCurrentBatch() {
        return currentBatch;
    }

    public long getVersion() {
        return version;
    }

    public synchronized void publish(MarketplaceCsvRepository.BatchData batch) {
        currentBatch = new MarketplaceCsvRepository.BatchData(
                batch.packets(), batch.trafficRows(), batch.telemetryRows()
        );
        version++;
    }

    public boolean hasBatch() {
        return !currentBatch.trafficRows().isEmpty();
    }
}