package io.github.zilinhero.zilinvchat;

/** Verified preference layouts and conversation identity contract per exact build. */
final class ChatExportCompatibility {
    final long versionCode;
    final String layoutName, inflaterClass, singleActivity, groupActivity, singleExtra, groupExtra;
    final int layoutId, arrowId;
    private ChatExportCompatibility(long code, String layout, int id, int arrow, String inflater) {
        versionCode=code; layoutName=layout; layoutId=id; arrowId=arrow; inflaterClass=inflater;
        singleActivity="com.tencent.mm.ui.SingleChatInfoUI";
        groupActivity="com.tencent.mm.chatroom.ui.ChatroomInfoUI";
        singleExtra="Single_Chat_Talker"; groupExtra="RoomInfo_Id";
    }
    private static final ChatExportCompatibility OLD=new ChatExportCompatibility(3183,"db2",0x7f0e15a4,0x7f0a5aef,"com.tencent.mm.ui.md");
    private static final ChatExportCompatibility NEW=new ChatExportCompatibility(3202,"dam",0x7f0e1594,0x7f0a5997,"com.tencent.mm.ui.qd");
    private static final ChatExportCompatibility CN=new ChatExportCompatibility(3220,"byv",0x7f0e1594,0x7f0a59a1,"com.tencent.mm.ui.nd");
    static ChatExportCompatibility forAdapter(WeChatCompatibility.Adapter adapter) {
        if(adapter==WeChatCompatibility.Adapter.PLAY_8079)return OLD;
        if(adapter==WeChatCompatibility.Adapter.PLAY_8080)return NEW;
        if(adapter==WeChatCompatibility.Adapter.CN_8080)return CN;
        return null;
    }
}
