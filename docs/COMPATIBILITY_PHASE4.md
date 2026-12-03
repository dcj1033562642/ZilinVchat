# Phase 4 — 聊天列表适配

- 3183 与 3202 精确构建指纹路由不变。前四项功能已通过 3202 开发者测试。
- 3202 的旧资源数字仍存在于资源表，但用途已变化；不能用混淆资源名匹配。依据真实二进制 XML 布局的类、层级和 tag 映射。
- 3183 行布局 `res/aa/a7b.xml`；3202 `res/aa/a75.xml`；列表布局分别 `res/aa/cp2.xml`、`res/aa/coe.xml`。
- 两版 `iq5.a1#getView(int,View,ViewGroup):View` 均声明于 BaseAdapter 子类；方法体均为 701 code units。3183 在 classes10.dex，3202 在 classes14.dex。
- 两版 ConversationFolderItemView.onMeasure 都引用 `iq5.s.p` (int)，3202 在 classes11.dex。实际行高、回收复用及主题需真机确认。

| 角色 | 3183 | 3202 |
|---|---|---|
| 列表 | 0x7f0a472d | 0x7f0a463e |
| 行 | 0x7f0a16ce | 0x7f0a16b7 |
| 分割线 | 0x7f0a1a62 | 0x7f0a1a38 |
| 昵称 | 0x7f0a4e6e | 0x7f0a4d31 |
| 内层 | 0x7f0a16cd | 0x7f0a16b6 |
| 头像 | 0x7f0a06fb | 0x7f0a06f3 |
| 标题容器 | 0x7f0a69cd | 0x7f0a683f |
| 摘要 | 0x7f0a3e1d | 0x7f0a3d8b |
| 时间 | 0x7f0a6f4e | 0x7f0a6da8 |
| 文件夹扩展区 | 0x7f0a16c9 | 0x7f0a16b2 |
| 状态图标 | 0x7f0a39f7 | 0x7f0a3968 |

## 测试

A：四个美化开关独立测试，浅色模式确认置顶背景，深色模式不强制改变背景。B：头像和行高设为80%，摘要隐藏，检查实际可见行数、状态图标和滚动回收。恢复默认并重启微信确认。C：回归前四项功能；未知构建禁止安装。日志必须同时收集 ZilinVchat 和 ZilinChatList。

`adb logcat -d -s ZilinVchat ZilinChatList > "$env:USERPROFILE\Desktop\zilinvchat-compat-phase4.log"`

本阶段未完整 Android 编译、未真机验证。旧版逻辑复用，尚需回归。
