# v2.0.0 Phase 3 — WXID / 默认原图候选适配

基于已通过真机验收的 Phase 2，versionCode 14。3202 仅主进程新增 WXID 和默认原图，保留原两项功能。3183 旧路径保持不变，未知构建继续拦截。

真实 base APK 静态检查：ContactInfoUI 在 3183 classes10.dex / 3202 classes11.dex；AlbumPreviewUI 和 ImagePreviewUI 在 3183 classes11.dex / 3202 classes10.dex。新版对应 DEX 中仍存在 Contact_User 和 send_raw_img 字符串，不能据此证明参数语义完全一致。启动时验证 Activity 类型并按设置独立放行。原图仅安装原有 gallery start hook 的 original=true / limit=false 路径，不开启九图限制。复用既有 UI 回调，不新增数据库或发送接口调用。WXID 仅从当前资料页 Intent 读取，不记录标识值。

验收：启用 WXID 和默认原图，重启微信；打开自己的测试联系人资料，查看并复制 WXID，核对已知值；打开聊天相册，确认原图默认勾选，手动取消后同一页面不自动重新勾选，重新打开相册恢复默认；无需发送任何图片。再关闭两开关重启，检查原生行为恢复。回归 Phase 2 功能。日志查看 COMPAT_FEATURE、COMPAT_UI_HOOK、WXID_PROFILE_READY、WXID_BUTTON_ADDED、ORIGINAL_INTENT_PATCHED、ORIGINAL_GALLERY_OPEN、ORIGINAL_UI_CHECKED/ALREADY_CHECKED。日志不应包含 WXID 值。

未适配聊天列表资源 ID、九图限制及其他业务功能。未完成 Android 编译和真机验证。