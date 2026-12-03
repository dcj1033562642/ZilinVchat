package io.github.zilinhero.zilinvchat;

public final class ReadAllDbCandidatesSelfTest {
    private static void check(boolean condition, String reason) {
        if (!condition) throw new AssertionError(reason);
    }
    public static void main(String[] args) {
        var pool = new ReadAllDbCandidates(3);
        Object good = new Object(), wrong = new Object(), closed = new Object(), later = new Object();
        check(pool.snapshot().isEmpty(), "initially empty");
        pool.capture(good); pool.capture(wrong); pool.capture(closed);
        int[] rejected = {0};
        var selected = ReadAllDbCandidates.select(pool.snapshot(), db -> {
            if (db == closed) throw new IllegalStateException("closed");
            return db == good ? 48 : -1;
        }, (index, reason) -> rejected[0]++);
        check(selected != null && selected.db == good && selected.pending == 48 && selected.index == 2 && rejected[0] == 2, "skip wrong and closed candidates");
        check(pool.capture(good), "host recapture moves to first");
        check(!pool.capture(good), "identity deduplication");
        check(pool.snapshot().size() == 3 && pool.snapshot().get(0) == good, "deduplicated recency");
        pool.capture(later);
        check(pool.snapshot().size() == 3 && pool.snapshot().get(0) == later && !pool.snapshot().contains(wrong), "bounded eviction");
        check(ReadAllDbCandidates.select(pool.snapshot(), db -> -1, (i, r) -> {}) == null, "fail closed");
        selected = ReadAllDbCandidates.select(pool.snapshot(), db -> db == later ? 0 : -1, (i,r) -> {});
        check(selected != null && selected.pending == 0 && selected.db == later, "verified zero unread");
        pool.clear();
        check(pool.snapshot().isEmpty(), "reset");
        check(ReadAllCompatibility.forAdapter(WeChatCompatibility.Adapter.CN_8080).candidatePreflight, "CN pool enabled");
        check(!ReadAllCompatibility.forAdapter(WeChatCompatibility.Adapter.PLAY_8079).candidatePreflight && ReadAllCompatibility.forAdapter(WeChatCompatibility.Adapter.PLAY_8080).candidatePreflight, "3202 candidate pool only, 3183 unchanged");
        check(ReadAllCompatibility.forAdapter(WeChatCompatibility.Adapter.PLAY_8080).playAggregateRead && !ReadAllCompatibility.forAdapter(WeChatCompatibility.Adapter.PLAY_8080).cnAggregateRead, "3202 distinct aggregate route");
        check(!ReadAllCompatibility.forAdapter(WeChatCompatibility.Adapter.CN_8080).playAggregateRead && ReadAllCompatibility.forAdapter(WeChatCompatibility.Adapter.CN_8080).cnAggregateRead, "3220 distinct aggregate route");
        check(!ReadAllCompatibility.forAdapter(WeChatCompatibility.Adapter.PLAY_8079).playAggregateRead && !ReadAllCompatibility.forAdapter(WeChatCompatibility.Adapter.PLAY_8079).cnAggregateRead, "3183 no aggregate route");
        System.out.println("PASS candidate recency, deduplication, bounded eviction, closed/wrong fallback, zero count, fail closed, exact CN and Play 3202 gates");
    }
}
