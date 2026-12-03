# Phase 4.1 — 3202 Recycler 绑定候选

Phase 4 日志确认配置及安装成功，但没有 `COMPAT_ROW_MATCH` 或 `*_APPLIED`。无法仅凭该日志区分旧回调从未执行与旧回调条件不匹配。

静态证据：3202 classes14.dex 的 MainUI.u0 创建 ConversationRecyclerView，并调用 setAdapter；oq5.v 是 Recycler 适配器，oq5.o 为普通会话 converter。oq5.o.e 返回布局 0x7f0e057e（res/aa/a75.xml）；oq5.o.i 读取 k3.itemView，初始化 iq5.s 并调用 iq5.j0.b；oq5.o.h(wx5.s0,wx5.c,int,int,boolean,List):void 读取同一 itemView 并调用 iq5.j0.a 等绑定操作。

新增 3202 专用 converter Hook：原生绑定前恢复修改，绑定后仅对准确类名、ID 匹配的原生会话条目应用既有逻辑。原生方法执行一次。不修改消息数据。旧版 Recycler 路径不新增。

日志：RECYCLER_BIND_HOOK_OK、BIND_OBSERVED path=recycler/list_parent/list_result、COMPAT_ROW_MATCH、DIVIDER_APPLIED、PREVIEW_APPLIED、HEIGHT_APPLIED、AVATAR_APPLIED。安装成功不等于执行成功。

测试：打开分割线、摘要隐藏，头像/行高设80%；启动微信、上下滚动、切换 Tab，浅色模式测试置顶，包含企业微信联系人时测试标识。关闭开关重启确认恢复；前四项回归。

`adb logcat -d -s ZilinVchat ZilinChatList > "$env:USERPROFILE\Desktop\zilinvchat-compat-phase41.log"`

未完整 Android 编译或真机验证。若没有绑定日志，需要进一步定位运行时路径；若出现绑定但没有条目匹配，检查真实 itemView。
