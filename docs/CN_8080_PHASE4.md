# CN 3220 Phase 4

- Phase 3 真机确认四项入口隐藏、悬浮导航和 WXID 复制。
- 本阶段只在精确指纹匹配的主进程内试验媒体功能。
- 图片功能沿用共用相册 Intent 和 UI 逻辑；需真机验证原图选中、手动取消、超过九张图片及实际发送。
- 语音：x0#H(f9,boolean):void、d1#h(float):boolean；继承的 field_isSend/getMsgId 均存在。
- 视频：yg#a(float):void、hh（继承 e.d:u1）、u1#u():rh、rh.p:e4；回调引用 ys4.m#setVideoSpeedRatio(float) 和 getVideoSpeedRatio；ImageGalleryUI#xa(int,f9,boolean) 引用 setSpeedRatio。保留旧逻辑的冷启动等待、实际播放速率确认和手动选择优先。
- 扫描为静态候选验证，不代表运行行为已通过。
- 未完整 Android 编译、未进行旧版 APK 真机回归。
- `python tools/compat_check.py cn-phase4 <base.apk>` 执行离线门禁检查。
