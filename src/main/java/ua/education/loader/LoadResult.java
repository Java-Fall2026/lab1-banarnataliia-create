package ua.education.loader;

import java.util.List;

public record LoadResult(int readCount, int addedCount, List<RejectedRecord> rejected) {
    public LoadResult {
        rejected = List.copyOf(rejected);
    }

    public int rejectedCount() { return (int) rejected.stream().map(RejectedRecord::recordNumber).distinct().count(); }
}
