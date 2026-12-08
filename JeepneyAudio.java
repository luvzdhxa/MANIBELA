import javax.sound.sampled.*;
import javax.swing.*;
import java.awt.*;
import java.awt.event.*;
import java.awt.font.TextAttribute;
import java.awt.geom.*;
import java.awt.image.BufferedImage;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;

/**
 * AUDIO  - music, engine, ambience, horn, voice and every sound effect (all synthesised in code).
 * Edit sounds, volumes and music here.
 */
abstract class JeepneyAudio extends JeepneyData {
    // ---- hooks: implemented in a later file of the chain (JeepneyRush extends ... ), declared here so this layer can call them
    abstract boolean funeralNear();
    abstract void scareAnimals();
    abstract void failRequests(int kind, String why);
    abstract void say(String s);
    abstract void floatText(double x, double y, String s, Color c);

    SourceDataLine musicLine;
    volatile double engSpeed;
    volatile boolean engOn, ambOn;
    volatile double ambBusy;
    volatile int ambCond;

    static double[] radioJingle() {
        double[] fr = {523.25, 659.25, 783.99, 1046.5};
        double nd = 0.09;
        double[] o = new double[(int) (SR * (fr.length * nd + 0.25))];
        for (int k = 0; k < fr.length; k++) {
            int st = (int) (k * nd * SR);
            int len = (int) ((k == fr.length - 1 ? 0.3 : nd + 0.02) * SR);
            for (int i = 0; i < len && st + i < o.length; i++) {
                double t = i / SR, env = Math.min(1, i / 120.0) * Math.exp(-t * (k == fr.length - 1 ? 7 : 12));
                o[st + i] += (Math.sin(2 * Math.PI * fr[k] * t) + 0.3 * Math.sin(4 * Math.PI * fr[k] * t)) * env * 0.35;
            }
        }
        return o;
    }

    // ================================================================ settings
    volatile double musicVol = 1.0, sfxVol = 1.0;

    void previewHorn(int kind) {
        final int k = kind;
        playAsync(() -> hornSamples(2, k), 0.8);
    }

    static double[] hornSamples(int beeps) { return hornSamples(beeps, 0); }

    /** 0 classic, 1 malambing (two-note chime), 2 torotot (low brassy toot), 3 kuliglig (buzzy trill) */
    static double[] hornSamples(int beeps, int kind) {
        if (kind == 0) {
            double bd = 0.2, gap = 0.08;
            double[] o = new double[(int) (SR * (beeps * (bd + gap) + 0.1))];
            for (int b = 0; b < beeps; b++) {
                int st = (int) (b * (bd + gap) * SR);
                for (int i = 0; i < (int) (bd * SR) && st + i < o.length; i++) {
                    double t = i / SR, env = Math.min(1, i / 160.0) * Math.min(1, (bd * SR - i) / 400.0);
                    double s = 0;
                    for (int k = 1; k <= 7; k += 2) s += Math.sin(2 * Math.PI * 392 * k * t) / k + Math.sin(2 * Math.PI * 494 * k * t) / k;
                    o[st + i] += s * env * 0.32;
                }
            }
            return o;
        }
        double bd = kind == 2 ? 0.3 : kind == 3 ? 0.22 : 0.18, gap = 0.08;
        double[] o = new double[(int) (SR * (beeps * (bd + gap) + 0.15))];
        for (int b = 0; b < beeps; b++) {
            int st = (int) (b * (bd + gap) * SR);
            for (int i = 0; i < (int) (bd * SR) && st + i < o.length; i++) {
                double t = i / SR, u = i / (bd * SR);
                double env = Math.min(1, i / 200.0) * Math.min(1, (bd * SR - i) / 500.0), s;
                if (kind == 1) {
                    double f = b % 2 == 0 ? 659 : 523;
                    s = Math.sin(2 * Math.PI * f * t) + 0.4 * Math.sin(2 * Math.PI * f * 2 * t);
                    env *= Math.exp(-u * 1.8) + 0.2;
                    s *= 0.45;
                } else if (kind == 2) {
                    double f = 150 + 6 * Math.sin(2 * Math.PI * 7 * t);
                    s = 0;
                    for (int k = 1; k <= 9; k++) s += Math.sin(2 * Math.PI * f * k * t) / k;
                    s *= 0.4;
                } else {
                    double f = 620 + 40 * Math.sin(2 * Math.PI * 22 * t);
                    s = Math.signum(Math.sin(2 * Math.PI * f * t)) * (0.5 + 0.5 * Math.sin(2 * Math.PI * 34 * t)) * 0.4;
                }
                o[st + i] += s * env * 0.5;
            }
        }
        return o;
    }

    // ---------------------------------------------------------------- ambient sound for the shots
    void cineAmbient(double dt) {
        if (stScene != 10 || stSnd == 0) return;
        stAmbT -= dt;
        if (stAmbT > 0) return;
        double r = rnd.nextDouble();
        switch (stSnd) {
            case 1: if (r < 0.5) { tone(1400, 900, 0.03, 0.07, 1); stAmbT = 1.0; } else { tone(2600, 3400, 0.07, 0.05, 0); tone(3000, 2400, 0.06, 0.04, 0); stAmbT = 1.4; } break;
            case 2: tone(3000, 3000, 0.3, 0.03, 2); stAmbT = 0.55; break;
            case 3: tone(70, 60, 0.4, 0.10, 1); if (r < 0.4) tone(220, 260, 0.2, 0.04, 0); stAmbT = 0.9; break;
            case 4: tone(90, 70, 0.5, 0.05, 2); stAmbT = 0.8; break;
            case 6: tone(1000, 1000, 0.08, 0.05, 0); stAmbT = 2.0; break;
            case 7: tone(900, 400, 0.08, 0.10, 1); stAmbT = 0.8 + r; break;
            case 8: tone(250, 300, 0.5, 0.05, 2); if (r < 0.25) sfx(3); stAmbT = 0.7; break;
            case 9: tone(2000, 2000, 0.1, 0.03, 2); if (r < 0.4) tone(500, 700, 0.15, 0.04, 0); stAmbT = 0.6; break;
            case 10: tone(120, 60, 0.18, 0.18, 1); stAmbT = 0.25 + r * 0.4; break;
            case 11: tone(300, 340, 0.05, 0.1, 1); tone(90, 70, 0.4, 0.04, 2); stAmbT = 1.1; break;
            case 12: tone(4200, 4200, 0.05, 0.025, 0); stAmbT = 0.35 + r * 0.3; break;
            case 13: tone(1800, 1800, 0.15, 0.08, 0); stAmbT = 99; break;
            default: stAmbT = 1; break;
        }
    }

    // ================================================================ AUDIO
    // Background music: an original upbeat tune with a Pinoy "ukulele/guitar strum" feel,
    // synthesised in code (Karplus-Strong plucked strings). No audio files needed.

    static double midiFreq(int m) { return 440.0 * Math.pow(2, (m - 69) / 12.0); }

    static void addPluck(double[] mix, int start, double freq, double dur, double amp) {
        int n = (int) (SR * dur);
        int N = Math.max(2, (int) (SR / freq));
        double[] buf = new double[N];
        Random r = new Random((long) (freq * 1000));
        for (int i = 0; i < N; i++) buf[i] = r.nextDouble() * 2 - 1;
        int idx = 0;
        for (int i = 0; i < n; i++) {
            int pos = start + i;
            double s = buf[idx];
            int nx = (idx + 1) % N;
            buf[idx] = 0.5 * (buf[idx] + buf[nx]) * 0.997;
            idx = nx;
            if (pos >= 0 && pos < mix.length) mix[pos] += s * amp;
        }
    }

    static byte[] renderSong() {
        double bpm = 140;
        double eighth = 60.0 / bpm / 2;
        int bars = 8;
        int steps = bars * 8;
        int total = (int) (SR * eighth * steps);
        double[] mix = new double[total + (int) SR];

        int[][] chords = {{60, 64, 67, 72}, {57, 60, 64, 69}, {53, 57, 60, 65}, {55, 59, 62, 67}};
        int[] bass = {48, 45, 41, 43};
        int[][] melody = {
                {76, 0, 79, 76, 0, 74, 72, 0},
                {72, 0, 76, 72, 0, 69, 72, 0},
                {77, 0, 81, 77, 0, 76, 77, 0},
                {79, 0, 74, 0, 71, 74, 79, 0},
                {76, 79, 84, 0, 79, 76, 74, 72},
                {72, 0, 76, 0, 81, 0, 79, 76},
                {77, 0, 81, 0, 84, 81, 77, 0},
                {79, 0, 77, 76, 74, 0, 71, 74}};
        boolean[] strum = {true, false, true, true, false, true, true, true};
        double[] strumAmp = {1.0, 0, 0.6, 0.8, 0, 0.7, 0.6, 0.8};

        for (int bar = 0; bar < bars; bar++) {
            int ch = bar % 4;
            for (int st = 0; st < 8; st++) {
                int t0 = (int) (SR * eighth * (bar * 8 + st));
                if (st == 0 || st == 4) addPluck(mix, t0, midiFreq(bass[ch]), 0.55, 0.40);
                if (strum[st]) {
                    for (int k = 0; k < chords[ch].length; k++) {
                        int delay = (int) (SR * 0.012 * k);
                        addPluck(mix, t0 + delay, midiFreq(chords[ch][k]), 0.32, 0.17 * strumAmp[st]);
                    }
                }
                int mn = melody[bar][st];
                if (mn > 0) addPluck(mix, t0, midiFreq(mn), 0.55, 0.42);
            }
        }
        // wrap the ring-out tail onto the beginning so the loop is seamless
        for (int i = total; i < mix.length; i++) mix[i - total] += mix[i];

        double peak = 0.0001;
        for (int i = 0; i < total; i++) peak = Math.max(peak, Math.abs(mix[i]));
        byte[] out = new byte[total * 2];
        for (int i = 0; i < total; i++) {
            short v = (short) (mix[i] / peak * 0.7 * 32767);
            out[2 * i] = (byte) v;
            out[2 * i + 1] = (byte) (v >> 8);
        }
        return out;
    }

    /** Synthesised engine + road noise whose pitch follows the jeepney's speed. */
    void startEngine() {
        Thread t = new Thread(() -> {
            try {
                AudioFormat fmt = new AudioFormat(SR, 16, 1, true, false);
                SourceDataLine ln = AudioSystem.getSourceDataLine(fmt);
                ln.open(fmt, 4096);
                ln.start();
                byte[] buf = new byte[1024];
                double ph = 0, ph2 = 0, vol = 0, lp = 0, y = 0;
                Random rr = new Random();
                while (true) {
                    double target = engOn && !muted ? sfxVol : 0;
                    double sp = Math.min(engSpeed, 12);
                    for (int i = 0; i < buf.length / 2; i++) {
                        vol += (target - vol) * 0.0004;
                        double f = 22 + sp * 9.5;
                        ph += f / SR;
                        if (ph >= 1) ph -= 1;
                        ph2 += f * 2.01 / SR;
                        if (ph2 >= 1) ph2 -= 1;
                        double pulse = ph < 0.18 ? 1 : -0.2;
                        double saw = ph * 2 - 1;
                        lp += (rr.nextDouble() * 2 - 1 - lp) * 0.08;
                        double sm = (0.55 * pulse + 0.35 * saw + 0.2 * (ph2 * 2 - 1)) * 0.5 + lp * (0.10 + sp * 0.025);
                        y += (sm - y) * 0.3;
                        short v = (short) (y * vol * (0.12 + 0.012 * sp) * 32767);
                        buf[2 * i] = (byte) v;
                        buf[2 * i + 1] = (byte) (v >> 8);
                    }
                    ln.write(buf, 0, buf.length);
                }
            } catch (Exception ex) {
                // no audio device: stay silent
            }
        }, "engine");
        t.setDaemon(true);
        t.start();
    }

    void startMusic() {
        Thread t = new Thread(() -> {
            try {
                byte[] data = renderSong();
                AudioFormat fmt = new AudioFormat(SR, 16, 1, true, false);
                musicLine = AudioSystem.getSourceDataLine(fmt);
                musicLine.open(fmt, 16384);
                if (!muted) musicLine.start();
                int pos = 0;
                while (true) {
                    int len = Math.min(2048, data.length - pos);
                    byte[] chunk = new byte[len];
                    double mv = musicVol;
                    for (int i = 0; i + 1 < len; i += 2) {
                        short v = (short) ((data[pos + i] & 0xFF) | (data[pos + i + 1] << 8));
                        v = (short) (v * mv);
                        chunk[i] = (byte) v;
                        chunk[i + 1] = (byte) (v >> 8);
                    }
                    musicLine.write(chunk, 0, len);
                    pos += len;
                    if (pos >= data.length) pos = 0;
                }
            } catch (Exception ex) {
                System.out.println("Music unavailable: " + ex.getMessage());
            }
        }, "music");
        t.setDaemon(true);
        t.start();
    }


    // ---------------------------------------------------------------- extra sound effects (all synthesised in code)
    void honk() {
        if (state != State.PLAY || hornCD > 0) return;
        hornCD = 0.6;
        sfx(11);
        floatText(jx, JEEP_Y - 60, "BEEP BEEP!", new Color(255, 235, 120));
        scareAnimals();
        failRequests(RQ_QUIET, "Nagising ang baby! Bawal bumusina!");
        if (funeralNear()) {
            money = Math.max(0, money - 30);
            timeLeft -= 2;
            floatText(jx, JEEP_Y - 90, "Walang galang! -P30", new Color(255, 100, 100));
            say("Huwag bumusina sa libing! Respeto po. -P30, -2s");
        }
    }

    void playPcm(double[] smp, double vol) {
        if (muted) return;
        try {
            byte[] b = new byte[smp.length * 2];
            for (int i = 0; i < smp.length; i++) {
                short v = (short) (Math.max(-1, Math.min(1, smp[i] * vol * sfxVol)) * 32767);
                b[2 * i] = (byte) v;
                b[2 * i + 1] = (byte) (v >> 8);
            }
            Clip c = AudioSystem.getClip();
            c.open(new AudioFormat(SR, 16, 1, true, false), b, 0, b.length);
            c.addLineListener(ev -> { if (ev.getType() == LineEvent.Type.STOP) c.close(); });
            c.start();
        } catch (Exception ignored) { }
    }

    void playAsync(java.util.function.Supplier<double[]> gen, double vol) {
        if (muted) return;
        Thread t = new Thread(() -> playPcm(gen.get(), vol));
        t.setDaemon(true);
        t.start();
    }

    /** coins clinking onto a metal tray */
    static double[] coinDropSamples() {
        double[] o = new double[(int) (SR * 0.8)];
        double[] times = {0, 0.10, 0.19, 0.26, 0.31, 0.35};
        double[] amps = {1, 0.75, 0.55, 0.4, 0.28, 0.18};
        double[] fr = {2637, 2349, 2794, 3136, 2489, 3520};
        for (int k = 0; k < times.length; k++) {
            int st = (int) (times[k] * SR);
            for (int i = 0; i < (int) (0.22 * SR) && st + i < o.length; i++) {
                double t = i / SR, env = Math.exp(-t / 0.035) * Math.min(1, i / 30.0);
                double s = Math.sin(2 * Math.PI * fr[k] * t) + 0.5 * Math.sin(2 * Math.PI * fr[k] * 2.76 * t) + 0.25 * Math.sin(2 * Math.PI * fr[k] * 5.4 * t);
                o[st + i] += s * env * amps[k] * 0.3;
            }
        }
        return o;
    }


    static double[] thunderSamples() {
        double[] o = new double[(int) (SR * 2.2)];
        Random r = new Random();
        double lp = 0;
        for (int i = 0; i < o.length; i++) {
            double t = i / SR;
            lp += (r.nextDouble() * 2 - 1 - lp) * 0.03;
            double env = Math.min(1, t / 0.05) * Math.exp(-t / 0.8) * (0.7 + 0.3 * Math.sin(t * 17));
            o[i] = lp * env * 3.2;
        }
        return o;
    }

    /** starter motor cranking, then the old jeepney engine catches */
    static double[] engineStartSamples() {
        double[] o = new double[(int) (SR * 1.6)];
        Random r = new Random();
        double lp = 0, ph = 0;
        for (int i = 0; i < o.length; i++) {
            double t = i / SR;
            double crank = t < 0.55 ? 1 : 0;
            double rr = (Math.sin(2 * Math.PI * 9 * t) > 0.2 ? 1 : 0.25) * crank;
            lp += (r.nextDouble() * 2 - 1 - lp) * 0.12;
            double catchT = Math.max(0, (t - 0.5) / 1.1);
            double f = 24 + 10 * Math.min(1, catchT * 2);
            ph += f / SR;
            if (ph >= 1) ph -= 1;
            double chug = (ph < 0.2 ? 1 : -0.25) * Math.min(1, catchT * 3) * Math.exp(-Math.max(0, catchT - 0.6) * 1.5);
            double s = (lp * 0.45 + Math.sin(2 * Math.PI * 70 * t) * 0.25) * rr + chug * 0.6;
            o[i] = s * 0.8 * Math.min(1, (o.length - i) / 3000.0);
        }
        return o;
    }

    // ---- tiny formant voice synth for the "Para po!" and "Bayad po!" calls
    static class Seg {
        char kind; double[] f; double dur, amp, p0, p1;
        Seg(char kind, double[] f, double dur, double amp, double p0, double p1) { this.kind = kind; this.f = f; this.dur = dur; this.amp = amp; this.p0 = p0; this.p1 = p1; }
    }
    static final double[] F_A = {800, 1150, 2800}, F_O = {500, 900, 2800}, F_I = {300, 2300, 3000}, F_R = {450, 1300, 2400}, F_B = {300, 800, 2400};

    static double[] synthVoice(List<Seg> segs, double base, double nasal) {
        double total = 0;
        for (Seg sg : segs) total += sg.dur;
        double[] out = new double[(int) (total * SR) + 800];
        double[] bw = {90, 110, 170}, gn = {1.0, 0.7, 0.35};
        double[] cur = {500, 1200, 2600}, y1 = new double[3], y2 = new double[3];
        double[] A = new double[3], B = new double[3], C = new double[3];
        Random rr = new Random();
        double ph = 0, prevN = 0;
        int pos = 0;
        for (Seg sg : segs) {
            int n = (int) (sg.dur * SR);
            for (int i = 0; i < n; i++, pos++) {
                double u = (double) i / n;
                if (sg.kind == 'V') for (int k = 0; k < 3; k++) cur[k] += (sg.f[k] - cur[k]) * 0.0016;
                if ((pos & 15) == 0) {
                    for (int k = 0; k < 3; k++) {
                        double c = -Math.exp(-2 * Math.PI * bw[k] / SR);
                        double b = 2 * Math.exp(-Math.PI * bw[k] / SR) * Math.cos(2 * Math.PI * cur[k] / SR);
                        A[k] = 1 - b - c; B[k] = b; C[k] = c;
                    }
                }
                double x = 0, burst = 0;
                if (sg.kind == 'V') {
                    double f0 = base * (sg.p0 + (sg.p1 - sg.p0) * u) * (1 + 0.012 * Math.sin(pos / SR * 40));
                    ph += f0 / SR;
                    if (ph >= 1) ph -= 1;
                    double src = (1 - 2 * ph) + 0.03 * (rr.nextDouble() * 2 - 1);
                    double env = Math.min(1, i / 140.0) * Math.min(1, (n - i) / 260.0);
                    x = src * sg.amp * env;
                } else if (sg.kind == 'N') {
                    double w = rr.nextDouble() * 2 - 1;
                    burst = (w - prevN) * sg.amp * Math.pow(1 - u, 2) * 0.9;
                    prevN = w;
                }
                double sum = 0;
                for (int k = 0; k < 3; k++) {
                    double y = A[k] * x + B[k] * y1[k] + C[k] * y2[k];
                    y2[k] = y1[k]; y1[k] = y;
                    sum += y * gn[k];
                }
                out[pos] += sum * 0.35 + burst;
            }
        }
        double peak = 1e-6;
        for (double v : out) peak = Math.max(peak, Math.abs(v));
        for (int i = 0; i < out.length; i++) out[i] = out[i] / peak * 0.9;
        return out;
    }

    static List<Seg> syllPo() {
        List<Seg> l = new ArrayList<>();
        l.add(new Seg('S', null, 0.04, 0, 0, 0));
        l.add(new Seg('N', null, 0.014, 0.5, 0, 0));
        l.add(new Seg('V', F_O, 0.26, 1, 1.0, 0.78));
        return l;
    }

    double[] paraPo() {
        double base = rnd.nextBoolean() ? 110 + rnd.nextInt(25) : 190 + rnd.nextInt(35);
        List<Seg> l = new ArrayList<>();
        l.add(new Seg('S', null, 0.04, 0, 0, 0));
        l.add(new Seg('N', null, 0.014, 0.5, 0, 0));
        l.add(new Seg('V', F_A, 0.17, 1, 1.05, 1.14));
        l.add(new Seg('V', F_R, 0.05, 0.55, 1.1, 1.1));
        l.add(new Seg('V', F_A, 0.14, 0.95, 1.1, 0.95));
        l.add(new Seg('S', null, 0.08, 0, 0, 0));
        l.addAll(syllPo());
        return synthVoice(l, base, 0);
    }

    double[] bayadPo() {
        double base = rnd.nextBoolean() ? 110 + rnd.nextInt(25) : 190 + rnd.nextInt(35);
        List<Seg> l = new ArrayList<>();
        l.add(new Seg('V', F_B, 0.04, 0.35, 1.0, 1.0));
        l.add(new Seg('N', null, 0.01, 0.3, 0, 0));
        l.add(new Seg('V', F_A, 0.17, 1, 1.05, 1.12));
        l.add(new Seg('V', F_I, 0.05, 0.8, 1.1, 1.1));
        l.add(new Seg('V', F_A, 0.12, 0.9, 1.08, 0.98));
        l.add(new Seg('S', null, 0.05, 0, 0, 0));
        l.add(new Seg('N', null, 0.012, 0.35, 0, 0));
        l.add(new Seg('S', null, 0.08, 0, 0, 0));
        l.addAll(syllPo());
        return synthVoice(l, base, 0);
    }

    /** Busy street: traffic rumble, cars whooshing past, far-off horns, and rain when it is raining. */
    void startAmbience() {
        Thread t = new Thread(() -> {
            try {
                AudioFormat fmt = new AudioFormat(SR, 16, 1, true, false);
                SourceDataLine ln = AudioSystem.getSourceDataLine(fmt);
                ln.open(fmt, 4096);
                ln.start();
                byte[] buf = new byte[1024];
                Random rr = new Random();
                double vol = 0, brown = 0, wash = 0, passLp = 0, passPh = 0, rainLp = 0;
                double passT = -1, passDur = 1, nextPass = 1.5, hornT = -1, hornF = 400, hornDur = 0.25, nextHorn = 3;
                long n = 0;
                double dt = 1.0 / SR;
                while (true) {
                    double target = ambOn && !muted ? sfxVol : 0;
                    double busy = ambBusy;
                    int cd = ambCond;
                    for (int i = 0; i < buf.length / 2; i++, n++) {
                        vol += (target - vol) * 0.00012;
                        double white = rr.nextDouble() * 2 - 1;
                        brown += (white - brown) * 0.012;
                        wash += (white - wash) * 0.12;
                        double slow = 0.65 + 0.35 * Math.sin(n * dt * 0.35) * Math.sin(n * dt * 0.11 + 1);
                        double x = brown * 1.5 * (0.3 + 0.4 * busy) + (wash - brown) * 0.12 * (0.3 + 0.5 * busy) * slow;
                        nextPass -= dt;
                        if (passT < 0 && nextPass <= 0) {
                            passT = 0; passDur = 1.1 + rr.nextDouble() * 1.5;
                            nextPass = (1.5 + rr.nextDouble() * 3.5) / (0.4 + busy);
                        }
                        if (passT >= 0) {
                            double u = passT / passDur;
                            double env = Math.sin(Math.PI * u);
                            env *= env;
                            passLp += (white - passLp) * (0.02 + 0.2 * env);
                            passPh += 2 * Math.PI * (55 + 45 * (1 - u)) * dt;
                            x += (passLp * 0.5 + Math.sin(passPh) * 0.12) * env * (0.5 + 0.5 * busy);
                            passT += dt;
                            if (passT >= passDur) passT = -1;
                        }
                        nextHorn -= dt;
                        if (hornT < 0 && nextHorn <= 0) {
                            hornT = 0; hornF = 360 + rr.nextDouble() * 160; hornDur = 0.18 + rr.nextDouble() * 0.3;
                            nextHorn = (2.5 + rr.nextDouble() * 7) / (0.3 + busy);
                        }
                        if (hornT >= 0) {
                            double env = Math.min(1, hornT / 0.02) * Math.min(1, (hornDur - hornT) / 0.05);
                            x += Math.tanh(3 * Math.sin(2 * Math.PI * hornF * hornT)) * 0.5 * env * 0.1
                                    + Math.tanh(3 * Math.sin(2 * Math.PI * hornF * 1.25 * hornT)) * 0.5 * env * 0.1;
                            hornT += dt;
                            if (hornT >= hornDur) hornT = -1;
                        }
                        if (cd == C_RAIN || cd == C_STORM) {
                            rainLp += (white - rainLp) * 0.35;
                            x += (white - rainLp) * (cd == C_STORM ? 0.16 : 0.09);
                        }
                        double y = Math.max(-1, Math.min(1, x * vol * 0.55));
                        short v = (short) (y * 32767);
                        buf[2 * i] = (byte) v;
                        buf[2 * i + 1] = (byte) (v >> 8);
                    }
                    ln.write(buf, 0, buf.length);
                }
            } catch (Exception ex) {
                // no audio device: stay silent
            }
        }, "ambience");
        t.setDaemon(true);
        t.start();
    }

    /** wave: 0 = sine, 1 = square, 2 = noise */
    void tone(double f0, double f1, double dur, double vol, int wave) {
        if (muted) return;
        Thread t = new Thread(() -> {
            try {
                int n = (int) (SR * dur);
                byte[] b = new byte[n * 2];
                double ph = 0;
                Random r = new Random();
                for (int i = 0; i < n; i++) {
                    double u = (double) i / n;
                    double f = f0 + (f1 - f0) * u;
                    ph += 2 * Math.PI * f / SR;
                    double s;
                    if (wave == 1) s = Math.signum(Math.sin(ph)) * 0.6;
                    else if (wave == 2) s = r.nextDouble() * 2 - 1;
                    else s = Math.sin(ph);
                    double env = Math.min(1, i / 200.0) * Math.pow(1 - u, 1.6);
                    short v = (short) (s * env * vol * sfxVol * 32767);
                    b[2 * i] = (byte) v;
                    b[2 * i + 1] = (byte) (v >> 8);
                }
                Clip c = AudioSystem.getClip();
                c.open(new AudioFormat(SR, 16, 1, true, false), b, 0, b.length);
                c.addLineListener(ev -> { if (ev.getType() == LineEvent.Type.STOP) c.close(); });
                c.start();
            } catch (Exception ignored) { }
        });
        t.setDaemon(true);
        t.start();
    }

    void sfx(int id) {
        switch (id) {
            case 0: playAsync(JeepneyRush::coinDropSamples, 0.8); break;          // coins dropping
            case 1: tone(500, 800, 0.14, 0.30, 0); break;            // pick up
            case 2: tone(110, 60, 0.25, 0.55, 2); break;             // bump
            case 3: playAsync(() -> hornSamples(1), 0.7); break;     // horn
            case 4: tone(700, 150, 0.22, 0.35, 1); break;            // kick
            case 5: tone(220, 180, 0.20, 0.28, 1); break;            // cheater alert
            case 6: {                                                 // win jingle
                Thread t = new Thread(() -> {
                    try {
                        for (int n : new int[]{523, 659, 784, 1046}) { tone(n, n, 0.22, 0.35, 0); Thread.sleep(150); }
                    } catch (InterruptedException ignored) { }
                });
                t.setDaemon(true);
                t.start();
                break;
            }
            case 7: tone(400, 100, 0.7, 0.35, 0); break;             // lose
            case 9: playAsync(this::paraPo, 0.9); break;             // "Para po!"
            case 10: playAsync(this::bayadPo, 0.9); break;           // "Bayad po!"
            case 11: playAsync(() -> hornSamples(2, accSel[ACC_HORN]), 0.8); break;    // driver's horn (B)
            case 12: playAsync(JeepneyRush::thunderSamples, 0.9); break;
            case 13: playAsync(JeepneyRush::engineStartSamples, 0.8); break;
            case 8: tone(880, 880, 0.08, 0.2, 0); break;             // ready to pay
            default: break;
        }
    }
}
