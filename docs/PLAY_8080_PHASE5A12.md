# Play 3202 aggregate read port trial
Exact fingerprint 6fd779eb547b69009b346388fb5b1a2044d0c27fbd309871417df7b896beafc8.
- Official: r61.p3#Yj -> storage.h2#a/d/Z0; ln.m1 fields msgId/status; my1.n#c; conversation i1/d2/W1/b2 and m4#p/W.
- Service: uy.u3 bridge; ux.a0 callback; ux.p0 digest; wx.j / ux.r0#Hj(long), kj5.n0#c; s0#e raw count; model m and e0. Both host chatting.component.j0/k0 use 2147483647L sentinel. Keep host onEnterAsync and batch read.
- Candidate DB pool and aggregate snapshots enabled for Play 3202 only in addition to existing CN. No CN-specific hooks installed on Play. No new page launch, no direct SQL writes. 3183 remains unchanged.
- Test each aggregate root, wait 30s, force-stop and restart twice; ensure new messages still notify. Runtime compatibility and persistence are not established by static signatures.
