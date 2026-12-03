# Phase 5A7

5A6 失败：official 普通未读仍为1，service mute仍为1，重启恢复普通未读。classes11.dex 确认 lm.j2#X1 和 #a2 分别设置 unReadCount 和 unReadMuteCount，xw.f#a 从 sx.u3#a 返回的业务模型取得计数再通过两个 setter 写入 service 根。故本次补齐根计数，并被动记录该模型普通、文章及通知计数。原生时间线 setHasRead 及业务桥方法仅观测，不主动调用，不输出消息 ID/内容。仅 CN 3220 主进程，Play 不变。

验收：点击前两入口有未读，点击后红点和红色摘要均消失，等待30秒，重启后等待10秒。若仍恢复，长按模块按钮并原生进入对应入口，等待30秒导出对照日志。不能以本地剩余为0证明持久化成功。
