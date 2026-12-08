import java.awt.*;
import java.awt.geom.*;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;

abstract class Encounters extends Audio {

    // ---- forward declarations: called from this layer (or lower), implemented in a layer further up the chain
    abstract int fareFor();   // -> RunFlow
    abstract void togglePause();   // -> RunFlow
    abstract void resAction(String a);   // -> RunFlow
    abstract State home();   // -> RunFlow
    abstract void card(Graphics2D g, Rectangle r, boolean sel);   // -> ChaseCam


    // ================================================================ spawning
    void spawnShed(double y) {
        if (nearFeature(y, 60)) { passT = 0.7; return; }
        boolean left = rnd.nextBoolean();
        for (int tries = 0; tries < 2; tries++) {
            boolean clash = false;
            for (Shed o : sheds) if (o.left == left && Math.abs(o.y - y) < 300) clash = true;
            if (!clash) break;
            left = !left;
        }
        Shed s = new Shed();
        s.left = false;
        s.y = y;
        Color[] roofs = {new Color(40, 150, 170), new Color(200, 80, 70), new Color(70, 160, 90), new Color(220, 170, 50)};
        s.roof = roofs[rnd.nextInt(roofs.length)];
        int kr = rnd.nextInt(100);
        s.kind = kr < 30 ? 0 : kr < 55 ? 1 : kr < 80 ? 2 : 3;
        int needKind = -1;                                   // a tourist on board is looking for this kind of stop
        for (Rider r : seats) if (r != null && !r.cargo && r.wantKind >= 0) needKind = r.wantKind;
        if (needKind >= 0 && rnd.nextDouble() < 0.5) s.kind = needKind;
        int n = 1 + rnd.nextInt(lvShedMax(level));
        for (int i = 0; i < n; i++) {
            Waiting w = newWaiting(pickArchHere(), s.kind, null);
            if (storyBias() == -2 && rnd.nextDouble() < 0.6 && w.style != ST_VENDOR && w.style != ST_TOURIST && w.style != ST_OFFICE && w.style != ST_STUDENT) { w.disc = 2; w.fare = w.regular * 4 / 5; }
            s.people.add(w);
            if (w.style == ST_STUDENT) {                    // students always travel in a small group
                int extra = 1 + rnd.nextInt(2);
                for (int k = 0; k < extra; k++) s.people.add(newWaiting(ST_STUDENT, s.kind, w.dest));
            }
        }
        if (level >= 3 && !s.people.isEmpty() && rnd.nextDouble() < 0.14) {          // "sandali lang po, hinihintay ko pa ang kasama ko"
            s.waitReq = true;
            s.waiter = s.people.get(0);
        }
        sheds.add(s);
    }

    int pickArchHere() {
        int sb = storyBias();
        if (sb > 0 && rnd.nextDouble() < 0.75) return sb;
        if (mode == Mode.STORY && CHAPS[chap].feat != 0 && rnd.nextDouble() < 0.55) return CHAPS[chap].feat;
        return pickArch(rnd);
    }

    Waiting newWaiting(int style, int shedKind, String dest) {
        Waiting w = new Waiting();
        w.style = style;
        int base = fareFor();
        int reg = (style == ST_OFFICE || style == ST_VENDOR) ? base + 10 : base;
        w.regular = reg;
        if (style == ST_STUDENT) w.disc = 1;                                        // student ID
        else if (style != ST_VENDOR && style != ST_TOURIST && style != ST_OFFICE) {
            double d = rnd.nextDouble();
            w.disc = d < 0.12 ? 2 : d < 0.18 ? 3 : 0;                                // senior citizen / PWD
        }
        w.fare = w.disc != 0 ? reg * 4 / 5 : reg;                                   // 20% discount
        w.cheat = rnd.nextDouble() < lvCheat(level);
        w.shirt = shirtFor(style, rnd);
        w.skin = SKINS[rnd.nextInt(SKINS.length)];
        w.dest = dest != null ? dest : destFor(style, rnd);
        if (style == ST_TOURIST) { int k; do { k = rnd.nextInt(4); } while (k == shedKind); w.wantKind = k; }
        return w;
    }

    int seatsNeeded(int style) { return style == ST_VENDOR ? 2 : 1; }

    /** first free slot that fits n seats (vendors need two seats next to each other in the same row) */
    int findSlot(int n) {
        for (int i = 0; i < NSEAT; i++) {
            if (seats[i] != null) continue;
            if (n == 1) return i;
            if (i % 4 < 3 && seats[i + 1] == null) return i;
        }
        return -1;
    }

    /** riders who want off here: a tourist only gets off at the kind of stop they asked for */
    List<Rider> offAt(Shed sh) {
        List<Rider> off = new ArrayList<>();
        for (Rider r : seats) if (r != null && !r.cargo && r.wantOff && (r.wantKind < 0 || r.wantKind == sh.kind)) off.add(r);
        return off;
    }

    void wrongStopHint(Shed sh) {
        if (wrongT > 0) return;
        for (Rider r : seats) {
            if (r == null || r.cargo || !r.wantOff || r.wantKind < 0 || r.wantKind == sh.kind) continue;
            wrongT = 4;
            floatText(jx, JEEP_Y - 44, "Hindi po rito! Sa " + SHED_NAME[r.wantKind] + " po!", new Color(255, 200, 90));
            say("Gusto ng turista na bumaba sa " + SHED_NAME[r.wantKind] + ".");
            return;
        }
    }

    void traitHint(List<Rider> boarded) {
        for (Rider r : boarded) {
            if (hinted[r.style]) continue;
            hinted[r.style] = true;
            switch (r.style) {
                case ST_STUDENT: say("Estudyante: mas mura ang pamasahe (-P10) at sumasakay nang grupo."); return;
                case ST_OFFICE: say("Empleyado: +P10 ang bayad. Ibaba agad para sa tip, huwag silang paabutin sa late!"); return;
                case ST_VENDOR: say("Tindero: 2 upuan ang kailangan (+P10 sa kargo)."); return;
                case ST_TOURIST: say("Turista: gusto nilang bumaba sa " + SHED_NAME[r.wantKind] + ". Tamang hintuan = tip P20!"); return;
                default: break;
            }
        }
    }

    Shed nearestShed() {
        Shed best = null;
        double bd = 1e9;
        for (Shed s : sheds) {
            double cx = (s.left ? CURB_L : CURB_R) + roadShift(s.y);
            double dx = Math.abs(cx - jx), dy = Math.abs(s.y - JEEP_Y);
            if (dx < 140 && dy < 90 && dy < bd) { best = s; bd = dy; }
        }
        return best;
    }

    void spawnIntersection(double y) {
        Inter in = new Inter();
        in.y = y;
        in.t = rnd.nextDouble() * (lvGreen(level) + YELLOW + lvRed(level));
        in.lastStop = y + 104;
        inters.add(in);
        spawnCrosswalk(y + 78, in);
        spawnCrosswalk(y - 78, in);
    }

    void spawnCrosswalk(double y, Inter in) {
        Crosswalk c = new Crosswalk();
        c.y = y;
        c.in = in;
        c.prevBot = y + 16;
        c.spawnT = in == null ? 0.5 : 0;
        c.t = rnd.nextDouble() * (lvGreen(level) + YELLOW + lvRed(level));
        c.prevStop = y + 40;
        cws.add(c);
    }

    void spawnPeds(Crosswalk cw) {
        int n = 1 + rnd.nextInt(2);
        int dir = rnd.nextBoolean() ? 1 : -1;
        for (int i = 0; i < n; i++) {
            Ped p = new Ped();
            p.dir = dir;
            p.x = (dir > 0 ? 340 : 900) - dir * i * 26;
            p.v = 1.1 + rnd.nextDouble() * 0.5;
            p.off = -9 + rnd.nextInt(19);
            p.style = pickArch(rnd);
            p.shirt = shirtFor(p.style, rnd);
            p.skin = SKINS[rnd.nextInt(SKINS.length)];
            cw.peds.add(p);
        }
    }

    void spawnXCar(Inter in) {
        XCar x = new XCar();
        x.in = in;
        x.dir = rnd.nextBoolean() ? 1 : -1;
        x.x = x.dir > 0 ? 30 : 1210;
        x.off = x.dir > 0 ? 22 : -22;
        x.v = 4.5 + rnd.nextDouble() * 2.5;
        x.c = CAR_COLS[rnd.nextInt(CAR_COLS.length)];
        xcars.add(x);
    }

    boolean spawnGas(double y) {
        for (Gas gs : gases) if (gs.y < H + 100) return false;
        if (nearFeature(y, 90)) return false;
        Gas gs = new Gas();
        gs.left = false;
        gs.y = y;
        gases.add(gs);
        return true;
    }

    Gas nearestGas() {
        Gas best = null;
        double bd = 1e9;
        for (Gas gs : gases) {
            double cx = (gs.left ? CURB_L : CURB_R) + roadShift(gs.y);
            double dx = Math.abs(cx - jx), dy = Math.abs(gs.y - JEEP_Y);
            if (dx < 140 && dy < 90 && dy < bd) { best = gs; bd = dy; }
        }
        return best;
    }

    void spawnCar(boolean fromBehind) {
        boolean opp = !fromBehind && rnd.nextDouble() < 0.45;
        int lane = opp ? rnd.nextInt(2) : 2 + rnd.nextInt(2);
        double y = fromBehind ? H + 160 : -160;
        for (int tries = 0; tries < 4; tries++) {
            boolean clash = false;
            for (Car o : cars) if (!o.opp == !opp && (Math.abs(o.x - LANE_X[lane]) < 45 || Math.abs(o.tx - LANE_X[lane]) < 45) && Math.abs(o.y - y) < 220) clash = true;
            if (!clash) break;
            lane = opp ? 1 - lane : (lane == 2 ? 3 : 2);
        }
        if (!opp && worksBlocks(lane, y)) lane = lane == 2 ? 3 : 2;
        Car c = new Car();
        c.x = LANE_X[lane];
        c.tx = c.x;
        c.opp = opp;
        c.y = y;
        c.c = CAR_COLS[rnd.nextInt(CAR_COLS.length)];
        double r = rnd.nextDouble();
        double vmin = lvVmin(level), vmax = lvVmax(level);
        double v = vmin + rnd.nextDouble() * (vmax - vmin);
        if (fromBehind) {
            c.type = r < 0.6 ? 0 : 3;
            v = Math.max(speed, 5) + 1.5 + rnd.nextDouble() * 2;
        } else {
            double[] p = level < 10 ? new double[]{0.70, 0.85, 1.0, 1.0}
                    : level < 30 ? new double[]{0.55, 0.70, 0.80, 1.0}
                    : new double[]{0.45, 0.55, 0.70, 1.0};
            c.type = r < p[0] ? 0 : r < p[1] ? 1 : r < p[2] ? 2 : 3;
            if (c.type == 2) c.type = 0;               // no cones / obstacles on the road
        }
        switch (c.type) {
            case 0: c.w = 50; c.h = 96; c.v = v; break;
            case 1: c.w = 38; c.h = 66; c.v = v * 0.6; break;
            case 2: c.w = 30; c.h = 30; c.v = 0; break;
            default: c.w = 62; c.h = 140; c.v = v * 0.85; break;
        }
        c.variant = rnd.nextInt(3);
        c.vt = c.v;
        cars.add(c);
    }

    // ================================================================ actions
    void pickup() {
        if (state != State.PLAY) return;
        Gas gs = nearestGas();
        if (gs != null) {
            if (speed > 2.5) { say(gs.kind == 0 ? "Bagalan mo para magpagas!" : "Bagalan mo para huminto!"); return; }
            if (gs.kind != 0) { startShop(gs); return; }
            if (fuel >= fuelCap - 0.5) { say("Puno pa ang tangke mo!"); return; }
            startFuel(gs);
            return;
        }
        Term tm = nearestTerminal();
        if (tm != null) {
            if (speed > 2.5) { say("Bagalan mo para makapasok sa terminal!"); return; }
            if (tm.used) { say("Kaaalis lang ng barker - wala nang pasahero dito."); return; }
            startTerminal(tm);
            return;
        }
        Shed sh = nearestShed();
        if (sh == null) { say("Walang waiting shed, terminal o gasolinahan sa tabi mo!"); return; }
        if (speed > PICKUP_SPEED) { say("Bagalan mo! Masyado kang mabilis!"); return; }

        List<Rider> off = offAt(sh);
        if (!off.isEmpty()) { startAlight(off, sh); return; }
        wrongStopHint(sh);

        if (sh.people.isEmpty()) { say("Walang naghihintay sa shed na ito."); return; }
        if (uiClock < sh.blockUntil) { say("Kasasabi mo lang ng \"puno na\" - mamaya ulit."); return; }
        if (sh.waitReq && !sh.waitDone) {                      // somebody asks you to wait for a friend
            if (shedWait != sh) {
                shedWait = sh;
                shedWaitT = 0;
                floatText(jx, JEEP_Y - 60, "\"Sandali lang po!\"", new Color(255, 225, 120));
                say("\"Sandali lang po, hinihintay ko pa ang kasama ko!\" Huwag umandar ng " + (int) SHED_WAIT + " segundo.");
            } else {
                say("Hintayin pa natin ang kasama niya... huwag munang umandar.");
            }
            return;
        }
        int free = freeSeatCount();
        boolean allowExtra = false;
        if (free == 0) {
            if (findExtraSlot() < 0) { say("Puno na ang jeep, pati ang tayuan at sabitan!"); return; }
            if (hangPrompt != sh) {
                hangPrompt = sh;
                say("Puno na! Pindutin ulit ang SPACE para tumayo/sumabit ang iba (+P5 bawat isa, delikado!)");
                return;
            }
            allowExtra = true;
        }

        startApproach(sh, allowExtra);
    }

    /** SPACE at a stop with people waiting: they walk up to the back of the jeep and ask for a ride. */
    void startApproach(Shed sh, boolean allowExtra) {
        sceneActors.clear();
        for (Waiting w : sh.people) {
            Actor a = new Actor();
            a.w = w; a.skin = w.skin; a.shirt = w.shirt; a.style = w.style;
            sceneActors.add(a);
        }
        sceneAllowExtra = allowExtra;
        sceneDecision = 0;
        askSel = 0;
        sceneLines = new ArrayList<>();
        Waiting a = sh.people.get(0);
        int n = sh.people.size();
        line("P", askLine(a, n));
        final Shed fsh = sh;
        go(() -> beginScene(0, new ArrayList<Rider>(), fsh));
        sfx(1);
    }

    /** One short line that already tells the destination. */
    String askLine(Waiting a, int n) {
        String d = a.dest;
        if (n > 1) return "Manong, " + n + " po kami hanggang " + d + ". May upuan pa po?";
        switch (a.style) {
            case ST_STUDENT: return pickOf(rnd, "Kuya, male-late na po ako! Hanggang " + d + " po?", "Manong, pwede po hanggang " + d + "?");
            case ST_OFFICE: return pickOf(rnd, "Manong, papasok po ako. Hanggang " + d + " po?", "Kuya, pwede po hanggang " + d + "?");
            case ST_MARKET: return "Manong, pwede po hanggang " + d + "? May dala po akong pinamili.";
            case ST_TOURIST: return a.wantKind >= 0 ? "Hi po, kuya! Hanggang " + SHED_NAME[a.wantKind].toLowerCase() + " po, pwede?" : "Excuse me po, hanggang " + d + " po ba kayo?";
            case ST_VENDOR: return "Manong, pwede po hanggang " + d + "? Dala ko po ang paninda ko.";
            default: return pickOf(rnd, "Manong, pwede po hanggang " + d + "?", "Kuya, hanggang " + d + " po, may upuan pa po?");
        }
    }

    /** The player's answer in the ask phase. */
    void answerAsk(int ans) {
        if (state != State.SCENE || sceneMode != 0 || scenePhase != 1 || sceneDecision != 0) return;
        Shed sh = sceneShed;
        if (ans == 1) { sceneDecision = 2; sh.blockUntil = uiClock + 5; say("Sige po, susunod na lang."); finishAsk(); return; }
        List<Rider> boarded = new ArrayList<>();
        boolean noRoom = false;
        for (int idx = 0; idx < sh.people.size(); ) {
            Waiting w = sh.people.get(idx);
            Rider r = boardOne(w, sceneAllowExtra);
            if (r == null) { if (seatsNeeded(w.style) > 1) noRoom = true; idx++; continue; }   // stays at the shed
            sh.people.remove(idx);
            boarded.add(r);
        }
        if (sceneAllowExtra) {
            hangPrompt = null;
            if (extraCount() > 0) say("Sabit na! Iwas biglang preno at liko, baka may mahulog o may pulis!");
        }
        if (boarded.isEmpty()) { say(noRoom ? "Walang magkatabing bakante para sa paninda!" : "Puno na ang jeep!"); sceneDecision = 2; finishAsk(); return; }
        // tie each walking passenger to the rider that was just seated
        int bi = 0;
        for (Actor a : sceneActors) {
            if (!sh.people.contains(a.w) && bi < boarded.size()) {
                a.r = boarded.get(bi++);
                for (int i = 0; i < seats.length; i++) if (seats[i] == a.r) a.slot = i;
            }
        }
        scenePeople = new ArrayList<>(boarded);
        sceneDecision = 1;
        traitHint(boarded);
        announceRequests(boarded);
        // keep only the lines that matter: a discount ID, a special request, and the "waiting for the leftovers" note
        sceneLines = new ArrayList<>();
        Rider a0 = boarded.get(0);
        if (a0.disc != 0) {
            String who = a0.disc == 1 ? "estudyante" : a0.disc == 2 ? "senior citizen" : "PWD";
            line("P", "Kuya, " + who + " po ako. May 20% discount po.");
            line("D", "Sige po, 20% discount po.");
        }
        for (Rider q : boarded) {
            if (!reqActive(q)) continue;
            line("P", reqLine(q));
            line("D", reqReply(q));
            break;
        }
        if (a0.cheat) floatText(jx, JEEP_Y - 70, "\"Mamaya na lang po ang bayad...\"", new Color(255, 190, 120));
        sceneIdx = 0;
        lineT = 0;
        sfx(8);
        if (sceneLines.isEmpty()) { scenePhase = 2; phaseT = 0; } else { scenePhase = 1; phaseT = 0; }
    }

    void finishAsk() { scenePhase = 2; phaseT = 0; sceneIdx = sceneLines.size(); }

    // ================================================================ first-person boarding / alighting scene
    void line(String who, String text) { sceneLines.add(new String[]{who, text}); }

    int ridersInScene() { int n = 0; for (Actor a : sceneActors) if (a.r != null) n++; return Math.max(1, n); }

    double preDur() { return sceneMode == 0 ? 1.4 : sceneMode == 1 ? 1.1 + 0.25 * (ridersInScene() - 1) + 0.15 : 2.0; }
    double postDur() {
        if (sceneMode == 0) return sceneDecision == 2 ? 1.1 : 2.5 + 0.5 * (ridersInScene() - 1) + 0.2;
        return sceneMode == 1 ? 0.9 : 2.4;
    }

    void beginScene(int mode, List<Rider> people, Shed sh) {
        sceneMode = mode;
        scenePeople = new ArrayList<>(people);
        sceneShed = sh;
        scenePhase = 0;
        phaseT = 0;
        sceneIdx = 0;
        lineT = 0;
        sceneClock = 0;
        kL = kR = kU = kD = false;
        state = State.SCENE;
    }

    String alightOpener(Rider a) {
        switch (a.style) {
            case ST_STUDENT: return pickOf(rnd, "Para po! Dito na po ang school ko, kuya!", "Para po, manong! Malapit na po ang klase ko.");
            case ST_OFFICE: return pickOf(rnd, "Para po! Dito na lang po ako sa tapat ng opisina.", "Para po, manong! Dito po ang trabaho ko.");
            case ST_MARKET: return pickOf(rnd, "Para po! Dito na po ako sa palengke, kuya.", "Para po, manong! Pakihinto po sa tabi, may bitbit po ako.");
            case ST_TOURIST: return pickOf(rnd, "Para po! This is my stop na po, kuya. Salamat!", "Para po, manong! Dito na po ako sa " + a.dest + ".");
            case ST_VENDOR: return pickOf(rnd, "Para po! Dito na po ako magtitinda, kuya.", "Para po, manong! Pakihinto po sa gilid, bababa na po ako.");
            default: return pickOf(rnd, "Para po! Dito na lang po ako, kuya.", "Para po! Diyan lang po sa tabi, manong.");
        }
    }

    void startAlight(List<Rider> rs, Shed sh) {
        sceneLines = new ArrayList<>();
        int n = rs.size();
        boolean unpaidPayer = false, unpaidCheat = false;
        for (Rider r : rs) {
            if (r.st == 1 && r.cheat) unpaidCheat = true;
            else if (r.st == 1) unpaidPayer = true;
        }
        line("P", n > 1 ? "Para po! Dito po kami bababa!" : alightOpener(rs.get(0)));
        line("D", unpaidCheat ? "Hoy! Yung pamasahe n'yo po!" : unpaidPayer ? "Naku, nakalimutan kong maningil! Pasensya na po!"
                : pickOf(rnd, "Sige po, ingat po!", "Walang anuman po! Ingat po sa daan!"));
        sceneActors.clear();
        for (Rider r : rs) {
            Actor ac = new Actor();
            ac.r = r; ac.skin = r.skin; ac.shirt = r.shirt; ac.style = r.style;
            for (int i = 0; i < seats.length; i++) if (seats[i] == r) ac.slot = i;
            sceneActors.add(ac);
        }
        sceneDecision = 1;
        go(() -> beginScene(1, rs, sh));
        sfx(3);
    }

    void updateScene(double dt) {
        sceneClock += dt;
        phaseT += dt;
        stepT -= dt;
        if ((scenePhase == 0 || scenePhase == 2) && stepT <= 0) {
            stepT = 0.34;
            tone(110 + rnd.nextInt(30), 70, 0.06, 0.09, 2);
        }
        if (scenePhase == 0) {
            if (phaseT >= preDur()) { scenePhase = 1; phaseT = 0; sceneIdx = 0; lineT = 0; }
        } else if (scenePhase == 1) {
            if (sceneMode == 0) {                                           // boarding is a pure animation: everyone who fits just climbs in
                if (sceneDecision == 0) answerAsk(0);
                scenePhase = 2; phaseT = 0; sceneIdx = sceneLines.size();
                return;
            }
            lineT += dt;
            if (sceneMode == 0 && sceneDecision == 0) return;               // waiting for accept / decline
            if (sceneIdx >= sceneLines.size()) { nextLine(); return; }
            String t = sceneLines.get(sceneIdx)[1];
            if (lineT >= t.length() / CPS + LINE_GAP) nextLine();
        } else if (phaseT >= postDur()) {
            endScene();
        }
    }

    void nextLine() {
        sceneIdx++;
        lineT = 0;
        if (sceneIdx >= sceneLines.size()) {
            scenePhase = 2;
            phaseT = 0;
            if (sceneMode == 0) sfx(8);
            else if (sceneMode == 1) tone(150, 80, 0.12, 0.2, 2);
        }
    }

    void advanceScene() {
        if (scenePhase == 0) {
            phaseT = preDur();
        } else if (scenePhase == 1) {
            if (sceneMode == 0 && sceneDecision == 0) { answerAsk(askSel); return; }
            if (sceneIdx >= sceneLines.size()) { nextLine(); return; }
            String t = sceneLines.get(sceneIdx)[1];
            if (lineT * CPS < t.length()) lineT = t.length() / CPS;
            else nextLine();
        } else {
            phaseT = postDur();
        }
    }

    void endScene() {
        if (sceneMode == 1) {
            int k = 0;
            for (Rider r : scenePeople) {
                for (int i = 0; i < seats.length; i++) if (seats[i] == r) seats[i] = null;
                double fy = JEEP_Y - 30 - k * 20;
                Exiter ex = new Exiter();
                ex.x0 = jx - 6 + k * 13; ex.s0 = scroll; ex.shirt = r.shirt; ex.skin = r.skin; ex.style = r.style;
                exiters.add(ex);
                if (r.st == 2) {
                    floatText(jx, fy, "Salamat po!", new Color(130, 255, 160));
                    int tip = 0;
                    if (r.style == ST_TOURIST) tip = 20;
                    else if (r.style == ST_OFFICE && r.offT < 5) tip = 10;
                    if (tip > 0) {
                        money += tip;
                        rnTips += tip;
                        rnTipBest = Math.max(rnTipBest, tip);
                        moment(tip + 3, r.style == ST_TOURIST ? "Tip ng turista: P" + tip + "!" : "Nakarating nang maaga ang empleyado - tip P" + tip);
                        scoreFares += tip;
                        floatText(jx + 34, fy - 18, (r.style == ST_TOURIST ? "Tip ng turista! +P" : "On time! Tip +P") + tip, new Color(255, 225, 90));
                        sfx(0);
                    }
                } else if (r.cheat) {
                    money = Math.max(0, money - 10);
                    floatText(jx, fy, "Nakalusot! -P10", new Color(255, 90, 90));
                    say("May nakalusot na hindi nagbayad! -P10");
                } else {
                    floatText(jx, fy, "Nakalimutan! -P" + r.fare, new Color(255, 150, 80));
                    say("Nakalimutan mong singilin si pasahero!");
                }
                k++;
            }
        }
        if (sceneMode == 1 && !scenePeople.isEmpty()) say("Tingnan ang rearview mirror (V) - hintayin munang makalayo ang bumaba!");
        if (sceneMode == 2) {
            lifeTickets++;
            lifeFines += ticketFine;
            money = Math.max(0, money - ticketFine);
            floatText(jx, JEEP_Y - 40, "TICKET -P" + ticketFine, new Color(255, 120, 120));
            say("Nagbayad ka ng ticket: -P" + ticketFine);
            addDemerits(ticketPts(ticketFine), "Citation recorded.");
            if (pol != null) pol.st = 2;
            polCool = 10;
            speed = Math.max(speed, 2.5);
        }
        go(() -> state = State.PLAY);
    }

    void collect() {
        if (state != State.PLAY) return;
        int pick = -1;
        double rem = 1e9;
        boolean anyCheat = false;
        for (int i = 0; i < seats.length; i++) {
            Rider r = seats[i];
            if (r == null || r.st != 1) continue;
            if (r.cheat) { anyCheat = true; continue; }
            if (r.total - r.t < rem) { rem = r.total - r.t; pick = i; }
        }
        if (pick < 0) {
            say(anyCheat ? "Ayaw magbayad niyan! Pindutin ang X para paalisin." : "Wala pang magbabayad...");
            return;
        }
        startPay(seats[pick]);
    }

    void kick() {
        if (state != State.PLAY) return;
        int pick = -1;
        double rem = 1e9;
        for (int i = 0; i < seats.length; i++) {
            Rider r = seats[i];
            if (r == null || r.st != 1 || !r.cheat) continue;
            if (r.total - r.t < rem) { rem = r.total - r.t; pick = i; }
        }
        if (pick < 0) { say("Walang dapat paalisin!"); return; }
        Rider r = seats[pick];
        seats[pick] = null;
        Flyer fl = new Flyer();
        boolean toLeft = SLOT_X[pick] < 0;
        fl.x = jx + SLOT_X[pick];
        fl.y = JEEP_Y + SLOT_Y[pick];
        fl.vx = toLeft ? -7 : 7;
        fl.life = 1.5;
        fl.shirt = r.shirt;
        fl.skin = r.skin;
        flyers.add(fl);
        floatText(jx + (toLeft ? -60 : 60), JEEP_Y - 20, "ALIS! Bayad muna!", new Color(255, 120, 120));
        sfx(4);
    }

    void say(String s) { msg = s; msgT = 2.2; }

    void floatText(double x, double y, String s, Color c) {
        FT t = new FT();
        t.x = x; t.y = y; t.s = s; t.c = c; t.life = 1.4;
        fts.add(t);
    }

    void handleEnter() {
        switch (state) {
            case MENU: goState(home()); break;
            case INTRO: go(() -> { state = State.PLAY; paused = false; sfx(13); }); break;
            case WIN: case LOSE:
                if (resOpts.length > 0) resAction(resOpts[Math.min(resSel, resOpts.length - 1)]);
                break;
            case SCENE: advanceScene(); break;
            default: break;
        }
    }

    void toggleMute() {
        muted = !muted;
        if (musicLine != null) {
            if (muted) musicLine.stop(); else musicLine.start();
        }
    }

    void escape() {
        kL = kR = kU = kD = false;
        switch (state) {
            case TITLE: return;
            case LOGIN: goState(State.TITLE); break;
            case PROFILE: goState(State.MAINMENU); break;
            case MAINMENU: goState(State.TITLE); break;
            case HUB: goState(State.MAINMENU); break;
            case PLAY: togglePause(); break;
            case INTRO: goState(mode == Mode.STORY ? State.CHAPSEL : State.HUB); break;
            case CHAPSEL: goState(State.HUB); break;
            case STORY: skipStory(); break;
            case PAY: case FUEL: case TERMINAL: case SCENE: break;
            case SETTINGS: save(); goState(settingsFrom); break;
            default: goState(home()); break;
        }
    }

    void activateHub(int i) {
        switch (i) {
            case 0: go(() -> { chapSel = chapFurthest(); state = State.CHAPSEL; }); break;   // STORY: chapter list
            case 1: go(() -> startMode(Mode.ENDLESS, 0)); break;
            case 2: go(() -> startMode(Mode.RUSH, 30)); break;
            default: break;
        }
    }

    void activateMain(int i) {
        switch (i) {
            case 0: goState(State.HUB); break;   // PLAY -> game mode screen
            case 1: go(() -> { fromMenu = true; state = State.GARAGE; }); break;
            case 2: go(() -> { fromMenu = true; state = State.MENU; }); break;
            case 3: go(() -> { fromMenu = true; state = State.LICENSE; }); break;
            case 4: acOpenProfileScreen(); break;   // ACCOUNT
            case 5: go(() -> { settingsFrom = State.MAINMENU; state = State.SETTINGS; }); break;
            default: System.exit(0);
        }
    }

    void cycleJeep(int d) {
        for (int i = 0; i < owned.length; i++) {
            jeepSel = (jeepSel + d + owned.length) % owned.length;
            if (owned[jeepSel]) break;
        }
        save();
    }

    void buyUpgrade(int i) {
        if (up[i] >= 3) { garageMsg = "Maxed na ito!"; garageMsgT = 2; return; }
        int c = UP_COST[i][up[i]];
        if (wallet >= c) {
            wallet -= c;
            up[i]++;
            save();
            sfx(0);
            garageMsg = "Na-upgrade! " + UP_NAMES[i];
        } else {
            sfx(5);
            garageMsg = "Kulang ang pera! Kailangan ng P" + c;
        }
        garageMsgT = 2.5;
    }

    void designClick(int i, boolean canBuy) {
        if (owned[i]) {
            jeepSel = i;
            save();
            sfx(1);
        } else if (canBuy && wallet >= DESIGN_COST[i]) {
            wallet -= DESIGN_COST[i];
            owned[i] = true;
            jeepSel = i;
            save();
            sfx(0);
            garageMsg = "Nabili mo ang " + JEEP_NAMES[i] + "!";
            garageMsgT = 2.5;
        } else {
            sfx(5);
            garageMsg = canBuy ? "Kulang ang pera! Kailangan ng P" + DESIGN_COST[i] : "Naka-lock! Bilhin ito sa Garage.";
            garageMsgT = 2.5;
        }
    }

    boolean accOwned(int c, int i) { return i == 0 || (accOwn & (1L << (c * 8 + i))) != 0; }

    Rectangle accRect(int c, int i) { return new Rectangle(214 + i * 152, 262 + c * 68, 144, 58); }

    Rectangle tabBtn() { return new Rectangle(W - 230, 640, 190, 46); }

    void accClick(int c, int i) {
        if (accOwned(c, i)) {
            accSel[c] = i;
            save();
            sfx(1);
            if (c == ACC_HORN) previewHorn(i);
        } else if (wallet >= ACC_COST[c][i]) {
            wallet -= ACC_COST[c][i];
            accOwn |= 1L << (c * 8 + i);
            accSel[c] = i;
            save();
            sfx(0);
            garageMsg = "Nabili mo ang " + ACC_NAME[c][i] + "!";
            garageMsgT = 2.5;
            if (c == ACC_HORN) previewHorn(i);
        } else {
            sfx(5);
            garageMsg = "Kulang ang pera! Kailangan ng P" + ACC_COST[c][i];
            garageMsgT = 2.5;
        }
    }

    void previewHorn(int kind) {
        final int k = kind;
        playAsync(() -> hornSamples(2, k), 0.8);
    }

    // ---- accessory colours / shapes
    Color lightColor(int style, int idx, double t) {
        switch (style) {
            case 1: {
                Color[] pal = {new Color(255, 70, 70), new Color(80, 230, 110), new Color(255, 230, 80), new Color(90, 160, 255), new Color(255, 255, 255)};
                return pal[(idx + (int) (t * 3)) % pal.length];
            }
            case 2: {
                int a = (int) (170 + 85 * Math.sin(t * 5 + idx * 0.4));
                return new Color(80, 190, 255, Math.max(0, Math.min(255, a)));
            }
            case 3: return new Color(255, 110, 200);
            case 4: return Color.getHSBColor((float) ((idx * 0.12 + t * 0.35) % 1.0), 0.85f, 1f);
            default: return new Color(255, 224, 70);
        }
    }

    /** chrome hood ornament silhouette in a unit box (about +-1), centred on (x, y) */
    void drawOrnament(Graphics2D g, int kind, double x, double y, double s) {
        Color chrome = new Color(214, 220, 230), edge = new Color(120, 128, 142);
        Path2D.Double p = new Path2D.Double();
        switch (kind) {
            case 1: {                                                   // kalabaw: head with big horns
                p.moveTo(-0.3, 0.9); p.lineTo(-0.42, 0.1); p.lineTo(-0.2, -0.45); p.lineTo(0.2, -0.45); p.lineTo(0.42, 0.1); p.lineTo(0.3, 0.9); p.closePath();
                g.translate(x, y);
                g.scale(s, s);
                g.setColor(chrome);
                g.fill(p);
                g.setStroke(new BasicStroke((float) (0.28)));
                Path2D.Double hn = new Path2D.Double();
                hn.moveTo(-0.3, -0.25); hn.quadTo(-1.15, -0.2, -0.95, -0.95);
                hn.moveTo(0.3, -0.25); hn.quadTo(1.15, -0.2, 0.95, -0.95);
                g.draw(hn);
                g.setStroke(new BasicStroke(1));
                g.scale(1 / s, 1 / s);
                g.translate(-x, -y);
                return;
            }
            case 2:                                                      // agila: spread wings
                p.moveTo(0, -0.3); p.lineTo(0.4, -0.7); p.lineTo(1, -0.5); p.lineTo(0.7, 0.1); p.lineTo(0.35, 0); p.lineTo(0.2, 0.6);
                p.lineTo(0, 0.95); p.lineTo(-0.2, 0.6); p.lineTo(-0.35, 0); p.lineTo(-0.7, 0.1); p.lineTo(-1, -0.5); p.lineTo(-0.4, -0.7); p.closePath();
                break;
            case 3:                                                      // bituin: star
                for (int i = 0; i < 10; i++) {
                    double a = -Math.PI / 2 + i * Math.PI / 5, r = i % 2 == 0 ? 1.0 : 0.42;
                    if (i == 0) p.moveTo(Math.cos(a) * r, Math.sin(a) * r); else p.lineTo(Math.cos(a) * r, Math.sin(a) * r);
                }
                p.closePath();
                break;
            default:                                                     // kabayo: horse head
                p.moveTo(-0.3, 0.95); p.lineTo(-0.2, 0.2); p.lineTo(-0.5, -0.1); p.lineTo(-0.3, -0.7); p.lineTo(0, -1);
                p.lineTo(0.3, -0.8); p.lineTo(0.5, -0.3); p.lineTo(0.2, 0); p.lineTo(0.4, 0.95); p.closePath();
                break;
        }
        AffineTransform at = g.getTransform();
        g.translate(x, y);
        g.scale(s, s);
        g.setColor(chrome);
        g.fill(p);
        g.setColor(edge);
        g.setStroke(new BasicStroke((float) (1.0 / Math.max(s, 0.5)) * 0.5f));
        g.draw(p);
        g.setTransform(at);
        g.setStroke(new BasicStroke(1));
    }

    /** dash charm hanging from (ax, ay); s = scale, sw = sideways swing in pixels */
    void drawCharm(Graphics2D g, int kind, double ax, double ay, double sw, double s) {
        int x0 = (int) ax, y0 = (int) ay;
        g.setColor(new Color(30, 30, 30));
        g.setStroke(new BasicStroke((float) Math.max(1, 2 * s)));
        switch (kind) {
            case 1: {                                                    // sampaguita garland
                g.setColor(new Color(60, 60, 60));
                g.drawLine(x0, y0, x0 + (int) (sw * 0.4), y0 + (int) (22 * s));
                for (int k = 0; k < 8; k++) {
                    double u = k / 7.0;
                    int fx = x0 + (int) ((-18 + 36 * u) * s + sw * 0.5), fy = y0 + (int) ((22 + 20 * Math.sin(u * Math.PI)) * s);
                    g.setColor(Color.WHITE);
                    g.fillOval(fx - (int) (4 * s), fy - (int) (4 * s), (int) Math.max(3, 8 * s), (int) Math.max(3, 8 * s));
                    g.setColor(new Color(255, 220, 90));
                    g.fillOval(fx - (int) (1 * s), fy - (int) (1 * s), (int) Math.max(2, 3 * s), (int) Math.max(2, 3 * s));
                }
                break;
            }
            case 2: {                                                    // hula girl
                g.drawLine(x0, y0, x0 + (int) sw, y0 + (int) (40 * s));
                int hx = x0 + (int) sw, hy = y0 + (int) (40 * s);
                g.setColor(new Color(40, 24, 20));
                g.fillOval(hx - (int) (9 * s), hy - (int) (4 * s), (int) (18 * s), (int) (20 * s));       // hair
                g.setColor(new Color(176, 120, 80));
                g.fillOval(hx - (int) (6 * s), hy, (int) (12 * s), (int) (12 * s));                      // head
                g.fillRoundRect(hx - (int) (6 * s), hy + (int) (12 * s), (int) (12 * s), (int) (20 * s), 6, 6);
                g.setColor(new Color(255, 90, 140));
                g.fillOval(hx + (int) (3 * s), hy - (int) (2 * s), (int) Math.max(3, 6 * s), (int) Math.max(3, 6 * s));
                g.setColor(new Color(70, 170, 80));
                g.setStroke(new BasicStroke((float) Math.max(1, 2 * s)));
                for (int k = -3; k <= 3; k++) g.drawLine(hx + (int) (k * 3 * s), hy + (int) (26 * s), hx + (int) (k * 5 * s + Math.sin(uiClock * 4 + k) * 3 * s), hy + (int) (50 * s));
                break;
            }
            case 3: {                                                    // santo nino
                g.drawLine(x0, y0, x0 + (int) sw, y0 + (int) (34 * s));
                int hx = x0 + (int) sw, hy = y0 + (int) (34 * s);
                g.setColor(new Color(240, 200, 70));
                g.fillOval(hx - (int) (16 * s), hy, (int) (32 * s), (int) (48 * s));                      // gold frame
                g.setColor(new Color(150, 20, 30));
                g.fillPolygon(new int[]{hx, hx - (int) (11 * s), hx + (int) (11 * s)}, new int[]{hy + (int) (14 * s), hy + (int) (44 * s), hy + (int) (44 * s)}, 3);
                g.setColor(new Color(240, 200, 160));
                g.fillOval(hx - (int) (6 * s), hy + (int) (7 * s), (int) (12 * s), (int) (12 * s));
                g.setColor(new Color(255, 215, 60));
                g.fillRect(hx - (int) (6 * s), hy + (int) (3 * s), (int) (12 * s), (int) Math.max(2, 5 * s));
                break;
            }
            case 4: {                                                    // pusong plush
                g.drawLine(x0, y0, x0 + (int) sw, y0 + (int) (38 * s));
                int hx = x0 + (int) sw, hy = y0 + (int) (38 * s);
                g.setColor(new Color(230, 50, 80));
                g.fillOval(hx - (int) (14 * s), hy, (int) (15 * s), (int) (15 * s));
                g.fillOval(hx - (int) (1 * s), hy, (int) (15 * s), (int) (15 * s));
                g.fillPolygon(new int[]{hx - (int) (14 * s), hx + (int) (14 * s), hx}, new int[]{hy + (int) (9 * s), hy + (int) (9 * s), hy + (int) (30 * s)}, 3);
                g.setColor(Color.WHITE);
                g.fillOval(hx - (int) (7 * s), hy + (int) (8 * s), (int) Math.max(2, 4 * s), (int) Math.max(2, 4 * s));
                g.fillOval(hx + (int) (3 * s), hy + (int) (8 * s), (int) Math.max(2, 4 * s), (int) Math.max(2, 4 * s));
                break;
            }
            default: {                                                   // rosaryo + cross
                g.drawLine(x0, y0, x0 + (int) sw, y0 + (int) (136 * s));
                g.setStroke(new BasicStroke(1));
                for (int k = 1; k <= 5; k++) {
                    g.setColor(k % 2 == 0 ? new Color(230, 200, 60) : new Color(200, 60, 60));
                    int d = (int) Math.max(3, 8 * s);
                    g.fillOval(x0 + (int) (sw * k / 5) - d / 2, y0 + (int) (12 * k * s) - d / 2, d, d);
                }
                g.setColor(new Color(240, 220, 120));
                g.fillRect(x0 + (int) sw - (int) Math.max(1, 3 * s), y0 + (int) (68 * s), (int) Math.max(2, 6 * s), (int) Math.max(3, 24 * s));
                g.fillRect(x0 + (int) sw - (int) Math.max(2, 9 * s), y0 + (int) (74 * s), (int) Math.max(3, 18 * s), (int) Math.max(2, 6 * s));
                break;
            }
        }
        g.setStroke(new BasicStroke(1));
    }

    void drawAccIcon(Graphics2D g, int c, int i, int cx, int cy) {
        switch (c) {
            case ACC_CHARM:
                drawCharm(g, i, cx, cy - 22, 0, i == 0 ? 0.28 : 0.42);
                break;
            case ACC_LIGHT:
                for (int k = 0; k < 5; k++) {
                    g.setColor(lightColor(i, k, uiClock));
                    g.fillOval(cx - 22 + k * 10, cy - 3, 7, 7);
                }
                break;
            case ACC_HORN:
                g.setColor(new Color(214, 220, 230));
                g.fillPolygon(new int[]{cx - 14, cx - 4, cx + 8, cx + 8, cx - 4, cx - 14}, new int[]{cy - 4, cy - 4, cy - 12, cy + 12, cy + 4, cy + 4}, 6);
                g.setColor(new Color(255, 225, 100));
                g.setStroke(new BasicStroke(2));
                g.drawArc(cx + 6, cy - 8, 10, 16, -60, 120);
                g.drawArc(cx + 10, cy - 13, 14, 26, -60, 120);
                g.setStroke(new BasicStroke(1));
                break;
            case ACC_SLOGAN:
                g.setColor(new Color(206, 60, 52));
                g.fillRoundRect(cx - 18, cy - 10, 36, 20, 6, 6);
                g.setColor(Color.WHITE);
                g.fillRect(cx - 12, cy - 4, 24, 2);
                g.fillRect(cx - 9, cy + 2, 18, 2);
                break;
            default:
                drawOrnament(g, i, cx, cy, 13);
                break;
        }
    }

    void drawDeco(Graphics2D g) {
        // live preview of the jeepney with everything equipped
        gpanel(g, 150, 76, 700, 172, 22, new Color(255, 255, 255, 24), new Color(255, 255, 255, 10), new Color(255, 255, 255, 70));
        drawJeepSide(g, 480, 236, 0.6, jeepSel, drvSel, uiClock, 0);
        ctext(g, SLOGAN_LONG[accSel[ACC_SLOGAN]], 480, 98, font(Font.BOLD, 13), new Color(255, 225, 120));
        for (int c = 0; c < NACC; c++) {
            int y = 262 + c * 68;
            text(g, ACC_CAT[c], 30, y + 24, font(Font.BOLD, 14), Color.WHITE);
            text(g, ACC_SUB[c], 30, y + 42, font(Font.PLAIN, 11), new Color(190, 195, 220));
            for (int i = 0; i < ACC_NAME[c].length; i++) {
                Rectangle r = accRect(c, i);
                boolean on = accSel[c] == i, own = accOwned(c, i);
                card(g, r, on);
                drawAccIcon(g, c, i, r.x + (c == ACC_HORN ? 20 : 26), r.y + 30);
                text(g, ACC_NAME[c][i], r.x + 50, r.y + 24, font(Font.BOLD, 12), Color.WHITE);
                String st = on ? "NAKA-SUOT" : own ? "OWNED" : "P" + ACC_COST[c][i];
                text(g, st, r.x + 50, r.y + 44, font(Font.BOLD, 11), on ? new Color(255, 225, 90) : own ? new Color(170, 240, 190) : new Color(255, 215, 70));
                if (!own) {
                    g.setColor(new Color(0, 0, 0, wallet >= ACC_COST[c][i] ? 50 : 110));
                    g.fillRoundRect(r.x, r.y, r.width, r.height, 22, 22);
                }
            }
        }
        ctext(g, "Click to buy or equip.  Horns play when equipped.  TAB / T switches pages.", W / 2, 668, font(Font.PLAIN, 13), new Color(190, 195, 220));
    }

    int rankPts() { return Math.max(0, (int) (lifeKm() * 8) + lifePax * 2 + lifeReqOk * 6 + lifeWins * 15 + lifeDodged * 2 - lifeTickets * 4 - lifeCrashes); }

    int rankIdx() {
        int r = 0, p = rankPts();
        for (int i = 0; i < RANK_PTS.length; i++) if (p >= RANK_PTS[i]) r = i;
        return r;
    }

    boolean stampOn(int i) {
        switch (i) {
            case 0: return lifeRuns >= 1;
            case 1: return lifePax >= 100;
            case 2: return lifeKm() >= 50;
            case 3: return lifeReqOk >= 10;
            case 4: return lifeDodged >= 25;
            default: return lifeRuns >= 5 && lifeTickets == 0;
        }
    }

    void drawLicense(Graphics2D g) {
        menuBg(g);
        ctext(g, "DRIVER'S LICENSE", W / 2, 58, font(Font.BOLD, 34), new Color(255, 215, 70));
        // ---- the card
        int x0 = 50, y0 = 82, cw = 540, ch = 330;
        gpanel(g, x0, y0, cw, ch, 26, new Color(250, 228, 130), new Color(232, 150, 60), new Color(255, 245, 200));
        g.setColor(new Color(30, 60, 140));
        g.fillRoundRect(x0 + 10, y0 + 10, cw - 20, 44, 18, 18);
        ctext(g, "MANIBELA TRANSPORT", x0 + cw / 2, y0 + 29, font(Font.BOLD, 17), Color.WHITE);
        ctext(g, "OFFICIAL DRIVER'S LICENSE", x0 + cw / 2, y0 + 47, font(Font.PLAIN, 11), new Color(255, 225, 120));
        int px = x0 + 26, py = y0 + 72;
        g.setColor(new Color(150, 200, 235));
        g.fillRoundRect(px, py, 120, 140, 12, 12);
        Shape oc = g.getClip();
        g.clip(new RoundRectangle2D.Double(px, py, 120, 140, 12, 12));
        drawAvatar(g, px + 60, py + 62, 34, drvSel);
        g.setClip(oc);
        g.setColor(new Color(60, 70, 110));
        g.setStroke(new BasicStroke(2));
        g.drawRoundRect(px, py, 120, 140, 12, 12);
        g.setStroke(new BasicStroke(1));
        String[][] det = {
                {"NAME", DRV_NAMES[drvSel].toUpperCase()},
                {"LICENSE NO.", String.format("MBL-%06d", licNo)},
                {"RANK", RANK_NAME[rankIdx()]},
                {"VEHICLE", JEEP_NAMES[jeepSel]},
                {"MEMBER SINCE", new java.text.SimpleDateFormat("MMM d, yyyy", java.util.Locale.ENGLISH).format(new java.util.Date(licSince))},
                {"RECORD", lifeTickets == 0 ? "CLEAN" : lifeTickets + (lifeTickets == 1 ? " CITATION" : " CITATIONS")}};
        for (int i = 0; i < det.length; i++) {
            int ty = y0 + 78 + i * 36;
            text(g, det[i][0], px + 142, ty, font(Font.BOLD, 10), new Color(110, 60, 20));
            boolean rec = i == 5;
            text(g, det[i][1], px + 142, ty + 16, font(Font.BOLD, 15), rec ? (lifeTickets == 0 ? new Color(20, 110, 50) : new Color(170, 30, 30)) : new Color(40, 24, 10));
        }
        text(g, "STATUS", x0 + cw - 150, y0 + 78, font(Font.BOLD, 10), new Color(110, 60, 20));
        text(g, licSuspended ? "SUSPENDED" : "ACTIVE", x0 + cw - 150, y0 + 94, font(Font.BOLD, 15), licSuspended ? new Color(170, 30, 30) : new Color(20, 110, 50));
        text(g, "DEMERIT POINTS  " + demerits + " / " + DEMERIT_MAX, px, y0 + 286, font(Font.BOLD, 10), new Color(110, 60, 20));
        for (int i = 0; i < DEMERIT_MAX; i++) {
            g.setColor(i < demerits ? demeritColor(demerits) : new Color(255, 255, 255, 120));
            g.fillRoundRect(px + i * 16, y0 + 292, 13, 12, 4, 4);
            g.setColor(new Color(110, 60, 20, 160));
            g.drawRoundRect(px + i * 16, y0 + 292, 13, 12, 4, 4);
        }
        if (licSuspended) {
            AffineTransform at0 = g.getTransform();
            g.translate(x0 + cw - 120, y0 + 222);
            g.rotate(-0.2);
            g.setColor(new Color(200, 30, 30, 200));
            g.setStroke(new BasicStroke(4));
            g.drawRoundRect(-100, -22, 200, 44, 10, 10);
            ctext(g, "SUSPENDED", 0, 10, font(Font.BOLD, 28), new Color(200, 30, 30, 210));
            g.setStroke(new BasicStroke(1));
            g.setTransform(at0);
        }
        // signature + barcode
        g.setColor(new Color(40, 24, 10));
        g.setStroke(new BasicStroke(2));
        Path2D.Double sig = new Path2D.Double();
        sig.moveTo(px, py + 172);
        for (int i = 1; i <= 8; i++) sig.quadTo(px + i * 14 - 7, py + 172 + (i % 2 == 0 ? -16 : 16), px + i * 14, py + 172);
        g.draw(sig);
        g.setStroke(new BasicStroke(1));
        text(g, "driver's signature", px, py + 192, font(Font.PLAIN, 9), new Color(110, 60, 20));
        Random br = new Random(licNo);
        int bx = x0 + 300;
        g.setColor(new Color(30, 20, 10));
        for (int i = 0; i < 46; i++) {
            int bw = 1 + br.nextInt(3);
            g.fillRect(bx, y0 + ch - 50, bw, 30);
            bx += bw + 2 + br.nextInt(2);
            if (bx > x0 + cw - 24) break;
        }
        // ---- stats
        gpanel(g, 610, y0, 340, ch, 22, new Color(110, 70, 58, 248), new Color(66, 40, 36, 248), new Color(244, 200, 110));
        ctext(g, "DRIVING RECORD", 780, y0 + 30, font(Font.BOLD, 18), new Color(255, 215, 70));
        int mins = (int) (lifeSecs / 60);
        String[][] rows = {
                {"Distance driven", String.format("%.1f km", lifeKm())},
                {"Passengers carried", "" + lifePax},
                {"Total earnings", "P" + lifeEarned},
                {"Time on the road", (mins / 60) + "h " + String.format("%02d", mins % 60) + "m"},
                {"Trips completed", lifeWins + " / " + lifeRuns},
                {"Citations / fines", lifeTickets + " / P" + lifeFines},
                {"Collisions", "" + lifeCrashes},
                {"Requests fulfilled", lifeReqOk + " / " + (lifeReqOk + lifeReqFail)},
                {"Hazards avoided", "" + lifeDodged},
                {"Hazards hit", lifeHazHit + "  (animals: " + lifeAnimals + ")"},
                {"Demerits / suspensions", lifeDemerits + " / " + lifeSuspensions}};
        for (int i = 0; i < rows.length; i++) {
            int ty = y0 + 62 + i * 24;
            text(g, rows[i][0], 628, ty, font(Font.PLAIN, 14), new Color(200, 206, 235));
            g.setFont(font(Font.BOLD, 14));
            text(g, rows[i][1], 932 - pfm(g).stringWidth(rows[i][1]), ty, font(Font.BOLD, 14), Color.WHITE);
        }
        // ---- rank progress
        int ri = rankIdx(), pts = rankPts();
        gpanel(g, 50, 428, 900, 66, 18, new Color(44, 48, 84, 235), new Color(20, 22, 44, 235), new Color(255, 255, 255, 80));
        text(g, "RANK:  " + RANK_NAME[ri], 70, 454, font(Font.BOLD, 17), new Color(255, 225, 100));
        boolean top = ri >= RANK_PTS.length - 1;
        String nx = top ? "Highest rank achieved!" : pts + " / " + RANK_PTS[ri + 1] + " points  >  " + RANK_NAME[ri + 1];
        g.setFont(font(Font.BOLD, 13));
        text(g, nx, 930 - pfm(g).stringWidth(nx), 454, font(Font.BOLD, 13), Color.WHITE);
        double frac = top ? 1 : (pts - RANK_PTS[ri]) / (double) (RANK_PTS[ri + 1] - RANK_PTS[ri]);
        bar(g, 70, 466, 860, 12, frac, new Color(110, 220, 130));
        // ---- stamps
        gpanel(g, 50, 506, 900, 118, 18, new Color(44, 48, 84, 235), new Color(20, 22, 44, 235), new Color(255, 255, 255, 80));
        text(g, "STAMPS", 70, 528, font(Font.BOLD, 12), new Color(255, 226, 180));
        for (int i = 0; i < STAMP_NAME.length; i++) {
            int sx = 70 + i * 146 + 55;
            boolean on = stampOn(i);
            g.setColor(on ? new Color(255, 205, 60) : new Color(70, 75, 100));
            g.fillOval(sx - 24, 536, 48, 48);
            g.setColor(on ? new Color(200, 120, 20) : new Color(50, 54, 76));
            g.setStroke(new BasicStroke(3));
            g.drawOval(sx - 20, 540, 40, 40);
            g.setStroke(new BasicStroke(1));
            ctext(g, on ? "*" : "?", sx, 569, font(Font.BOLD, 24), on ? new Color(120, 60, 0) : new Color(120, 126, 150));
            ctext(g, STAMP_NAME[i], sx, 599, font(Font.BOLD, 12), on ? new Color(255, 225, 120) : new Color(150, 156, 180));
            ctext(g, STAMP_DESC[i], sx, 614, font(Font.PLAIN, 10), new Color(170, 176, 200));
        }
        smallButton(g, backBtn(), "< BACK (ESC)");
    }
}
