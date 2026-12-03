# Phase 6 — 全部已读与屏蔽正在输入

Phase 5 用户真机确认通过（含稳定性）；3183 旧版回归仍未完成。

| Role | 3183 | 3202 |
|---|---|---|
| Native read storage | storage.l4 | storage.m4 |
| Native mark read | b0(String):boolean | b0(String):boolean |
| Natural capture | Y(storage.k4,String,boolean,boolean):int | Y(storage.l4,String,boolean,boolean):int |
| Conversation list | ConversationListView | ConversationRecyclerView / ConversationListView |
| Typing target | chatting.component.on#v0(I)V | chatting.component.wn#u0(I)V |

Static DEX comparison: b0 code units 320 and Y code units 91 on both builds; corresponding ContentValues calls, parentRef, atCount, UnReadInvite, attrflag anchors; class moved classes10 to classes11. TypingDexFinder on each real base APK returns exactly one target. 3202 scanner additionally requires exact target and void(int) signature before hook. Only main process on exact build, and opt-in. No guessed target or bulk SQL write fallback. Read-only preflight and native calls triggered by explicit button click, with remaining count verification. UI host detection supports the new concrete RecyclerView class. Other business features remain blocked. No personal IDs or message content intentionally logged by new code.

Test using disposable unread test conversations (one muted, one unmuted, group if possible), click once, verify all badges and no deleted/changed messages; test empty state, buttons on other tabs, scale/margins, restart. If storage not ready, use native mark-read once and retry. Typing test with consenting second account/device: wait for TYPING_BLOCK_HOOK status=ok, type for several seconds without sending; other party should not see typing, normal messages still send and receive. Disable switches and restart to restore original behavior; verify earlier functions. Collect ZilinVchat and ZilinChatList tags. Android compile and device verification pending.
