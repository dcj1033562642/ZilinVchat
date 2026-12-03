# CN 3220 Phase 6 — 聊天列表美化

基线 5B (45)，用户真机确认全部正常。新版本 46。只开放既有聊天列表功能；不增加独立昵称字号设置。Play 映射和业务代码不修改。

证据：classes11.dex 中 cp5.a1 extends BaseAdapter，getView(int,View,ViewGroup):View 调用 cp5.j0#b(cp5.s,View) 绑定；ConversationFolderItemView#onMeasure(II)V 读取 cp5.s.p:I。Phase 2 真机树确认 ListView 0x7f0a4647、行 0x7f0a16c0；实际 AXML r/p/e54.xml 确认其余资源及布局层级。

| role | CN ID |
|---|---|
| list | 7f0a4647 |
| row | 7f0a16c0 |
| divider | 7f0a1a41 |
| nickname | 7f0a4d3b |
| inner | 7f0a16bf |
| avatar | 7f0a06fc |
| title | 7f0a6843 |
| preview | 7f0a3d94 |
| time | 7f0a6dac |
| expanded folder | 7f0a16bb |
| status icon | 7f0a3971 |

沿用 restore-before-bind / apply-after-bind、精确行与列表校验、行高临时 holder 字段替换和 finally 恢复。置顶背景仅浅色且匹配现有颜色守卫；企业标识仅匹配橙色 @ 后缀 TextAppearanceSpan，其他文本不修改。布局不匹配时跳过。仅主进程，未知指纹禁止。聊天导出、重要会话提醒保持阻断。新增 CN 成功测量日志 OUTER_MEASURE_OK。

真机验收：分割线、浅色置顶、企业标识、隐藏摘要且状态图标及时间保留；头像/行高50–150%，先试70%/70%，截图比较实际行数。夜间模式、滚动复用、置顶/免打扰/未读、长按、折叠群、开关关闭恢复默认；回归已读和语音。收集 ZilinChatList 与 ZilinVchat 两个 tag。Android 完整编译和运行时验证待执行。
