# CN 3220 Phase 7 — 聊天导出与重要会话提醒

基线 Phase 6 (46)，版本 47。仅开放国内版两个现有功能，保持 Play 映射及此前已读、语音、列表算法不变。

静态证据：classes11.dex 中 SingleChatInfoUI 和 ChatroomInfoUI 保留 Single_Chat_Talker / RoomInfo_Id，均继承 MMPreference；classes9.dex getListView 返回 ListView。r/b/bj.xml、r/b/bk.xml 的 room_search_chatting_content 使用 0x7f0e1594；资源名 byv，r/p/byv.xml 的 title=android.R.id.title、WeImageView 箭头 0x7f0a59a1；Preference.y 使用 nd#b(Context)。classes4.dex CheckBoxPreference.x 使用开关 0x7f0a1117、iu5.l2#onStatusChange(boolean)，W(boolean)；classes9.dex Preference.q(View,ViewGroup)、R(CharSequence) 写入标题字段 h。classes11.dex 群聊原生免打扰使用 zp0.j1#v(Class)、h2#Fj()、storage.k4#n(String,boolean):storage.z3、w41.e2#S(z3):boolean；继承的 lm.f2#a1() 读取 field_username（CN 不使用 Play 的 Z0）。WCDB 签名与既有实现匹配；运行时仍检查 Cursor、账户路径、schema。

导出仅显式点击，沿用本地 TXT、范围、预览、过滤、取消清理、账户路径隔离；不新增网络功能。提醒引擎即使总开关关闭仍初始化，实时设置及管理名单、免打扰策略沿用原有逻辑；主进程、精确指纹门禁。数据库捕获共享一次；提醒自身查询跳过。实际数据库、主题、开关、免打扰、后台提醒及压力测试待真机验证。

诊断：adb shell setprop log.tag.ZilinPriority DEBUG；adb logcat -d -s ZilinVchat ZilinChatExport ZilinPriority ZilinChatList；测试完恢复 INFO。
