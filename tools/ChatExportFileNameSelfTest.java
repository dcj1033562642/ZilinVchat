package io.github.zilinhero.zilinvchat;
public final class ChatExportFileNameSelfTest {
    static void eq(String expected,String actual) { if (!expected.equals(actual)) throw new AssertionError(actual); }
    public static void main(String[] args) {
        eq("张三_20260101-20261202.txt",ChatExportFileName.build("张三","20260101","20261202"));
        eq("a_b_c_d_e_f_g_h_i_j_k_20260101-20261202.txt",ChatExportFileName.build("a/b\\c:d*e?f\"g<h>i|j\nk","20260101","20261202"));
        eq("聊天记录_20260101-20261202.txt",ChatExportFileName.build("... ","20260101","20261202"));
        String longName=ChatExportFileName.build("😀".repeat(100),"20260101","20261202");
        if (!longName.startsWith("😀".repeat(48)+"_")) throw new AssertionError("code point limit");
        System.out.println("ChatExportFileNameSelfTest PASS");
    }
}
