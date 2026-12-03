# CN 3220 Phase 5A6

5A5 回调对照：两边均 intArg=0、存储返回 true，但重启持久化不同。静态 DEX 指令核对：px.d3#Mj 对 officialaccounts 使用 p(String)、c2(2048)、W(l4,String)；tw.s#run 对 service_officialaccounts 使用 p、X1(0)、Y(l4,String,true,true)，W 转发相同 Y。c2 是位或 setter，X1 是 unReadCount setter。

仅对用户主动点击且预检未读的两个根会话试用上述对象保存入口，不再对根执行 b0；普通会话仍用 b0，根最后处理。独立业务回调保留。没有直接 SQL 写操作；不清除未知 flag，不额外清零服务号 mute 字段。若剩余未读非零，如实提示部分未读。新增 attrflag 和根未读数日志。此试验不能保证还原页面全部副作用或跨重启持久化。

测试：待两种新消息红点出现，单击，等待完整30秒并导出；重启，等待10秒，导出同一日志；检查旧红点、新红点和历史记录。Play 暂未修改。
