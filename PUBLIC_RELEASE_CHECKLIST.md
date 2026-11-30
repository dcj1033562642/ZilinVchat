# ZilinVchat v1.0.0 — GitHub Release 检查清单

仓库：`zilinhero/ZilinVchat`  
应用 ID：`io.github.zilinhero.zilinvchat`  
Release Tag：`v1.0.0`

- [ ] 在 Android Studio 完整编译 Release APK；核对 `applicationId`、`versionName`、`versionCode` 和 Xposed 入口。
- [ ] 用正式包名与正式签名安装并完成 [十项功能回归](docs/TESTING.md)。
- [ ] 确认 Vector/LSPosed 能加载模块，设置可以跨进程同步，微信冷启动后生效。
- [ ] 用长期保留的正式签名密钥签署 APK，并安全备份密钥文件和口令。
- [ ] 审查依赖及第三方代码许可证，选定并添加 `LICENSE` 文件。
- [ ] 检查仓库未包含签名文件、凭据、私人日志、聊天数据库、WXID 或语音文件。
- [ ] 在 Release 页面标明已验证的微信版本与设备环境，并附 APK 的 SHA-256 校验和。
- [ ] 清晰说明 Root/框架要求和可能的兼容性及数据风险。

这是一份供发布者逐项核对的清单。**源码可供构建**不等同于已经完成正式签名 APK 的发布流程。
