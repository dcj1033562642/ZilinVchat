# v3.1.1-rc1: foreground return repair

Baseline: v3.1.0 Final (62). Candidate versionCode 63.

Reported on Android 17: cold start both glass controls normal, after returning from other apps the sharp rims and material disappear while controls remain clickable-looking. Exact GPU cause not proven; shared renderer/lifecycle path is the repair target.

- Window focus gain: reset caches and invalidate host/outline, with one 120 ms settling refresh; cancel on focus loss/detach/disposal.
- Visibility return detected on pre-draw; local recording suppressed when window is hidden.
- Native node records only a near-transparent marker; tint and rim drawn outside node. Native backdrop API still selected via reflection; unchanged blur radius.
- Check lost native/local display lists before reuse. Existing fallback retained. No new permissions, storage, capture, or business hook changes.

Device tests: cold start; home and return 5 times, recent-app switching, lock/unlock, switching within WeChat, scroll, zero blur, light/dark, repeated preview open/close, click read-all and verify remaining=0. Check NAV_BLUR_RESTORE and NAV_BLUR native_backdrop. Compare screenshots before/after. Verify legacy/other styles unchanged. Older Android local renderer remains untested on device.
