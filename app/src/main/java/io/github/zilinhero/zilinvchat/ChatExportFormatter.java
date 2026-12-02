package io.github.zilinhero.zilinvchat;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Pure local text formatting. No IO, network, logging, or XML entity expansion. */
final class ChatExportFormatter {
    private static final Pattern GROUP_PREFIX = Pattern.compile("^([A-Za-z0-9_@.\\-]{1,128}):\\r?\\n");
    private static final Pattern VOICE_LEGACY = Pattern.compile("^[A-Za-z0-9_@.\\-]{1,128}:(\\d{1,8}):[0-9]+(?::.*)?$", Pattern.DOTALL);
    private static final Pattern ENTITY = Pattern.compile("&(amp|lt|gt|quot|apos|#[0-9]{1,7}|#x[0-9a-fA-F]{1,6});");
    private ChatExportFormatter() {}
    static int baseType(long type) { return (int) (type & 0xffffL); }
    static final class Sender {
        final String id, body;
        Sender(String id, String body) { this.id = id; this.body = body; }
    }
    static final class Formatted {
        final String text;
        final boolean metadata, unknown;
        Formatted(String text, boolean metadata, boolean unknown) { this.text=text; this.metadata=metadata; this.unknown=unknown; }
    }
    static Sender splitSender(boolean group, int direction, int base, String content) {
        String body = content == null ? "" : content;
        if (group && direction == 0 && base != 10000 && base != 10002) {
            Matcher m = GROUP_PREFIX.matcher(body);
            if (m.find()) return new Sender(m.group(1), body.substring(m.end()));
        }
        return new Sender(null, body);
    }
    static String singleLine(String value, int limit) {
        if (value == null) return "";
        String v = value.replace('\r',' ').replace('\n',' ').replace('\u0000',' ').trim();
        if (v.length() > limit) {
            int end = limit;
            if (Character.isHighSurrogate(v.charAt(end-1))) end--;
            v = v.substring(0,end) + "…";
        }
        return v;
    }
    private static String decode(String value) {
        if (value == null) return "";
        if (value.startsWith("<![CDATA[") && value.endsWith("]]>")) return value.substring(9,value.length()-3);
        Matcher m = ENTITY.matcher(value);
        StringBuffer b = new StringBuffer();
        while(m.find()) {
            String key=m.group(1), replacement;
            switch(key) {
                case "amp": replacement="&"; break;
                case "lt": replacement="<"; break;
                case "gt": replacement=">"; break;
                case "quot": replacement="\""; break;
                case "apos": replacement="'"; break;
                default:
                    try {
                        int code=key.startsWith("#x")?Integer.parseInt(key.substring(2),16):Integer.parseInt(key.substring(1));
                        replacement=Character.isValidCodePoint(code) && !(code>=0xd800 && code<=0xdfff) && code!=0?new String(Character.toChars(code)):m.group();
                    } catch(RuntimeException e) { replacement=m.group(); }
            }
            m.appendReplacement(b,Matcher.quoteReplacement(replacement));
        }
        return m.appendTail(b).toString();
    }
    // Deliberately extracts only bounded leaf values. Never interprets DTDs, URLs or external entities.
    private static String tag(String xml, String key) {
        Matcher m=Pattern.compile("<"+key+"(?:\\s[^<>]{0,512})?\\s*>(.*?)</"+key+"\\s*>",Pattern.DOTALL|Pattern.CASE_INSENSITIVE).matcher(xml);
        if (!m.find()) return "";
        String raw=m.group(1).trim();
        if (!raw.startsWith("<![CDATA[") && raw.indexOf('<')>=0) return "";
        return singleLine(decode(raw),512);
    }
    private static String attr(String xml, String element, String key) {
        Matcher node=Pattern.compile("<"+element+"\\b[^<>]{0,8192}>",Pattern.CASE_INSENSITIVE).matcher(xml);
        if (!node.find()) return "";
        Matcher m=Pattern.compile("(?:^|\\s)"+key+"\\s*=\\s*([\"'])(.*?)\\1",Pattern.CASE_INSENSITIVE|Pattern.DOTALL).matcher(node.group());
        return m.find()?singleLine(decode(m.group(2)),512):"";
    }
    private static String first(String... vals) { for(String v:vals) if(v!=null&&!v.isEmpty())return v; return ""; }
    private static Formatted marker(String label, String detail) {
        return new Formatted("「"+label+(detail.isEmpty()?"":"："+detail)+"」",!detail.isEmpty(),false);
    }
    private static String duration(String raw, boolean millis) {
        try {
            long v=Long.parseLong(raw);
            if(v<=0||v>(millis?86400000:86400))return "";
            return (millis?Math.max(1,(v+999)/1000):v)+"秒";
        } catch(RuntimeException ignored) { return ""; }
    }
    static Formatted format(long type, String content) {
        String body=content==null?"":content.replace("\r\n","\n").replace('\r','\n');
        int base=baseType(type);
        // XML data is untrusted. On malformed or unsupported metadata, use a safe placeholder.
        switch(base) {
            case 1: return new Formatted(body,false,false);
            case 3: return marker("图片","");
            case 34: {
                String length=attr(body,"voicemsg","voicelength");
                if(length.isEmpty()) {
                    Matcher legacy=VOICE_LEGACY.matcher(body);
                    if(legacy.matches())length=legacy.group(1);
                }
                return marker("语音",duration(length,true));
            }
            case 42: return marker("名片",attr(body,"msg","nickname"));
            case 43: case 62: return marker("视频",duration(attr(body,"videomsg","playlength"),false));
            case 47: return marker("表情包","");
            case 48: return marker("位置",first(attr(body,"location","poiname"),attr(body,"location","label")));
            case 49: return appMessage(type,body);
            case 50: {
                // Some versions store a rendered call duration as plain text, others use XML.
                String text=first(tag(body,"wording"),tag(body,"msg"));
                if(text.isEmpty() && body.length()<=160 && body.indexOf('<')<0) text=singleLine(body,160);
                // Opaque numeric/internal payloads are not displayed as meaningful metadata.
                if(text.matches("[0-9:;,_ .-]*"))text="";
                return marker("通话",text);
            }
            case 10000: case 10002: {
                String detail=first(tag(body,"replacemsg"),tag(body,"content"));
                if(detail.isEmpty() && body.indexOf('<')<0)detail=singleLine(body,512);
                return marker("系统消息",detail);
            }
            default: return new Formatted("「未知消息："+type+"」",false,true);
        }
    }
    private static Formatted appMessage(long type,String body) {
        // Prefer explicit local appmsg type. Encoded high bits alone are not sufficient evidence.
        String title=tag(body,"title"), subtype=tag(body,"type");
        switch(subtype) {
            case "5": {
                String url=tag(body,"url");
                Formatted f=marker("链接",title);
                if(url.startsWith("https://")||url.startsWith("http://")) return new Formatted(f.text+"\n"+url,true,false);
                return f;
            }
            case "6": return marker("文件",title);
            case "19": return marker("聊天记录",title);
            case "33": case "36": return marker("小程序",first(title,tag(body,"sourcedisplayname")));
            case "57": return marker("引用回复",title);
            case "2000": return marker("转账",tag(body,"feedesc"));
            case "2001": return marker("红包",first(tag(body,"sendertitle"),tag(body,"receivertitle"),title));
            default: return marker("应用消息",title);
        }
    }
}
