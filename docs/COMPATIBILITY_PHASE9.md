# Phase 9: chat export candidate, GP 3202

Phase 8.1 device check: first native getter capture at 19:55:20.865; 4 blocked/4 notices inserted; self recall passed through. All five user checks passed.

Static analysis of base APKs: preference XMLs 3183 res/am/bt.xml and bu.xml; 3202 res/am/br.xml and bs.xml. Both use room_search_chatting_content. Layout 3183 db2 0x7f0e15a4 (res/aa/cux.xml), arrow 0x7f0a5aef, inflater md#b(Context); 3202 dam 0x7f0e1594 (res/aa/cua.xml), arrow 0x7f0a5997, inflater qd#b(Context). Both use android.R.id.title and WeImageView. SingleChatInfoUI / ChatroomInfoUI retain their onCreate intent strings Single_Chat_Talker / RoomInfo_Id, inherited MMPreference#getListView():ListView, WCDB getPath(), isOpen(), rawQuery(String,Object[]):com.tencent.wcdb.Cursor. Runtime preflight checks Android Cursor assignability. Schema must be checked at runtime, not assumed from the APK.

Only exact PLAY_8080 gets the new export route, opt-in, main process. Shared DB capture works even when read-all and anti-revoke disabled. Priority remains blocked for 3202. 3183 legacy path preserved. No new data reads except existing explicit export flow; logs do not print chat data or paths. Existing source guard, count verification, cancel cleanup, filters, and local TXT output retained. No APK or database bundled.

Device test: both info pages, light/dark theme, no duplicate footer, all/only-text/range, exact TXT count and sender order, empty result, cancel and cleanup, independent of read-all/recall, feature off/restart. Large history stress and 3183 final regression not yet verified. No full Android SDK build in current environment.
