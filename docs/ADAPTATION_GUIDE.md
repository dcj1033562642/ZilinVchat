# 微信新版本适配指南

每次升级执行同一流程，不直接复制旧版本混淆名称，不将未验证构建加入生产放行。

## 1. 保存样本

关闭 Play 自动更新；在独立测试设备升级。不要卸载日常微信来降级，以免丢失聊天记录。保存当前已验证源码 commit、旧 APK、旧映射及日志；使用 PowerShell 提取新构建（指定正确设备及 Android 用户）：

```powershell
adb shell dumpsys package com.tencent.mm | Select-String "versionName=|versionCode="
$dest = "$env:USERPROFILE\Desktop\WeChat-New-Play"
New-Item -ItemType Directory -Force -Path $dest
adb shell pm path --user 0 com.tencent.mm | ForEach-Object {
    $p = ($_ -replace '^package:', '').Trim()
    if ($p) { adb pull $p $dest; if ($LASTEXITCODE -ne 0) { throw "adb pull failed" } }
}
```

APK 与日志放在项目之外的 ZilinVchat-Lab，不提交 Git。不导出聊天数据库、密钥、私人消息或签名材料供适配。

## 2. 离线识别与回归工具

准备 Python 3.9+ 与 JDK 17+（JAVA_HOME 或 PATH 指向 JDK；无需 Android SDK）。在项目根目录运行：

```powershell
python tools/compat_check.py fingerprint "$env:USERPROFILE\Desktop\WeChat-New-Play"
python tools/compat_check.py test "D:\ZilinVchat-Lab\Play-8.0.79-3183.zip" "D:\ZilinVchat-Lab\Play-8.0.80-3202.zip"
```

路径为示例，替换成实际文件夹或 ZIP。fingerprint 可处理 APK 目录、ZIP 或单 base APK；只有提供所有 split 才能验证 split 保护。未知构建输出 UNKNOWN/BLOCKED 是预期结果。test 验证当前注册的两个真实 APK 和八个纯 Java 自测入口，不代替 Android 编译及真机测试。新增版本后按实际样本扩展自测，不删旧断言。

## 3. 分组差异分析

参照 COMPATIBILITY.md 与历史阶段档案，比对旧、新 DEX 的字符串锚点、类型描述符、参数、返回值、调用关系及实现语义；UI 资源必须解析真实布局，不能只检查 ID 是否存在。旧类存在不代表实际调用（例如 3202 改用 RecyclerView）。必要时以只观察的探针确认运行路径。候选有歧义时保持停用。

## 4. 增量适配

注册明确的新构建指纹与版本信息。为新构建分配独立路由/分项允许列表（不能仅把未知构建设为 VERSIONED 并一键打开全部功能）。维护各 Compatibility 参数类与对应测试。优先 UI、播放、只读/本地业务，再逐步验证消息发送和本地存储操作；保留安全校验、用户开关、主进程隔离与异常处理。若旧逻辑不再适用，提供独立实现。动态扫描必须验证唯一候选、签名和构建；未知构建不执行增强操作。

## 5. 真机验证

每轮使用递增的模块 versionCode、原签名覆盖安装。先清日志并重启微信，测试新功能及既有功能。注意冷启动、深浅色、列表复用、关闭开关、取消操作、账号隔离。业务类功能使用自己控制的测试账号与合成测试消息；不做未授权数据收集或自动发送。收集脱敏日志：

```powershell
adb logcat -c
adb shell am force-stop --user 0 com.tencent.mm
# 手动启动微信并完成测试
adb logcat -d -s ZilinVchat ZilinChatList ZilinChatExport ZilinPriority > "$env:USERPROFILE\Desktop\zilinvchat-compat.log"
```

区分匹配、预检、Hook 安装、实际触发、最终行为；不能仅凭安装成功认定功能通过。另用测试设备完成旧版回归。多个 Android 用户共享应用代码，不能依靠工作/私密空间分别安装同包名不同版本。

## 6. 发布

新、旧版本结果及未测限制写入 README、CHANGELOG、技术档案。完成 PUBLIC_RELEASE_CHECKLIST 后用正式签名生成 APK，校验 SHA-256，提交 Git 源码、GitHub Release 与 Xposed 仓库（tag 的数字部分和实际 module versionCode 一致）。不提交 APK 样本、原始日志或私人数据。暂不实现远程适配配置更新。
