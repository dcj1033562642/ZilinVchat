package io.github.zilinhero.zilinvchat;

import android.app.Activity;
import android.text.Editable;
import android.text.TextWatcher;
import android.content.ContentValues;
import android.content.Intent;
import android.database.Cursor;
import android.graphics.Color;
import android.graphics.Rect;
import android.os.Handler;
import android.os.Looper;
import android.util.Log;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.HeaderViewListAdapter;
import android.widget.ListAdapter;
import android.widget.ListView;
import android.widget.TextView;
import android.widget.Toast;
import android.widget.WrapperListAdapter;
import android.widget.BaseAdapter;
import java.lang.reflect.Field;
import java.util.regex.Pattern;

import java.lang.ref.WeakReference;
import java.lang.reflect.Method;
import java.lang.reflect.InvocationTargetException;
import java.util.Collections;
import java.util.Set;
import java.util.WeakHashMap;

/**
 * Prototype: local, user-confirmed mark-all-as-read for WeChat 8.0.79 (3183).
 * No network, no contact identities, no direct SQLite file access.
 * Fails closed when a verified live WCDB handle is unavailable.
 */
final class ReadAllAction {
    private static final String TAG = "ZilinVchat";
    private static final Set<Activity> attached = Collections.newSetFromMap(new WeakHashMap<>());
    private static volatile WeakReference<Object> captured = new WeakReference<>(null);
    private static final ReadAllDbCandidates candidates = new ReadAllDbCandidates(8);
    private static long lastReadClickMs = -1000L;
    private static final ThreadLocal<Boolean> OWN_QUERY = new ThreadLocal<>();
    static boolean usesCandidatePreflight() { return mapping != null && mapping.candidatePreflight; }
    static java.util.List<Object> candidateSnapshot() { return candidates.snapshot(); }
    private static final Handler MAIN = new Handler(Looper.getMainLooper());
    private static final String TABLE = "rconversation";
    private static final String UNREAD_WHERE = "unReadCount > 0 OR unReadMuteCount > 0";
    private static final String COUNT_SQL = "SELECT COUNT(*) FROM rconversation WHERE " + UNREAD_WHERE;
    private static final String SCHEMA_SQL = "PRAGMA table_info(rconversation)";
    private static final Pattern CHAT_TITLE = Pattern.compile("^微信\\s*[（(]\\s*[0-9]+\\s*[）)]$");
    private static final Pattern COUNT_TEXT = Pattern.compile("^[0-9]{1,4}$");
    private static final Set<TextView> watchedBadges = Collections.newSetFromMap(new WeakHashMap<>());

    private static volatile ReadAllCompatibility mapping = ReadAllCompatibility.forAdapter(WeChatCompatibility.Adapter.PLAY_8079);
    static void configure(ReadAllCompatibility candidate) {
        mapping = candidate;
        candidates.clear();
        captured = new WeakReference<>(null);
    }
    private ReadAllAction() {}

    static void captureDb(Object db) {
        if (db == null || !isWcdbClass(db.getClass())) return;
        if (usesCandidatePreflight()) {
            if (Boolean.TRUE.equals(OWN_QUERY.get())) return;
            candidates.capture(db);
            return;
        }
        Object existing = captured.get();
        if (existing == db) return;
        captured = new WeakReference<>(db);
        Log.i(TAG, "READ_ALL_DB_CAPTURED via_rconversation=true");
    }

    private static boolean isWcdbClass(Class<?> c) {
        while (c != null) {
            if ("com.tencent.wcdb.database.SQLiteDatabase".equals(c.getName())) return true;
            c = c.getSuperclass();
        }
        return false;
    }

    static void onLauncherResumed(Activity activity, int scalePercent, int alphaPercent,
                                  int rightDp, int bottomDp, ReadAllAppearance appearance) {
        if (activity == null || !activity.getClass().getName().contains("LauncherUI") || !attached.add(activity)) return;
        if (activity.getWindow() == null || !(activity.getWindow().getDecorView() instanceof FrameLayout)) return;
        FrameLayout decor = (FrameLayout) activity.getWindow().getDecorView();
        TextView button = new TextView(activity);
        button.setText("全部已读");
        button.setTextColor(Color.WHITE);
        button.setTextSize(11);
        button.setSingleLine(true);
        button.setGravity(Gravity.CENTER);
        button.setPadding(dp(activity, 8), 0, dp(activity, 8), 0);
        final boolean night=(activity.getResources().getConfiguration().uiMode & android.content.res.Configuration.UI_MODE_NIGHT_MASK)==android.content.res.Configuration.UI_MODE_NIGHT_YES;
        final int buttonWidth=dp(activity,appearance.widthDp()),buttonHeight=dp(activity,appearance.heightDp());
        AppearanceEngine.applyReadAll(button,appearance,night);
        Log.i(TAG,"APPEARANCE_APPLIED target=read_all preset="+appearance.preset+" radiusDp="+appearance.radius+" backgroundPercent="+appearance.opacity+" strokeDp="+appearance.stroke+" elevationDp="+appearance.elevation+" content="+appearance.content+" blurDp="+appearance.blur+" night="+night);
        final int safeScale = ReadAllSettings.clamp(scalePercent,
                ReadAllSettings.MIN_SCALE_PERCENT, ReadAllSettings.MAX_SCALE_PERCENT);
        final int safeAlpha = ReadAllSettings.clamp(alphaPercent,
                ReadAllSettings.MIN_ALPHA_PERCENT, ReadAllSettings.MAX_ALPHA_PERCENT);
        final int safeRight = ReadAllSettings.clamp(rightDp,
                ReadAllSettings.MIN_RIGHT_DP, ReadAllSettings.MAX_RIGHT_DP);
        final int safeBottom = ReadAllSettings.clamp(bottomDp,
                ReadAllSettings.MIN_BOTTOM_DP, ReadAllSettings.MAX_BOTTOM_DP);
        button.setAlpha(safeAlpha / 100f);
        button.setScaleX(safeScale / 100f);
        button.setScaleY(safeScale / 100f);
        button.setContentDescription("一键标记所有会话已读");
        FrameLayout.LayoutParams lp = new FrameLayout.LayoutParams(buttonWidth, buttonHeight, Gravity.BOTTOM | Gravity.END);
        lp.bottomMargin = dp(activity, safeBottom);
        lp.rightMargin = dp(activity, safeRight);
        button.setVisibility(View.GONE);
        decor.addView(button, lp);
        // Single tap executes immediately. No confirmation dialog or long-press diagnostics.
        button.setOnClickListener(v -> executeDirectly(activity));
        Log.i(TAG, "READ_ALL_BUTTON_ATTACHED scalePercent=" + safeScale
                + " alphaPercent=" + safeAlpha + " rightDp=" + safeRight
                + " bottomDp=" + safeBottom);
        Runnable poll = new Runnable() {
            boolean observedHost;
            @Override public void run() {
                if (activity.isDestroyed() || !decor.isAttachedToWindow()) {
                    if(button.getBackground() instanceof LiveBlurBackground)((LiveBlurBackground)button.getBackground()).dispose();
                    attached.remove(activity);
                    return;
                }
                // Decor size may be unknown at attachment time. Recheck after layout
                // and when the display rotates, keeping the scaled button on screen.
                FrameLayout.LayoutParams current = (FrameLayout.LayoutParams) button.getLayoutParams();
                int intendedRight = ReadAllButtonPlacement.clampMarginPx(
                        dp(activity, safeRight), decor.getWidth(), buttonWidth, safeScale);
                int intendedBottom = ReadAllButtonPlacement.clampMarginPx(
                        dp(activity, safeBottom), decor.getHeight(), buttonHeight, safeScale);
                if (current.rightMargin != intendedRight || current.bottomMargin != intendedBottom) {
                    current.rightMargin = intendedRight;
                    current.bottomMargin = intendedBottom;
                    button.setLayoutParams(current);
                }
                View list = mapping != null && mapping.recyclerView != null
                        ? findVisibleConversationHost(decor, new int[]{2500})
                        : findConversationList(decor, new int[]{2500});
                Rect visibleBounds = new Rect();
                boolean visible = list != null && list.isShown()
                        && list.getGlobalVisibleRect(visibleBounds)
                        && visibleBounds.width() > decor.getWidth() / 2
                        && visibleBounds.centerX() >= 0
                        && visibleBounds.centerX() <= decor.getWidth();
                button.setVisibility(visible ? View.VISIBLE : View.GONE);
                if (visible && !observedHost) {
                    observedHost=true;
                    Log.i(TAG,"READ_ALL_VISIBLE_HOST class="+list.getClass().getName());
                }
                decor.postDelayed(this, 1200L);
            }
        };
        decor.postDelayed(poll, 700L);
    }

    // The old ListView-only helper remains for the unused legacy SQL UI path.
    private static View findVisibleConversationHost(View node, int[] budget) {
        if (node == null || --budget[0] < 0 || !node.isShown()) return null;
        String name=node.getClass().getName();
        if (node instanceof ListView && name.contains("ConversationListView")) return node;
        if (mapping != null && mapping.recyclerView != null && mapping.recyclerView.equals(name)) return node;
        if (node instanceof ViewGroup) {
            ViewGroup group=(ViewGroup)node;
            for (int i=0;i<group.getChildCount() && budget[0]>0;i++) {
                View hit=findVisibleConversationHost(group.getChildAt(i),budget);
                if (hit!=null) return hit;
            }
        }
        return null;
    }

    private static ListView findConversationList(View node, int[] budget) {
        if (node == null || --budget[0] < 0) return null;
        if (node instanceof ListView && node.getClass().getName().contains("ConversationListView")) return (ListView) node;
        if (node instanceof ViewGroup) {
            ViewGroup group = (ViewGroup) node;
            for (int i=0; i<group.getChildCount() && budget[0]>0; i++) {
                ListView hit = findConversationList(group.getChildAt(i), budget);
                if (hit != null) return hit;
            }
        }
        return null;
    }

    private static void executeDirectly(Activity activity) {
        if (usesCandidatePreflight()) {
            long now = android.os.SystemClock.elapsedRealtime();
            if (now-lastReadClickMs < 700L) { Log.i(TAG,"READ_ALL_CLICK_DEBOUNCED"); return; }
            lastReadClickMs=now;
        }
        Object db = captured.get();
        if (db == null && !usesCandidatePreflight()) {
            Log.i(TAG, "READ_ALL_DB_NOT_READY");
            Toast.makeText(activity, "会话数据库尚未就绪，请稍后重试", Toast.LENGTH_SHORT).show();
            return;
        }
        Log.i(TAG, "READ_ALL_BUTTON_CLICKED");
        // Phase 3.4.12: use WeChat-native per-conversation marking without a dialog.
        // The short success Toast is emitted only after the database verification completes.
        NativeReadAll.execute(activity, db);
    }

    /** Previous bulk-SQL implementation retained for source comparison only; never called. */
    @SuppressWarnings("unused")
    private static void legacySqlExecute(Activity activity, Object db) {
        new Thread(() -> {
            String stage = "preflight";
            boolean writeAttempted = false;
            try {
                // Fail closed: locate the update method BEFORE writing anything.
                Writer writer = resolveWriter(db);
                Log.i(TAG, "READ_ALL_WRITE_API method=" + writer.description);
                stage = "schema_and_count";
                int pending = checkSchemaAndCount(db);
                if (pending < 0) throw new IllegalStateException("DB_SCHEMA_NOT_VERIFIED");
                Log.i(TAG, "READ_ALL_PREFLIGHT pending=" + pending);
                if (pending == 0) {
                    // It is possible the data is already cleared but the host still
                    // displays the old unread badge. Refresh only the current views.
                    MAIN.post(() -> {
                        refreshUiInPlace(activity);
                        Toast.makeText(activity, "数据库已无未读会话，已刷新当前界面", Toast.LENGTH_SHORT).show();
                    });
                    Log.i(TAG, "READ_ALL_ALREADY_CLEAR");
                    return;
                }

                ContentValues values = new ContentValues();
                values.put("unReadCount", 0);
                values.put("unReadMuteCount", 0);
                stage = "update";
                writeAttempted = true;
                Object affected = writer.execute(db, values);
                Log.i(TAG, "READ_ALL_DB_UPDATE_RETURN value=" + affected);

                stage = "verify";
                int remaining = countUnread(db);
                Log.i(TAG, "READ_ALL_DB_UPDATE_VERIFY remaining=" + remaining);
                if (remaining != 0) {
                    Log.w(TAG, "READ_ALL_DB_VERIFY_INCOMPLETE remaining=" + remaining);
                    MAIN.post(() -> Toast.makeText(activity,
                            "操作已发出，但还有未读记录；请重启微信后检查。", Toast.LENGTH_LONG).show());
                    return;
                }
                Log.i(TAG, "READ_ALL_DB_UPDATE_OK verifiedRemaining=0");
                MAIN.post(() -> {
                    // Do not finish/start LauncherUI. WeChat's navigation, tabs and
                    // background tasks must remain untouched. This locally reconciles
                    // the visible unread models and badge widgets after verified DB writes.
                    refreshUiInPlace(activity);
                    Toast.makeText(activity, "全部已读成功", Toast.LENGTH_SHORT).show();
                });
            } catch (Throwable error) {
                Throwable root = unwrap(error);
                Log.e(TAG, "READ_ALL_DB_UPDATE_FAILED stage=" + stage + " writeAttempted="
                        + writeAttempted + " type=" + root.getClass().getSimpleName(), error);
                logAvailableDbMethods(db);
                final boolean attempted = writeAttempted;
                MAIN.post(() -> Toast.makeText(activity, attempted
                        ? "操作结果无法确认，请重启微信检查；详情查看日志。"
                        : "未执行已读修改，接口未适配；详情查看日志。", Toast.LENGTH_LONG).show());
            }
        }, "ZilinVchat-read-all").start();
    }

    private static Throwable unwrap(Throwable t) {
        while (t instanceof InvocationTargetException
                && ((InvocationTargetException) t).getTargetException() != null) {
            t = ((InvocationTargetException) t).getTargetException();
        }
        return t;
    }

    /** Enumerate actual methods from the loaded WeChat WCDB class, not from a compile-time jar. */
    private static Method findMethod(Object db, String name, Class<?>... types) {
        for (Class<?> c = db.getClass(); c != null; c = c.getSuperclass()) {
            try {
                Method found = c.getDeclaredMethod(name, types);
                found.setAccessible(true);
                return found;
            } catch (NoSuchMethodException ignored) { }
            catch (Throwable error) { Log.w(TAG, "READ_ALL_METHOD_ACCESS " + name
                    + " type=" + error.getClass().getSimpleName()); }
        }
        return null;
    }

    /**
     * Discover the actual runtime parameter types, rather than assuming String[] is
     * the second rawQuery argument. WeChat's bundled WCDB may expose Object[] or
     * otherwise modified overloads, despite reporting the same method name/arity.
     * All queries are read-only; no SQL bind parameters are used.
     */
    static Cursor queryRawCompat(Object db, String sql, boolean schema) throws Exception {
        if (!usesCandidatePreflight()) return queryRawInternal(db, sql, schema);
        Boolean previous = OWN_QUERY.get();
        OWN_QUERY.set(Boolean.TRUE);
        try { return queryRawInternal(db, sql, schema); }
        finally {
            if (previous == null) OWN_QUERY.remove();
            else OWN_QUERY.set(previous);
        }
    }

    private static Cursor queryRawInternal(Object db, String sql, boolean schema) throws Exception {
        Throwable lastFailure = null;
        Method[] methods = db.getClass().getMethods();
        for (int arity : new int[]{2, 3}) {
            for (Method method : methods) {
                Class<?>[] p = method.getParameterTypes();
                if (!method.getName().equals("rawQuery") || p.length != arity
                        || p[0] != String.class || p[1].isPrimitive()
                        || (arity == 3 && p[2].isPrimitive())) continue;
                try {
                    method.setAccessible(true);
                    Object result = (arity == 2)
                            ? method.invoke(db, sql, null)
                            : method.invoke(db, sql, null, null);
                    Cursor cursor = asCursor(result);

                    return cursor;
                } catch (Throwable t) {
                    lastFailure = unwrap(t);
                    if (Log.isLoggable(TAG, Log.DEBUG)) Log.d(TAG, "READ_ALL_QUERY_CANDIDATE_FAILED rawQuery/" + arity
                            + " secondType=" + p[1].getSimpleName()
                            + " type=" + lastFailure.getClass().getSimpleName());
                }
            }
        }
        for (Method method : methods) {
            Class<?>[] p = method.getParameterTypes();
            if (!method.getName().equals("rawQueryWithFactory")
                    || (p.length != 4 && p.length != 5)
                    || p[0].isPrimitive() || p[1] != String.class
                    || p[2].isPrimitive() || p[3] != String.class
                    || (p.length == 5 && p[4].isPrimitive())) continue;
            try {
                method.setAccessible(true);
                Object result = p.length == 4
                        ? method.invoke(db, null, sql, null, null)
                        : method.invoke(db, null, sql, null, null, null);
                Cursor cursor = asCursor(result);

                return cursor;
            } catch (Throwable t) {
                lastFailure = unwrap(t);
                if (Log.isLoggable(TAG, Log.DEBUG)) Log.d(TAG, "READ_ALL_QUERY_CANDIDATE_FAILED rawQueryWithFactory/"
                        + p.length + " type=" + lastFailure.getClass().getSimpleName());
            }
        }
        // Last resort: compatible query/7 or query/8. In particular, do not
        // invoke query(boolean distinct, ...), as its argument order differs.
        final String[] columns = schema ? new String[]{"unReadCount", "unReadMuteCount"}
                : new String[]{"COUNT(*)"};
        final String where = schema ? "1=0" : UNREAD_WHERE;
        for (int arity : new int[]{7, 8}) {
            for (Method method : methods) {
                Class<?>[] p = method.getParameterTypes();
                if (!method.getName().equals("query") || p.length != arity
                        || p[0] != String.class || !p[1].isArray()
                        || p[2] != String.class || p[3].isPrimitive()
                        || p[4] != String.class || p[5] != String.class
                        || p[6] != String.class
                        || (arity == 8 && p[7] != String.class)) continue;
                try {
                    method.setAccessible(true);
                    Object result = arity == 7
                            ? method.invoke(db, TABLE, columns, where, null, null, null, null)
                            : method.invoke(db, TABLE, columns, where, null, null, null, null, null);
                    Cursor cursor = asCursor(result);

                    return cursor;
                } catch (Throwable t) {
                    lastFailure = unwrap(t);
                    if (Log.isLoggable(TAG, Log.DEBUG)) Log.d(TAG, "READ_ALL_QUERY_CANDIDATE_FAILED query/" + arity
                            + " type=" + lastFailure.getClass().getSimpleName());
                }
            }
        }
        if (Log.isLoggable(TAG, Log.DEBUG)) {
            logAvailableDbMethods(db);
            logReadApiSignatures(db);
        }
        if (lastFailure != null) {
            throw new IllegalStateException("WCDB query methods found but invocation failed", lastFailure);
        }
        throw new NoSuchMethodException("No supported WCDB query signatures at runtime");
    }

    /** Print only method signatures (never SQL results or personal data). */
    private static void logReadApiSignatures(Object db) {
        StringBuilder out = new StringBuilder();
        for (Method m : db.getClass().getMethods()) {
            String n = m.getName();
            if (!(n.equals("rawQuery") || n.equals("rawQueryWithFactory") || n.equals("query"))) continue;
            if (out.length() > 1400) break;
            out.append(n).append('(');
            Class<?>[] params = m.getParameterTypes();
            for (int i = 0; i < params.length; i++) {
                if (i > 0) out.append(',');
                out.append(params[i].getSimpleName());
            }
            out.append(") ");
        }
        Log.i(TAG, "READ_ALL_DB_READ_SIGNATURES " + out);
    }

    private static Cursor asCursor(Object value) throws Exception {
        if (value instanceof Cursor) return (Cursor) value;
        throw new IllegalStateException("WCDB returned a non-Android Cursor");
    }

    /** Require both column names before any write, without extracting message rows. */
    static int checkSchemaAndCount(Object db) throws Exception {
        Cursor schema = queryRawCompat(db, SCHEMA_SQL, true);
        boolean ordinary = false, muted = false;
        try {
            int nameCol = schema.getColumnIndex("name");
            if (nameCol >= 0) { // PRAGMA result
                while (schema.moveToNext()) {
                    String name = schema.getString(nameCol);
                    if ("unReadCount".equals(name)) ordinary = true;
                    if ("unReadMuteCount".equals(name)) muted = true;
                }
            } else { // SELECT with WHERE 1=0 returns only column metadata
                ordinary = schema.getColumnIndex("unReadCount") >= 0;
                muted = schema.getColumnIndex("unReadMuteCount") >= 0;
            }
        } finally { schema.close(); }
        if (!ordinary || !muted) {
            Log.w(TAG, "READ_ALL_SCHEMA_MISMATCH ordinary=" + ordinary + " muted=" + muted);
            return -1;
        }
        Log.i(TAG, "READ_ALL_SCHEMA_OK");
        return countUnread(db);
    }

    static int countUnread(Object db) throws Exception {
        Cursor result = queryRawCompat(db, COUNT_SQL, false);
        try { return result.moveToFirst() ? result.getInt(0) : -1; }
        finally { result.close(); }
    }

    private static final class Writer {
        final Method method;
        final String description;
        final int form;
        Writer(Method method, String description, int form) {
            this.method = method; this.description = description; this.form = form;
        }
        Object execute(Object db, ContentValues values) throws Exception {
            if (form == 4) return method.invoke(db, TABLE, values, UNREAD_WHERE, null);
            if (form == 5) return method.invoke(db, TABLE, values, UNREAD_WHERE, null, 0);
            if (form == 1) {
                // Static SQL; only the already verified unread columns can be modified.
                method.invoke(db, "UPDATE rconversation SET unReadCount=0, unReadMuteCount=0 WHERE " + UNREAD_WHERE);
                return "execSQL-no-row-count";
            }
            throw new IllegalStateException("Unsupported writer form");
        }
    }

    private static Writer resolveWriter(Object db) throws Exception {
        Method update = findMethod(db, "update", String.class, ContentValues.class,
                String.class, String[].class);
        if (update != null) return new Writer(update, "update/4", 4);
        Method alternate = findMethod(db, "updateWithOnConflict", String.class,
                ContentValues.class, String.class, String[].class, int.class);
        if (alternate != null) return new Writer(alternate, "updateWithOnConflict/5", 5);
        Method sql = findMethod(db, "execSQL", String.class);
        if (sql != null) return new Writer(sql, "execSQL/1", 1);
        throw new NoSuchMethodException("No supported WCDB update or execSQL overload");
    }

    /** Print method signatures but never DB paths, rows, contact IDs or message contents. */
    private static void logAvailableDbMethods(Object db) {
        try {
            StringBuilder signatures = new StringBuilder();
            for (Method m : db.getClass().getMethods()) {
                String name = m.getName();
                if (!(name.equals("rawQuery") || name.equals("rawQueryWithFactory")
                        || name.equals("query") || name.equals("update")
                        || name.equals("updateWithOnConflict") || name.equals("execSQL"))) continue;
                if (signatures.length() > 600) break;
                signatures.append(name).append('/').append(m.getParameterCount()).append(' ');
            }
            Log.i(TAG, "READ_ALL_DB_AVAILABLE_APIS " + signatures);
        } catch (Throwable ignored) { }
    }

    /**
     * Experimental in-place view reconciliation after a verified DB update.
     * Do not rebuild LauncherUI: that flashes the whole WeChat home screen.
     *
     * WeChat keeps separate models for (1) conversation rows, (2) title unread
     * summary, and (3) the bottom tab badge. These UI changes affect only the
     * current visible host state; they do not replace WeChat's own change events.
     */
    private static void refreshUiInPlace(Activity activity) {
        if (activity == null || activity.isFinishing() || activity.isDestroyed()
                || activity.getWindow() == null) {
            Log.w(TAG, "READ_ALL_UI_INPLACE_SKIPPED activityUnavailable=true");
            return;
        }
        try {
            View decor = activity.getWindow().getDecorView();
            if (!(decor instanceof ViewGroup)) return;
            Log.i(TAG, "READ_ALL_UI_INPLACE_START");

            ListView list = findConversationList(decor, new int[]{3000});
            int changedModels = 0;
            if (list != null) {
                ListAdapter adapter = list.getAdapter();
                while (adapter instanceof WrapperListAdapter) {
                    ListAdapter next = ((WrapperListAdapter) adapter).getWrappedAdapter();
                    if (next == null || next == adapter) break;
                    adapter = next;
                }
                // Only the known WeChat conversation model from the 8.0.79 probe
                // can be changed; do not mutate arbitrary UI classes or records.
                if (adapter != null) {
                    int count = Math.min(adapter.getCount(), 500);
                    for (int i = 0; i < count; i++) {
                        try {
                            Object model = adapter.getItem(i);
                            if (model == null || !"com.tencent.mm.storage.k4".equals(
                                    model.getClass().getName())) continue;
                            boolean a = clearModelField(model, "field_unReadCount");
                            boolean b = clearModelField(model, "field_unReadMuteCount");
                            if (a || b) changedModels++;
                        } catch (Throwable ignored) {
                            // Some adapter positions can be synthetic. Do not fail the entire refresh.
                        }
                    }
                    if (adapter instanceof BaseAdapter) ((BaseAdapter) adapter).notifyDataSetChanged();
                }
                list.invalidateViews();
                list.requestLayout();
            }
            Log.i(TAG, "READ_ALL_UI_MODEL_RESET rows=" + changedModels + " listFound=" + (list != null));

            int[] titleAndTab = new int[]{0, 0};
            ViewGroup root = (ViewGroup) decor;
            clearTitleBadges(root, root, new int[]{3500}, titleAndTab);
            View bar = findNativeTabBar(root, new int[]{3500});
            if (bar != null) {
                Rect barRect = new Rect();
                if (bar.getGlobalVisibleRect(barRect) && barRect.width() > 0) {
                    clearFirstTabCount(bar, barRect.left, barRect.width(),
                            new int[]{700}, titleAndTab);
                }
            }
            Log.i(TAG, "READ_ALL_UI_TITLE_UPDATE count=" + titleAndTab[0]);
            Log.i(TAG, "READ_ALL_UI_TAB_BADGE_UPDATE count=" + titleAndTab[1]
                    + " tabFound=" + (bar != null));
            // WeChat's real unread count can be backed by a separate title / tab model.
            // Try only known, unambiguous native setters; never guess an obfuscated
            // int method as it could represent tab selection or another counter.
            UnreadIndicatorSync.afterVerifiedClear(activity, root, bar);
            Log.i(TAG, "READ_ALL_UI_INPLACE_DONE launcherRecreated=false");
        } catch (Throwable error) {
            Log.e(TAG, "READ_ALL_UI_INPLACE_FAILED type=" + error.getClass().getSimpleName(), error);
        }
    }

    /** Sets only the two diagnosed in-memory counter fields, not message history. */
    private static boolean clearModelField(Object model, String fieldName) {
        for (Class<?> c = model.getClass(); c != null; c = c.getSuperclass()) {
            try {
                Field field = c.getDeclaredField(fieldName);
                if (field.getType() != int.class) return false;
                field.setAccessible(true);
                if (field.getInt(model) == 0) return false;
                field.setInt(model, 0);
                return true;
            } catch (NoSuchFieldException ignored) {
                // The fields may be declared in a parent storage class.
            } catch (Throwable error) {
                return false;
            }
        }
        return false;
    }

    /** Only touch the "微信(数字)" title inside the upper portion of LauncherUI. */
    private static void clearTitleBadges(View node, View root, int[] budget, int[] counts) {
        if (node == null || --budget[0] < 0) return;
        if (node instanceof TextView) {
            TextView text = (TextView) node;
            CharSequence content = text.getText();
            if (content != null && CHAT_TITLE.matcher(content.toString().trim()).matches()) {
                int[] loc = new int[2];
                text.getLocationOnScreen(loc);
                int[] origin = new int[2];
                root.getLocationOnScreen(origin);
                if (loc[1] >= origin[1] && loc[1] < origin[1] + dp(text, 180)) {
                    text.setText("微信");
                    counts[0]++;
                }
            }
        }
        if (node instanceof ViewGroup) {
            ViewGroup parent = (ViewGroup) node;
            for (int i = 0; i < parent.getChildCount() && budget[0] > 0; i++) {
                clearTitleBadges(parent.getChildAt(i), root, budget, counts);
            }
        }
    }

    private static View findNativeTabBar(View node, int[] budget) {
        if (node == null || --budget[0] < 0) return null;
        if ("com.tencent.mm.ui.LauncherUIBottomTabView".equals(node.getClass().getName())) return node;
        if (node instanceof ViewGroup) {
            ViewGroup parent = (ViewGroup) node;
            for (int i = 0; i < parent.getChildCount() && budget[0] > 0; i++) {
                View hit = findNativeTabBar(parent.getChildAt(i), budget);
                if (hit != null) return hit;
            }
        }
        return null;
    }

    /**
     * Remove only numeric badge TextViews inside the leftmost (chat) tab.
     * Do not hide the bottom navigation itself, its icon, or other tabs.
     * If WeChat later changes the badge text for a new message, a watcher
     * restores its visibility and leaves the new unread count to WeChat.
     */
    private static void clearFirstTabCount(View node, int barLeft, int barWidth,
                                           int[] budget, int[] counts) {
        if (node == null || --budget[0] < 0) return;
        if (node instanceof TextView) {
            TextView badge = (TextView) node;
            CharSequence text = badge.getText();
            if (text != null && COUNT_TEXT.matcher(text.toString().trim()).matches()
                    && badge.getWidth() > 0 && badge.getWidth() <= dp(badge, 50)
                    && badge.getHeight() > 0 && badge.getHeight() <= dp(badge, 50)) {
                Rect badgeRect = new Rect();
                if (badge.getGlobalVisibleRect(badgeRect) && badgeRect.width() > 0
                        && badgeRect.centerX() >= barLeft
                        && badgeRect.centerX() <= barLeft + barWidth * 35 / 100) {
                    if (watchedBadges.add(badge)) {
                        badge.addTextChangedListener(new TextWatcher() {
                            @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
                            @Override public void onTextChanged(CharSequence s, int start, int before, int count) {
                                if (s != null && s.length() > 0 && COUNT_TEXT.matcher(s.toString()).matches()) {
                                    badge.setVisibility(View.VISIBLE);
                                }
                            }
                            @Override public void afterTextChanged(Editable s) {}
                        });
                    }
                    badge.setText("");
                    badge.setVisibility(View.INVISIBLE);
                    counts[1]++;
                }
            }
        }
        if (node instanceof ViewGroup) {
            ViewGroup parent = (ViewGroup) node;
            for (int i = 0; i < parent.getChildCount() && budget[0] > 0; i++) {
                clearFirstTabCount(parent.getChildAt(i), barLeft, barWidth, budget, counts);
            }
        }
    }

    private static int dp(Activity a, float d) { return Math.round(d * a.getResources().getDisplayMetrics().density); }
    private static int dp(View v, float d) { return Math.round(d * v.getResources().getDisplayMetrics().density); }
}
