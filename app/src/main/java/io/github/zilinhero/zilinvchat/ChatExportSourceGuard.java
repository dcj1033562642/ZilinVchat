package io.github.zilinhero.zilinvchat;

/** Process-local source identity guard. No disk persistence or account data logging.
 * All access is serialized by the caller. A different observed core path permanently
 * invalidates this process's export source until the host is restarted. */
final class ChatExportSourceGuard {
    private String bound;
    private boolean ambiguous;
    static boolean isCorePath(String path) {
        return path != null && path.startsWith("/") && path.endsWith("/EnMicroMsg.db");
    }
    boolean unbound() { return bound == null; }
    boolean ambiguous() { return ambiguous; }
    boolean observe(String path) {
        if (!isCorePath(path) || ambiguous) return false;
        if (bound == null) bound = path;
        else if (!bound.equals(path)) { ambiguous = true; bound = null; return false; }
        return true;
    }
    boolean matches(String path) {
        return !ambiguous && bound != null && bound.equals(path);
    }
}
