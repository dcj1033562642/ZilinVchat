# v3.0.0-phase1 — 国内微信 8.0.80 (3220) 构建识别

基线：v2.1.0 (27)，测试版 versionCode 28，包名及设置键不变。

## 样本

- 用户 ADB：versionName 8.0.80、versionCode 3220、minSdk 24、targetSdk 34；国内 App 内更新渠道（用户提供）。
- 单 base.apk，286319384 字节、18 个 DEX、arm64-v8a。
- 完整 APK SHA-256：`9d9b6c516e8e07e437c81485fde21fe13ce4f61b37d19e793fff40c71be39c0e`。
- 兼容指纹：`46cfaa10c0fb76c3469aa519ecc33d97be72a438633e3c4f2e2c3bb30fd77590`。与原版本指纹不同；仅 ZIP 元数据识别，不是签名验证。

## 路由

- `CN_8080` -> `CN_3220_PROTECTED`，微信进程识别后直接 return，不安装任何增强 Hook。设置页核对版本号及指纹，显示保护模式；隐藏桌面图标为模块自身设置，不受微信 Hook 路由影响。
- 3183、3202 路由不变；未知构建和含额外 DEX 的 split 仍拒绝。
- 不复制旧版混淆类名，不新增私有数据访问，不修改微信 APK。

## 离线测试

`python tools/compat_check.py cn-phase1 <国内 APK ZIP/目录/base.apk>`

实际样本通过 JDK 检查：准确识别、版本号误匹配拒绝、全部 UI/业务门禁关闭、旧版路由不变、未知指纹拒绝、额外 DEX split 拒绝、旧映射不被误用。旧版两套真实 APK 此轮未提供，因此未重新运行依赖旧样本的完整测试。无 Android SDK 37/真机，Android 编译与实际运行待验证。

## 真机验收

1. 使用原正式签名覆盖安装，不卸载微信或模块，不清数据；确保 Vector 微信作用域仍启用。
2. 打开 ZilinVchat，应显示 3.0.0-phase1、微信 8.0.80 (3220)、已识别国内版 · Phase 1 保护模式。兼容详情应为 CN_8080。
3. `adb logcat -c`，`adb shell am force-stop --user 0 com.tencent.mm`，手动启动微信，浏览会话及我的页面，检查原生操作正常。
4. `adb logcat -d -s ZilinVchat > "$env:USERPROFILE\Desktop\zilinvchat-cn-compat-phase1.log"`（Windows PowerShell）。预期 `COMPAT_BUILD adapter=CN_8080` 和 `COMPAT_HOOK_GATE status=blocked route=CN_3220_PROTECTED reason=cn_phase1_pending`。不应出现增强 Hook 安装记录。
5. 发送日志；本阶段所有微信增强不生效是预期，不是 Bug。不得发布到公开仓库。
