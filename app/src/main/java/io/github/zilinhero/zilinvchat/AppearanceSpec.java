package io.github.zilinhero.zilinvchat;

/** Immutable, density-independent appearance parameters. No Android or WeChat dependencies. */
final class AppearanceSpec {
    final int fillColor, strokeColor, cornerDp, strokeDp, elevationDp;

    AppearanceSpec(int fillColor, int strokeColor, int cornerDp, int strokeDp, int elevationDp) {
        this.fillColor = fillColor;
        this.strokeColor = strokeColor;
        this.cornerDp = clamp(cornerDp, 0, 64);
        this.strokeDp = clamp(strokeDp, 0, 8);
        this.elevationDp = clamp(elevationDp, 0, 24);
    }

    static AppearanceSpec navigationDefault(boolean night) {
        return new AppearanceSpec(night ? 0xff28292d : 0xfff4f5f7,
                night ? 0x48ffffff : 0x1c000000, 38, 1, 7);
    }

    static AppearanceSpec readAllDefault() {
        return new AppearanceSpec(0xe600a86b, 0, 19, 0, 0);
    }

    /** Multiplies only background alpha; leaves view (icons/text) and border opacity unchanged. */
    AppearanceSpec withBackgroundOpacity(int percent) {
        int alpha = ((fillColor >>> 24) * clamp(percent, 0, 100) + 50) / 100;
        return new AppearanceSpec((fillColor & 0x00ffffff) | (alpha << 24),
                strokeColor, cornerDp, strokeDp, elevationDp);
    }

    private static int clamp(int value, int low, int high) {
        return Math.max(low, Math.min(high, value));
    }
}
