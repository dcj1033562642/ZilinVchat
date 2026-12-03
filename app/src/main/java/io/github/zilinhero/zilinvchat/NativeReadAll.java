package io.github.zilinhero.zilinvchat;

import android.app.Activity;
import android.database.Cursor;
import android.os.Handler;
import android.os.Looper;
import android.util.Log;
import android.widget.Toast;

import java.lang.ref.WeakReference;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;

/**
 * One-tap batch mark-read through WeChat's OWN storage.l4.b0(String).
 * Target: Google Play WeChat 8.0.79 (3183). No contact IDs or message data in logs,
 * no network, no direct bulk UPDATE, and no LauncherUI restart.
 *
 * IMPORTANT: l4.b0(String) is a runtime-observed call, but its side effects for multiple
 * conversations must still be proven by real device testing. Fail closed if not ready.
 */
final class NativeReadAll {
    private static final String TAG = "ZilinVchat";
    private static final Handler MAIN = new Handler(Looper.getMainLooper());
    private static final int MAX_ITEMS = 1000;
    private static final int DB_PREFLIGHT_ROUNDS = 21;
    private static final long DB_PREFLIGHT_INTERVAL_MS = 500L;
    private static final int BATCH_SIZE = 4;
    private static final long BATCH_INTERVAL_MS = 60L;
    private static final String UNREAD_SQL =
            "SELECT username FROM rconversation WHERE "
            + "(unReadCount > 0 OR unReadMuteCount > 0) "
            + "AND username IS NOT NULL AND username <> '' LIMIT 1001";
    private static volatile WeakReference<Object> storage = new WeakReference<>(null);
    private static volatile Method b0;
    private static volatile boolean busy;
    private static volatile ReadAllCompatibility mapping = ReadAllCompatibility.forAdapter(WeChatCompatibility.Adapter.PLAY_8079);

    static void configure(ReadAllCompatibility candidate) {
        storage = new WeakReference<>(null);
        b0 = null;
        mapping = candidate;
    }

    private NativeReadAll() { }

    /** Record a store object only when a WeChat-owned l4 method is naturally called. */
    static void captureStorage(Object receiver) {
        if (mapping == null || receiver == null || !isStore(receiver.getClass())) return;
        if (storage.get() == receiver && b0 != null) return;
        try {
            Class<?> declaringClass = receiver.getClass();
            Method target = null;
            for (Class<?> c = declaringClass; c != null; c = c.getSuperclass()) {
                if (!mapping.storageClass.equals(c.getName())) continue;
                target = c.getDeclaredMethod(mapping.markMethod, String.class);
                if (target.getReturnType() != boolean.class) return;
                target.setAccessible(true);
                break;
            }
            if (target == null) return;
            b0 = target;
            storage = new WeakReference<>(receiver);
            Log.i(TAG, "READ_ALL_NATIVE_STORE_READY class=" + mapping.storageClass + " method=" + mapping.markMethod + "(String):boolean");
        } catch (Throwable t) {
            Log.w(TAG, "READ_ALL_NATIVE_STORE_UNAVAILABLE type=" + t.getClass().getSimpleName());
        }
    }

    private static boolean isStore(Class<?> type) {
        for (Class<?> c = type; c != null; c = c.getSuperclass()) {
            if (mapping.storageClass.equals(c.getName())) return true;
        }
        return false;
    }

    static boolean isReady() {
        Object s = storage.get();
        Method method = b0;
        return s != null && method != null && method.getDeclaringClass().isInstance(s);
    }

    static void execute(Activity activity, Object db) {
        if (busy) {
            toast(activity, "上一轮标记已读仍在执行");
            return;
        }
        if (!isReady() && !ReadAllAction.usesCandidatePreflight()) {
            Log.i(TAG, "READ_ALL_NATIVE_NOT_READY");
            toast(activity, "原生已读接口尚未初始化：请先用微信自带菜单标记一条未读会话，再重试");
            return;
        }
        busy = true;
        Log.i(TAG, "READ_ALL_NATIVE_START mode=wechat_b0 noBulkSql=true");
        new Thread(() -> {
            try {
                final Object verifiedDb;
                final int pending;
                if (ReadAllAction.usesCandidatePreflight()) {
                    ReadAllDbCandidates.Selection selected = awaitVerifiedDb(activity);
                    if (selected == null) throw new IllegalStateException("no verified live database/store");
                    verifiedDb = selected.db;
                    pending = selected.pending;
                } else {
                    verifiedDb = db;
                    pending = ReadAllAction.checkSchemaAndCount(db);
                }
                if (pending < 0) throw new IllegalStateException("schema not verified");
                if (pending == 0) {
                    busy = false;
                    Log.i(TAG, "READ_ALL_NATIVE_ALREADY_CLEAR");
                    toastShort(activity, ReadAllAction.usesCandidatePreflight() ? "会话列表未读数为0" : "已全部已读");
                    return;
                }
                List<String> keys = readKeys(verifiedDb);
                Log.i(TAG, "READ_ALL_NATIVE_PREFLIGHT pending=" + pending
                        + " keys=" + keys.size() + " limit=" + MAX_ITEMS);
                if (pending > MAX_ITEMS || keys.size() > MAX_ITEMS || keys.size() != pending) {
                    throw new IllegalStateException("Unread key count mismatch or too many rows");
                }
                Object store = storage.get();
                if (mapping != null && (mapping.cnAggregateRead || mapping.playAggregateRead) && store == null)
                    throw new IllegalStateException("store lost during preflight");
                ClassLoader loader = store == null ? null : store.getClass().getClassLoader();
                AggregateRead aggregate = mapping != null && mapping.playAggregateRead
                        ? PlayAggregateRead.prepare(mapping, loader, keys)
                        : NativeAggregateRead.prepare(mapping, loader, keys);
                if (aggregate != null) {
                    // Ordinary child updates can affect root counters: process the roots last.
                    keys.sort((a, b) -> Boolean.compare(aggregate.handles(a), aggregate.handles(b)));
                    Log.i(TAG, "READ_AGG_NATIVE_PREFLIGHT_OK rootObjectPath=true adapter="
                            + (mapping.playAggregateRead ? "PLAY_8080" : "CN_8080"));
                }
                MAIN.post(new Batch(activity, verifiedDb, keys, aggregate));
            } catch (Throwable error) {
                busy = false;
                Log.e(TAG, "READ_ALL_NATIVE_PREFLIGHT_FAILED type="
                        + unwrap(error).getClass().getSimpleName(), error);
                toast(activity, "未执行修改：无法安全读取全部未读会话，请查看日志");
            }
        }, "ZilinVchat-native-read-preflight").start();
    }

    /** Bounded read-only cold-start retry, before any native mark-read call. */
    private static ReadAllDbCandidates.Selection awaitVerifiedDb(Activity activity) throws InterruptedException {
        for (int round = 1; round <= DB_PREFLIGHT_ROUNDS; round++) {
            if (activity == null || activity.isDestroyed() || activity.isFinishing()) return null;
            List<Object> candidates = ReadAllAction.candidateSnapshot();
            if (isReady()) {
                ReadAllDbCandidates.Selection selected = ReadAllDbCandidates.select(candidates,
                        ReadAllAction::checkSchemaAndCount,
                        (index, reason) -> Log.i(TAG, "READ_ALL_DB_CANDIDATE_REJECT index=" + index + " reason=" + reason));
                if (selected != null) {
                    Log.i(TAG, "READ_ALL_DB_SELECTED round=" + round + " index=" + selected.index
                            + " candidates=" + candidates.size() + " pending=" + selected.pending);
                    return selected;
                }
            }
            if (round == 1) {
                Log.i(TAG, "READ_ALL_DB_WAIT candidates=" + candidates.size());
                toastShort(activity, "正在等待会话数据库就绪…");
            }
            if (round < DB_PREFLIGHT_ROUNDS) Thread.sleep(DB_PREFLIGHT_INTERVAL_MS);
        }
        Log.w(TAG, "READ_ALL_DB_WAIT_EXHAUSTED");
        return null;
    }

    /** Read only the IDs needed to call the host's own API; never persist or print IDs. */
    private static List<String> readKeys(Object db) throws Exception {
        LinkedHashSet<String> unique = new LinkedHashSet<>();
        Cursor cursor = ReadAllAction.queryRawCompat(db, UNREAD_SQL, false);
        try {
            int column = cursor.getColumnIndex("username");
            if (column < 0) throw new IllegalStateException("missing username column");
            while (cursor.moveToNext()) {
                String value = cursor.getString(column);
                if (value != null && !value.isEmpty()) unique.add(value);
                if (unique.size() > MAX_ITEMS) break;
            }
        } finally { cursor.close(); }
        return new ArrayList<>(unique);
    }

    private static final class Batch implements Runnable {
        final Activity activity;
        final Object db;
        final List<String> keys;
        final AggregateRead aggregate;
        int aggregateCalls;
        int index;
        int returnedTrue;
        int returnedFalse;
        int threw;

        Batch(Activity activity, Object db, List<String> keys, AggregateRead aggregate) {
            this.activity = activity;
            this.db = db;
            this.keys = keys;
            this.aggregate = aggregate;
        }

        @Override public void run() {
            if (!isReady()) {
                finishEarly("storeLost");
                return;
            }
            // WeChat's original menu invokes b0 on its UI thread. Keep the same
            // thread, but spread operations over frames to prevent a long UI stall.
            Object receiver = storage.get();
            Method method = b0;
            int stop = Math.min(keys.size(), index + BATCH_SIZE);
            for (; index < stop; index++) {
                try {
                    String key = keys.get(index);
                    if (aggregate != null && aggregate.handles(key)) {
                        Log.i(TAG, "READ_AGG_ROOT_OBJECT_PATH group=" + key);
                        if (aggregate.apply(receiver, key)) {
                            returnedTrue++;
                            aggregateCalls++;
                            // Return confirms native dispatch, not completion or persistence across restart.
                            Log.i(TAG, "READ_AGG_NATIVE_DISPATCH group=" + key);
                        } else returnedFalse++;
                    } else {
                        Object result = method.invoke(receiver, key);
                        if (Boolean.TRUE.equals(result)) returnedTrue++;
                        else returnedFalse++;
                    }
                } catch (Throwable error) {
                    threw++;
                    Log.w(TAG, "READ_ALL_NATIVE_CALL_FAILED index=" + index
                            + " type=" + unwrap(error).getClass().getSimpleName());
                    // Fail closed on unexpected host behavior. Already-completed calls
                    // cannot be rolled back, but we never fall back to bulk SQL.
                    finishEarly("invokeException");
                    return;
                }
            }
            if (index < keys.size()) {
                MAIN.postDelayed(this, BATCH_INTERVAL_MS);
            } else {
                Log.i(TAG, "READ_ALL_NATIVE_CALLS_DONE total=" + index
                        + " true=" + returnedTrue + " false=" + returnedFalse
                        + " errors=" + threw + " aggregateDispatched=" + aggregateCalls);
                new Thread(this::verifyAfterHostEvents,
                        "ZilinVchat-native-read-verify").start();
            }
        }

        private void verifyAfterHostEvents() {
            // Native updates can enqueue asynchronous WCDB/MVVM notifications.
            // Poll for a bounded interval rather than clearing host UI text by hand.
            int remaining = -1;
            boolean upstreamVerified = aggregate == null;
            for (int attempt = 0; attempt < (aggregate == null ? 6 : 12); attempt++) {
                try {
                    Thread.sleep(attempt == 0 ? 750L : 650L);
                    remaining = ReadAllAction.countUnread(db);
                    upstreamVerified = aggregate == null || aggregate.verifyUpstream();
                    if (remaining == 0 && upstreamVerified) break;
                } catch (Throwable e) {
                    Log.w(TAG, "READ_ALL_NATIVE_VERIFY_QUERY_FAILED type="
                            + unwrap(e).getClass().getSimpleName());
                    break;
                }
            }
            int done = remaining;
            Log.i(TAG, "READ_ALL_NATIVE_VERIFY remaining=" + done
                    + " calls=" + index + " returnedFalse=" + returnedFalse + " upstreamVerified=" + upstreamVerified);
            busy = false;
            if (done == 0 && upstreamVerified && (aggregate == null || aggregateCalls == aggregate.expectedCalls())) {
                // Only show success after verifying all conversations are read.
                toastShort(activity, "已全部已读");
            } else {
                toast(activity, "部分会话可能仍未读，请查看日志");
            }
        }

        private void finishEarly(String reason) {
            busy = false;
            Log.w(TAG, "READ_ALL_NATIVE_PARTIAL reason=" + reason
                    + " attempted=" + index + " total=" + keys.size());
            toast(activity, "已停止批量操作；可能有部分会话已读，请查看日志");
        }
    }

    private static Throwable unwrap(Throwable error) {
        while (error instanceof InvocationTargetException
                && ((InvocationTargetException) error).getTargetException() != null) {
            error = ((InvocationTargetException) error).getTargetException();
        }
        return error;
    }

    private static void toast(Activity activity, String message) {
        if (activity == null) return;
        MAIN.post(() -> Toast.makeText(activity, message,
                Toast.LENGTH_LONG).show());
    }

    private static void toastShort(Activity activity, String message) {
        if (activity == null) return;
        MAIN.post(() -> Toast.makeText(activity, message,
                Toast.LENGTH_SHORT).show());
    }
}
