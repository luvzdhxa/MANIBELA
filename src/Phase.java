

/** A stage of a chapter. It ends when every objective is done; then the cinematic in `after` plays and the next stage starts. */
class Phase {
    final String note; final boolean noPax, stall; final double cap; final Obj[] objs; final Sc[] after;
    Phase(String note, boolean noPax, boolean stall, double cap, Obj[] objs, Sc[] after) {
        this.note = note; this.noPax = noPax; this.stall = stall; this.cap = cap; this.objs = objs; this.after = after;
    }
}
