# Phase 10 — Priority chat

3183 / 3202: switch ID 0x7f0a111e / 0x7f0a110e; title T / S; renderer t / q; checked W / W; switch listener mv5.d2 / ov5.l2. DEX binding reads respective switch ID and calls setSwitchListener and setCheck.

Mute lookup: pq0.i1#v / fr0.j1#v; h2#zj / h2#Ij; storage.j4 / storage.k4; contact y3 / z3; lookup n(String,boolean); predicate l51.e2#S / c61.d2#S. Both SingleChatInfoUI and ChatroomInfoUI reference respective native lookup/predicate. Username identity is still checked at runtime; on any failure skip uncertain conversations when respectMute is enabled.

Priority engine runs in main process even if master switch is off, preserving live enable/disable and manager. Reuse shared DB capture, no change to reminder clock, alarm or vibration. Unknown builds remain blocked. No additional permissions.

Test: enable DEBUG with adb shell setprop log.tag.ZilinPriority DEBUG; collect ZilinPriority, ZilinVchat, ZilinChatList, ZilinChatExport. Verify individual/group toggles, list management, 1-minute repeat, partial/all read, disabled state, mute behavior, screen-off and real-time settings. Restore INFO after testing. Deep Doze may delay alarms. Android build and device validation pending; legacy regression pending.
