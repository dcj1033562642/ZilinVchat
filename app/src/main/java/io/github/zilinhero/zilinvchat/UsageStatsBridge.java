package io.github.zilinhero.zilinvchat;

import android.content.ContentProvider;
import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.net.Uri;
import android.os.Binder;
import android.os.Bundle;

/** Same-space WeChat UID may signal a resume, but cannot read consent, UUID, or supply data. */
public final class UsageStatsBridge extends ContentProvider {
    static final Uri URI = Uri.parse("content://io.github.zilinhero.zilinvchat.usage_stats");
    @Override public boolean onCreate() { return true; }
    @Override public Bundle call(String method, String arg, Bundle extras) {
        Context c = getContext();
        if (c == null || !"com.tencent.mm".equals(getCallingPackage())) throw new SecurityException("WeChat only");
        try {
            if (c.getPackageManager().getApplicationInfo("com.tencent.mm", 0).uid != Binder.getCallingUid())
                throw new SecurityException("UID mismatch");
        } catch (android.content.pm.PackageManager.NameNotFoundException e) { throw new SecurityException("Unknown caller"); }
        if (!"foreground".equals(method) || arg != null || (extras != null && !extras.isEmpty()))
            throw new IllegalArgumentException("Unsupported call");
        // Never return consent or any identity. Provider and settings share the default app process.
        try { UsageStatsReporter.request(c, true); }
        catch (RuntimeException e) { android.util.Log.w("ZilinVchat", "USAGE_STATS_BRIDGE_FAILED"); }
        return new Bundle();
    }
    @Override public Cursor query(Uri u, String[] p, String s, String[] a, String o) { throw new SecurityException("No query"); }
    @Override public String getType(Uri u) { return null; }
    @Override public Uri insert(Uri u, ContentValues v) { throw new SecurityException("No insert"); }
    @Override public int delete(Uri u, String s, String[] a) { throw new SecurityException("No delete"); }
    @Override public int update(Uri u, ContentValues v, String s, String[] a) { throw new SecurityException("No update"); }
}
