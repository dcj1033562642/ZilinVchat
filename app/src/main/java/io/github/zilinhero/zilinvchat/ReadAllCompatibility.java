package io.github.zilinhero.zilinvchat;

/** Native conversation storage mapping verified against exact host DEX builds. */
final class ReadAllCompatibility {
    final String storageClass, conversationClass, markMethod, captureMethod, recyclerView;
    final boolean candidatePreflight;
    final boolean cnAggregateRead, playAggregateRead;
    private ReadAllCompatibility(String storageClass, String conversationClass, String recyclerView, boolean candidatePreflight) {
        this.storageClass=storageClass; this.conversationClass=conversationClass;
        this.candidatePreflight=candidatePreflight;
        this.cnAggregateRead=candidatePreflight && "com.tencent.mm.storage.m4".equals(storageClass) && "com.tencent.mm.ui.conversation.ConversationListView".equals(recyclerView);
        this.playAggregateRead=candidatePreflight && "com.tencent.mm.storage.m4".equals(storageClass) && "com.tencent.mm.ui.conversation.recycler.ConversationRecyclerView".equals(recyclerView);
        this.markMethod="b0"; this.captureMethod="Y"; this.recyclerView=recyclerView;
    }
    static ReadAllCompatibility forAdapter(WeChatCompatibility.Adapter adapter) {
        if (adapter==WeChatCompatibility.Adapter.PLAY_8079) return new ReadAllCompatibility(
                "com.tencent.mm.storage.l4", "com.tencent.mm.storage.k4", null, false);
        if (adapter==WeChatCompatibility.Adapter.PLAY_8080) return new ReadAllCompatibility(
                "com.tencent.mm.storage.m4", "com.tencent.mm.storage.l4",
                "com.tencent.mm.ui.conversation.recycler.ConversationRecyclerView", true);
        if (adapter==WeChatCompatibility.Adapter.CN_8080) return new ReadAllCompatibility(
                "com.tencent.mm.storage.m4", "com.tencent.mm.storage.l4",
                "com.tencent.mm.ui.conversation.ConversationListView", true);
        return null;
    }
}
