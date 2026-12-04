# Phase 5e — live background blur

Based on the accepted Phase 5d source (versionCode 57). Test build versionCode 58.

- Presets 0–4 and their saved values retain their meaning; preset 5 adds actual backdrop blur. Defaults: blur 18 dp, glass tint opacity 22%, radius 38 dp, rim 1 dp, elevation 5 dp. The label toggle is independent. 0 dp disables the blur without changing the glass tint.
- Android 17 QPR2's public `RenderNode.setBackdropRenderEffect` is discovered at runtime, avoiding a dependency on SDK 37.2. If unavailable or whole-view opacity is below 100%, Android 12+ uses a separate downsampled `RenderNode` with `RenderEffect.createBlurEffect`.
- Local recording includes ancestor backgrounds and earlier sibling branches in Z/drawing order, not the target nav bar, so its own icon/label/badge is not blurred. Only the padded local render region is used. Scroll/layout events and external redraws trigger refresh, with a 40 ms minimum interval for local recordings. Separate SurfaceView/TextureView content is not directly sampled. No bitmap export, screen recording permission, networking, or additional framework dependency.
- If hardware rendering, supported API, source discovery, or rendering fails, retain the glass material. Android 10/11 use material-only fallback. Native backdrop availability does not prove the GPU output looks correct. Verify with real screenshots and scrolling.
- Logs: `NAV_BLUR status=native_backdrop`, `local_gpu`, `fallback_*`, or `off`; `NAV_BLUR_FRAME count=... sources=... recordMs=...` is emitted for local captures (first and every twentieth successful recording). The timing measures CPU display-list recording, not GPU frame cost.
- Verify on each supported WeChat build, in light/dark modes and after switching tabs, with whole-view opacity 100%, tint 15–25%, radius 38 dp, blur 18 dp. Compare blur 0 and 18 dp with text underneath the nav. Validate no ghosting, flicker, stale content, scroll lag, or change to original click/badge behavior. Older builds and unsupported software canvases should retain the tint fallback.

Static checks performed: Java syntax parse; pure Java appearance, layout, snapshot and notice-text self-tests. No Android SDK or live device available here, so actual rendering and full APK build remain to be validated.
