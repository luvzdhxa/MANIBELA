import java.awt.*;
import java.awt.geom.*;

abstract class TrafficEvents extends TerminalPay {

    // ---- forward declarations: called from this layer (or lower), implemented in a layer further up the chain
    abstract int light(Inter in);   // -> RunFlow
    abstract int cwLight(Crosswalk cw);   // -> RunFlow


    /** Safe speed so that a vehicle can still stop within `gap` pixels while the thing ahead moves at vLead. */
    double envelope(double vLead, double gap) { return vLead + Math.sqrt(2 * 0.12 * Math.max(0, gap)); }

    /** Other drivers obey the traffic lights, give way to pedestrians and keep a safe distance. */
    void aiCars(double f) {
        for (Car c : cars) {
            if (c.type == 2) continue;
            if (c.tx == 0) c.tx = c.x;
            double allowed = c.vt;
            double front = c.opp ? c.y + c.h / 2.0 : c.y - c.h / 2.0;
            // stop lines at intersections (red, or yellow when there is still room to stop)
            for (Inter in : inters) {
                int ls = light(in);
                double line = c.opp ? in.y - 104 : in.y + 104;
                double dist = c.opp ? line - front : front - line;
                if (dist < -2) continue;                       // already past the line: clear the junction
                if (ls == 2 || (ls == 1 && dist > 38)) allowed = Math.min(allowed, envelope(0, dist - 5));
            }
            // pedestrian lanes away from junctions: red light or people on the crossing
            for (Crosswalk cw : cws) {
                if (cw.in != null) continue;
                double line = c.opp ? cw.y - 40 : cw.y + 40;
                double dist = c.opp ? line - front : front - line;
                if (dist < -2) continue;
                boolean pedsOn = false;
                for (Ped pd : cw.peds) if (pd.x > ROAD_L - 10 && pd.x < ROAD_R + 10) pedsOn = true;
                if (cwLight(cw) == 2 || pedsOn) allowed = Math.min(allowed, envelope(0, dist - 5));
            }
            // vehicle in front of me (same lane)
            double leaderV = -1, gapL = 1e9;
            for (Car o : cars) {
                if (o == c || o.type == 2 || o.opp != c.opp || Math.abs(o.x - c.x) > 40) continue;
                double gap = c.opp ? (o.y - o.h / 2.0) - (c.y + c.h / 2.0) : (c.y - c.h / 2.0) - (o.y + o.h / 2.0);
                if (gap >= -4 && gap < gapL) { gapL = gap; leaderV = o.v; }
            }
            if (!c.opp) {                                       // roadworks: the closed lane ends at the cones
                for (Ev e : evs) {
                    if (e.type != EV_WORKS || (Math.abs(c.x - LANE_X[e.lane]) >= 45 && Math.abs(c.tx - LANE_X[e.lane]) >= 45)) continue;
                    double gap = (c.y - c.h / 2.0) - (e.y + e.half + 270);
                    if (gap >= -4 && gap < gapL) { gapL = gap; leaderV = 0; }
                }
            }
            // the player's jeepney is in my lane and I am behind it
            double jeepGap = 1e9;
            if (!c.opp) {
                double jrear = JEEP_Y + 55, cxs = c.x + roadShift(c.y), cf = c.y - c.h / 2.0;
                if (cf >= jrear - 4 && Math.abs(cxs - jx) < 52) jeepGap = cf - jrear;
            }
            // drivers switch lane instead of running into a slow or stopped vehicle (or the jeepney)
            c.lcT -= f / 60.0;
            scanHazards(c);                                     // potholes / debris: swerve around them; animals: stop
            boolean blocked = !c.opp && ((leaderV >= 0 && gapL < 280 && leaderV < c.vt - 0.3) || jeepGap < 280);
            if (hzGap < 400 && hzType <= HZ_TRIKE) blocked = true;
            if (blocked && !c.funeral && c.lcT <= 0 && Math.abs(c.tx - c.x) < 3) changeLane(c);
            c.x += clamp(c.tx - c.x, -3.2 * f, 3.2 * f);
            scanHazards(c);                                     // (again, the lane may just have changed)
            if (hzGap < 400) allowed = Math.min(allowed, envelope(0, hzGap - 36));      // cannot get around it: stop short, never drive through
            // ...and only brake if they cannot get around
            if (leaderV >= 0 && gapL < 300) allowed = Math.min(allowed, envelope(leaderV, gapL - 26));
            if (jeepGap < 300) allowed = Math.min(allowed, envelope(speed, jeepGap - 26));
            double dv = allowed - c.v;
            c.brake = dv < -0.03 || (c.v < 0.05 && allowed < c.vt);
            if (dv < 0) c.v += Math.max(dv, -0.45 * f); else c.v += Math.min(dv, 0.07 * f);
            if (c.v < 0) c.v = 0;
        }
    }

    /** Move a same-direction car into the other lane if it is free and clear of the jeepney. */
    void changeLane(Car c) {
        double altX = c.opp ? (c.tx > 500 ? LANE_X[0] : LANE_X[1]) : (c.tx > 740 ? LANE_X[2] : LANE_X[3]);
        double sh = roadShift(c.y);
        if (Math.abs(c.y - JEEP_Y) < 330 && Math.abs(altX + sh - jx) < 72) return;
        for (Car o : cars) {
            if (o == c || o.opp != c.opp) continue;
            if (Math.abs(o.tx - altX) < 45 || Math.abs(o.x - altX) < 45) {
                if (Math.abs(o.y - c.y) < o.h / 2.0 + c.h / 2.0 + 70) return;
            }
        }
        for (Hazard hz : hazards) {                              // never swerve into another hazard
            if (!hz.gone && Math.abs(hz.x - altX) < hz.w / 2.0 + c.w / 2.0 + 10 && Math.abs(hz.y - c.y) < 300) return;
        }
        c.tx = altX;
        c.lcT = 2.5;
    }

    void hit(double ox, String text) {
        double bt = bumpTime();
        lifeCrashes++;
        timeLeft -= bt;
        speed = Math.max(1.0, speed * 0.35);
        invul = 1.6;
        shake = 14;
        jx += (jx >= ox ? 1 : -1) * 50;
        String t = String.format("%.1f", bt);
        say(text + " -" + t + "s");
        floatText(jx, JEEP_Y - 70, "-" + t + "s", new Color(255, 90, 90));
        sfx(2);
        sfx(3);
        dropHangers(0.55, "Nahulog ang nakasabit sa banggaan!");
    }

    boolean hasExpenses() { return mode != Mode.ENDLESS && !(mode == Mode.STORY && CHAPS[chap].noBills); }

    int billAmt(int i) { return round5(target() * BILL_PCT[i]); }

    int expensesTotal() {
        int s = 0;
        for (int i = 0; i < 4; i++) s += billAmt(i);
        return s;
    }

    /** called when a run ends: boundary, bills and old utang are paid out of what was earned */
    void settleDay() {
        ledShow = hasExpenses();
        ledEarned = (int) money;
        ledDisc = (int) discGiven;
        ledDebtOld = debt;
        ledDebtPaid = 0;
        ledTake = ledEarned;
        ledDebtNew = 0;
        if (!ledShow) return;                          // endless mode is free play
        int rem = ledEarned, unpaid = 0;
        for (int i = 0; i < 4; i++) {
            ledAmt[i] = billAmt(i);
            ledPaid[i] = Math.min(rem, ledAmt[i]);
            rem -= ledPaid[i];
            unpaid += ledAmt[i] - ledPaid[i];
        }
        ledDebtPaid = Math.min(rem, debt);
        rem -= ledDebtPaid;
        unpaid += debt - ledDebtPaid;
        ledTake = rem;
        ledDebtNew = Math.min(DEBT_CAP, unpaid);
        debt = ledDebtNew;
    }

    String discSay() {
        if (payRider == null || payRider.disc == 0) return "";
        return payRider.disc == 1 ? "Estudyante po ako, may discount. " : payRider.disc == 2 ? "Senior citizen po ako, may discount. " : "PWD po ako, may discount. ";
    }

    double routeKm() { return mode == Mode.STORY ? lvKm(CHAPS[chap].lvl) : mode == Mode.RUSH ? lvKm(30) : lvKm(level); }

    double routeLen() { return routeKm() * KM_PX; }

    void updateRoute(double dt) {
        if (hasExpenses()) {
            int need = expensesTotal();
            if (!expensesHit && money >= need) {
                expensesHit = true;
                moment(11, "Bayad na agad ang boundary at bills!");
                floatText(jx, JEEP_Y - 100, "Bayad na ang boundary + bills!", new Color(255, 225, 100));
                say("Bayad na ang boundary at bills! Ang kikitain mo mula ngayon ay iuuwi mo na.");
                sfx(0);
            } else if (expensesHit && money < need - 15) {
                expensesHit = false;
            }
        }
        if (mode == Mode.ENDLESS) return;
        double len = routeLen();
        int lapNow = (int) (scroll / len);
        double pos = (scroll % len) / len;
        if (lapNow == lap) {
            for (int i = 0; i < LANDMARK.length - 1; i++) {
                double f = (i + 1.0) / LANDMARK.length;
                if (lastPos < f && pos >= f) floatText(jx, JEEP_Y - 120, LANDMARK[i], new Color(190, 235, 255));
            }
        }
        lastPos = pos;
        if (pos > 0.92 && termLap != lap && terms.isEmpty() && spawnTerminal(-230)) termLap = lap;   // the route ends at a terminal
        if (lapNow > lap) {
            lap = lapNow;
            say("Narating mo ang dulo ng ruta! Biyahe #" + (lap + 1) + " na.");
            floatText(jx, JEEP_Y - 100, "Biyahe #" + (lap + 1), new Color(255, 225, 100));
            sfx(1);
        }
    }

    /** the same-direction lane (2 or 3) the jeepney is closest to */
    int jeepLane() {
        double sh = roadShift(JEEP_Y);
        return Math.abs(LANE_X[2] + sh - jx) <= Math.abs(LANE_X[3] + sh - jx) ? 2 : 3;
    }

    boolean worksBlocks(int lane, double y) {
        for (Ev e : evs) {
            if (e.type == EV_WORKS && e.lane == lane && e.y - e.half - 300 < y + 450 && e.y + e.half + 300 > y - 750) return true;
        }
        return false;
    }

    boolean funeralNear() {
        for (Car c : cars) if (c.funeral && Math.abs(c.y - JEEP_Y) < 560) return true;
        return false;
    }

    Ev ambulance() {
        for (Ev e : evs) if (e.type == EV_AMBU) return e;
        return null;
    }

    boolean spawnEvent() {
        boolean wet = curCond == C_RAIN || curCond == C_STORM;
        double r = rnd.nextDouble();
        int type = wet ? (r < 0.38 ? EV_FLOOD : r < 0.62 ? EV_WORKS : r < 0.82 ? EV_AMBU : EV_FUNERAL)
                : (r < 0.10 ? EV_FLOOD : r < 0.45 ? EV_WORKS : r < 0.75 ? EV_AMBU : EV_FUNERAL);
        Ev e = new Ev();
        e.type = type;
        switch (type) {
            case EV_FLOOD:
                if (nearFeature(-470, 140)) return false;
                e.y = -470;
                e.half = 130;
                say("BABALA: may baha sa unahan! Bagalan, mamamatay ang makina kapag mabilis ka.");
                break;
            case EV_WORKS:
                if (nearFeature(-560, 140)) return false;
                e.lane = 2 + rnd.nextInt(2);
                e.y = -560;
                e.half = 100;
                e.cx = new double[]{-38, 0, 38, 0, 0, 0};
                e.cy = new double[]{114, 114, 114, 160, 210, 260};
                e.gone = new boolean[6];
                say("BABALA: roadworks sa " + (e.lane == 2 ? "kaliwang" : "kanang") + " lane! Lumipat ng lane.");
                break;
            case EV_AMBU:
                e.lane = jeepLane();
                e.x = LANE_X[e.lane];
                e.y = H + 700;
                say("AMBULANSYA sa likod! Lumipat ng lane at magbigay-daan.");
                break;
            default: {
                int lane = 2 + rnd.nextInt(2);
                for (Car c : cars) {
                    if (!c.opp && (Math.abs(c.x - LANE_X[lane]) < 45 || Math.abs(c.tx - LANE_X[lane]) < 45) && c.y > -950 && c.y < 160) return false;
                }
                if (nearFeature(-320, 230)) return false;
                Color[] mc = {FUNERAL_COL, new Color(44, 44, 54), new Color(232, 232, 236), FUNERAL_COL};
                for (int i = 0; i < 4; i++) {
                    Car c = new Car();
                    c.x = LANE_X[lane];
                    c.tx = c.x;
                    c.opp = false;
                    c.y = -150 - i * 108;
                    c.type = 0;
                    c.w = i == 0 ? 54 : 50;
                    c.h = i == 0 ? 112 : 96;
                    c.v = 2.7;
                    c.vt = 2.7;
                    c.c = mc[i];
                    c.variant = rnd.nextInt(3);
                    c.funeral = true;
                    cars.add(c);
                }
                say("LIBING sa unahan. Dahan-dahan lang at huwag bumusina, may multa sa walang galang.");
                break;
            }
        }
        evs.add(e);
        return true;
    }

    void updateEvents(double dt, double f) {
        evT -= dt;
        if (evT <= 0) {
            if (evs.isEmpty() && spawnEvent()) evT = Math.max(11, 26 - level * 0.12) + rnd.nextDouble() * 12;
            else evT = 2.5;
        }
        for (java.util.Iterator<Ev> it = evs.iterator(); it.hasNext(); ) {
            Ev e = it.next();
            e.t += dt;
            boolean done;
            switch (e.type) {
                case EV_FLOOD: done = updateFlood(e, f); break;
                case EV_WORKS: done = updateWorks(e, f); break;
                case EV_AMBU: done = updateAmbulance(e, dt, f); break;
                default:
                    done = true;
                    for (Car c : cars) if (c.funeral) done = false;
                    break;
            }
            if (done) it.remove();
        }
    }

    boolean updateFlood(Ev e, double f) {
        e.y += speed * f;
        boolean in = Math.abs(e.y - JEEP_Y) < e.half + 25;
        if (in) {
            if (!e.inside) {
                e.inside = true;
                if (speed > 6.2 && !e.failed) {
                    e.failed = true;
                    speed = 0.6;
                    timeLeft -= 4;
                    shake = 14;
                    sfx(2);
                    say("NAMATAY ANG MAKINA SA BAHA! -4s  (bagalan sa baha: 6 pababa)");
                    floatText(jx, JEEP_Y - 70, "-4s", new Color(255, 90, 90));
                    dropHangers(0.5, "Nalaglag ang nakasabit sa tilamsik ng baha!");
                } else {
                    floatText(jx, JEEP_Y - 70, "Dahan-dahan...", new Color(150, 220, 255));
                }
            }
            if (speed > 4.4) speed -= (speed - 4.4) * 0.05 * f;
        } else if (e.inside && !e.paid) {
            e.paid = true;
            if (!e.failed) {
                money += 10;
                floatText(jx, JEEP_Y - 70, "Ligtas sa baha! +P10", new Color(255, 215, 60));
            }
        }
        return e.y > H + e.half + 120;
    }

    boolean updateWorks(Ev e, double f) {
        e.y += speed * f;
        double lx = LANE_X[e.lane] + roadShift(e.y);
        Rectangle2D jr = new Rectangle2D.Double(jx - 24, JEEP_Y - 50, 48, 100);
        for (int i = 0; i < e.cx.length; i++) {
            if (e.gone[i]) continue;
            double cyw = e.y + e.cy[i], cxw = LANE_X[e.lane] + e.cx[i] + roadShift(cyw);
            if (jr.intersects(new Rectangle2D.Double(cxw - 9, cyw - 9, 18, 18))) {
                e.gone[i] = true;
                timeLeft -= 1;
                speed *= 0.85;
                shake = Math.max(shake, 6);
                floatText(cxw, JEEP_Y - 60, "Tinamaan ang cone! -1s", new Color(255, 160, 60));
                sfx(2);
            }
        }
        if (jr.intersects(new Rectangle2D.Double(lx - 54, e.y - e.half, 108, e.half * 2))) {
            if (invul <= 0) hit(lx, "ARAY! Bumangga ka sa roadworks!");
            double side = e.lane == 3 ? -1 : (jx >= lx ? 1 : -1);
            jx = lx + side * 80;
        }
        return e.y > H + e.half + 320;
    }

    boolean updateAmbulance(Ev e, double dt, double f) {
        double av = Math.max(speed + 3.2, 6.5);
        e.y += (speed - av) * f;
        // while still far behind us, pick whichever lane is clear
        int other = e.lane == 2 ? 3 : 2;
        boolean blocked = false, otherBlocked = false;
        for (Car c : cars) {
            if (c.opp || c.y > e.y || e.y - c.y > 150 + c.h / 2.0) continue;
            if (Math.abs(c.x - LANE_X[e.lane]) < 45) blocked = true;
            if (Math.abs(c.x - LANE_X[other]) < 45) otherBlocked = true;
        }
        for (Hazard hz : hazards) {
            if (hz.gone || hz.type > HZ_TRIKE || hz.y > e.y || e.y - hz.y > 150 + hz.h / 2.0) continue;
            if (Math.abs(hz.x - LANE_X[e.lane]) < 50) blocked = true;
            if (Math.abs(hz.x - LANE_X[other]) < 50) otherBlocked = true;
        }
        if (blocked && !otherBlocked && e.y > JEEP_Y + 450) e.lane = other;
        e.x += clamp(LANE_X[e.lane] - e.x, -3.2 * f, 3.2 * f);
        // traffic ahead of the ambulance moves over
        for (Car c : cars) {
            if (c.opp || c.y > e.y || e.y - c.y > 420) continue;
            if ((Math.abs(c.x - e.x) < 45 || Math.abs(c.tx - e.x) < 45) && c.lcT <= 0 && Math.abs(c.tx - c.x) < 3) changeLane(c);
        }
        evSirenT -= dt;
        if (evSirenT <= 0 && e.y < H + 760) {
            evSirenT = 0.55;
            sirenFlip = !sirenFlip;
            if (sirenFlip) tone(820, 640, 0.26, 0.13, 1); else tone(640, 820, 0.26, 0.13, 1);
        }
        double ex = e.x + roadShift(e.y);
        if (!e.failed && !e.paid && e.y <= JEEP_Y + 118 && e.y >= JEEP_Y - 70 && Math.abs(ex - jx) < 56) {
            e.failed = true;
            hit(ex, "ARAY! Hindi ka nagbigay-daan sa ambulansya!");
            violation("Hindi nagbigay-daan sa ambulansya!", 100);
        } else if (!e.failed && !e.paid && e.y < JEEP_Y - 90) {
            e.paid = true;
            money += 20;
            floatText(jx, JEEP_Y - 70, "Salamat po! +P20", new Color(255, 215, 60));
            say("Nagbigay-daan ka sa ambulansya. Salamat po! +P20");
        }
        return e.y < -420;
    }

    int pickHazardType() {
        boolean wet = curCond == C_RAIN || curCond == C_STORM;
        double[] wgt = {wet ? 55 : 40, level >= 8 ? 18 : 0, level >= 6 ? 14 : 0, level >= 4 ? 22 : 0, level >= 2 ? 20 : 0, level >= 10 ? 10 : 0, level >= 7 ? 14 : 0};
        double sum = 0;
        for (double d : wgt) sum += d;
        double r = rnd.nextDouble() * sum;
        for (int i = 0; i < NHZ; i++) {
            if (r < wgt[i]) return i;
            r -= wgt[i];
        }
        return HZ_POTHOLE;
    }

    boolean spawnHazard() {
        double y = -330;
        if (nearFeature(y, 90)) return false;
        for (Hazard o : hazards) if (!o.gone && Math.abs(o.y - y) < 280) return false;
        int type = pickHazardType();
        Hazard h = new Hazard();
        h.type = type;
        h.y = y;
        h.variant = rnd.nextInt(3);
        if (type == HZ_POTHOLE || type == HZ_DEBRIS || type == HZ_TRIKE) {
            int lane = rnd.nextDouble() < 0.7 ? 2 + rnd.nextInt(2) : rnd.nextInt(2);
            if (lane >= 2 && worksBlocks(lane, y)) lane = lane == 2 ? 3 : 2;
            h.x = LANE_X[lane] + rnd.nextInt(31) - 15;
            h.w = type == HZ_POTHOLE ? 54 : type == HZ_TRIKE ? 52 : 46;
            h.h = type == HZ_POTHOLE ? 38 : type == HZ_TRIKE ? 86 : 36;
            for (Car c : cars) {                                // never appear underneath a car
                if (Math.abs(c.x - h.x) < (c.w + h.w) / 2.0 + 10 && Math.abs(c.y - y) < (c.h + h.h) / 2.0 + 60) return false;
            }
        } else if (type == HZ_MOTO) {
            for (Car c : cars) if (Math.abs(c.y - y) < c.h / 2.0 + 120) return false;
            h.bx = LANE_X[2] + 60;                              // weaves around the line between the two lanes
            h.x = h.bx;
            h.v = 3.0 + rnd.nextDouble() * 1.5;
            h.w = 30;
            h.h = 56;
        } else {
            for (Car c : cars) if (Math.abs(c.y - y) < c.h / 2.0 + 90) return false;     // not beside a car: they would walk through it
            h.dir = rnd.nextDouble() < 0.6 ? -1 : 1;           // mostly from the kerb on the jeepney's side
            h.x = h.dir < 0 ? ROAD_R + 26 : ROAD_L - 26;
            if (type == HZ_DOG) {
                h.v = 2.7;
                h.w = 38;
                h.h = 24;
            } else if (type == HZ_CARABAO) {
                h.v = 0.95;
                h.w = 88;
                h.h = 44;
            } else {
                int n = 3 + rnd.nextInt(2);
                h.v = 1.25;
                h.ox = new double[n];
                h.oy = new double[n];
                for (int i = 0; i < n; i++) {
                    h.ox[i] = (i - (n - 1) / 2.0) * 22;
                    h.oy[i] = rnd.nextInt(25) - 12;
                }
                h.w = (n - 1) * 22 + 20;
                h.h = 44;
            }
        }
        hazards.add(h);
        if (!hzHinted[type]) {
            hzHinted[type] = true;
            say(HZ_HINT[type]);
        }
        if (radioOn && radioCool <= 0 && rnd.nextDouble() < 0.5) radioSay(hazardReport(h));     // the DJ warns about it early
        return true;
    }

    void updateHazards(double dt, double f) {
        hazT -= dt;
        if (hazT <= 0) {
            double gap = Math.max(5.5, 15 - level * 0.07) / (mode == Mode.RUSH ? 1.3 : 1.0);
            hazT = spawnHazard() ? gap + rnd.nextDouble() * 6 : 1.5;
        }
        Rectangle2D jr = new Rectangle2D.Double(jx - 24, JEEP_Y - 50, 48, 100);
        for (Hazard h : hazards) {
            h.y += (h.type == HZ_MOTO ? speed - h.v : speed) * f;
            h.t += dt;
            if (isCrosser(h.type)) {                            // animals keep crossing, and run faster when scared
                double sp = h.v * (h.scared ? (h.type == HZ_CARABAO ? 1.5 : 1.9) : 1.0);
                if (h.type == HZ_DOG) sp *= 0.8 + 0.35 * Math.sin(h.t * 3.1);
                h.x += h.dir * sp * f;
                if (h.x < ROAD_L - 90 || h.x > ROAD_R + 90) h.gone = true;
            } else if (h.type == HZ_MOTO) {                     // the motorcycle weaves from side to side
                h.x = h.bx + Math.sin(h.t * 1.5 + h.variant) * 52;
            }
            if (!h.counted && h.y > JEEP_Y + 90) {
                h.counted = true;
                if (!h.hit) { lifeDodged++; moment(4 + (int) speed, "Nakaiwas sa panganib sa kalsada nang mabilis ang takbo!"); }
            }
            if (h.gone || h.hit) continue;
            double hx = h.x + roadShift(h.y);
            double in = h.type == HZ_POTHOLE ? 8 : 4;
            if (jr.intersects(new Rectangle2D.Double(hx - h.w / 2 + in, h.y - h.h / 2 + in, h.w - 2 * in, h.h - 2 * in))) hazardHit(h, hx);
        }
        hazards.removeIf(h -> h.y > H + 160 || h.y < -760 || h.gone);
    }

    void hazardHit(Hazard h, double hx) {
        switch (h.type) {
            case HZ_POTHOLE: {
                h.hit = true;
                if (speed <= 3.5) {
                    floatText(jx, JEEP_Y - 60, "Dahan-dahan sa butas", new Color(150, 220, 255));
                    tone(140, 90, 0.12, 0.25, 2);
                    break;
                }
                lifeHazHit++;
                double lost = (0.5 + speed * 0.1) * (1 - 0.25 * up[3]);
                String ls = String.format("%.1f", lost);
                timeLeft -= lost;
                say("BUTAS! Tumalbog ang jeep! -" + ls + "s");
                floatText(jx, JEEP_Y - 70, "-" + ls + "s", new Color(255, 90, 90));
                dropHangers(0.12 + 0.04 * speed, "Nalaglag ang nakasabit sa lubak!");
                if (speed >= 6.5 && flatT <= 0 && rnd.nextDouble() < 0.4 * breakFactor()) {
                    flatT = 12;
                    wantKind = 1;
                    shopT = Math.min(shopT, 3.0);
                    say("FLAT TYRE! Top speed is limited - a vulcanizing shop can fix it.");
                }
                speed *= 0.6;
                shake = Math.max(shake, 11);
                sfx(2);
                failRequests(RQ_SLOW, "Nauntog ang pasahero sa butas!");
                break;
            }
            case HZ_DEBRIS:
                if (invul > 0) return;
                h.hit = true;
                h.gone = true;
                lifeHazHit++;
                hit(hx, "ARAY! Nabangga sa nahulog na kargamento!");
                break;
            case HZ_DOG:
                if (invul > 0) return;
                h.hit = true;
                h.scared = true;
                lifeHazHit++;
                lifeAnimals++;
                money = Math.max(0, money - 20);
                timeLeft -= bumpTime();
                speed = Math.max(0.8, speed * 0.4);
                invul = 1.6;
                shake = 14;
                say("NASAGASAAN MO ANG ASO! -P20");
                floatText(jx, JEEP_Y - 70, "-P20", new Color(255, 90, 90));
                sfx(2);
                tone(620, 240, 0.18, 0.3, 1);
                violation("Nakasagasa ng hayop!", 60);
                addDemerits(2, "Ran over a dog.");
                break;
            case HZ_TRIKE:
                if (invul > 0) return;
                h.hit = true;
                lifeHazHit++;
                hit(hx, "ARAY! Nabangga sa nasirang tricycle!");
                break;
            case HZ_CARABAO:
                if (invul > 0) return;
                h.hit = true;
                h.scared = true;
                lifeHazHit++;
                lifeAnimals++;
                money = Math.max(0, money - 50);
                timeLeft -= bumpTime() + 1;
                speed = Math.max(0.5, speed * 0.25);
                invul = 2.0;
                shake = 18;
                addDemerits(3, "Hit a carabao.");
                say("NASAGASAAN MO ANG KALABAW! -P50");
                floatText(jx, JEEP_Y - 70, "-P50", new Color(255, 90, 90));
                sfx(2);
                tone(110, 70, 0.3, 0.35, 1);
                violation("Nakasagasa ng hayop!", 120);
                break;
            case HZ_MOTO:
                if (invul > 0) return;
                h.hit = true;
                lifeHazHit++;
                hit(hx, "ARAY! Nabangga mo ang motor!");
                addDemerits(1, "Hit a motorcycle.");
                break;
            default:
                if (invul > 0) return;
                h.hit = true;
                h.scared = true;
                h.v *= 1.6;
                lifeHazHit++;
                lifeAnimals++;
                money = Math.max(0, money - 15);
                timeLeft -= 1;
                speed = Math.max(0.8, speed * 0.6);
                invul = 0.8;
                shake = 8;
                addDemerits(1, "Ran over a chicken.");
                say("Nasagasaan ang manok! Tinola ang hapunan! -P15");
                floatText(jx, JEEP_Y - 70, "-P15", new Color(255, 90, 90));
                sfx(2);
                break;
        }
    }

    /** nearest hazard in this car's path: sets hzGap (1e9 if none) and hzType */
    void scanHazards(Car c) {
        hzGap = 1e9;
        hzType = HZ_POTHOLE;
        double front = c.opp ? c.y + c.h / 2.0 : c.y - c.h / 2.0;
        for (Hazard h : hazards) {
            if (h.gone) continue;
            double span = h.w / 2.0 + c.w / 2.0 + 6;
            double lat = Math.min(Math.abs(h.x - c.x), Math.abs(h.x - c.tx));      // mid-swerve cars still count until they are clear
            boolean in = lat < span;
            if (!in && isCrosser(h.type) && h.dir * (c.tx - h.x) > 0 && lat < span + 90) in = true;   // an animal about to step into my lane
            if (!in) continue;
            double gap = c.opp ? (h.y - h.h / 2.0) - front : front - (h.y + h.h / 2.0);
            if (gap < -4 || gap >= hzGap) continue;
            hzGap = gap;
            hzType = h.type;
        }
    }

    /** scare nearby animals (the horn makes them run) */
    void scareAnimals() {
        boolean any = false;
        for (Hazard h : hazards) {
            if (!isCrosser(h.type) || h.gone || h.scared || h.y > JEEP_Y - 20 || h.y < JEEP_Y - 720) continue;
            h.scared = true;
            any = true;
        }
        if (any) say("Nagsitakbuhan ang mga hayop!");
    }

    // ---------------------------------------------------------------- road hazards: drawing (top-down)
    void drawHazard(Graphics2D g, Hazard h) {
        double hx = h.x + roadShift(h.y);
        AffineTransform at = g.getTransform();
        g.translate(hx, h.y);
        switch (h.type) {
            case HZ_POTHOLE: {
                boolean wet = curCond == C_RAIN || curCond == C_STORM;
                g.rotate(h.variant * 0.5);
                g.setColor(new Color(24, 24, 28, 110));
                g.fillOval(-31, -23, 62, 46);                              // broken asphalt around the hole
                g.setColor(new Color(36, 36, 42));
                g.fillOval(-27, -19, 54, 38);
                g.setColor(wet ? new Color(66, 104, 134, 235) : new Color(10, 10, 13));
                g.fillOval(-22, -15, 44, 30);
                if (wet) {
                    g.setColor(new Color(215, 238, 250, 130));
                    g.drawArc(-15, -8, 20, 10, 20, 140);
                    g.drawArc(-4, -2, 16, 8, 200, 140);
                } else {
                    g.setColor(new Color(0, 0, 0, 120));
                    g.fillOval(-14, -9, 26, 16);
                }
                g.setColor(new Color(20, 20, 24, 170));                    // cracks
                g.setStroke(new BasicStroke(1.6f));
                g.drawLine(-28, -6, -38, -12);
                g.drawLine(26, 8, 37, 14);
                g.drawLine(-4, -20, -2, -28);
                g.drawLine(8, 19, 14, 27);
                g.setStroke(new BasicStroke(1));
                break;
            }
            case HZ_DEBRIS:
                drawDebris(g, h);
                break;
            case HZ_TRIKE:
                drawTrike(g, h);
                break;
            case HZ_DOG:
                drawDog(g, h);
                break;
            case HZ_CARABAO:
                drawCarabao(g, h);
                break;
            case HZ_MOTO:
                drawMoto(g, h);
                break;
            default:
                drawChicks(g, h);
                break;
        }
        g.setTransform(at);
    }

    void drawDebris(Graphics2D g, Hazard h) {
        g.setColor(new Color(0, 0, 0, 60));
        g.fillOval(-24, -15, 52, 36);
        if (h.variant == 0) {                                               // sacks of rice
            AffineTransform at = g.getTransform();
            g.rotate(0.35);
            vfr(g, -22, -13, 28, 22, 9, new Color(226, 208, 166));
            g.setColor(new Color(120, 90, 50));
            g.fillRect(-10, -14, 5, 4);
            g.setTransform(at);
            g.rotate(-0.3);
            vfr(g, -4, -4, 28, 22, 9, new Color(214, 194, 150));
            g.setColor(new Color(120, 90, 50));
            g.fillRect(8, -5, 5, 4);
            g.setTransform(at);
            g.setColor(Color.WHITE);
            for (int i = 0; i < 9; i++) g.fillOval(-26 + (i * 7) % 52, 12 + (i * 5) % 9, 2, 2);   // spilled rice
        } else if (h.variant == 1) {                                        // crate of tomatoes
            AffineTransform at = g.getTransform();
            g.rotate(0.4);
            vfr(g, -18, -14, 36, 28, 4, new Color(150, 104, 60));
            g.setColor(new Color(100, 66, 36));
            for (int i = -9; i <= 9; i += 9) g.drawLine(-18, i, 18, i);
            g.setTransform(at);
            g.setColor(new Color(225, 50, 40));
            for (int i = 0; i < 6; i++) g.fillOval(-22 + i * 9, -20 + (i * 13) % 34, 8, 8);
        } else {                                                            // spare tyre
            g.setColor(new Color(24, 24, 28));
            g.fillOval(-17, -17, 34, 34);
            g.setColor(new Color(120, 124, 134));
            g.fillOval(-8, -8, 16, 16);
            g.setColor(new Color(24, 24, 28));
            g.fillOval(-4, -4, 8, 8);
        }
    }

    void drawDog(Graphics2D g, Hazard h) {
        int d = h.dir;
        double run = h.t * (h.scared ? 26 : 16);
        Color fur = h.variant == 0 ? new Color(150, 98, 58) : h.variant == 1 ? new Color(214, 190, 150) : new Color(74, 62, 58);
        g.setColor(new Color(0, 0, 0, 55));
        g.fillOval(-20, -8, 40, 22);
        g.setColor(fur.darker());
        for (int i = 0; i < 4; i++) {                                       // legs
            double ph = Math.sin(run + (i % 2) * Math.PI) * 4;
            int lx = (int) ((i < 2 ? 9 : -9) * d + ph), ly = i % 2 == 0 ? -9 : 6;
            g.fillOval(lx - 3, ly, 7, 5);
        }
        g.setStroke(new BasicStroke(3, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g.setColor(fur);
        g.drawLine(-14 * d, 0, -23 * d, (int) (Math.sin(h.t * 22) * 5));    // tail wags
        g.setStroke(new BasicStroke(1));
        g.setColor(fur);
        g.fillOval(-16, -8, 32, 16);                                        // body
        g.setColor(fur.darker());
        g.fillOval(-6, -5, 8, 6);                                           // a patch
        g.setColor(fur);
        g.fillOval(12 * d - 7, -7, 14, 14);                                 // head
        g.setColor(fur.darker());
        g.fillOval(10 * d - 4, -10, 6, 5);
        g.fillOval(10 * d - 4, 5, 6, 5);                                    // ears
        g.setColor(new Color(25, 20, 20));
        g.fillOval(18 * d - 2, -2, 4, 4);                                   // nose
    }

    void drawChicks(Graphics2D g, Hazard h) {
        int d = h.dir;
        for (int i = 0; i < h.ox.length; i++) {
            double bob = Math.sin(h.t * (h.scared ? 22 : 9) + i * 1.7) * (h.scared ? 3 : 1.5);
            int cx = (int) h.ox[i], cy = (int) (h.oy[i] + bob * 0.5);
            boolean hen = (i + h.variant) % 2 == 0;
            Color body = hen ? new Color(250, 248, 240) : new Color(186, 110, 60);
            g.setColor(new Color(0, 0, 0, 50));
            g.fillOval(cx - 8, cy - 3, 18, 12);
            g.setColor(body);
            g.fillOval(cx - 8, cy - 6, 16, 12);
            g.setColor(hen ? new Color(222, 218, 206) : new Color(150, 84, 44));
            g.fillOval(cx - 6, cy - 4, 10, 8);                              // wing
            g.setColor(body);
            g.fillOval(cx + d * 7 - 4, cy - 4, 9, 9);                       // head
            g.setColor(new Color(220, 50, 50));
            g.fillOval(cx + d * 7 - 2, cy - 6, 5, 4);                       // comb
            g.setColor(new Color(245, 170, 40));
            g.fillRect(cx + d * 12 - 1, cy - 1, 4, 3);                      // beak
        }
    }

    // ---------------------------------------------------------------- road hazards: drawing (first-person view)
    void povHazard(Graphics2D g, Hazard h, double z) {
        if (h.type == HZ_TRIKE || h.type == HZ_CARABAO || h.type == HZ_MOTO) { povHazardExtra(g, h, z); return; }
        double k = pk(z), s = POV_LAT * k;
        double sx = pxs(h.x + roadShift(h.y) - jx, k), gy = pgy(k);
        switch (h.type) {
            case HZ_POTHOLE: {
                double yn = pgy(pk(Math.max(4, z - h.h / 2))), yf = pgy(pk(z + h.h / 2));
                double w = h.w * s, dh = Math.max(3, yn - yf);
                if (w < 3) return;
                boolean wet = curCond == C_RAIN || curCond == C_STORM;
                g.setColor(new Color(24, 24, 28, 120));
                g.fillOval((int) (sx - w * 0.58), (int) (yf - 1), (int) (w * 1.16), (int) (dh + 2));
                g.setColor(new Color(36, 36, 42));
                g.fillOval((int) (sx - w / 2), (int) yf, (int) w, (int) dh);
                g.setColor(wet ? new Color(66, 104, 134, 235) : new Color(10, 10, 13));
                g.fillOval((int) (sx - w * 0.4), (int) (yf + dh * 0.12), (int) (w * 0.8), (int) Math.max(2, dh * 0.76));
                break;
            }
            case HZ_DEBRIS: {
                double w = 44 * s, hh = 30 * s;
                if (w < 3) return;
                int bx = (int) (sx - w / 2), by = (int) (gy - hh);
                g.setColor(new Color(0, 0, 0, 70));
                g.fillOval(bx - (int) (4 * s), (int) gy - Math.max(2, (int) (5 * s)), (int) w + (int) (8 * s), Math.max(3, (int) (10 * s)));
                if (h.variant == 0) {
                    g.setColor(new Color(226, 208, 166));
                    g.fillRoundRect(bx, by, (int) w, (int) hh, (int) (14 * s) + 2, (int) (14 * s) + 2);
                    g.setColor(new Color(120, 90, 50));
                    g.fillRect((int) (sx - 4 * s), by, Math.max(2, (int) (8 * s)), Math.max(2, (int) (6 * s)));
                } else if (h.variant == 1) {
                    g.setColor(new Color(150, 104, 60));
                    g.fillRect(bx, by, (int) w, (int) hh);
                    g.setColor(new Color(100, 66, 36));
                    for (int i = 1; i < 3; i++) g.fillRect(bx, by + (int) (hh * i / 3.0), (int) w, Math.max(1, (int) (2 * s)));
                    g.setColor(new Color(225, 50, 40));
                    for (int i = 0; i < 4; i++) g.fillOval(bx + (int) (w * (0.1 + 0.22 * i)), by - (int) (6 * s), Math.max(2, (int) (9 * s)), Math.max(2, (int) (9 * s)));
                } else {
                    g.setColor(new Color(24, 24, 28));
                    g.fillOval(bx + (int) (w * 0.1), by, (int) (w * 0.8), (int) hh);
                    g.setColor(new Color(120, 124, 134));
                    g.fillOval(bx + (int) (w * 0.33), by + (int) (hh * 0.3), (int) (w * 0.34), (int) (hh * 0.4));
                }
                break;
            }
            case HZ_DOG: {
                double bw = 40 * s, bh = 22 * s;
                if (bw < 4) return;
                int d = h.dir;
                double run = h.t * (h.scared ? 26 : 16);
                Color fur = h.variant == 0 ? new Color(150, 98, 58) : h.variant == 1 ? new Color(214, 190, 150) : new Color(74, 62, 58);
                int by = (int) (gy - bh * 1.7);
                g.setColor(new Color(0, 0, 0, 70));
                g.fillOval((int) (sx - bw * 0.6), (int) gy - Math.max(2, (int) (4 * s)), (int) (bw * 1.2), Math.max(3, (int) (8 * s)));
                g.setStroke(new BasicStroke((float) Math.max(1.5, 4 * s), BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
                g.setColor(fur.darker());
                for (int i = 0; i < 4; i++) {
                    double lx = sx + (i < 2 ? 0.32 : -0.32) * bw + Math.sin(run + (i % 2) * Math.PI) * 4 * s;
                    g.drawLine((int) (sx + (i < 2 ? 0.3 : -0.3) * bw), by + (int) (bh * 0.8), (int) lx, (int) gy);
                }
                g.setColor(fur);
                g.drawLine((int) (sx - d * bw * 0.45), by + (int) (bh * 0.2), (int) (sx - d * bw * 0.75), by - (int) (bh * (0.2 + 0.2 * Math.sin(h.t * 22))));
                g.setStroke(new BasicStroke(1));
                g.fillOval((int) (sx - bw / 2), by, (int) bw, (int) (bh * 1.1));
                g.fillOval((int) (sx + d * bw * 0.45 - bh * 0.5), by - (int) (bh * 0.55), (int) (bh * 1.0), (int) (bh * 0.9));
                g.setColor(fur.darker());
                g.fillOval((int) (sx + d * bw * 0.38 - bh * 0.15), by - (int) (bh * 0.6), (int) (bh * 0.3), (int) (bh * 0.5));
                g.setColor(new Color(25, 20, 20));
                g.fillOval((int) (sx + d * bw * 0.45 + d * bh * 0.4 - bh * 0.12), by - (int) (bh * 0.2), Math.max(2, (int) (bh * 0.24)), Math.max(2, (int) (bh * 0.2)));
                break;
            }
            default: {
                if (14 * s < 2) return;
                int d = h.dir;
                for (int i = 0; i < h.ox.length; i++) {
                    double bob = Math.sin(h.t * (h.scared ? 22 : 9) + i * 1.7) * (h.scared ? 3 : 1.5) * s;
                    boolean hen = (i + h.variant) % 2 == 0;
                    Color body = hen ? new Color(250, 248, 240) : new Color(186, 110, 60);
                    double cx = sx + h.ox[i] * k, bw = 17 * s, bh = 14 * s;
                    int by = (int) (gy - bh * 1.5 - Math.abs(bob));
                    g.setColor(new Color(0, 0, 0, 60));
                    g.fillOval((int) (cx - bw * 0.6), (int) gy - Math.max(1, (int) (3 * s)), (int) (bw * 1.2), Math.max(2, (int) (6 * s)));
                    g.setColor(new Color(245, 170, 40));
                    g.drawLine((int) cx - 1, by + (int) bh, (int) cx - 1, (int) gy);
                    g.drawLine((int) cx + 2, by + (int) bh, (int) cx + 2, (int) gy);
                    g.setColor(body);
                    g.fillOval((int) (cx - bw / 2), by, (int) bw, (int) bh);
                    g.fillOval((int) (cx + d * bw * 0.4 - bh * 0.3), by - (int) (bh * 0.5), (int) (bh * 0.6), (int) (bh * 0.6));
                    g.setColor(new Color(220, 50, 50));
                    g.fillOval((int) (cx + d * bw * 0.4 - bh * 0.12), by - (int) (bh * 0.65), Math.max(2, (int) (bh * 0.25)), Math.max(2, (int) (bh * 0.25)));
                }
                break;
            }
        }
    }
}
