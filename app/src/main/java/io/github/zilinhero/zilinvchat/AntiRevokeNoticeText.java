package io.github.zilinhero.zilinvchat;

/** Plain local system-notice text. Empty custom text means the original default. */
final class AntiRevokeNoticeText {
    static final String DEFAULT = "对方尝试撤回了一条消息（已阻止）";
    static final int MAX_CODE_POINTS = 120;
    private AntiRevokeNoticeText() {}

    static String normalize(String raw) {
        if (raw == null || raw.isEmpty()) return "";
        StringBuilder out = new StringBuilder();
        int count = 0;
        for (int offset = 0; offset < raw.length() && count < MAX_CODE_POINTS;) {
            int cp = raw.codePointAt(offset);
            offset += Character.charCount(cp);
            // Host system messages may interpret markup; keep the custom text plain.
            if (cp == '<') cp = '＜';
            if (cp == '>') cp = '＞';
            if (Character.isISOControl(cp) || cp == 0x2028 || cp == 0x2029) cp = ' ';
            if (cp >= 0xD800 && cp <= 0xDFFF) continue;
            if (out.length() == 0 && (Character.isWhitespace(cp) || Character.isSpaceChar(cp))) continue;
            out.appendCodePoint(cp);
            count++;
        }
        while (out.length() > 0) {
            int cp = out.codePointBefore(out.length());
            if (!Character.isWhitespace(cp) && !Character.isSpaceChar(cp)) break;
            out.setLength(out.length() - Character.charCount(cp));
        }
        return out.toString();
    }

    static String resolve(String raw) {
        String custom = normalize(raw);
        return custom.isEmpty() ? DEFAULT : custom;
    }
}
