# v4.0.0 Phase 3 — HTTPS 使用统计

基线：Phase 2（66）。候选：4.0.0-phase3（67）。不修改服务端，不适配新微信构建，不改变已有业务 Hook 门禁。本阶段仍不公开发布。

## 行为

- 关于页保留一个开关，默认关闭；从 Phase 2 覆盖升级保留已主动设置的授权及 UUID。重新启用不重新生成 UUID。
- 新增模块 INTERNET 权限，禁用明文流量。只有模块默认进程中的 UsageStatsReporter 能构造并发送统计 JSON；WeChat 主进程只通过独立 ContentProvider 发送无参数本机前台信号。
- 启用后尝试 register（已成功登记则跳过）。微信实际 Activity resume 后尝试 active，首次 active 也能登记。无成功 ACK 不写去重标记。客户端按北京时间自然日和版本组合去重，服务器按收到的自然日独立去重。
- 无后台定时任务、无限队列或常驻服务。注册和活跃分别进行60秒的进程内尝试节流；失败在后续合适的前台机会重试。同一日持续停留微信前台而无新 resume 不保证跨日统计。
- 关闭后清空待执行事件；发起前再次检查授权、UUID 和代次。已经接纳或正在进行的请求可能完成，不保存关闭后的 ACK。无网络线程持有 UI/授权锁进行 I/O。
- 微信 APK 指纹由模块自身读取安装包 ZIP 元数据并严格解析；读取失败时省略 fingerprint、adapter=UNKNOWN，仍保留合法微信版本和 versionCode。未知构建仅允许独立前台观察，业务 Hook 门禁不变。
- 固定 User-Agent，不跟随重定向，系统 TLS 校验、5秒连接/读取超时（不是全请求绝对截止时间）、最多1024字节成功响应。无 UUID/请求体日志，不传完整诊断报告。

## 本地测试

在 JDK 17 下编译运行 `tools/UsageStatsStateSelfTest.java` 与 `tools/UsageStatsPolicySelfTest.java` 及对应 `UsageStatsState.java`、`UsageStatsPolicy.java`。这些是纯 Java 测试，不替代 Android 编译和网络真机测试。

## 真机测试

保留 .git 和签名配置，覆盖安装模块，重启微信以加载本候选的新增生命周期 Hook。使用 Windows PowerShell + ADB 日志。

1. 确认开关关闭，反复切换微信和桌面；预期 `USAGE_STATS_LIFECYCLE installed` 和 `USAGE_STATS_SKIPPED disabled`，服务器仍 0/0（假设没有其他用户）。
2. 开启统计，等待 `USAGE_STATS_SENT type=register ack_saved=true`；服务器安装数1，活跃0（若此前有并发真实前台信号则可能直接 active）。
3. 回到微信，等待 `USAGE_STATS_SENT type=active ack_saved=true`；安装1、活跃1，正确识别版本。
4. 重复返回微信，预期 `USAGE_STATS_SKIPPED daily_dedup`，服务器维持1/1。关闭统计后重新进入微信，预期 disabled，服务器 last_seen 不再变化（已在途请求除外）。
5. 重新开启，UUID不变。同日同版本成功上报后不重复发送。重启手机再验证 UUID 和同日去重；初次覆盖安装和重启后需要框架重新加载模块。
6. 后续专项验证网络失败、不足60秒节流、次日、版本变更、多空间、未知构建、网络捕获确认零请求。不主动清除正式数据，不修改手机系统日期。

本地仅完成纯 Java 逻辑测试及静态检查；当前环境未安装 Android SDK，未编译 APK 或运行真机。最终发布前仍需验证使用统计的网络隔离与隐私说明，包括人工删除记录流程及服务器续期。
