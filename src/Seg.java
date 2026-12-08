

// ---- tiny formant voice synth for the "Para po!" and "Bayad po!" calls
class Seg {
    char kind; double[] f; double dur, amp, p0, p1;
    Seg(char kind, double[] f, double dur, double amp, double p0, double p1) { this.kind = kind; this.f = f; this.dur = dur; this.amp = amp; this.p0 = p0; this.p1 = p1; }
}
