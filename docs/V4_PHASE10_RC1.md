# v4.0.0 Phase 10 RC1 (68)

基线 Phase 3 (67)。开发者确认官网 3220 / Pixel 5 / Android 12 的原功能测试通过，无需新增适配器。

## 变更

- `MainActivity`：只追加隐藏图标说明；LauncherIconSettings 与 Manifest 不变。
- `VoiceForwardMenu`：只处理已识别构建的原有语音 PopupWindow；以收藏项为布局模板，优先加载微信 `icons_filled_share` 等图标，资源加载失败使用本地单色箭头。保留收藏右侧、原有 `VoiceRelayNativeForward.openSelected` 调用。
- `ZilinModule`：移除 180ms postDelayed；在 PopupWindow.show* 原调用前尝试插入，原调用后同步检查，再以一次性首次绘制监听作为补救。如果模板仍未就绪，允许原生菜单正常绘制，不在之后延迟插入。嵌套 show* 只处理外层一次，重复菜单项去重。
- versionName 4.0.0-phase10-rc1 / versionCode 68。统计、服务器和其他功能不改。

## 真机验收

使用同签名覆盖安装，重启微信。分别在 Pixel 5 / 官网 3220 和 Pixel 9 Pro / Play 3202 测试；3183 若可用也需复测。分别长按自己和他人语音、普通文字和图片，检查菜单无重复项、无延迟出现、图标大小颜色和基线与相邻原生菜单协调，实际转发成功。深色模式、连续开关菜单、取消转发。关闭语音转发功能后重启微信验证原生菜单不受影响。关于页隐藏图标新文案可见，原开关逻辑不变。统计授权和 UUID 不变；开启时允许新版本活跃上报。

日志 `VOICE_FORWARD_MENU_READY stage=before_show|after_show_sync|pre_draw icon=native:...|local_arrow template=image|compound|fallback`。`VOICE_FORWARD_MENU_SKIPPED reason=template_not_ready` 表示安全跳过，需反馈。测试实际视觉效果与转发行为，不能以日志代替。当前环境无 Android SDK；不宣称 APK 编译或真机验收完成。
