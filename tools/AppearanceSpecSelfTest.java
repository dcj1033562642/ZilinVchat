package io.github.zilinhero.zilinvchat;

public final class AppearanceSpecSelfTest {
    private static int checks;
    private static void check(boolean value) { checks++; if (!value) throw new AssertionError("check " + checks); }
    public static void main(String[] args) {
        AppearanceSpec light = AppearanceSpec.navigationDefault(false), dark = AppearanceSpec.navigationDefault(true), read = AppearanceSpec.readAllDefault();
        check(light.fillColor == 0xfff4f5f7 && light.strokeColor == 0x1c000000);
        check(dark.fillColor == 0xff28292d && dark.strokeColor == 0x48ffffff);
        check(light.cornerDp == 38 && dark.cornerDp == 38 && light.strokeDp == 1 && dark.strokeDp == 1);
        check(light.elevationDp == 7 && dark.elevationDp == 7);
        check(read.fillColor == 0xe600a86b && read.cornerDp == 19 && read.strokeDp == 0 && read.elevationDp == 0);
        check(light.withBackgroundOpacity(0).fillColor == 0x00f4f5f7);
        check(light.withBackgroundOpacity(50).fillColor == 0x80f4f5f7);
        check(read.withBackgroundOpacity(50).fillColor == 0x7300a86b);
        check(read.withBackgroundOpacity(100).fillColor == read.fillColor);
        check(light.withBackgroundOpacity(-1).fillColor == 0x00f4f5f7);
        check(light.withBackgroundOpacity(101).fillColor == light.fillColor);
        check(light.withBackgroundOpacity(50).strokeColor == light.strokeColor);
        check(light.fillColor == 0xfff4f5f7);
        AppearanceSpec low = new AppearanceSpec(0,0,-100,-100,-100), high = new AppearanceSpec(0,0,100,100,100);
        check(low.cornerDp == 0 && low.strokeDp == 0 && low.elevationDp == 0);
        check(high.cornerDp == 64 && high.strokeDp == 8 && high.elevationDp == 24);
        System.out.println("PASS " + checks + " appearance parameter checks");
    }
}
