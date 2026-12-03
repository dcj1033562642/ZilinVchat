package io.github.zilinhero.zilinvchat;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
import java.util.List;

/** Exact Play 3202 mapping of native business notification-read routines. */
final class PlayAggregateRead extends AggregateRead {
    private static final String OWNER = "my1.n";
    private static final String OFFICIAL = "officialaccounts";
    private static final String SERVICE = "service_officialaccounts";
    private final Field singleton;
    private final Method official, service;
    private final Method lookup, username, addFlag, setUnread, setMuted, save;
    private final PlayAggregateUpstream upstream;

    private PlayAggregateRead(Field singleton, Method official, Method service,
                                Method lookup, Method username, Method addFlag, Method setUnread, Method setMuted, Method save, PlayAggregateUpstream upstream) {
        this.singleton = singleton; this.official = official; this.service = service;
        this.lookup = lookup; this.username = username; this.addFlag = addFlag;
        this.setUnread = setUnread; this.setMuted = setMuted; this.save = save; this.upstream=upstream;
    }

    static PlayAggregateRead prepare(ReadAllCompatibility mapping, ClassLoader loader,
                                       List<String> keys) throws ReflectiveOperationException {
        // Never use obfuscated Play symbols on a different build.
        if (mapping == null || !mapping.playAggregateRead
                || (!keys.contains(OFFICIAL) && !keys.contains(SERVICE))) return null;
        Class<?> type = Class.forName(OWNER, false, loader);
        Field f = type.getDeclaredField("a");
        int fm = f.getModifiers();
        if (f.getType() != type || !Modifier.isStatic(fm) || !Modifier.isFinal(fm))
            throw new NoSuchFieldException("aggregate singleton signature");
        Method o = keys.contains(OFFICIAL) ? checked(type, "c") : null;
        Method s = keys.contains(SERVICE) ? checked(type, "b") : null;
        f.setAccessible(true);
        Class<?> store = Class.forName(mapping.storageClass, false, loader);
        Class<?> conv = Class.forName(mapping.conversationClass, false, loader);
        Method lookup = publicInstance(store, "p", conv, String.class);
        Method username = publicInstance(conv, "i1", String.class);
        Method addFlag = o == null ? null : publicInstance(conv, "d2", void.class, int.class);
        Method setUnread = publicInstance(conv, "W1", void.class, int.class);
        Method setMuted = publicInstance(conv, "b2", void.class, int.class);
        Method save = publicInstance(store, "W", int.class, conv, String.class);
        PlayAggregateUpstream upstream=new PlayAggregateUpstream(loader,o!=null,s!=null);
        return new PlayAggregateRead(f, o, s, lookup, username, addFlag, setUnread, setMuted, save, upstream);
    }

    private static Method checked(Class<?> type, String name) throws ReflectiveOperationException {
        Method m = type.getDeclaredMethod(name);
        int mod = m.getModifiers();
        if (m.getReturnType() != void.class || Modifier.isStatic(mod) || !Modifier.isPublic(mod)
                || !Modifier.isFinal(mod)) throw new NoSuchMethodException("aggregate method signature");
        m.setAccessible(true);
        return m;
    }

    int expectedCalls() { return (official == null ? 0 : 1) + (service == null ? 0 : 1); }

    private static Method publicInstance(Class<?> type, String name, Class<?> returns,
                                         Class<?>... params) throws ReflectiveOperationException {
        Method m = type.getMethod(name, params);
        if (Modifier.isStatic(m.getModifiers()) || m.getReturnType() != returns)
            throw new NoSuchMethodException("aggregate object signature: " + name);
        m.setAccessible(true);
        return m;
    }

    boolean handles(String key) {
        return (OFFICIAL.equals(key) && official != null) || (SERVICE.equals(key) && service != null);
    }

    boolean verifyUpstream() { return upstream.verify(); }

    /** Play root only, on the UI thread after an explicit click. Do not call b0 for these roots.
     * Official: ry.d3#Pj -> p, d2(2048), W.
     * Official retains the Play counterpart of 5A9 path. Service uses onEnterAsync and the
     * host notification batch-read entry; the host owns root saves. Verify independently.
     */
    boolean apply(Object store, String key) throws ReflectiveOperationException {
        if (!handles(key)) return false;
        Method method = OFFICIAL.equals(key) ? official : service;
        Object target = singleton.get(null);
        if (target == null || !method.getDeclaringClass().isInstance(target))
            throw new IllegalStateException("aggregate singleton unavailable");
        if (store == null || !lookup.getDeclaringClass().isInstance(store))
            throw new IllegalStateException("aggregate store unavailable");
        Object conv = lookup.invoke(store, key);
        if (conv == null || !key.equals(username.invoke(conv)))
            throw new IllegalStateException("aggregate root lookup mismatch");
        PlayAggregateUpstream.OfficialBatch timeline = OFFICIAL.equals(key) ? upstream.prepareOfficial() : null;
        PlayAggregateUpstream.ServiceBatch nativeEnter = SERVICE.equals(key) ? upstream.prepareService() : null;
        // 5A11: use the original host batch-read routine in addition to onEnterAsync.
        // Preserve 5A10 isolation: no module root save or parallel my1.n#b.
        if (nativeEnter != null) {
            nativeEnter.apply();
            android.util.Log.i("ZilinVchat", "READ_AGG_SERVICE_ISOLATED nativeEnterOnly=false batchRead=true localRootSave=false parallelBiz=false");
            return true;
        }
        if (OFFICIAL.equals(key)) addFlag.invoke(conv, 2048);
        // Both counters are independent. Keep the native flag behavior for official.
        setUnread.invoke(conv, 0);
        setMuted.invoke(conv, 0);
        Object saved = save.invoke(store, conv, key);
        if (!(saved instanceof Integer) || ((Integer)saved) <= 0)
            throw new IllegalStateException("aggregate root save failed");
        method.invoke(target);
        if(timeline!=null) timeline.apply();
        return true;
    }
}
