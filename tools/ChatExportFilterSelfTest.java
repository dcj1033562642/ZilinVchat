package io.github.zilinhero.zilinvchat;

import java.time.*;
import java.util.Arrays;

public final class ChatExportFilterSelfTest {
    static void eq(Object a,Object b) { if(!java.util.Objects.equals(a,b)) throw new AssertionError(a+" != "+b); }
    static void invalid(Runnable test) { try { test.run(); } catch(IllegalArgumentException e) { return; } throw new AssertionError("expected invalid"); }
    public static void main(String[] args) {
        LocalDate today=LocalDate.of(2026,12,2);
        ZoneId zone=ZoneId.of("Asia/Shanghai");
        ChatExportFilter all=ChatExportFilter.of(0,today,null,null,zone,false);
        eq("talker=?",all.where()); eq("[demo, 123]",Arrays.toString(all.args("demo",123)));
        eq("20260101",all.fileStart("20260101"));
        ChatExportFilter week=ChatExportFilter.of(1,today,null,null,zone,true);
        eq("talker=? AND createTime>=? AND createTime<? AND type=1",week.where());
        eq("20261126",week.fileStart("")); eq("20261202",week.fileEnd(""));
        eq(4,week.args("demo",123).length);
        eq(Long.toString(today.plusDays(1).atStartOfDay(zone).toInstant().toEpochMilli()),week.args("demo")[2]);
        eq(today.minusDays(29),ChatExportFilter.of(2,today,null,null,zone,false).start);
        eq(today.minusDays(89),ChatExportFilter.of(3,today,null,null,zone,false).start);
        eq(today.plusDays(1).minusYears(1),ChatExportFilter.of(4,today,null,null,zone,false).start);
        invalid(()->ChatExportFilter.of(5,today,today,today.minusDays(1),zone,false));
        invalid(()->ChatExportFilter.of(5,today,today,today.plusDays(1),zone,false));
        LocalDate spring=LocalDate.of(2026,3,8); ZoneId ny=ZoneId.of("America/New_York");
        ChatExportFilter day=ChatExportFilter.of(5,spring,spring,spring,ny,false);
        Object[] bound=day.args("demo");
        eq(23L*3600000L,Long.parseLong((String)bound[2])-Long.parseLong((String)bound[1]));
        LocalDate fall=LocalDate.of(2026,11,1);
        bound=ChatExportFilter.of(5,fall,fall,fall,ny,false).args("demo");
        eq(25L*3600000L,Long.parseLong((String)bound[2])-Long.parseLong((String)bound[1]));
        System.out.println("ChatExportFilterSelfTest PASS (synthetic data)");
    }
}
