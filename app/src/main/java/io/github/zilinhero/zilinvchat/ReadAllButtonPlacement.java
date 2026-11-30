package io.github.zilinhero.zilinvchat;

/** Fit a button in the current visible decor without altering the user-saved dp coordinates. */
final class ReadAllButtonPlacement {
    private ReadAllButtonPlacement() {}

    /** In Android END/BOTTOM gravity, the margin determines distance from that edge. */
    static int clampMarginPx(int requestedPx, int viewportPx, int buttonPx, int scalePercent) {
        int requested = Math.max(0, requestedPx);
        if (viewportPx <= 0 || buttonPx <= 0) return requested;
        float scale = ReadAllSettings.clamp(scalePercent,
                ReadAllSettings.MIN_SCALE_PERCENT, ReadAllSettings.MAX_SCALE_PERCENT) / 100f;
        // A scale>1 expands equally from the view centre; protect both edges.
        int outward = Math.max(0, (int) Math.ceil(buttonPx * (scale - 1f) / 2f));
        int minimum = outward;
        int maximum = Math.max(minimum, viewportPx - buttonPx - outward);
        return Math.max(minimum, Math.min(maximum, requested));
    }
}
