package io.github.zilinhero.zilinvchat;

import java.time.LocalDate;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;

/** Immutable scope. Date ranges use local calendar days, including DST transitions. */
final class ChatExportFilter {
    final int mode;
    final boolean textOnly;
    final ZoneId zone;
    final LocalDate start,end;
    private ChatExportFilter(int mode, boolean textOnly, ZoneId zone, LocalDate start, LocalDate end) {
        this.mode=mode; this.textOnly=textOnly; this.zone=zone; this.start=start; this.end=end;
    }
    static ChatExportFilter of(int mode, LocalDate today, LocalDate customStart, LocalDate customEnd, ZoneId zone, boolean textOnly) {
        LocalDate a=null,b=today;
        switch (mode) {
            case 0: b=null; break;
            case 1: a=today.minusDays(6); break;
            case 2: a=today.minusDays(29); break;
            case 3: a=today.minusDays(89); break;
            case 4: a=today.plusDays(1).minusYears(1); break;
            case 5: a=customStart; b=customEnd; break;
            default: throw new IllegalArgumentException("Mode");
        }
        if (mode!=0 && (a==null || b==null || a.isAfter(b) || b.isAfter(today))) throw new IllegalArgumentException("Invalid dates");
        return new ChatExportFilter(mode,textOnly,zone,a,b);
    }
    String where() {
        return "talker=?"+(start==null?"":" AND createTime>=? AND createTime<?")+(textOnly?" AND type=1":"");
    }
    Object[] args(String talker, long... cutoff) {
        List<Object> result=new ArrayList<>(); result.add(talker);
        if(start!=null) {
            result.add(Long.toString(start.atStartOfDay(zone).toInstant().toEpochMilli()));
            result.add(Long.toString(end.plusDays(1).atStartOfDay(zone).toInstant().toEpochMilli()));
        }
        for(long c:cutoff) result.add(Long.toString(c));
        return result.toArray();
    }
    String fileStart(String actual) { return start==null?actual:start.format(DateTimeFormatter.BASIC_ISO_DATE); }
    String fileEnd(String actual) { return end==null?actual:end.format(DateTimeFormatter.BASIC_ISO_DATE); }
}
