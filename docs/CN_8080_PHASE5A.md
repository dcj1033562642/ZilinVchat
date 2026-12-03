# Phase 5A — 3220 核心功能第一批

- 基于 Phase 4，保留原有路由和媒体实现。
- DEX 方法定义：storage.m4#b0(String):boolean、Y(storage.l4,String,boolean,boolean):int；实际界面探测 ConversationListView。运行时核对签名，使用原生标记已读，不直接批量改数据库。
- TypingDexFinder 双锚点唯一结果 com.tencent.mm.ui.chatting.component.nn#u0(I)V；运行时再次校验。
- 主进程限定，默认遵循既有设置；语音转发、时长、防撤回、聊天列表、导出、重要提醒仍保持门禁。
- 防撤回静态候选已定位但未启用，后续验证提示写入链路。
- 测试：python tools/compat_check.py cn-phase5a base.apk；Android 编译和真机效果另行测试。
