# 更新日志

## v4.0.0 (72) — 2026-12-06

- 新增默认关闭、主动授权的使用统计：随机安装 UUID、安装与活跃统计、模块及微信构建和 Android 版本分布；自建 HTTPS 服务，私有统计后台。
- 官网微信 8.0.80（3220）匹配既有 CN_8080 构建适配；无需新增适配器。
- 优化语音转发菜单图标、同步显示、宽度与间距；美化好友 WXID 查看及复制入口；补充隐藏桌面图标的系统限制说明。
- 开发者确认 RC1 最终验收 28/28；Play 3202 日志确认加载、配置读取、授权控制、登记、活跃上报、原生模糊及菜单显示前注入。其他专项以开发者勾选结果为依据。
- 正式源码只更新版本标识及发布文档，保留 RC1 的功能、配置、统计协议和兼容映射。正式签名 APK 尚需本地构建及覆盖安装确认。


## v4.0.0-rc1 (71) — 正式发布候选版

- 汇总 v4 主动授权统计、官网 3220 兼容验证、语音转发菜单图标和同步显示及间距优化、WXID 入口美化、隐藏图标说明。
- RC3 八项专项验收由开发者确认通过；冻结功能，更新版本标识、官网构建说明、隐私与发布文档，移除临时菜单宽度诊断日志。
- 统计协议、服务端、兼容适配器和核心业务逻辑保持不变。该条为历史候选记录；后续开发者已确认 RC1 最终验收通过，正式版本见上。

以下 Phase 2–10 条目保留为历史记录。

## v4.0.0-phase10-rc3 (70) — 开发测试版

- RC2 已由开发者确认通过；优化好友资料页 WXID 入口，移除绿色实体按钮及阴影，优先复用资料信息行的原生文字样式，保留安全回退。
- 仅调整展示；保留原联系人标识读取、查看弹窗、复制逻辑及提示，不改变语音菜单、统计和兼容性参数。待真机验收。

## v4.0.0-phase10-rc2 (69) — 开发测试版

- RC1 专项验收 12/12 由开发者确认通过；截图中转发项宽度偏窄。
- 转发项在测量时匹配相邻原生收藏项实际宽度，保留固定宽度、权重及父容器限制。
- 保留 RC1 图标及无固定延迟插入策略。无其他业务或统计变更，开发者确认间距验收通过。

## v4.0.0-phase10-rc1 (68) — 开发测试版

- 官网 3220 使用既有 CN_8080；Pixel 5 / Android 12 的 Phase 3 功能回归由开发者确认通过。
- 优化语音转发菜单插入时机，移除 180ms 固定延迟；增加原生资源优先的图标、匹配原生菜单样式。
- 隐藏桌面图标补充系统生成应用详情入口的说明，不修改底层实现。
- 统计协议、业务适配及服务端不变。候选待真机验收。

## v4.0.0-phase3 (67) — 开发测试版

- 单一授权开关保持不变；模块进程在授权后使用 HTTPS 上报登记与微信前台活跃。
- 本机 IPC 只接受同空间微信 UID 的无数据前台信号；不向微信返回授权或 UUID。
- 新增 INTERNET 权限，禁用明文流量；固定统计 User-Agent，不发送硬件标识。
- 成功上报后持久去重，失败后仅在后续机会重试；无定时后台唤醒。
- 保持既有功能适配及保护门禁。待 Android 编译、真机与公网验收。

## v4.0.0-phase2 (66) — 开发测试版

- 关于页新增单一「参与使用统计」开关及小字说明，默认关闭，无二次确认。
- 本机独立私有配置保存授权和随机 UUID v4；首次授权时生成，关闭保留，重新开启复用。
- 本阶段没有网络权限、统计网络请求、微信进程统计 Hook 或远程配置同步；现有增强功能及适配器保持不变。
- Java 状态逻辑自测通过；Android 构建和真机验收待执行。

## v3.1.1 (65) — 2026-12-04

- 修复前后台切换后的真实模糊边框与玻璃材质异常，保留 RC1 渲染恢复方案。
- 全部已读按钮改为绘制前及生命周期驱动的显隐，取消原定时轮询。
- RC1 8/8、RC2 9/9 开发者真机验收通过；Play 3202 / Android 17 日志确认显隐、模糊恢复及已读入口（无待处理未读）。其他构建保留原适配，未进行本热修复专项回归。
- 正式源码仅更新版本标识和文档；正式 APK 待本地签名构建及覆盖安装确认。旧 Android 兼容模糊路径仍未真机验证。

以下候选版本条目为历史记录。

## v3.1.1-rc2 (64)

- RC1 玻璃前后台恢复经开发者测试通过。
- 全部已读按钮取消 700/1200ms 定时轮询，改为绘制前可见性检查及 Activity 生命周期监听；保留已读业务逻辑、外观与构建门禁。待真机验收。

## v3.1.1-rc1 (63)

- 修复候选：真实背景模糊在微信前后台切换后边框及材质失效。窗口焦点恢复时重新建立渲染节点，玻璃材质独立绘制。
- 保留原有配置、兼容性门禁与业务 Hook。待真机复测。

## v3.1.0 (62) — 2026-12-04

- 新增本地兼容性报告、撤回提示自定义、导航栏六种外观预设及文字开关、全部已读五种外观预设及三种内容。
- 支持两类控件共享真实背景模糊与回退材质；设置预览节流和重置。
- Play 3202 / Android 17 已完成 Phase 1–8 分阶段验收；原生模糊及实际全部已读有日志证据。
- RC1 三个构建共 18 项回归由开发者确认通过（无独立 RC1 日志）；正式版仅更新版本标识与发布文档，保留必要诊断。旧系统 GPU 兼容及回退路径仍未真机验证，正式签名 APK 待本地构建与覆盖安装抽测。

## v3.0.0 (49) — 2026-12-04

- 新增国内微信 8.0.80（3220）独立构建适配，RC1 国内版 21 项功能经开发者最终真机勾选验收通过。
- 修复国内3220与 Google Play 3202 的公众号、服务号已读后重启恢复问题；3183保留旧路径，不移植此修复。
- 保留精确指纹门禁、主进程保护及未知构建保护；清理临时诊断 Hook 与高频日志。
- 国内版已验证 40,415 条好友记录和 185 条群聊记录的完整写入；部分发送者和未知消息类型解析仍有限制。
- 正式源码仅更新 RC1 的版本标识和发布文档，不改变业务逻辑。正式签名 APK 待本地构建、安装及发布；Play 3202 的专项修复已于 5A12 验收，未收到独立 RC1 复测日志。

## v3.0.0-rc1 (48)

- 国内微信8.0.80（3220）独立版本路由，保留 Phase 7 全功能映射。
- 3220及3202原生聚合已读持久化修复保留；3183按开发者决定不移植此修复。
- 移除33个CN聚合诊断Hook、菜单/长按追踪、启动及批处理诊断快照、早期只读探针；保留业务验证。
- 修正设置页兼容状态，减少数据库候选及查询诊断日志。
- 正式签名APK构建及最终真机回归待完成。以下阶段记录为历史状态。

> **v3.0.0-phase7 (47)**：国内微信3220聊天导出及重要会话提醒候选适配，Phase 6 为基线；真机验收待执行。详见 [Phase 7](docs/CN_8080_PHASE7.md)。

> **v3.0.0-phase6 (46)**：国内微信3220聊天列表美化候选适配，5B已真机验收；已读及语音业务逻辑不变。详见 [Phase 6](docs/CN_8080_PHASE6.md)。

> v3.0.0-phase5a12 (44): Play 8.0.80 (3202) aggregate read port trial. CN 3220 retains Phase 5A11; Play 3183 unchanged. Device acceptance pending.

## v3.0.0-phase5a11 (43)

- 国内3220：保留公众号5A9路径及服务号5A10隔离逻辑，新增微信原生通知批量已读入口 `tw.r0#Ej(long)`（参数沿用聊天组件的批量已读常量）；独立验证原生通知计数，不清空历史消息，不直接写SQL。仍待真机持久化验证。

## v3.0.0-phase5a10 (42)

- 国内3220：5A9 公众号时间线已读已通过重启验收，保留其逻辑。服务号隔离 onEnterAsync 调用，停止模块提前保存服务号根会话及并行业务调用，观察原生回调是否完成持久化。新增9个只读观测点；其他版本保持不变。
- 本版是时序隔离试验，不保证服务号即时或持久化已读。

## v3.0.0-phase5a9 (41)

- 3220: 调用公众号原生时间线已读与服务号原生业务入口，独立核验上游计数；仍需真机验证。

## v3.0.0-phase5a8 (40)

- CN 3220：对照追踪原生 C++ onEnterAsync、数据变更事件、清除任务、通知计数及公众号时间线已读列表长度；不输出 ID、原始参数或消息内容。
- 保留 5A7 行为，未宣称持久化修复；Play 不变。

## v3.0.0-phase5a7 (39)

- CN 3220：两类聚合根都通过 X1(0)、a2(0) 清普通及免打扰未读，保留公众号 flag 和业务通知调用；增加被动业务模型计数与原生调用追踪。
- 仅修复试验，不保证跨重启；不直接写 SQL、不改 Play。

## v3.0.0-phase5a6 (38)

- CN 3220：聚合根会话独立对象保存试验，公众号 c2(2048)+W，服务号 X1(0)+W（W 转发 Y(true,true)），再调用已有业务通知已读方法。普通会话仍使用 b0，根会话最后执行。
- 增加根会话 attrflag 及未读数诊断；不直接写 SQL，不自动重试，不改 Play 路径。重启持久化尚待验证。

## v3.0.0-phase5a5 (37)

- Phase 5A4 重启红点复现；保留该试验行为，仅增加 30 秒模块/原生对照追踪及 12 个精确业务调用观测点，整数参数不解释为成功码。
- Play 路径不变，未修复持久化问题。

## v3.0.0-phase5a4 (36)

- 国内 3220：仅对用户点击时有未读的公众号/服务号根会话，在原生 b0 成功后调用各自专用的原生业务通知已读方法；失败不自动重试。保留诊断及安全门禁。Play 路径未变。
- 这是修复试验，原生业务方法返回不代表异步同步完成；重启验收待执行。

## v3.0.0-phase5a3 (35)

- 国内 3220：长按全部已读开启30秒、最多100条去重的原生 WCDB 写调用元数据追踪。只观察宿主操作，不修改原生行为。
- 保留候选池、点击防抖及聚合快照；Play 路径不变。尚未实现持久化修复。

## v3.0.0-phase5a2 (34)

- CN 3220 聚合未读只读诊断、700ms 防抖；Play 原有行为不变。
- 尚未验证聚合未读持久化修复。

## v3.0.0-phase5a1 (33)

- 国内 3220：按身份去重的弱引用数据库候选池（最多8个），点击时按最近宿主捕获顺序逐个只读预检。
- 找不到有效对象或原生接口尚未就绪时有限重试（21轮，间隔500ms）；禁止在原生调用开始后自动重跑。
- 排除模块自身查询导致的候选污染，保留原生 b0、数量校验及最终剩余未读校验。
- 输入状态及其他适配门禁不变；Android 编译与真机复验待完成。

## v3.0.0-phase5a (32)

- Phase 4 十项真机验收通过。
- 国内版新增已读及输入状态独立映射与白名单。
- 防撤回及语音转发、时长设置留待下一阶段。

## v3.0.0-phase4 (31)

- Phase 3 六项功能真机验收通过。
- CN 3220 独立媒体试验路由，新增原图、图片上限、语音和视频倍速。
- CN 视频接口 ys4.m，初始化入口 xa；严格签名检查。
- 其余业务及聊天列表 Hook 保持关闭。

# v3.0.0-phase3 — 国内版界面试验 (versionCode 30)

- 3220 主进程独立试验「我」页面隐藏、悬浮导航、好友 WXID；其他功能与子进程保持门禁。
- 停用高频视图树日志，改为有限的界面标记摘要。
- Phase 2 已观察到聊天列表、好友资料、相册与预览；启动日志和「我」/「发现」细节缺失，需真机专项验证。

# v3.0.0-phase2 — 国内版静态扫描与只读诊断 (versionCode 29)

- 3220 主进程增加有限生命周期观察；不执行增强 Hook。
- DEX 类定义及字符串盘点见 docs/CN_8080_PHASE2_STATIC.txt。
- Phase 1 截图及四个子进程验收通过；主进程日志待补验。

# v3.0.0-phase1 — 国内微信构建识别 (versionCode 28)

- 新增 CN_8080 与独立保护路由，3220 不安装增强 Hook。
- 设置页显示国内版识别及保护状态；原设置、3183/3202 路由不变。
- 实际 3220 样本 JDK 门禁自测通过，Android 编译、真机验收及旧样本完整回归待验证。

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
