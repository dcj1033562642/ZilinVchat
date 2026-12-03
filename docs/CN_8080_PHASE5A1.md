# Phase 5A1 — 首次全部已读预检修复

Phase 5A 真机日志：首次 `ordinary=false muted=false`，未执行原生修改；第二次 48/48 调用成功，剩余 0；第三次已无未读。源码此前只保留最后捕获的 WCDB handle，因此后续捕获会覆盖已保存对象；日志不能单独证明是不同对象还是同一对象初始化变化。

仅 CN_8080 开启最多 8 个弱引用候选，按宿主捕获顺序检查 schema 与数量，排除模块自身 rawQuery 的捕获。无合格对象时最多 21 轮、间隔 500ms，不保证宿主查询本身耗时上限。找到合格对象后沿用原有 key 数校验、原生 b0 分批调用及最终校验。预检耗尽则不执行修改；调用开始后不重试批量操作。未验证多个同时有效的数据库是否始终指向相同会话存储，须真机复验。

日志：READ_ALL_DB_CANDIDATE_CAPTURED、READ_ALL_DB_CANDIDATE_REJECT、READ_ALL_DB_WAIT、READ_ALL_DB_SELECTED、READ_ALL_DB_WAIT_EXHAUSTED。

离线测试：python tools/compat_check.py cn-phase5a base.apk（包括候选池模拟测试）。未执行 Android 完整编译。
