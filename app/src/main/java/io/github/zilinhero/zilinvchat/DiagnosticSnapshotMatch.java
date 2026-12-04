package io.github.zilinhero.zilinvchat;

/** Matching is evidence of build identity, not of a currently running process. */
final class DiagnosticSnapshotMatch {
    private DiagnosticSnapshotMatch() {}
    static String classify(boolean present, String module, String savedModule, String user, String savedUser,
                           String name, String savedName, String code, String savedCode, String fp, String savedFp) {
        if (!present) return "none";
        if (!module.equals(savedModule) || !user.equals(savedUser)) return "stale";
        if (!fp.matches("[a-f0-9]{64}") || "unavailable".equals(name)
                || !code.matches("[0-9]+")) return "unverified";
        return name.equals(savedName) && code.equals(savedCode) && fp.equals(savedFp) ? "matched" : "stale";
    }
}
