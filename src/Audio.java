import javax.sound.sampled.*;
import java.awt.*;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;

abstract class Audio extends TrafficEvents {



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
