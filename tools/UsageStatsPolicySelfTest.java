package io.github.zilinhero.zilinvchat;

public final class UsageStatsPolicySelfTest {
    private static void check(boolean b, String label) {
        if (!b) throw new AssertionError(label);
        System.out.println("PASS " + label);
    }
    public static void main(String[] args) {
        String a = "a", b = "b", day = "2026-12-06", build = "67:37:8.0.80:3202";
        check(!UsageStatsPolicy.registered(a, ""), "first registration due");
        check(UsageStatsPolicy.registered(a, a), "same UUID registered");
        check(!UsageStatsPolicy.registered(a, b), "changed UUID registration due");
        check(UsageStatsPolicy.activeDue(a, a, day, "", build, ""), "register alone does not count active");
        check(!UsageStatsPolicy.activeDue(a, a, day, day, build, build), "same day and build dedup");
        check(UsageStatsPolicy.activeDue(a, a, "2026-12-07", day, build, build), "next day active due");
        check(UsageStatsPolicy.activeDue(a, a, day, day, "68:37:8.0.80:3202", build), "module upgrade active due");
        check(UsageStatsPolicy.activeDue(a, a, day, day, "67:37:8.0.80:3220", build), "WeChat build change active due");
        check(UsageStatsPolicy.activeDue(b, a, day, day, build, build), "changed installation active due");
        check(UsageStatsPolicy.retryAllowed(0, -1), "first attempt allowed");
        check(!UsageStatsPolicy.retryAllowed(59999, 0), "retry throttled");
        check(UsageStatsPolicy.retryAllowed(60000, 0), "retry boundary allowed");
        check(UsageStatsPolicy.validVersion("4.0.0-phase3") && UsageStatsPolicy.validVersion("8.0.80"), "server version format");
        check(!UsageStatsPolicy.validVersion("unknown") && !UsageStatsPolicy.validVersion("8.0.80 x"), "invalid version rejected");
        check(UsageStatsPolicy.validDay(day) && !UsageStatsPolicy.validDay("2026-02-30"), "server day validation");
    }
}
