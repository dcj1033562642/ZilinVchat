package io.github.zilinhero.zilinvchat;
final class ReadAllVisibilityRulesSelfTest {
    private static int count;
    private static void check(boolean v){if(!v)throw new AssertionError("case "+count);count++;}
    public static void main(String[] args){
        check(ReadAllVisibilityRules.coversConversationPage(0,0,960,2100,0,100,960,2000));
        check(!ReadAllVisibilityRules.coversConversationPage(0,0,960,2100,960,100,1920,2000));
        check(!ReadAllVisibilityRules.coversConversationPage(0,0,960,2100,-960,100,0,2000));
        check(!ReadAllVisibilityRules.coversConversationPage(0,0,960,2100,0,2100,960,4000));
        check(ReadAllVisibilityRules.coversConversationPage(200,100,1160,2200,200,200,1160,2100));
        check(!ReadAllVisibilityRules.coversConversationPage(0,0,0,2100,0,100,960,2000));
        for(int x=-960;x<=960;x++)check(ReadAllVisibilityRules.coversConversationPage(0,0,960,2100,x,100,x+960,2000)==(Math.abs(x)<480));
        System.out.println("PASS read-all visibility geometry assertions="+count);
    }
}
