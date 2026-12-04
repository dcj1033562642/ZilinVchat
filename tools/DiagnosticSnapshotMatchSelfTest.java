package io.github.zilinhero.zilinvchat;
public final class DiagnosticSnapshotMatchSelfTest {
    private static void expect(String expected,String actual){if(!expected.equals(actual))throw new AssertionError(expected+" != "+actual);}
    public static void main(String[] args){
        String fp="a".repeat(64),other="b".repeat(64),v="3.1.0-phase2",u="UserHandle{0}";
        expect("none",DiagnosticSnapshotMatch.classify(false,v,v,u,u,"8.0.80","8.0.80","3202","3202",fp,fp));
        expect("matched",DiagnosticSnapshotMatch.classify(true,v,v,u,u,"8.0.80","8.0.80","3202","3202",fp,fp));
        expect("stale",DiagnosticSnapshotMatch.classify(true,v,"3.1.0-phase1",u,u,"8.0.80","8.0.80","3202","3202",fp,fp));
        expect("stale",DiagnosticSnapshotMatch.classify(true,v,v,u,"UserHandle{10}","8.0.80","8.0.80","3202","3202",fp,fp));
        expect("stale",DiagnosticSnapshotMatch.classify(true,v,v,u,u,"8.0.80","8.0.80","3202","3220",fp,fp));
        expect("stale",DiagnosticSnapshotMatch.classify(true,v,v,u,u,"8.0.80","8.0.80","3202","3202",fp,other));
        expect("unverified",DiagnosticSnapshotMatch.classify(true,v,v,u,u,"8.0.80","8.0.80","3202","3202","unavailable",fp));
        System.out.println("PASS snapshot matching: missing, matched, old module, other user, version mismatch, fingerprint mismatch, unreadable");
    }
}
