# Phase 8 — Anti-revoke compatibility candidate

Phase 7: 18/18 device checks confirmed. Log shows successful source substitution, matching recipient, native upload submission, 60-second duration updates and 2x playback.

| Role | 3183 | 3202 |
|---|---|---|
| doRevokeMsg handler | l51.u#c | c61.t#c |
| native notice insertion | storage.f9#xc(storage.e9):long | storage.g9#Yb(storage.f9):long |
| message entity | storage.e9 | storage.f9 |

Static scan of both base APKs: one target for each anchor. Handler descriptor `(Ljava/lang/String;JLcom/tencent/mm/modelbase/p0;Ljava/lang/String;Ljava/lang/String;Ljava/lang/String;)V`, public instance method, code 1866/1856 bytes; insertion public instance, 102/102 bytes, same return type. Message zero-argument constructor exists on both. Runtime exact mapping and reflection preflight required; reuse old classification and notice insertion. Shared DB capture installs once for read-all and/or anti-revoke even when read-all is disabled. Unknown direction passes through, no logs of contents. Optional native notice may be skipped until storage handle is observed. Not a recovery mechanism for past recalls. Test with consenting accounts in private and group chats; include self recall, notice disabled, anti-revoke disabled, read-all disabled, other functions. 3183 route retained but device regression pending. No Android SDK build or device run performed here.
