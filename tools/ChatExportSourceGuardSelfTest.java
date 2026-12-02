package io.github.zilinhero.zilinvchat;

public final class ChatExportSourceGuardSelfTest {
    static void check(boolean result) { if (!result) throw new AssertionError(); }
    public static void main(String[] args) {
        String a = "/test/account-a/EnMicroMsg.db", b = "/test/account-b/EnMicroMsg.db";
        ChatExportSourceGuard g = new ChatExportSourceGuard();
        check(!ChatExportSourceGuard.isCorePath(null));
        check(!ChatExportSourceGuard.isCorePath("EnMicroMsg.db"));
        check(!ChatExportSourceGuard.isCorePath(a + "-wal"));
        check(!g.observe("/test/other.db"));
        check(g.unbound()); check(g.observe(a)); check(g.matches(a));
        check(g.observe(a)); check(!g.matches(b)); check(!g.ambiguous());
        check(!g.observe(b)); check(g.ambiguous());
        check(!g.matches(a)); check(!g.matches(b)); check(!g.observe(a));
        System.out.println("ChatExportSourceGuardSelfTest PASS");
    }
}
