package io.github.zilinhero.zilinvchat;

import android.os.SystemClock;
import android.util.Log;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.lang.reflect.Field;

/**
 * Phase 3.9.42. Actual WeChat container-aware native voice relay bridge.
 *
 * The user explicitly arms the next naturally initiated native voice send in a
 * chosen chat.  At the previously confirmed nk0.x#E entry (after normal record
 * creation, before its native CDN upload) the existing outgoing SILK payload is
 * transactionally replaced with the already received SILK payload.
 *
 * Does not issue any network task, synthesize DB records or message objects,
 * invoke a native sender, or silently pick a recipient. Source is never written.
 * The next outgoing recording is created automatically by WeChat after native contact selection.
 */
final class VoiceForwardRelay {
    private static final String TAG = "ZilinVchat";
    private static final long TTL_MS = 120_000L;
    private static final long MAX_FILE = 8L * 1024 * 1024;
    private static final byte[] SILK = new byte[]{'#','!','S','I','L','K','_','V','3'};
    private static File armedSource;
    private static String armedKind;
    private static String armedTarget;
    private static boolean nativeMode;
    private static long armedAt;
    private static int armedCount, attempted, substituted;

    private VoiceForwardRelay() {}

    static synchronized String arm(File file) {
        String sourceKind = silkKind(file);
        if (sourceKind == null) {
            Log.w(TAG, "VOICE_RELAY_ARM status=reject reason=source_not_silk_or_unreadable");
            return "无法读取所选语音。请先播放收到的语音，再长按选择转发";
        }
        armedSource = file;
        armedKind = sourceKind;
        armedAt = SystemClock.elapsedRealtime();
        armedTarget = null; nativeMode = false;
        armedCount++;
        Log.i(TAG, "VOICE_RELAY_ARM status=ready ttlSec=120 sourceKind=" + sourceKind
                + " sourceValid=true sequential=" + armedCount);
        return "已准备：请进入目标聊天，发送一条时长接近的占位语音";
    }

    static synchronized String armForNative(File f,String recipient) {
        if (recipient==null || recipient.isEmpty()) return "无效的收件人";
        String result=arm(f);
        if (armedSource!=null) { armedTarget=recipient;nativeMode=true; }
        return result;
    }
    static synchronized boolean isNativeArmed() {return nativeMode && armedSource!=null;}
    static synchronized void cancelNative() {
        if(nativeMode) {armedSource=null;armedKind=null;armedTarget=null;armedAt=0;nativeMode=false;}
    }

    /** Invoked only from the established, naturally called nk0.x#E entry. */
    static synchronized boolean onNativeVoiceSend(Object state, File outgoing) {
        File source = armedSource;
        if (source == null) return false;
        if(nativeMode && (armedTarget==null || !armedTarget.equals(stringField(state,"a")))) {
            info("VOICE_RELAY_SEND status=skipped reason=recipient_mismatch");
            return false;
        }
        String expectedKind = armedKind;
        long age = SystemClock.elapsedRealtime() - armedAt;
        // One-shot: neither an unrelated later send nor any retry may inherit state.
        armedSource = null;
        armedKind = null;
        armedAt = 0;
        armedTarget = null;nativeMode=false;
        attempted++;
        if (age < 0 || age > TTL_MS) {
            info("VOICE_RELAY_SEND status=skipped reason=expired");
            return false;
        }
        String sourceKind = silkKind(source);
        String outgoingKind = silkKind(outgoing);
        if (sourceKind == null || outgoingKind == null) {
            info("VOICE_RELAY_SEND status=skipped reason=invalid_voice_container"
                    + " sourceKind=" + printableKind(sourceKind)
                    + " outgoingKind=" + printableKind(outgoingKind));
            return false;
        }
        // WeChat voice files are actually 0x02 + '#!SILK_V3' (silk_prefixed),
        // NOT plain '#!SILK_V3'. Never mix the two container variants.
        if (!sourceKind.equals(outgoingKind) || !sourceKind.equals(expectedKind)) {
            info("VOICE_RELAY_SEND status=skipped reason=container_kind_mismatch"
                    + " sourceKind=" + sourceKind + " outgoingKind=" + outgoingKind);
            return false;
        }
        // The outgoing filename was already proved to end in fk0.d.b on this
        // exact app/version. Reject unexpected tasks rather than overwriting.
        String b = stringField(state, "b");
        if (b == null || b.length() < 4 || outgoing == null ||
                !fileStem(outgoing).endsWith(b)) {
            info("VOICE_RELAY_SEND status=skipped reason=record_token_mismatch");
            return false;
        }
        try {
            if (source.getCanonicalFile().equals(outgoing.getCanonicalFile())) {
                info("VOICE_RELAY_SEND status=skipped reason=same_file");
                return false;
            }
            long bytes = source.length();
            if (bytes < 16 || bytes > MAX_FILE) {
                info("VOICE_RELAY_SEND status=skipped reason=source_size");
                return false;
            }
            replaceWithBackup(source, outgoing);
            substituted++;
            info("VOICE_RELAY_SEND status=payload_substituted sourceKind=" + sourceKind
                + " outgoingKind=" + outgoingKind + " bytesBucket=" + bucket(bytes)
                + " nativeFlowContinues=true outCount=" + substituted);
            return true;
        } catch (Throwable error) {
            Log.e(TAG, "VOICE_RELAY_SEND status=failed kind=" + error.getClass().getSimpleName());
            return false;
        }
    }

    static synchronized void summary() {
        info("VOICE_RELAY_SUMMARY arms=" + armedCount + " attempts=" + attempted
                + " substituted=" + substituted + " pending=" + (armedSource != null));
    }

    /**
     * Stage a complete copy before modifying the destination, back up the
     * natural recording and restore it if replacement fails at any point.
     * Only operates on the outgoing file created by WeChat itself.
     */
    private static void replaceWithBackup(File incoming, File recorded) throws IOException {
        File parent = recorded.getParentFile();
        if (parent == null || !parent.isDirectory()) throw new IOException("missing_parent");
        String key = Long.toHexString(System.nanoTime());
        File staged = new File(parent, ".zilin_voice_staged_" + key + ".amr");
        File backup = new File(parent, ".zilin_voice_backup_" + key + ".amr");
        boolean backedUp = false;
        boolean replaceStarted = false;
        boolean preserveBackup = false;
        try {
            transfer(incoming, staged);
            if (staged.length() != incoming.length() || !validSilk(staged))
                throw new IOException("stage_incomplete");
            transfer(recorded, backup);
            if (backup.length() != recorded.length() || !validSilk(backup))
                throw new IOException("backup_incomplete");
            backedUp = true;
            replaceStarted = true;
            transfer(staged, recorded);
            if (recorded.length() != staged.length() || !validSilk(recorded))
                throw new IOException("replacement_incomplete");
        } catch (IOException | RuntimeException e) {
            if (backedUp && replaceStarted) {
                try { transfer(backup, recorded); }
                catch (Throwable restore) {
                    preserveBackup = true;
                    Log.e(TAG, "VOICE_RELAY_RESTORE status=failed kind=" + restore.getClass().getSimpleName());
                }
            }
            throw e;
        } finally {
            if (!staged.delete() && staged.exists()) staged.deleteOnExit();
            if (!preserveBackup && !backup.delete() && backup.exists()) backup.deleteOnExit();
        }
    }

    private static void transfer(File src, File dst) throws IOException {
        byte[] buffer = new byte[32 * 1024];
        try (InputStream in = new FileInputStream(src);
             FileOutputStream out = new FileOutputStream(dst, false)) {
            long sum = 0;
            int count;
            while ((count = in.read(buffer)) != -1) {
                sum += count;
                if (sum > MAX_FILE) throw new IOException("oversize");
                out.write(buffer, 0, count);
            }
            out.getFD().sync();
        }
    }
    private static boolean validSilk(File f) { return silkKind(f) != null; }

    /**
     * Prior on-device traces confirmed that real WeChat voice files are
     * `silk_prefixed`:
     * first byte 0x02, then '#!SILK_V3'.
     * 3.9.41 erroneously required '#!SILK_V3' at byte ZERO, causing arm()
     * to reject every genuine incoming WeChat SILK recording.
     *
     * Accept both known SILK envelope variants (for compatibility), but
     * demand the outgoing target use exactly the same variant as the source.
     */
    private static String silkKind(File f) {
        if (f == null || !f.isFile() || !f.canRead() || f.length() < 16 || f.length() > MAX_FILE)
            return null;
        if (!f.getName().toLowerCase(java.util.Locale.ROOT).endsWith(".amr")) return null;
        byte[] first = new byte[SILK.length + 1];
        try (FileInputStream in = new FileInputStream(f)) {
            int offset = 0;
            while (offset < first.length) {
                int count = in.read(first, offset, first.length - offset);
                if (count < 0) break;
                if (count == 0) break;
                offset += count;
            }
            boolean direct = true;
            boolean prefixed = offset >= first.length && (first[0] & 0xff) == 2;
            for (int i = 0; i < SILK.length; i++) {
                if (first[i] != SILK[i]) direct = false;
                if (prefixed && first[i + 1] != SILK[i]) prefixed = false;
            }
            if (prefixed) return "silk_prefixed";
            if (direct) return "silk";
            return null;
        } catch (Throwable error) { return null; }
    }
    private static String printableKind(String kind) { return kind == null ? "invalid" : kind; }
    private static String stringField(Object obj, String name) {
        for (Class<?> c = obj == null ? null : obj.getClass(); c != null && c != Object.class; c = c.getSuperclass()) {
            try {
                Field f = c.getDeclaredField(name);
                f.setAccessible(true);
                Object value = f.get(obj);
                return value instanceof String ? (String) value : null;
            } catch (NoSuchFieldException ignored) { /* superclass */ }
              catch (Throwable ignored) { return null; }
        }
        return null;
    }
    private static String fileStem(File f) {
        String name=f.getName(); int dot=name.lastIndexOf('.');
        return dot > 0 ? name.substring(0,dot) : name;
    }
    private static String bucket(long len) {
        if (len < 1024) return "under1k";
        if (len < 65536) return "1kto64k";
        if (len < 1048576) return "64kto1m";
        return "1mplus";
    }
    private static void info(String msg) { Log.i(TAG, msg); }
}
