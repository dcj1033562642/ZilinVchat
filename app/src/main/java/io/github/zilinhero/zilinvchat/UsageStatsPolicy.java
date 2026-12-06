package io.github.zilinhero.zilinvchat;

import java.time.LocalDate;
import java.time.ZoneOffset;

/** Pure delivery policy. Server day is authoritative; client day is only a traffic optimization. */
final class UsageStatsPolicy {
    static final long RETRY_MS = 60_000L;
    private UsageStatsPolicy() {}
    static String today() { return LocalDate.now(ZoneOffset.ofHours(8)).toString(); }
    static boolean registered(String id, String ackId) { return id != null && id.equals(ackId); }
    static boolean activeDue(String id, String ackId, String today, String lastDay, String build, String lastBuild) {
        return !registered(id, ackId) || !today.equals(lastDay) || !build.equals(lastBuild);
    }
    static boolean retryAllowed(long now, long last) { return last < 0 || now - last >= RETRY_MS; }
    static boolean validVersion(String s) { return s != null && s.matches("[0-9][0-9A-Za-z._+\\-]{0,39}"); }
    static boolean validDay(String s) {
        if (s == null || !s.matches("[0-9]{4}-[0-9]{2}-[0-9]{2}")) return false;
        try { LocalDate.parse(s); return true; } catch (RuntimeException e) { return false; }
    }
}
