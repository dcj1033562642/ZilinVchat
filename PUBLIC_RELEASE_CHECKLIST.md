# v2.0.0 发布检查清单

当前为正式版源码 v2.0.0（versionCode 26）。Phase 12 CompileFix 已由开发者验收；以下为正式 APK 发布前检查。

- [x] Phase 12 CompileFix Android 编译与真机验收（开发者确认）。
- [ ] 正式版 Android Studio 编译，原签名覆盖安装，设置保留。
- [ ] 关于页显示 QQ 群 186569587，点击后可复制群号。
- [ ] 3202 正式 APK 冒烟确认，确保与已验收 Phase 12 行为一致。
- [ ] 3183 独立设备或安全测试环境回归；若无法完成，公开标明 v2 旧版未复测，不宣称完整验证。
- [ ] 未知指纹保护、设置状态与日志一致；不通过修改真实用户数据库测试。
- [ ] 重要会话提醒部分专项测试按开发者决定略过（未勾选全部已读停止专项）；大型导出压力测试略过，注明限制。
- [ ] 检查模块应用 ID、Xposed 入口、作用域、版本名与版本号、签名一致。
- [ ] 检查正式 APK SHA-256；不上传签名、聊天记录、日志、微信 APK。
- [ ] 正式版 README/CHANGELOG 与实际测试状态一致，按 GitHub Release 实际 versionCode 维护 Xposed 仓库标签。

详见 [TESTING](docs/TESTING.md) 与 [适配指南](docs/ADAPTATION_GUIDE.md)。
