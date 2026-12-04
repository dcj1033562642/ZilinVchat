package io.github.zilinhero.zilinvchat;
public final class AntiRevokeNoticeTextSelfTest {
    private static void expect(String want,String got){if(!want.equals(got))throw new AssertionError(want+" != "+got);}
    public static void main(String[] args){
        expect("对方尝试撤回了一条消息（已阻止）",AntiRevokeNoticeText.resolve(null));
        expect(AntiRevokeNoticeText.DEFAULT,AntiRevokeNoticeText.resolve(" \t\n　"));
        expect("撤回失败 😄",AntiRevokeNoticeText.resolve(" 撤回失败 😄 "));
        expect("＜test＞",AntiRevokeNoticeText.resolve("<test>"));
        expect("A B",AntiRevokeNoticeText.resolve("A\nB"));
        expect("😀".repeat(120),AntiRevokeNoticeText.resolve("😀".repeat(121)));
        expect("字".repeat(120),AntiRevokeNoticeText.resolve("字".repeat(200)));
        expect("A",AntiRevokeNoticeText.resolve("\uD800A"));
        expect("",AntiRevokeNoticeText.normalize(""));
        System.out.println("PASS default, blank, custom, markup, newline, emoji, maximum length, invalid surrogate and empty reset");
    }
}
