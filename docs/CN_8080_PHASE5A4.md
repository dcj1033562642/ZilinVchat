# CN 3220 Phase 5A4

真机 Phase 5A3 追踪：公众号 `hy.h7#d -> jx1.n#c`，服务号 `hy.f7#d -> jx1.n#b`。实际 APK classes11.dex 定义 `jx1.n.a` 静态 final 单例，b/c 为 public final ()V。两者调用宿主内部的通知占位会话清理（固定的 bizfansnofiticationholder@bizfansmsg 或 bizphotofansnofiticationholder@picfansmsg）、对应业务存储及 IAM 通知更新。模块不直接执行 DELETE、UPDATE，也不传入普通会话 ID 给专用方法。原生公众号页面还调用 `storage.h2#k1`，本轮不主动调用该页面专用逻辑。

只在已验证 3220 主进程、主动点击且根会话在本轮未读列表时，先做反射签名预检，b0 返回 true 后再调用相应原生业务入口一次。无未读不执行；不自动重跑。`READ_AGG_NATIVE_DISPATCH` 仅表示原生调用返回，不能证明异步完成。保留快照与限时追踪；Play 构建不使用此映射。

验收：两类红点存在 -> 点击 -> 等待至少10秒 -> 重启 -> 等待10秒 -> 观察红点/快照；检查历史消息、新消息及普通会话。
