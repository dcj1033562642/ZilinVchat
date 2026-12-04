# v3.1.0 Phase 5 — navigation appearance

Baseline: Phase 4. Version code 54. Settings > 界面美化 > 底部导航 > 导航栏外观 (enable floating navigation first).

- Existing scale and whole-view alpha preserved; existing installations default to legacy appearance.
- Presets: legacy, custom capsule, outline, segmented four-cell background. Native mode remains available by disabling floating navigation.
- Local live preview, explicit Save/Cancel, reset draft to legacy, separate fill opacity, radius, border width, shadow elevation, hex colors, and segmented spacing. Blank colors follow dark/light mode. Split uses four equal background segments, not replacement buttons; shadow disabled in this preset. Preview scale capped at 100% to fit dialog.
- Saved preferences mirrored through existing framework service. Restart WeChat to apply; no additional hook targets, new permissions, or network operations. Glass material and text/selection customization are not implemented in this phase.
- Logs: NAV_APPEARANCE_PREVIEW, NAV_APPEARANCE_SETTINGS (preset=0/1/2/3, synced=true), APPEARANCE_APPLIED target=navigation (parameters), NAV_MEASURE_VERIFY.
- Verify all four presets, color and opacity, split alignment, original tab clicks/unread badges, restart persistence and reset. Check light/dark on real WeChat. No full Android SDK build or device test in development container.
