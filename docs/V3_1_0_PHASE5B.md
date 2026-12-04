# v3.1.0-phase5b — navigation appearance correction

Phase 5 screenshots show the top of both the outline and split backgrounds covered by a rectangular native surface. The settings logs confirm that presets 2/3, alpha 100%, and the selected radius/opacity/stroke/gap reached the hook. The exact native drawable responsible has not yet been verified on-device.

- Custom presets only: bounded pre-draw inspection of the verified tab bar's descendants and foreground. Remove competing backgrounds from substantial structural containers and full-width noninteractive plain views. Preserve native padding and touch handlers; keep text/image nodes intact. Ripple drawables with content are replaced by a transparent-content ripple. Legacy preset is unchanged.
- Split geometry: equal cell center positions, symmetrical insets, gap capped at one third of the cell width, radius/stroke constrained to the actual cell dimensions.
- Diagnostics: NAV_LAYER_NODE (class/geometry/drawable type only), NAV_LAYER_CLEAR, NAV_LAYER_REAPPLY, NAV_LAYER_SCAN. No user text, account identifiers or chat content logged. Scans are throttled, node/depth/mutation bounded, detached with the view, and stop on exceptions.
- Test: set overall opacity 100%, choose outline with background opacity 0%, stroke 2dp, radius 28dp and elevation 0; restart. For split use background 85%, stroke 1dp, radius 20dp, gap 6dp. Verify both themes, tab clicks, long presses, unread badges, switching tabs and scrolling. Capture screenshots and logcat. Test legacy/default and disabling floating navigation. If rectangular cover remains, inspect node records before changing custom drawing paths.
- No changes to compatibility gates, anti-revoke, or read-all logic. Android compilation and real-device visual validation remain required.
