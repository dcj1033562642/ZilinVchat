# Phase 7 — Voice compatibility candidates

Phase 6 real-device tests: 13/13 passed. Native read calls 12/12, remaining 0; typing events blocked 3.

| Role | 3183 | 3202 |
|---|---|---|
| message | storage.e9 | storage.f9 |
| voice record / duration | f81.c1.l | w81.d1.l |
| storage insert/update | f81.m1.u1/v1 | w81.n1.A1/H1 |
| voice logic | f81.d1 | w81.e1 |
| recorder | f81.l1 | w81.m1 |
| controller | xm.y0 | bn.y0 |
| state | fk0.d | sk0.d |
| send task | nk0.x.E | al0.x.C |
| callback | ab6.l | ob6.l |
| player path | x | t |

DEX structural comparison found identical record serialization length (768 bytes) and VoiceLength field reference, insert/update lengths (154/202), and matching VoiceStorage strings. Upload candidate uses matching VoiceMsgSendTask anchors, 770/772 bytes. Controller e(Context-free method with String,message,String) and stop signatures retained. These are static observations, not proof of runtime semantics.

Enable duration and forwarding independently. Before enabling forwarding, require exact-build profile, method and field signatures, all three duration hooks and recorder/state/upload hooks. Other unvalidated business features remain blocked. Native coordinator and source-file guards reused. Test only with consenting test contact or file-transfer assistant; stop on incorrect audio, unexpected recording or recipient, crash, or missing logs. Verify both sent and received messages, real playback with spoof off, duration preservation, normal recording, cancellation and other features. No actual Android build or device test performed here. 3183 regression pending.
