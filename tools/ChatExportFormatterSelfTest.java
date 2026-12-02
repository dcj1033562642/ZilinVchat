package io.github.zilinhero.zilinvchat;

/** Run on a plain JDK; all data are synthetic. */
public final class ChatExportFormatterSelfTest {
    private static void eq(Object want,Object actual) {
        if(!java.util.Objects.equals(want,actual)) throw new AssertionError("Expected: "+want+"; got: "+actual);
    }
    private static void format(long type,String input,String want) { eq(want,ChatExportFormatter.format(type,input).text); }
    public static void main(String[] args) {
        eq(49,ChatExportFormatter.baseType(419430449));
        eq(10002,ChatExportFormatter.baseType(285222674));
        ChatExportFormatter.Sender s=ChatExportFormatter.splitSender(true,0,1,"wxid_demo:\n你好/微笑😂\n下一行");
        eq("wxid_demo",s.id); eq("你好/微笑😂\n下一行",s.body);
        eq(null,ChatExportFormatter.splitSender(false,0,1,"wxid_demo:\nhello").id);
        eq(null,ChatExportFormatter.splitSender(true,1,1,"wxid_demo:\nhello").id);
        eq(null,ChatExportFormatter.splitSender(true,0,10000,"wxid_demo:\nhello").id);
        format(1,"你好/微笑😂\r\n下一行","你好/微笑😂\n下一行");
        format(3,"<img secret='test'/>","「图片」");
        format(34,"<msg><voicemsg voicelength='25000'/></msg>","「语音：25秒」");
        format(34,"wxid_demo:1200:0","「语音：2秒」");
        format(34,"invalid","「语音」");
        format(43,"<videomsg playlength='15'/>","「视频：15秒」");
        format(47,"<emoji />","「表情包」");
        format(48,"<location label='示例 &amp; 测试'/>","「位置：示例 & 测试」");
        format(49,"<appmsg><title><![CDATA[文件 & 文本.txt]]></title><type>6</type></appmsg>","「文件：文件 & 文本.txt」");
        format(419430449,"<appmsg><type>5</type><title>测试</title><url>https://example.org</url></appmsg>","「链接：测试」\nhttps://example.org");
        format(822083633,"<appmsg><type>57</type><title>答复</title></appmsg>","「引用回复：答复」");
        format(10000,"测试系统提示","「系统消息：测试系统提示」");
        format(285222674,"<sysmsg><replacemsg>撤回</replacemsg></sysmsg>","「系统消息：撤回」");
        format(49,"<!DOCTYPE msg [<!ENTITY xxe SYSTEM 'file:///test'>]><appmsg><title>&xxe;</title><type>6</type></appmsg>","「文件：&xxe;」");
        format(999,"secret data","「未知消息：999」");
        eq(true,ChatExportFormatter.format(999,"secret data").unknown);
        eq(false,ChatExportFormatter.format(34,"invalid").metadata);
        System.out.println("ChatExportFormatterSelfTest PASS (synthetic data)");
    }
}
