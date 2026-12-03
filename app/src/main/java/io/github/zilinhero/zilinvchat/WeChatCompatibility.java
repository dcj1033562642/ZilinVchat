package io.github.zilinhero.zilinvchat;

/** Exact-build registry: resolve once, select an explicit hook route, then apply feature gates. */
final class WeChatCompatibility {
    enum Adapter {
        PLAY_8079("8.0.79", 3183, "75fa71d74eacf7c3712f2ddab2b0fbc1c210075b05ecf61701c36c8c83516512", true),
        PLAY_8080("8.0.80", 3202, "6fd779eb547b69009b346388fb5b1a2044d0c27fbd309871417df7b896beafc8", false),
        CN_8080("8.0.80", 3220, "46cfaa10c0fb76c3469aa519ecc33d97be72a438633e3c4f2e2c3bb30fd77590", false),
        UNKNOWN("unknown", -1, "", false);
        final String versionName, fingerprint;
        final long versionCode;
        final boolean legacyHooksAllowed;
        Adapter(String versionName, long versionCode, String fingerprint, boolean legacyHooksAllowed) {
            this.versionName=versionName; this.versionCode=versionCode;
            this.fingerprint=fingerprint; this.legacyHooksAllowed=legacyHooksAllowed;
        }
    }
    enum Route { LEGACY_3183, VERSIONED, CN_3220_VERSIONED, BLOCKED }
    static Route routeFor(Adapter adapter) {
        if (adapter == Adapter.PLAY_8079) return Route.LEGACY_3183;
        if (adapter == Adapter.PLAY_8080) return Route.VERSIONED;
        if (adapter == Adapter.CN_8080) return Route.CN_3220_VERSIONED;
        return Route.BLOCKED;
    }
    static Adapter resolve(String fingerprint, String versionName, long versionCode) {
        Adapter adapter = resolve(fingerprint);
        return adapter != Adapter.UNKNOWN && adapter.versionCode == versionCode
                && adapter.versionName.equals(versionName) ? adapter : Adapter.UNKNOWN;
    }
    enum Feature { HIDE_ME, FLOATING_NAV, WXID_PROFILE, ORIGINAL_IMAGE, CHAT_LIST, GALLERY_LIMIT, VOICE_SPEED, VIDEO_SPEED }
    static boolean allowsVersionedUi(Adapter adapter, Feature feature) {
        if (feature == null) return false;
        if (routeFor(adapter) == Route.CN_3220_VERSIONED)
            return feature == Feature.HIDE_ME || feature == Feature.FLOATING_NAV || feature == Feature.WXID_PROFILE
                    || feature == Feature.ORIGINAL_IMAGE || feature == Feature.GALLERY_LIMIT
                    || feature == Feature.VOICE_SPEED || feature == Feature.VIDEO_SPEED || feature == Feature.CHAT_LIST;
        if (routeFor(adapter) != Route.VERSIONED) return false;
        switch (feature) {
            case HIDE_ME:
            case FLOATING_NAV:
            case WXID_PROFILE:
            case ORIGINAL_IMAGE:
            case CHAT_LIST:
            case GALLERY_LIMIT:
            case VOICE_SPEED:
            case VIDEO_SPEED:
                return true;
            default:
                return false;
        }
    }
    enum BusinessFeature { READ_ALL, BLOCK_TYPING, VOICE_FORWARD, VOICE_DURATION, ANTI_REVOKE, CHAT_EXPORT, PRIORITY_CHAT }
    static boolean allowsVersionedBusiness(Adapter adapter, BusinessFeature feature) {
        if (routeFor(adapter) == Route.CN_3220_VERSIONED)
            return feature == BusinessFeature.READ_ALL || feature == BusinessFeature.BLOCK_TYPING
                    || feature == BusinessFeature.VOICE_FORWARD || feature == BusinessFeature.VOICE_DURATION || feature == BusinessFeature.ANTI_REVOKE || feature == BusinessFeature.CHAT_EXPORT || feature == BusinessFeature.PRIORITY_CHAT;
        return routeFor(adapter) == Route.VERSIONED && (feature == BusinessFeature.READ_ALL || feature == BusinessFeature.BLOCK_TYPING || feature == BusinessFeature.VOICE_FORWARD || feature == BusinessFeature.VOICE_DURATION || feature == BusinessFeature.ANTI_REVOKE || feature == BusinessFeature.CHAT_EXPORT || feature == BusinessFeature.PRIORITY_CHAT);
    }
    static Adapter resolve(String fingerprint) {
        if (fingerprint != null && !fingerprint.isEmpty()) for (Adapter a : Adapter.values())
            if (a != Adapter.UNKNOWN && a.fingerprint.equals(fingerprint)) return a;
        return Adapter.UNKNOWN;
    }
    private WeChatCompatibility() {}
}
