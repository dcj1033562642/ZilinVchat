package io.github.zilinhero.zilinvchat;

/** Single shared deadline. Elapsed realtime; no catch-up bursts. Worker-confined. */
final class PriorityChatClock {
    enum Action { NONE, START, STOP, DUE }
    private long interval;
    private long deadline = -1;
    PriorityChatClock(long interval) {
        if (interval <= 0) throw new IllegalArgumentException("interval");
        this.interval = interval;
    }
    boolean setInterval(long now,long value) {
        if(value<=0)throw new IllegalArgumentException("interval");
        if(interval==value)return false;
        interval=value; if(deadline>=0)deadline=now+interval; return true;
    }
    Action update(long now, boolean pending) {
        if (!pending) {
            if (deadline < 0) return Action.NONE;
            deadline = -1; return Action.STOP;
        }
        if (deadline < 0) { deadline = now + interval; return Action.START; }
        if (now >= deadline) { deadline = now + interval; return Action.DUE; }
        return Action.NONE;
    }
    long deadline() { return deadline; }
    long remaining(long now) { return deadline < 0 ? Long.MAX_VALUE : Math.max(0, deadline - now); }
}
