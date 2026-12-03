package io.github.zilinhero.zilinvchat;

/** Resource roles derived from the actual row/list layouts, not obfuscated resource names. */
final class ChatListCompatibility {
    final long versionCode;
    final String adapterClass, holderClass, heightField;
    // Recycler binding is independently mapped and enabled only on the exact 3202 build.
    final String recyclerConverter, recyclerHolder, recyclerItem, recyclerBind, recyclerItemViewField;
    final int list, row, divider, nick, inner, avatar, title, preview, time, folderExtra, statusIcon;
    private ChatListCompatibility(long versionCode, String adapterClass, String holderClass, String heightField,
            int list, int row, int divider, int nick, int inner, int avatar, int title, int preview, int time,
            int folderExtra, int statusIcon) {
        this.versionCode=versionCode; this.adapterClass=adapterClass; this.holderClass=holderClass;
        this.recyclerConverter=versionCode==3202L ? "oq5.o" : null;
        this.recyclerHolder=versionCode==3202L ? "wx5.s0" : null;
        this.recyclerItem=versionCode==3202L ? "wx5.c" : null;
        this.recyclerBind=versionCode==3202L ? "h" : null;
        this.recyclerItemViewField=versionCode==3202L ? "itemView" : null;
        this.heightField=heightField; this.list=list; this.row=row; this.divider=divider; this.nick=nick;
        this.inner=inner; this.avatar=avatar; this.title=title; this.preview=preview; this.time=time;
        this.folderExtra=folderExtra; this.statusIcon=statusIcon;
    }
    static ChatListCompatibility forAdapter(WeChatCompatibility.Adapter adapter) {
        if(adapter==WeChatCompatibility.Adapter.PLAY_8079) return new ChatListCompatibility(3183L,
                "iq5.a1", "iq5.s", "p", 0x7f0a472d, 0x7f0a16ce, 0x7f0a1a62, 0x7f0a4e6e,
                0x7f0a16cd, 0x7f0a06fb, 0x7f0a69cd, 0x7f0a3e1d, 0x7f0a6f4e, 0x7f0a16c9, 0x7f0a39f7);
        if(adapter==WeChatCompatibility.Adapter.PLAY_8080) return new ChatListCompatibility(3202L,
                "iq5.a1", "iq5.s", "p", 0x7f0a463e, 0x7f0a16b7, 0x7f0a1a38, 0x7f0a4d31,
                0x7f0a16b6, 0x7f0a06f3, 0x7f0a683f, 0x7f0a3d8b, 0x7f0a6da8, 0x7f0a16b2, 0x7f0a3968);
        // CN 3220: actual layout r/p/e54.xml, cp5.a1#getView, cp5/s.p in row onMeasure.
        if(adapter==WeChatCompatibility.Adapter.CN_8080) return new ChatListCompatibility(3220L,
                "cp5.a1", "cp5.s", "p", 0x7f0a4647, 0x7f0a16c0, 0x7f0a1a41, 0x7f0a4d3b,
                0x7f0a16bf, 0x7f0a06fc, 0x7f0a6843, 0x7f0a3d94, 0x7f0a6dac, 0x7f0a16bb, 0x7f0a3971);
        return null;
    }
}
