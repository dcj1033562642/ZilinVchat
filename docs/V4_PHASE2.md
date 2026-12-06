# v4.0.0 Phase 2 — 本机统计授权

基线：v3.1.1 Final (65)。候选：4.0.0-phase2 (66)。服务器阶段已验收；本候选不连接服务器。

## 设计

- 关于 → 隐私与统计 → 参与使用统计，一条设置、一次点击，无确认弹窗或额外状态项。
- 模块私有 SharedPreferences `usage_stats`：`enabled`（默认 false）、`install_id`（未授权时无值）。两键同一次同步提交；写失败时当前进程按关闭处理，并尝试回滚；若存储损坏或写入失败，重启后的磁盘状态仍需设备侧验证。
- `UsageStatsState`：无副作用读取，只有主动开启才生成 UUID v4；关闭不删除标识。
- `UsageStatsSettings`：本机唯一授权读取入口；不镜像至 ModuleApp/LSPosed 远程配置；仅记录布尔状态及 ID 是否存在。
- Android 用户空间独立；不改变 Manifest、IPC、微信 Hook、兼容路由、现有配置键。
- Phase 3 才实现网络与微信前台事件；上线前仍需验证关闭时无请求、已发送请求的边界及服务端数据保留策略。

## Java 自测（JDK 17 或更高）

在工程根目录运行（PowerShell）：

```powershell
$d = 'app/src/main/java/io/github/zilinhero/zilinvchat'
$out = Join-Path $env:TEMP 'zilinvchat-phase2-test'
New-Item -ItemType Directory -Force $out | Out-Null
javac --release 17 -d $out "$d/UsageStatsState.java" tools/UsageStatsStateSelfTest.java
if ($LASTEXITCODE -eq 0) { java -cp $out io.github.zilinhero.zilinvchat.UsageStatsStateSelfTest }
```

## 真机验收

使用原签名覆盖安装（不要卸载或清除正式数据），确认原配置保留。打开关于页：默认关闭，首次开启、关闭、再次开启，重启模块设置、重启手机，检查状态持久化。深浅色检查小字排版。微信既有功能抽测。独立测试空间可以测试清除数据后恢复默认及 UUID 变化；不要对正式使用空间执行清除。服务器正式数据库应仍为 0/0（前提是无其他主动测试请求）。

通过 root 读取目标空间的私有 `shared_prefs/usage_stats.xml` 可在本机比较 UUID；不要公开原始 UUID。未开启时文件可能不存在。日志只输出 `USAGE_STATS_CONSENT enabled=... id_present=...`。若未开启无日志属于正常。

本地仅完成纯 Java 状态自测和源码差异检查；无 Android SDK，尚未完成 APK 构建及真机测试。
