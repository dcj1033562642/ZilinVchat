package io.github.zilinhero.zilinvchat;
public final class PriorityChatClockSelfTest {
    static void expect(PriorityChatClock.Action actual, PriorityChatClock.Action expected) {
        if(actual!=expected) throw new AssertionError(actual+" != "+expected);
    }
    public static void main(String[] args) {
        var c=new PriorityChatClock(20000); var n=PriorityChatClock.Action.NONE;
        expect(c.update(0,false),n);
        expect(c.update(100,true),PriorityChatClock.Action.START);
        expect(c.update(10000,true),n);
        expect(c.update(20099,true),n);
        expect(c.update(20100,true),PriorityChatClock.Action.DUE);
        expect(c.update(20100,true),n);
        expect(c.update(25000,true),n);
        expect(c.update(30000,false),PriorityChatClock.Action.STOP);
        expect(c.update(40000,false),n);
        expect(c.update(50000,true),PriorityChatClock.Action.START);
        expect(c.update(200000,true),PriorityChatClock.Action.DUE);
        expect(c.update(200001,true),n);
        expect(c.update(220000,false),PriorityChatClock.Action.STOP);
        expect(c.update(220001,true),PriorityChatClock.Action.START);
        if(c.remaining(220001)!=20000) throw new AssertionError();
        if (!c.setInterval(230001,60000)) throw new AssertionError();
        if (c.remaining(230001)!=60000) throw new AssertionError();
        if (c.setInterval(240001,60000)) throw new AssertionError();
        if (c.remaining(240001)!=50000) throw new AssertionError();
        expect(c.update(290001,true),PriorityChatClock.Action.DUE);
        System.out.println("PriorityChatClockSelfTest OK");
    }
}
