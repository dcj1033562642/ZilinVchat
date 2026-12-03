# v2.1.0 — 隐藏桌面图标 (versionCode 27)

- 「关于 ZilinVchat」新增「应用设置 → 隐藏桌面图标」，默认关闭，实时生效，按 Android 用户空间独立保存。
- 使用独立 LauncherAlias，保留 MainActivity、Xposed 模块设置及 INFO 启动入口；不禁用应用、不更改微信 Hook、无需同步框架。
- 隐藏后从 Vector/LSPosed 或 ADB 打开设置恢复。Android 10+ 合成应用信息图标及桌面刷新行为需真机确认。
- 包名、签名要求、原设置键及微信适配映射不变；新增功能待 Android Studio 构建和真机验收。

# v2.0.0 — 多版本适配与设置界面重构 (versionCode 26)

- 支持 Google Play 微信 8.0.79 (3183) 与 8.0.80 (3202) 指定构建，未知构建暂停增强 Hook。
- 保留 20 项功能；独立版本参数、动态定位及离线兼容检查工具。
- 七分类二级设置、深色主题、精简说明、从属参数折叠；保留设置及原打赏码。
- 关于页新增 QQ 群 186569587，点击复制群号。
- 基于 Phase 12 CompileFix 真机验收通过的源码；仅修改版本标识、关于页及发布文档，未变更 Hook 行为。
- 3202 已获开发者验收；3183 最终回归尚未完成，重要会话部分专项与大型导出压力测试略过。正式 APK 编译、签名及 QQ 入口实机验证待进行。

# v2.0.0-phase12 — Settings UI (versionCode 25)

- Seven category pages with native back navigation, grouped controls, system dark theme and compatibility details.
- Remove obsolete voice forwarding duration copy and long operation instructions; keep original donation resource in About.
- Preserve preference keys, ranges, defaults and framework synchronization; subordinate controls collapse without resetting values.
- No functional Hook changes. CompileFix added the missing Toast import; developer confirmed Android build and device acceptance passed.

# v2.0.0-phase11 — Release preparation (versionCode 24)

- Centralize exact-build route selection and retain the tested 3202 feature gates and 3183 legacy path.
- Align settings, module metadata and release documentation; reduce repeated recall database INFO logs without changing capture behavior.
- Preserve all feature mappings and historical analysis notes; add repeatable offline fingerprint and JDK checks.
- Phase 10: 22/23 UI checklist items marked; developer explicitly waives remaining specialized checks. Log confirms list management, group toggle, one 60-second cycle and vibration request. No claim of exhaustive verification.
- Phase 11 Android build and final device regression pending; 3183 final regression and large export stress test outstanding.

## v2.0.0 Phase 10 (development)

- Add 3202 priority chat native switch and mute lookup mappings. Preserve live settings, account-scoped storage, and shared DB capture.
- Phase 9 user acceptance passed; large history stress test remains outstanding.
- Android build/device acceptance pending.

## v2.0.0 Phase 9 (development)

- Phase 8.1 cold-start recall notice verified on 3202.
- Chat export candidate: exact-build native preference resource mapping and independent shared DB capture.
- Priority reminder remains gated. Android build/device verification pending.

# Changelog

## v2.0.0-phase8.1 — Early notice store capture candidate

- Phase 8: 16/16 device checks marked complete; log nevertheless shows first remote recall blocked without notice because store was not ready.
- 3202 only: observe the host message store getter return during early initialization. Preserve native insert capture as fallback. No forced getter invocation, new host store or direct database write.
- Cold-start notice behavior still requires real-device verification.

## v2.0.0-phase8 — Anti-revoke candidate

- Phase 7: all 18 real-device checks confirmed.
- Exact-build revoke and native notice mappings; independently gated runtime anchor scans.
- Unified 3202 shared DB capture for read-all and recall, even when read-all is disabled. Self/unknown recalls pass through.
- Candidate only; Android build and device verification pending.

## v2.0.0-phase7 — Voice candidates

- Exact-build voice mapping, duration and forwarding signature checks; runtime candidate only.
- Phase 6: all 13 real-device checks confirmed; 12 native read calls succeeded, remaining=0.

## v2.0.0-phase6 — Read-all and typing candidates

- Exact-build native read storage mapping, RecyclerView button host detection, and existing read-only preflight/native batch verification.
- Reuse typing scanner with exact 3202 target confirmation.
- Keep all other legacy business hooks blocked on 3202.

## v2.0.0-phase5 — Gallery and playback candidates

- Phase 4.1 真机验收通过（8.0.80 RecyclerView 路径及六项列表美化）。
- 独立 PlaybackCompatibility 参数映射，保留 3183 参数；3202 候选参数经静态 DEX 检查。
- 3202 单独放行图片数量、语音及视频倍速；复用原有控制逻辑，运行时校验签名。
- 新增功能尚未真机验证；未知构建仍拦截，其他未适配功能仍停用。

## v2.0.0-phase4.1 — Recycler binding candidate

- Phase 4 真机日志仅显示安装成功，无条目匹配或应用记录；前四项回归正常。
- 3202 增加 oq5.o#h 的 Recycler 绑定路径，继续保留 ListView 路径和真实布局资源映射。
- 添加限量绑定诊断，不采集昵称、文本或账号标识。versionCode=16。待 Android 编译及真机验证。

## v2.0.0-phase4 — Chat list compatibility candidate

- Phase 3 开发者真机验收完成；原图 Intent 注入正常，UI 复选框回退未找到控件。
- 按真实布局建立 3183/3202 独立资源映射，复用列表绑定、行高修正和配置。
- 3202 仅新增聊天列表候选功能；其他未验证功能继续阻断。versionCode=15。待完整 Android 编译和真机测试。

## v1.4.0 — Priority Chat Reminder

- 新增好友及群聊的重要会话标记，复用微信原生开关，位于聊天信息页底部。
- 任意重要会话存在未读消息时周期性振动；全部已读停止；多会话共用计时器，新消息不重置周期。
- 提醒间隔 1–120 分钟（默认 5 分钟）、单次/三连/长振动、会话免打扰策略及名单管理；默认关闭，实时生效。
- 名单按微信核心库路径隔离并持久化；熄屏时按需申请系统唤醒闹钟，无常驻唤醒锁。
- 保留原十九项功能和配置，versionCode=11，移除阶段性探测代码，常规诊断改为可选调试日志。
- 常规真机测试由开发者确认通过；本次部分日志证实 60 秒周期和全部已读停止，未记录 Doze 唤醒事件。深度休眠仍可能延迟；正式签名 APK 待构建与回归。

## v1.3.0 — Chat history TXT export

- 新增好友及群聊聊天记录 TXT 导出，独立开关，默认关闭。
- 支持全部历史、最近 7/30/90 天、最近一年及自定义日期；支持全部消息文字化或仅文字消息。
- 保留可读取的本地元数据，媒体文件不导出；UTF-8 TXT 固定写入 Download，完成后仅提示结果。
- 复用微信原生设置行，适配浅色与深色主题。
- 复用已打开的 WCDB 核心库连接，限制候选范围，检查数据源、消息数量与文件发布结果；不提取密钥，不增加权限或依赖。
- 保留 v1.2.0 的十八项功能、原应用 ID 与原设置键；versionCode 提升至 4。
- Phase 6 已通过开发者好友及群聊真机测试；部分群成员名称未能识别，账号切换隔离及超大历史压力测试未完成，正式签名包仍需构建验证。

## v1.2.0 — Chat list customization

- 新增聊天列表美化：隐藏会话分割线、隐藏置顶会话灰色背景（浅色模式）、调整聊天条目高度（50–150%）、调整聊天头像大小（50–150%）、隐藏最后一条消息预览、隐藏企业微信标识。
- 支持独立开关、布局最小高度保护及一键恢复默认；同步后重启微信生效。
- 修复缩小内部布局后外层会话仍保持原高度的问题；经 Phase 3.1 真机测试，80% 时内外层高度均为105px（原131px）。
- 保留 v1.1.0 的十二项功能、原应用 ID 和原设置键；versionCode 提升至 3。
- 深色模式置顶背景暂不处理；正式包签名及回归测试由发布者完成。

## v1.1.0 — Playback speed enhancements

- 新增聊天视频默认2倍速和收到的语音默认2倍速，独立开关，默认关闭。
- 视频改为等待原生播放器初始化且正在播放，再调用倍速回调并核对播放器报告的倍率；有限重试，手动调速取消待执行任务。针对冷启动首个视频不生效的问题。
- 设置页底部加入品牌标语与微信收款码，支持点击放大，不新增联网权限。
- 原有十项功能、包名、兼容版本及签名升级路径保持不变。
- 核心倍速实现已真机通过；冷启动修正和本次整合需完成最终回归测试。

## v1.0.0 — Initial public release

- 首次发布 **ZilinVchat** 的完整 Android Studio 源码。
- 适配 **Vector / LSPosed** 与 **libxposed API 102**。
- 实现十项微信增强功能：入口隐藏、WXID、默认原图、扩展选图、悬浮导航、全部已读、语音转发、语音时长设置、输入状态控制、防撤回与提示。
- 支持悬浮导航及全部已读按钮的外观与位置设置。
- 支持收发双方语音的原生转发与原始时长继承。
- 隐藏「我」页面入口时在首帧绘制前生效。
- 经测试的主要运行环境：Google Play 微信 **8.0.79（3183）**、Pixel 9 Pro、Android 17、Vector-LSPosed。

当前仅对上述环境的兼容性有实测依据；其他微信版本需要单独适配与验证。
