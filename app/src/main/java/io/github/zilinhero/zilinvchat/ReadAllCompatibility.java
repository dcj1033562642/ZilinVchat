package io.github.zilinhero.zilinvchat;

/** Native conversation storage mapping verified against exact host DEX builds. */
final class ReadAllCompatibility {
    final String storageClass, conversationClass, markMethod, captureMethod, recyclerView;
    private ReadAllCompatibility(String storageClass, String conversationClass, String recyclerView) {
        this.storageClass=storageClass; this.conversationClass=conversationClass;
        this.markMethod="b0"; this.captureMethod="Y"; this.recyclerView=recyclerView;
    }
    static ReadAllCompatibility forAdapter(WeChatCompatibility.Adapter adapter) {
        if (adapter==WeChatCompatibility.Adapter.PLAY_8079) return new ReadAllCompatibility(
                "com.tencent.mm.storage.l4", "com.tencent.mm.storage.k4", null);
        if (adapter==WeChatCompatibility.Adapter.PLAY_8080) return new ReadAllCompatibility(
                "com.tencent.mm.storage.m4", "com.tencent.mm.storage.l4",
                "com.tencent.mm.ui.conversation.recycler.ConversationRecyclerView");
        return null;
    }
}
