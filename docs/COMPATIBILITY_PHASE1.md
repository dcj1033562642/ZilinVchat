# v2.0.0 Phase 1 — 构建识别与保护模式（开发测试版）

## 目标和边界

- 以 v1.4.0 (11) 源码为基线，测试包版本 2.0.0-phase1 (12)，包名和设置键保持不变。
- `WeChatBuildFingerprint` 根据 base APK 的 AndroidManifest.xml、resources.arsc、classes*.dex 的 ZIP 条目名称、未压缩大小、CRC32 排序计算 SHA-256。无需解压全部 DEX。指纹不是签名验证，也不是完整 APK SHA-256。当前对额外含 DEX 的 split 拒绝匹配；无 DEX 的配置 split 不参与指纹。
- `WeChatCompatibility` 注册两份实际样本：PLAY_8079 (3183) 和 PLAY_8080 (3202)。在 libxposed `onPackageReady` 中按真实 base 指纹选取适配器；设置页另从 PackageManager 读取 versionName/versionCode 并与注册表核对。
- 3183 匹配后进入原 v1.4.0 Hook 路径（未改变原功能实现）；3202 和未知构建暂不安装任何微信增强 Hook，包括原先可能仍能运行的 UI 功能。不重置设置。
- 当前仅完成版本路由外壳与保护模式，未迁移具体 Hook 参数，未实现 DexKit、逐功能状态或 3202 功能适配。静态识别不代表真机加载或实际功能成功。
- 不发布至 GitHub Release/Xposed 仓库，不上传微信 APK。

## 自测

在 JDK 环境下编译 `WeChatBuildFingerprint.java`、`WeChatCompatibility.java` 与 `tools/WeChatCompatibilitySelfTest.java`，运行 `io.github.zilinhero.zilinvchat.WeChatCompatibilitySelfTest`，参数依次为两个原始 base APK 路径。已用两份上传样本通过，包含未知指纹、空指纹和额外 DEX split 拒绝测试。

## 真机步骤

1. 用原正式签名覆盖安装测试 APK（不要卸载微信或 ZilinVchat）；确认 Vector 中模块作用域和原配置仍保留。
2. 打开设置页：应显示 8.0.80 (3202)、PLAY_8080、保护模式，短指纹 `6fd779eb547b6900`。
3. 清空 logcat，强制停止主空间微信，重新启动并打开会话、我页面；确认微信原生功能正常，无崩溃。
4. 导出 ZilinVchat 标签日志，确认 `COMPAT_BUILD adapter=PLAY_8080` 及 `COMPAT_HOOK_GATE status=blocked`。
5. 如果有另一台兼容设备运行同一 3183 构建，验证 `PLAY_8079`、`status=allowed` 与原功能回归；不要卸载或降级主设备微信来测试。若暂时没有 3183 测试设备，记录旧版真机回归待完成。

## 后续

Phase 2：按功能提取 3183 适配参数及调用策略，建立独立功能注册/诊断，逐项迁移。Phase 3：对比 3202 的 DEX、资源及原始 Hook 签名，逐功能恢复；只有单项通过验证才允许该项加载。后续发布前完整回归旧版、新版及未知构建保护模式。
