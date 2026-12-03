# Phase 5 — 图片数量与播放速度候选适配

基线：Phase 4.1，3202 真机已验证 RecyclerView 路径与六项聊天列表功能。旧版 3183 真机回归未完成。

| Role | 3183 | 3202 |
|---|---|---|
| Voice message | storage.e9 | storage.f9 |
| Voice controller / start | chatting.x0#H | chatting.x0#H |
| Voice player rate (float)->boolean | modelbase.d1#o | modelbase.d1#h |
| Video callback | gallery.ua#a | gallery.yg#a |
| Video gallery owner | gallery.db | gallery.hh |
| Video page adapter | gallery.q1#u | gallery.u1#u |
| Video page | gallery.nb | gallery.rh |
| Video player interface | vt4.d | du4.m |
| Gallery UI speed initialization | ImageGalleryUI#ga | ImageGalleryUI#za |

Static DEX evidence: 3202 x0#H takes f9 and retains controller fields P/i/m/g. d1#h(float) is the unique boolean(float) method on this interface; candidate, not runtime proof. yg#a(float) calls u1#u, du4.m#getVideoSpeedRatio/setVideoSpeedRatio, and seekbar#setSpeedRatio. ImageGalleryUI#za calls setSpeedRatio. The old field path remains d/e/d/p, seekbar R/Q. Reflective validation plus current-player and message checks are required. Retain prior bounded readiness polling and manual override cancellation. Gallery activities and max_select_count string are present in both builds; existing intent implementation reused, not proof of a higher selection limit. No new dynamic scanner. Unknown builds blocked.

Test 10+ selected images in chat; cancel and verify unrelated pickers behave normally. Received voice 2x and manual override; outgoing voice unchanged; first chat video after cold start 2x, subsequent videos 2x, manual speed choice remains effective. Turn switches off and restart for default behavior. Regress previous ten features. Collect ZilinVchat and ZilinChatList logs. Use test contacts/media. Android build and device tests pending.
