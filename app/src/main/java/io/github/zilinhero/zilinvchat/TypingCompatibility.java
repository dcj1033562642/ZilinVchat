package io.github.zilinhero.zilinvchat;

/** Exact static target evidence, in addition to runtime DEX anchor discovery. */
final class TypingCompatibility {
    final String owner, method;
    private TypingCompatibility(String owner, String method) { this.owner=owner; this.method=method; }
    static TypingCompatibility forAdapter(WeChatCompatibility.Adapter adapter) {
        if (adapter==WeChatCompatibility.Adapter.PLAY_8079) return new TypingCompatibility("com.tencent.mm.ui.chatting.component.on","v0");
        if (adapter==WeChatCompatibility.Adapter.PLAY_8080) return new TypingCompatibility("com.tencent.mm.ui.chatting.component.wn","u0");
        if (adapter==WeChatCompatibility.Adapter.CN_8080) return new TypingCompatibility("com.tencent.mm.ui.chatting.component.nn","u0");
        return null;
    }
    boolean matches(java.lang.reflect.Method target) {
        return target!=null && owner.equals(target.getDeclaringClass().getName()) && method.equals(target.getName())
            && target.getReturnType()==void.class && java.util.Arrays.equals(target.getParameterTypes(),new Class<?>[]{int.class});
    }
}
