# 多版本兼容架构（v3.0.0）

## 路由与边界

`WeChatBuildFingerprint` 计算 base APK 内 manifest、resources.arsc、DEX ZIP 元数据的 SHA-256；不是完整 APK 哈希或签名认证。发现已安装 split 含 DEX 则拒绝。设置页额外核对 PackageInfo 的 versionName/versionCode；微信进程入口以指纹为准。渠道名称是已分析样本标记，不是商店来源证明。

`WeChatCompatibility` 负责注册、路由和分项放行：3183 走原路径（LEGACY_3183），3202 走已逐步适配的 VERSIONED 主进程路径，3220 走独立 CN_3220_VERSIONED 主进程路径，未知构建走 BLOCKED。不得回退到任意已知版本。两个版本共享大量功能逻辑；旧版初始化路径单独保留，未来迁移须有旧版真机回归。设置页显示构建匹配，不代表所有功能已经实际运行。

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

## v3.0.0 验证状态（2026-12-04）

- 国内3220：已接入全部功能，阶段日志支持普通/聚合已读、语音转发、时长、防撤回、实际行高、聊天导出和周期提醒等路径。
- Play3202：聚合已读修复在两次冷启动后保持零未读。
- Play3183：旧映射保持，聚合修复未移植。
- RC1 删除诊断观测，不删除原生方法调用与计数验证。国内3220最终验收由开发者确认21/21；RC1日志核对通过。Play 3202 有5A12真机专项验收，未收到独立RC1复测日志；3183本轮未重新专项测试。正式49仅修改版本标识与发布文档，仍需本地构建签名APK。
- Phase 7 日志未独立证明所有29个子项（免打扰、实时开关、名单管理、深色/锁屏等）；见发布清单。

## v3.1.0

保持三种精确构建路由及未知构建保护。新增当前安装构建和最近启动快照报告，启动预检不等于功能运行成功。Play 3202 / Android 17 已完成 Phase 1–8 分阶段验收；RC1 的 3183、3202、3220 共 18 项回归由开发者确认通过，未单独提交 RC1 日志。正式版仅变更版本标识及发布文档；旧系统模糊兼容与回退路径仍待真机验证。

## v4.0.0

官网 8.0.80（3220）上传样本构建指纹 `46cfaa10c0fb76c3469aa519ecc33d97be72a438633e3c4f2e2c3bb30fd77590` 与 CN_8080 注册值相同，沿用 CN_3220_VERSIONED；Pixel 5 / Android 12 全功能测试由开发者确认通过。渠道不是兼容判据，未知构建保护保持不变。Play 3183 保留旧路由，v4 新的独立完整真机回归未确认。统计独立于业务门禁，授权后可报告未知构建，不因此安装增强 Hook。
