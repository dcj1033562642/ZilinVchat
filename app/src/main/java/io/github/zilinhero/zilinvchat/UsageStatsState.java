package io.github.zilinhero.zilinvchat;

import java.util.UUID;

/** Pure consent transition. Reading a missing or corrupt state never creates an ID. */
final class UsageStatsState {
    final boolean enabled;
    final String installId;

    private UsageStatsState(boolean enabled, String installId) {
        this.installId = installId;
        this.enabled = enabled && installId != null;
    }

    static UsageStatsState fromStored(boolean enabled, String id) {
        return new UsageStatsState(enabled, validId(id) ? id : null);
    }

    UsageStatsState withEnabled(boolean requested) {
        if (!requested) return new UsageStatsState(false, installId);
        return new UsageStatsState(true, installId != null ? installId : UUID.randomUUID().toString());
    }

    private static boolean validId(String id) {
        if (id == null || id.length() != 36) return false;
        try {
            UUID uuid = UUID.fromString(id);
            return uuid.version() == 4 && uuid.variant() == 2 && uuid.toString().equals(id);
        } catch (IllegalArgumentException e) {
            return false;
        }
    }
}
