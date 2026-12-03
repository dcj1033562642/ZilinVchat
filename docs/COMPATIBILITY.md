# 多版本兼容架构（v2.0.0）

## 路由与边界

`WeChatBuildFingerprint` 计算 base APK 内 manifest、resources.arsc、DEX ZIP 元数据的 SHA-256；不是完整 APK 哈希或签名认证。发现已安装 split 含 DEX 则拒绝。设置页额外核对 PackageInfo 的 versionName/versionCode；微信进程入口以指纹为准。渠道名称是已分析样本标记，不是商店来源证明。

`WeChatCompatibility` 负责注册、路由和分项放行：3183 走原路径（LEGACY_3183），3202 走已逐步适配的 VERSIONED 主进程路径，未知构建走 BLOCKED。不得回退到任意已知版本。两个版本共享大量功能逻辑；旧版初始化路径单独保留，未来迁移须有旧版真机回归。设置页显示构建匹配，不代表所有功能已经实际运行。

## 参数与技术档案

| 功能 | 参数/定位器 | 历史逆向档案 |
|---|---|---|
| 我的页面、底栏、WXID、原图、选图上限 | ZilinModule、各 UI Hook | COMPATIBILITY_PHASE2/3/5.md |
| 聊天列表 | ChatListCompatibility | COMPATIBILITY_PHASE4/41.md |
| 语音/视频倍速 | PlaybackCompatibility | COMPATIBILITY_PHASE5.md |
| 全部已读 | ReadAllCompatibility | COMPATIBILITY_PHASE6.md |
| 正在输入 | TypingCompatibility、TypingDexFinder | COMPATIBILITY_PHASE6.md |
| 语音转发、时长 | VoiceCompatibility | COMPATIBILITY_PHASE7.md |
| 防撤回 | AntiRevokeCompatibility、AntiRevokeDexFinder | COMPATIBILITY_PHASE8/81.md |
| 聊天导出 | ChatExportCompatibility | COMPATIBILITY_PHASE9.md |
| 重要会话 | PriorityChatCompatibility | COMPATIBILITY_PHASE10.md |

各阶段文档保留为历史记录，其中“待验证”描述当时状态。两套动态 DEX 扫描器已有版本签名校验；未引入 DexKit，也不对未知版本自动安装 Hook。没有远程下载适配数据或代码功能。

## 验证记录（2026-12-03）

- 3202：Phase 1–9 分阶段恢复 19 项；首次视频倍速、RecyclerView 绑定、首次撤回灰条均有专项验证记录。Phase 10 重要会话提醒按开发者决定视为适配完成，但测试非穷尽。日志证实名单增删、群聊开关、计时和一次振动请求。未勾选全部已读停止专项；其他场景不能仅由此日志推断。
- 3183：原执行路径保留；最终 v2.0.0 真机回归待完成。
- 大历史导出压力测试按开发者决定略过；账号切换与极端系统休眠等专项限制仍存在。
- Phase 11：两份完整 APK ZIP 含 split 识别通过；八组 Java 自测通过，需 Android 编译及最终回归，之后才发布正式签名 APK。

- Phase 12 CompileFix：开发者确认设置界面及真机验收通过；日志确认 3202 路由、Hook 初始化、全部已读复查成功。
- v2.0.0 正式源码（26）：只更新发布标识、关于页 QQ 群和文档；正式签名 APK 待本地构建确认。
