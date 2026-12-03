# v2.0.0 Phase 2 — UI 候选分项放行

基于 Phase 1 CompileFix，versionCode 13。保持旧版 3183 路径及所有设置键不变，未知构建仍全部拦截。3202 仅主进程尝试开放我的页面入口隐藏和悬浮底部导航，所有旧版业务 Hook 仍拦截。

两个真实 base APK 的 DEX class_def 中均存在 LauncherUI、ProfileDispatchTouchEventLayout、LauncherUIBottomTabView；3183 分别位于 classes10/12/10.dex，3202 分别位于 classes12/9/9.dex（按上述类名顺序）。这只能证明定义存在，不代表运行时结构相同。运行时检查类继承关系，复用原 UI 实现和原有保护条件。仅在用户开关启用时安装生命周期 Hook。两个 UI 回调独立捕获异常。

测试：启用两个候选功能，重启微信，检查我的页面四项隐藏、发现页不受影响、底部四个 Tab 可点击、大小和透明度符合配置、无闪退；再关闭两功能重启确认恢复。查看 COMPAT_FEATURE / COMPAT_UI_HOOK / MENU_PREDRAW_GUARD / NAV_STYLE_APPLIED / NAV_VISUAL_APPLIED。若未触发实际 UI 日志，不能视为成功。

本阶段不是全功能迁移，未使用 DexKit，未适配其他功能。Android 完整构建和真机验证待执行。
