package io.github.zilinhero.zilinvchat;

/** Exact-build playback targets. Never infer a mapping for an unrecognized build. */
final class PlaybackCompatibility {
    final String message, voiceRate, videoCallback, videoGallery, videoAdapter, videoPage, videoPlayer, videoInit;
    private PlaybackCompatibility(String message, String voiceRate, String videoCallback,
            String videoGallery, String videoAdapter, String videoPage, String videoPlayer, String videoInit) {
        this.message = "com.tencent.mm.storage." + message;
        this.voiceRate = voiceRate;
        String prefix = "com.tencent.mm.ui.chatting.gallery.";
        this.videoCallback = prefix + videoCallback;
        this.videoGallery = prefix + videoGallery;
        this.videoAdapter = prefix + videoAdapter;
        this.videoPage = prefix + videoPage;
        this.videoPlayer = videoPlayer;
        this.videoInit = videoInit;
    }
    static PlaybackCompatibility forAdapter(WeChatCompatibility.Adapter adapter) {
        if (adapter == WeChatCompatibility.Adapter.PLAY_8079)
            return new PlaybackCompatibility("e9", "o", "ua", "db", "q1", "nb", "vt4.d", "ga");
        if (adapter == WeChatCompatibility.Adapter.PLAY_8080)
            return new PlaybackCompatibility("f9", "h", "yg", "hh", "u1", "rh", "du4.m", "za");
        if (adapter == WeChatCompatibility.Adapter.CN_8080)
            return new PlaybackCompatibility("f9", "h", "yg", "hh", "u1", "rh", "ys4.m", "xa");
        return null;
    }
}
