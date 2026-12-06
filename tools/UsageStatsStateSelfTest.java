package io.github.zilinhero.zilinvchat;

import java.util.UUID;

public final class UsageStatsStateSelfTest {
    private static void check(boolean ok, String name) {
        if (!ok) throw new AssertionError(name);
        System.out.println("PASS " + name);
    }
    public static void main(String[] args) {
        UsageStatsState fresh = UsageStatsState.fromStored(false, null);
        check(!fresh.enabled && fresh.installId == null, "fresh / old-version default off, no ID");
        check(fresh.withEnabled(false).installId == null, "disable before consent creates no ID");
        UsageStatsState first = fresh.withEnabled(true);
        check(first.enabled && UUID.fromString(first.installId).version() == 4 && UUID.fromString(first.installId).variant() == 2, "first opt-in UUID v4");
        UsageStatsState reopened = UsageStatsState.fromStored(true, first.installId);
        check(reopened.enabled && first.installId.equals(reopened.installId), "stored consent and ID reload");
        UsageStatsState disabled = reopened.withEnabled(false);
        check(!disabled.enabled && first.installId.equals(disabled.installId), "disable preserves ID");
        UsageStatsState enabledAgain = UsageStatsState.fromStored(false, disabled.installId).withEnabled(true);
        check(enabledAgain.enabled && first.installId.equals(enabledAgain.installId), "re-enable preserves ID");
        check(first.installId.equals(enabledAgain.withEnabled(true).installId), "repeated enable idempotent");
        check(!first.installId.equals(fresh.withEnabled(true).installId), "independent fresh state gets different ID");
        for (String bad : new String[]{null, "", "invalid", "00000000-0000-0000-0000-000000000000", "550e8400-e29b-11d4-a716-446655440000"}) {
            UsageStatsState invalid = UsageStatsState.fromStored(true, bad);
            if (invalid.enabled || invalid.installId != null) throw new AssertionError("corrupt state must fail closed");
        }
        System.out.println("PASS missing / corrupt / non-v4 ID fails closed without generating ID");
        System.out.println("ALL USAGE STATS STATE TESTS PASSED");
    }
}
