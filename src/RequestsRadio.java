import java.awt.*;
import java.util.ArrayList;
import java.util.List;

abstract class RequestsRadio extends StoryCampaign {

    // ---- forward declarations: called from this layer (or lower), implemented in a layer further up the chain
    abstract double roadShift(double y);   // -> RunFlow
    abstract Waiting newWaiting(int style, int shedKind, String dest);   // -> Encounters
    abstract Shed nearestShed();   // -> Encounters
    abstract void panel(Graphics2D g, int x, int y, int w, int h);   // -> UiTheme
    abstract void bar(Graphics2D g, int x, int y, int w, int h, double frac, Color c);   // -> UiTheme
    abstract double pk(double z);   // -> PovView
    abstract double pgy(double k);   // -> PovView
    abstract double pxs(double rel, double k);   // -> PovView
    abstract void playAsync(java.util.function.Supplier<double[]> gen, double vol);   // -> Audio


    boolean reqActive(Rider r) { return r != null && !r.cargo && r.req != RQ_NONE && !r.reqDone && !r.reqFail; }

    boolean reqRunning(Rider r) { return reqActive(r) && r.t >= r.readyAt; }

    String reqLine(Rider r) {
        switch (r.req) {
            case RQ_SLOW: return pickOf(rnd, "Kuya, pakidahan-dahan lang po ang takbo, nahihilo po ako.", "Manong, dahan-dahan lang po sana, hindi po maganda ang pakiramdam ko.");
            case RQ_QUIET: return pickOf(rnd, "Manong, huwag po kayong bumusina, natutulog po ang baby ko.", "Kuya, pakiusap po, walang busina, kakatulog lang po ng anak ko.");
            default: return pickOf(rnd, "Kuya, pakibilisan naman po, male-late na po ako!", "Manong, paki-bilis po kung kaya, may hinahabol po akong oras!");
        }
    }

    String reqReply(Rider r) {
        switch (r.req) {
            case RQ_SLOW: return "Sige po, dahan-dahan lang po tayo. Kapit lang po.";
            case RQ_QUIET: return "Opo, hindi po ako bubusina. Sshh!";
            default: return "Sige po, bibilisan ko, pero ingat po tayo!";
        }
    }

    void assignRequest(Rider r) {
        if (r.cargo || mode == Mode.SCHOOL) return;
        int active = 0;
        boolean slow = false, fast = false;
        for (Rider o : seats) {
            if (!reqActive(o)) continue;
            active++;
            if (o.req == RQ_SLOW) slow = true;
            if (o.req == RQ_FAST) fast = true;
        }
        if (active >= 3) return;
        double d = rnd.nextDouble();
        int want = RQ_NONE;
        if (r.disc == 2 || r.disc == 3) { if (d < 0.5) want = RQ_SLOW; }
        else if (r.style == ST_OFFICE || r.style == ST_STUDENT) { if (d < 0.30) want = RQ_FAST; }
        else if (d < 0.22) want = rnd.nextBoolean() ? RQ_QUIET : RQ_SLOW;
        if (want == RQ_SLOW && fast) want = RQ_QUIET;          // never ask for both slow and fast at once
        if (want == RQ_FAST && slow) want = RQ_NONE;
        if (want == RQ_NONE) return;
        r.req = want;
        double span = Math.max(1, r.total - r.readyAt - 0.5);
        r.reqD = want == RQ_QUIET ? clamp(span, 5, 14) : clamp(span, 6, 12);
        r.reqT = 0;
    }

    void completeRequest(Rider r) {
        r.reqDone = true;
        int tip = RQ_TIP[r.req];
        money += tip;
        rnTips += tip;
        rnTipBest = Math.max(rnTipBest, tip);
        moment(tip + 4, "Tip na P" + tip + " mula sa masayang pasahero");
        scoreFares += tip;
        lifeReqOk++;
        String m = r.req == RQ_SLOW ? "Salamat sa dahan-dahang pagmamaneho!" : r.req == RQ_QUIET ? "Salamat, tulog pa rin ang baby!" : "Nakarating nang maaga! Salamat!";
        floatText(jx + 34, JEEP_Y - 60, m.substring(0, m.indexOf('!') + 1) + " +P" + tip, new Color(255, 225, 90));
        say(m + " Tip +P" + tip);
        sfx(0);
    }

    void failRequest(Rider r, String why) {
        if (!reqActive(r)) return;
        r.reqFail = true;
        int pen = RQ_PEN[r.req];
        money = Math.max(0, money - pen);
        lifeReqFail++;
        floatText(jx + 34, JEEP_Y - 60, "Reklamo! -P" + pen, new Color(255, 100, 100));
        say(why + " -P" + pen);
        sfx(5);
    }

    void failRequests(int kind, String why) {
        for (Rider r : seats) if (r != null && !r.cargo && r.req == kind && reqRunning(r)) failRequest(r, why);
    }

    void updateRequests(double dt) {
        // somebody at the shed is waiting for a friend: stay stopped next to the shed
        if (shedWait != null) {
            Shed ns = nearestShed();
            if (!sheds.contains(shedWait) || ns != shedWait) {
                shedWait = null;
                say("Umalis ka na, kaya hindi na nahintay ang kasama.");
            } else if (speed > 1.0) {
                shedWaitT = 0;
                if (msgT <= 0) say("Huwag munang umandar! Hinihintay pa ang kasama.");
            } else {
                shedWaitT += dt;
                if (shedWaitT >= SHED_WAIT) {
                    Shed s = shedWait;
                    shedWait = null;
                    s.waitDone = true;
                    Waiting fr = newWaiting(s.waiter != null ? s.waiter.style : ST_MARKET, s.kind, s.waiter != null ? s.waiter.dest : null);
                    s.people.add(fr);
                    money += 10;
                    scoreFares += 10;
                    floatText(jx, JEEP_Y - 70, "Salamat sa paghihintay! +P10", new Color(255, 225, 90));
                    say("Dumating na ang kasama! Pindutin ang SPACE para pasakayin.");
                    sfx(0);
                }
            }
        }
        for (int i = 0; i < seats.length; i++) {
            Rider r = seats[i];
            if (!reqRunning(r)) continue;
            r.reqT += dt;
            if (r.req == RQ_SLOW) {
                if (speed > SLOW_LIM + 0.4) {
                    r.reqBad += dt;
                    if (r.reqBad > 1.6) { failRequest(r, "Nahilo si pasahero! Masyado kang mabilis."); continue; }
                } else {
                    r.reqBad = Math.max(0, r.reqBad - dt * 0.5);
                }
            } else if (r.req == RQ_FAST && speed >= FAST_MIN) {
                r.reqGood += dt;
            }
            if (r.reqT >= r.reqD || r.wantOff) {
                if (r.req == RQ_FAST && r.reqGood < r.reqD * 0.5) failRequest(r, "Na-late ang pasahero!");
                else completeRequest(r);
            }
        }
    }

    void announceRequests(List<Rider> boarded) {
        int k = 0;
        for (Rider r : boarded) {
            if (!reqActive(r)) continue;
            floatText(jx - 40, JEEP_Y - 90 - k * 18, "Hiling: " + RQ_TITLE[r.req], new Color(150, 225, 255));
            k++;
        }
    }

    double lifeKm() { return lifeDist / KM_PX; }

    void addDemerits(int pts, String why) {
        if (pts <= 0 || school) return;
        int before = demerits;
        demerits = Math.min(DEMERIT_MAX, demerits + pts);
        runDemerits += pts;
        lifeDemerits += pts;
        floatText(jx, JEEP_Y - 110, "+" + pts + " demerit" + (pts > 1 ? "s" : ""), new Color(255, 170, 70));
        if (demerits >= DEMERIT_MAX) {
            licSuspended = true;
            lifeSuspensions++;
            pendingEnd = 1;
            say("LICENSE SUSPENDED! 12/12 demerit points.");
        } else if (demerits >= 9 && before < 9) {
            say(why + " WARNING: " + demerits + "/12 demerits. 12 means suspension!");
        } else {
            say(why + " Demerits: " + demerits + "/" + DEMERIT_MAX);
        }
        save();
    }

    double gasPrice() { return GAS_PRICE * (campaign() && chap == 9 ? 1.4 : 1.0); }
    double speedCap() { double c = overheatT > 0 ? 2.6 : flatT > 0 ? 3.4 : 99; if (campaign()) c = Math.min(c, phase().cap); return c; }

    void updateVehicle(double dt) {
        energy = Math.max(0, energy - dt * 0.40 * (1.15 - 0.3 * famMood() / 100.0) * (speed > 4 ? 1.0 : 0.6));          // the driver gets tired
        if (energy < 30 && !tiredWarned) { tiredWarned = true; say("Pagod ka na, boss! Kumain sa karinderya para lumakas ulit."); }
        if (energy > 45) tiredWarned = false;
        if (tuneT > 0) tuneT -= dt;
        if (speed > 3 && breakEnabled() && flatT <= 0 && overheatT <= 0) {                                              // random breakdowns
            breakT -= dt;
            if (breakT <= 0) randomBreakdown();
        }
        if (flatT > 0) {
            flatT -= dt;
            if (speed > 1) jx += Math.sin(uiClock * 22) * 0.9 * dt * 60;          // the car wobbles on a flat
            if (flatT <= 0) say("The spare tyre is on. Back to normal!");
        }
        if (overheatT > 0) {
            overheatT -= dt;
            heat = Math.max(40, heat - dt * 6);
            if (overheatT <= 0) say("The engine has cooled down.");
        } else if (speed > 7.2) {
            heat += dt * (curCond == C_RAIN || curCond == C_STORM ? 3.0 : 4.2) * (0.5 + 0.5 * breakFactor());
            if (heat >= 100) {
                heat = 100;
                overheatT = 6;
                say("OVERHEATING! Steam from the engine - slow down!");
                sfx(5);
                shake = Math.max(shake, 6);
            }
        } else {
            heat = Math.max(0, heat - dt * (speed < 5 ? 7 : 2.5));
        }
        if (heat > 75 && overheatT <= 0 && !heatWarned) {
            heatWarned = true;
            say("The engine is getting hot! Ease off the gas.");
        }
        if (heat < 50) heatWarned = false;
    }

    void chip(Graphics2D g, int x, int y, int w, String label, double frac, Color c) {
        panel(g, x, y, w, 24);
        text(g, label, x + 8, y + 16, font(Font.BOLD, 11), Color.WHITE);
        if (frac >= 0) bar(g, x + w - 62, y + 9, 54, 6, frac, c);
    }

    void drawTrike(Graphics2D g, Hazard h) {
        Color c = h.variant == 0 ? new Color(60, 120, 200) : h.variant == 1 ? new Color(70, 165, 95) : new Color(232, 140, 48);
        g.setColor(new Color(0, 0, 0, 55));
        g.fillRoundRect(-27, -42, 58, 92, 16, 16);
        g.setColor(new Color(28, 28, 32));                                  // wheels
        g.fillRoundRect(-22, -42, 8, 18, 4, 4);
        g.fillRoundRect(-22, 24, 8, 18, 4, 4);
        g.fillRoundRect(18, 22, 8, 18, 4, 4);
        g.setColor(c.darker());
        g.fillRoundRect(-24, -34, 12, 72, 8, 8);                            // motorcycle
        g.setColor(c);
        g.fillRoundRect(-6, -6, 32, 50, 12, 12);                            // sidecar
        g.setColor(new Color(236, 236, 226));
        g.fillRoundRect(-20, -22, 44, 54, 10, 10);                          // canopy roof
        g.setColor(c.darker());
        g.fillRect(-20, -4, 44, 4);
        boolean on = (int) (uiClock * 3) % 2 == 0;                          // hazard lights
        g.setColor(on ? new Color(255, 170, 30) : new Color(110, 70, 20));
        g.fillOval(-27, -40, 7, 7);
        g.fillOval(21, -40, 7, 7);
        g.fillOval(-27, 36, 7, 7);
        g.fillOval(21, 36, 7, 7);
    }

    void drawCarabao(Graphics2D g, Hazard h) {
        int d = h.dir;
        double step = h.t * (h.scared ? 5 : 3);
        Color fur = new Color(96, 92, 98), dark = new Color(58, 54, 60);
        g.setColor(new Color(0, 0, 0, 60));
        g.fillOval(-44, -15, 88, 40);
        g.setColor(dark);
        for (int i = 0; i < 4; i++) {
            double ph = Math.sin(step + (i % 2) * Math.PI) * 5;
            g.fillOval((int) ((i < 2 ? 24 : -24) * d + ph) - 5, i % 2 == 0 ? -19 : 11, 10, 8);
        }
        g.setStroke(new BasicStroke(4, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g.drawLine(-36 * d, 0, -46 * d, (int) (Math.sin(h.t * 4) * 8));    // tail
        g.setColor(fur);
        g.setStroke(new BasicStroke(1));
        g.fillOval(-38, -17, 76, 34);                                       // body
        g.setColor(dark);
        g.fillOval(-8, -11, 24, 20);
        g.setColor(fur);
        g.fillOval(30 * d - 12, -11, 24, 22);                               // head
        g.setColor(dark);
        g.fillOval(25 * d - 5, -18, 10, 7);
        g.fillOval(25 * d - 5, 11, 10, 7);                                  // ears
        g.setStroke(new BasicStroke(3.5f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g.setColor(new Color(220, 214, 196));                               // horns
        g.drawLine(28 * d, -9, 20 * d, -24);
        g.drawLine(20 * d, -24, 29 * d, -30);
        g.drawLine(28 * d, 9, 20 * d, 24);
        g.drawLine(20 * d, 24, 29 * d, 30);
        g.setStroke(new BasicStroke(1));
        g.setColor(new Color(44, 34, 36));
        g.fillOval(40 * d - 4, -4, 9, 8);                                   // muzzle
    }

    void drawMoto(Graphics2D g, Hazard h) {
        g.rotate(Math.cos(h.t * 1.5 + h.variant) * 0.32);
        g.setColor(new Color(0, 0, 0, 55));
        g.fillOval(-12, -26, 26, 58);
        g.setColor(new Color(28, 28, 32));
        g.fillRoundRect(-3, -26, 6, 54, 3, 3);                              // wheels
        g.setColor(new Color(92, 94, 104));
        g.fillRoundRect(-6, -8, 12, 30, 6, 6);                              // bike
        g.setColor(new Color(40, 40, 46));
        g.fillRect(-13, -14, 26, 3);                                        // handlebar
        g.setColor(h.variant == 0 ? new Color(210, 60, 60) : h.variant == 1 ? new Color(60, 110, 200) : new Color(70, 160, 90));
        g.fillOval(-10, -12, 20, 20);                                       // rider
        g.setColor(h.variant == 0 ? new Color(250, 230, 80) : Color.WHITE);
        g.fillOval(-6, -10, 12, 12);                                        // helmet
        g.setColor(new Color(220, 40, 40));
        g.fillOval(-2, 24, 5, 5);                                           // tail light
    }

    void povHazardExtra(Graphics2D g, Hazard h, double z) {
        double k = pk(z), s = POV_LAT * k;
        double sx = pxs(h.x + roadShift(h.y) - jx, k), gy = pgy(k);
        if (46 * s < 3) return;
        switch (h.type) {
            case HZ_TRIKE: {
                double w = 50 * s, hh = 46 * s;
                Color c = h.variant == 0 ? new Color(60, 120, 200) : h.variant == 1 ? new Color(70, 165, 95) : new Color(232, 140, 48);
                g.setColor(new Color(0, 0, 0, 70));
                g.fillOval((int) (sx - w * 0.6), (int) gy - Math.max(2, (int) (5 * s)), (int) (w * 1.2), Math.max(3, (int) (10 * s)));
                g.setColor(new Color(28, 28, 32));
                g.fillRect((int) (sx - w * 0.42), (int) (gy - 10 * s), Math.max(2, (int) (8 * s)), Math.max(2, (int) (10 * s)));
                g.fillRect((int) (sx + w * 0.3), (int) (gy - 10 * s), Math.max(2, (int) (8 * s)), Math.max(2, (int) (10 * s)));
                g.setColor(c);
                g.fillRoundRect((int) (sx - w / 2), (int) (gy - hh * 0.72), (int) w, (int) (hh * 0.6), 8, 8);
                g.setColor(new Color(236, 236, 226));
                g.fillRoundRect((int) (sx - w / 2), (int) (gy - hh), (int) w, (int) (hh * 0.3), 8, 8);
                g.setColor(new Color(255, 215, 90));
                g.fillRect((int) (sx - w * 0.3), (int) (gy - hh * 0.58), (int) (w * 0.6), Math.max(2, (int) (hh * 0.18)));
                boolean on = (int) (uiClock * 3) % 2 == 0;
                g.setColor(on ? new Color(255, 170, 30) : new Color(110, 70, 20));
                int d = Math.max(3, (int) (7 * s));
                g.fillOval((int) (sx - w / 2) - d / 2, (int) (gy - hh * 0.55), d, d);
                g.fillOval((int) (sx + w / 2) - d / 2, (int) (gy - hh * 0.55), d, d);
                break;
            }
            case HZ_CARABAO: {
                double bw = 86 * s, bh = 38 * s;
                int d = h.dir;
                double step = h.t * (h.scared ? 5 : 3);
                Color fur = new Color(96, 92, 98), dark = new Color(58, 54, 60);
                int by = (int) (gy - bh * 1.9);
                g.setColor(new Color(0, 0, 0, 70));
                g.fillOval((int) (sx - bw * 0.55), (int) gy - Math.max(2, (int) (5 * s)), (int) (bw * 1.1), Math.max(3, (int) (10 * s)));
                g.setStroke(new BasicStroke((float) Math.max(2, 9 * s), BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
                g.setColor(dark);
                for (int i = 0; i < 4; i++) {
                    double lx = sx + (i < 2 ? 0.3 : -0.3) * bw;
                    g.drawLine((int) lx, by + (int) (bh * 0.8), (int) (lx + Math.sin(step + (i % 2) * Math.PI) * 5 * s), (int) gy);
                }
                g.setStroke(new BasicStroke((float) Math.max(1.5, 4 * s), BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
                g.drawLine((int) (sx - d * bw * 0.48), by + (int) (bh * 0.2), (int) (sx - d * bw * 0.62), by + (int) (bh * 0.9));
                g.setStroke(new BasicStroke(1));
                g.setColor(fur);
                g.fillOval((int) (sx - bw / 2), by, (int) bw, (int) (bh * 1.05));
                g.fillOval((int) (sx + d * bw * 0.42 - bh * 0.5), by - (int) (bh * 0.1), (int) bh, (int) (bh * 0.85));
                g.setStroke(new BasicStroke((float) Math.max(1.5, 4 * s), BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
                g.setColor(new Color(220, 214, 196));
                g.drawLine((int) (sx + d * bw * 0.42), by, (int) (sx + d * bw * 0.3), by - (int) (bh * 0.45));
                g.drawLine((int) (sx + d * bw * 0.3), by - (int) (bh * 0.45), (int) (sx + d * bw * 0.45), by - (int) (bh * 0.55));
                g.setStroke(new BasicStroke(1));
                break;
            }
            default: {                                                     // motorcycle seen from behind
                g.setColor(new Color(0, 0, 0, 70));
                g.fillOval((int) (sx - 14 * s), (int) gy - Math.max(2, (int) (4 * s)), (int) (28 * s), Math.max(3, (int) (8 * s)));
                g.setColor(new Color(28, 28, 32));
                g.fillRoundRect((int) (sx - 3 * s), (int) (gy - 24 * s), Math.max(2, (int) (6 * s)), (int) (24 * s), 3, 3);
                g.setColor(new Color(92, 94, 104));
                g.fillRoundRect((int) (sx - 7 * s), (int) (gy - 32 * s), Math.max(3, (int) (14 * s)), (int) (20 * s), 5, 5);
                g.setColor(h.variant == 0 ? new Color(210, 60, 60) : h.variant == 1 ? new Color(60, 110, 200) : new Color(70, 160, 90));
                g.fillOval((int) (sx - 11 * s), (int) (gy - 62 * s), Math.max(3, (int) (22 * s)), (int) (32 * s));
                g.setColor(h.variant == 0 ? new Color(250, 230, 80) : Color.WHITE);
                g.fillOval((int) (sx - 7 * s), (int) (gy - 76 * s), Math.max(3, (int) (14 * s)), Math.max(3, (int) (15 * s)));
                g.setColor(new Color(220, 40, 40));
                g.fillOval((int) (sx - 2 * s), (int) (gy - 20 * s), Math.max(2, (int) (5 * s)), Math.max(2, (int) (4 * s)));
                break;
            }
        }
    }

    void radioSay(String text) {
        radioText = text;
        radioShow = 7.5;
        radioCool = 12;
        playAsync(JeepneyRush::radioJingle, 0.5);
    }

    String hazardReport(Hazard h) {
        String side = h.x < 560 ? " sa kaliwang lane" : h.x < 700 ? " sa gitna" : " sa kanang lane";
        switch (h.type) {
            case HZ_POTHOLE: return "Traffic update: may butas" + side + " sa unahan. Lumihis o bagalan!";
            case HZ_DEBRIS: return "Traffic update: may nahulog na kargamento" + side + ". Iwasan ito!";
            case HZ_TRIKE: return "Traffic update: may tricycle na nasiraan" + side + ". Mag-ingat sa paglampas!";
            case HZ_DOG: return "Balita: may asong gala na tatawid sa unahan. Preno agad, o busina para tumakbo!";
            case HZ_CHICKS: return "Balita: may mga manok na tumatawid sa kalsada. Dahan-dahan po!";
            case HZ_CARABAO: return "Balita: may kalabaw na dahan-dahang tumatawid. Huwag mainip, tsuper!";
            default: return "Traffic update: may motor na paliko-liko sa unahan. Bantayan ang kalsada!";
        }
    }

    String pickRadioLine() {
        List<String> pool = new ArrayList<>();
        Hazard ahead = null;                                       // the nearest hazard that has not appeared on screen yet
        for (Hazard h : hazards) if (!h.gone && h.y < 40 && (ahead == null || h.y > ahead.y)) ahead = h;
        if (ahead != null) for (int i = 0; i < 3; i++) pool.add(hazardReport(ahead));
        for (Ev e : evs) {
            if (e.type == EV_FLOOD) pool.add("Traffic update: may baha sa isang bahagi ng kalsada. Dahan-dahan sa tubig, mga tsuper!");
            else if (e.type == EV_WORKS) pool.add("Traffic update: may road works sa unahan. Lumipat ng lane kung kailangan.");
            else if (e.type == EV_FUNERAL) pool.add("Paalala: may prusisyon ng libing. Bawal bumusina, mga kabayan.");
        }
        if (curCond == C_RAIN || curCond == C_STORM) pool.add("Weather update: umuulan! Madulas ang kalsada at mas mahaba ang preno.");
        else if (curCond == C_FOG) pool.add("Weather update: makapal ang hamog. Bagalan at mag-ingat sa unahan!");
        else pool.add("Weather update: maaliwalas ang langit. Magandang araw para sa biyahe!");
        if (demerits >= 7) pool.add("Paalala mula sa LTO: sa 12 demerit points, suspendido ang lisensya. Ingat po, tsuper!");
        if (fuel < fuelCap * 0.3) pool.add("Tip ng DJ: paubos na ang gas? Hanapin ang pinakamalapit na gasolinahan.");
        if (flatT > 0) pool.add("Tip ng DJ: pumutok ang gulong? Hanapin ang vulcanizing ni Mang Tonyo sa tabi ng kalsada.");
        if (energy < 40) pool.add("Tip ng DJ: pagod ka na ba, boss? May karinderya sa tabi ng kalsada - kain muna!");
        for (int i = 0; i < 3; i++) pool.add(RADIO_DJ[rnd.nextInt(RADIO_DJ.length)]);
        return pool.get(rnd.nextInt(pool.size()));
    }

    void updateRadio(double dt) {
        radioShow = Math.max(0, radioShow - dt);
        radioCool -= dt;
        if (!radioOn) return;
        radioT -= dt;
        if (radioT > 0 || radioCool > 0) return;
        radioT = 26 + rnd.nextDouble() * 18;
        radioSay(pickRadioLine());
    }
}
