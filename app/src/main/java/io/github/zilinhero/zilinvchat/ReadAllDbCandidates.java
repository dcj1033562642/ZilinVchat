package io.github.zilinhero.zilinvchat;

import java.lang.ref.WeakReference;
import java.util.ArrayList;
import java.util.List;

/** Bounded, identity-based list of host-owned live database handles. No disk access. */
final class ReadAllDbCandidates {
    private final int capacity;
    private final ArrayList<WeakReference<Object>> refs = new ArrayList<>();

    ReadAllDbCandidates(int capacity) {
        if (capacity < 1) throw new IllegalArgumentException("capacity");
        this.capacity = capacity;
    }

    synchronized boolean capture(Object db) {
        if (db == null) return false;
        boolean alreadyFirst = !refs.isEmpty() && refs.get(0).get() == db;
        refs.removeIf(ref -> ref.get() == null || ref.get() == db);
        refs.add(0, new WeakReference<>(db));
        while (refs.size() > capacity) refs.remove(refs.size() - 1);
        return !alreadyFirst;
    }

    synchronized List<Object> snapshot() {
        List<Object> result = new ArrayList<>();
        refs.removeIf(ref -> ref.get() == null);
        for (WeakReference<Object> ref : refs) {
            Object value = ref.get();
            if (value != null) result.add(value);
        }
        return result;
    }

    synchronized void clear() { refs.clear(); }

    interface Validator { int count(Object db) throws Exception; }
    interface Rejection { void rejected(int index, String reason); }

    static final class Selection {
        final Object db;
        final int pending;
        final int index;
        Selection(Object db, int pending, int index) {
            this.db = db; this.pending = pending; this.index = index;
        }
    }

    /** First schema-verified live candidate, newest host observation first. */
    static Selection select(List<Object> candidates, Validator validator, Rejection rejected) {
        for (int i = 0; i < candidates.size(); i++) {
            Object db = candidates.get(i);
            try {
                int pending = validator.count(db);
                if (pending >= 0) return new Selection(db, pending, i);
                rejected.rejected(i, "schema_or_count_invalid");
            } catch (Exception e) {
                rejected.rejected(i, e.getClass().getSimpleName());
            }
        }
        return null;
    }
}
