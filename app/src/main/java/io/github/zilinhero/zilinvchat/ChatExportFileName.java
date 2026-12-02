package io.github.zilinhero.zilinvchat;

/** Conservative local file name; MediaStore handles collision allocation. */
final class ChatExportFileName {
    private ChatExportFileName() {}
    static String build(String name, String start, String end) {
        StringBuilder b=new StringBuilder();
        if (name!=null) name.codePoints().limit(48).forEach(cp -> {
            if (Character.isISOControl(cp) || "\\/:*?\"<>|".indexOf(cp)>=0) b.append('_');
            else b.appendCodePoint(cp);
        });
        String safe=b.toString().replaceAll("^[. ]+|[. ]+$", "");
        if (safe.isEmpty()) safe="聊天记录";
        return safe+"_"+start+"-"+end+".txt";
    }
}
