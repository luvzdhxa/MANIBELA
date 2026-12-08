import javax.swing.*;
import java.awt.*;
import java.awt.event.*;
import java.awt.geom.*;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;

abstract class RunFlow extends Encounters {


    void startRun() {
        school = licSuspended;                                  // a suspended licence means Traffic School (the short beginner route, no citations)
        if (school) { mode = Mode.SCHOOL; level = 0; }
        pendingEnd = 0;
        runDemerits = 0;
        runCrash0 = lifeCrashes;
        runTix0 = lifeTickets;
        runPax0 = lifePax;
        runDodge0 = lifeDodged;
        runDist0 = lifeDist;
        rnTips = rnTipBest = rnPayOk = rnChain = 0;
        momScore = 0;
        momText = "";
        resView = 0;
        if (homePending) homeSettle(false);                      // skipped the trip home: the family notices
        energy = startEnergy();
        tuneT = 0;
        breakT = 50 + rnd.nextDouble() * 40;
        shopT = 30 + rnd.nextDouble() * 15;
        wantKind = 0;
        tiredWarned = false;
        runNote = "";
        resultTitle = "";
        schoolPassed = schoolFailed = false;
        flatT = 0;
        heat = 0;
        overheatT = 0;
        heatWarned = false;
        radioT = 18 + rnd.nextDouble() * 10;
        radioShow = 0;
        radioCool = 6;
        if (mode == Mode.ENDLESS) level = 0;
        if (mode == Mode.RUSH) level = 30;
        scn = mode == Mode.STORY ? CHAPS[chap].scn : mode == Mode.RUSH ? 2 : 0;
        curCond = mode == Mode.STORY ? CHAPS[chap].cond : C_CLEAR;
        lastCond = curCond;
        thunderT = 5; flashT = 0;
        exiters.clear();
        scoreFares = 0;
        intensity = mode == Mode.RUSH ? 1.5 : 1.0;
        curveAmp = lvCurve(level);
        resSel = 0;
        money = 0;
        timeLeft = timeMax();
        jx = LANE_X[2];
        camJx = jx;
        speed = 3.5;
        scroll = 0;
        invul = 0;
        shake = 0;
        msg = "";
        msgT = 0;
        fuelCap = tankCap();
        fuel = fuelCap;
        stallT = 0; overT = 0; offT = 0; ccT = 0;
        lowWarned = false;
        pol = null;
        polCool = 0;
        sirenT = 0;
        paused = false;
        sheds.clear();
        cars.clear();
        inters.clear();
        cws.clear();
        xcars.clear();
        gases.clear();
        evs.clear();
        terms.clear();
        evT = 16 + rnd.nextDouble() * 10;
        termT = mode == Mode.ENDLESS ? 26 + rnd.nextDouble() * 12 : 1e9;   // other modes: the route ends at a terminal
        evSirenT = 0;
        hangPrompt = null;
        discGiven = 0;
        expensesHit = false;
        lap = 0;
        termLap = -1;
        lastPos = 0;
        fts.clear();
        flyers.clear();
        java.util.Arrays.fill(seats, null);
        java.util.Arrays.fill(hinted, false);
        wrongT = 0;
        passT = 1.0;
        carT = 1.5;
        backT = 4;
        nextInterAt = 2600;
        nextCwAt = 1500;
        stationT = 14;
        hazards.clear();
        java.util.Arrays.fill(hzHinted, false);
        hazT = 8 + rnd.nextDouble() * 6;
        shedWait = null;
        shedWaitT = 0;
        spawnShed(250);
        spawnShed(-200);
        if (prevView >= 0) { setView(prevView); prevView = -1; }
        resetCampaign();
        state = State.INTRO;
    }

    // ================================================================ upgrades / save
    double maxSpeed() { return Math.max(5, (MAX_SPEED + 0.8 * up[0] - 0.3 * extraCount()) * (energy < 12 ? 0.9 : 1.0)); }
    double accel() { return (0.10 + 0.025 * up[0]) * (1 - 0.04 * extraCount()) * energyMul(); }
    double brakeF() { return (0.22 + 0.08 * up[1]) * grip(); }
    double grip() { return curCond == C_RAIN ? 0.8 : curCond == C_STORM ? 0.7 : curCond == C_FOG ? 0.92 : 1.0; }
    double tankCap() { return 60 + 15 * up[2]; }
    double bumpTime() { return 3.0 * (1 - 0.25 * up[3]); }

    void loadSave() {
        try {
            java.util.prefs.Preferences pr = gameNode();
            wallet = pr.getInt("wallet", 0);
            debt = pr.getInt("debt", 0);
            for (int i = 0; i < 4; i++) up[i] = Math.min(3, Math.max(0, pr.getInt("up" + i, 0)));
            int mask = pr.getInt("owned", 15);
            for (int i = 0; i < owned.length; i++) owned[i] = i < 4 || (mask & (1 << i)) != 0;
            jeepSel = pr.getInt("jeep", 2);
            drvSel = pr.getInt("drv", 0);
            endlessBest = pr.getInt("endless", 0);
            rushBest = pr.getInt("rush", 0);
            for (int i = 0; i < NCHAP; i++) { chapDone[i] = pr.getBoolean("cmd" + i, false); chapBest[i] = pr.getInt("cmb" + i, 0); }
            accOwn = pr.getLong("accOwn", 0);
            for (int c = 0; c < NACC; c++) accSel[c] = pr.getInt("acc" + c, 0);
            lifeDist = pr.getDouble("lDist", 0);
            lifeSecs = pr.getDouble("lSecs", 0);
            lifePax = pr.getInt("lPax", 0);
            lifeEarned = pr.getInt("lEarn", 0);
            lifeRuns = pr.getInt("lRuns", 0);
            lifeWins = pr.getInt("lWins", 0);
            lifeTickets = pr.getInt("lTix", 0);
            lifeFines = pr.getInt("lFines", 0);
            lifeCrashes = pr.getInt("lCrash", 0);
            lifeReqOk = pr.getInt("lReqOk", 0);
            lifeReqFail = pr.getInt("lReqFail", 0);
            lifeHazHit = pr.getInt("lHazHit", 0);
            lifeDodged = pr.getInt("lDodged", 0);
            lifeAnimals = pr.getInt("lAnimals", 0);
            lifeChangeOk = pr.getInt("lChgOk", 0);
            lifeChainOk = pr.getInt("lChainOk", 0);
            winStreak = pr.getInt("wStreak", 0);
            achMask = pr.getLong("ach", 0);
            moodBea = pr.getInt("mBea", 60);
            moodMisis = pr.getInt("mMisis", 60);
            schoolFund = pr.getInt("sFund", 0);
            schoolDue = pr.getInt("sDue", 5);
            feesPaid = pr.getInt("sFees", 0);
            homeDays = pr.getInt("hDays", 0);
            licNo = pr.getInt("licNo", 0);
            licSince = pr.getLong("licSince", 0);
            demerits = pr.getInt("demerits", 0);
            licSuspended = pr.getBoolean("licSusp", false);
            lifeDemerits = pr.getInt("lDemer", 0);
            lifeSuspensions = pr.getInt("lSusp", 0);
            musicVol = pr.getDouble("sMusic", 1.0);
            sfxVol = pr.getDouble("sSfx", 1.0);
            radioOn = pr.getBoolean("sRadio", true);
            colorBlind = pr.getBoolean("sCb", false);
            shakeOn = pr.getBoolean("sShake", true);
        } catch (Exception ex) {
            for (int i = 0; i < 4; i++) owned[i] = true;
        }
        if (licNo == 0) { licNo = 100000 + new Random().nextInt(900000); licSince = System.currentTimeMillis(); }
        for (int c = 0; c < NACC; c++) if (accSel[c] < 0 || accSel[c] >= ACC_NAME[c].length || !accOwned(c, accSel[c])) accSel[c] = 0;
        if (jeepSel < 0 || jeepSel >= owned.length || !owned[jeepSel]) jeepSel = 2;
        if (drvSel < 0 || drvSel > 3) drvSel = 0;
    }

    void save() {
        if (curUser == null) return;   // nobody is logged in
        try {
            java.util.prefs.Preferences pr = gameNode();
            pr.putInt("wallet", wallet);
            pr.putInt("debt", debt);
            for (int i = 0; i < 4; i++) pr.putInt("up" + i, up[i]);
            int mask = 0;
            for (int i = 0; i < owned.length; i++) if (owned[i]) mask |= 1 << i;
            pr.putInt("owned", mask);
            pr.putInt("jeep", jeepSel);
            pr.putInt("drv", drvSel);
            pr.putInt("endless", endlessBest);
            pr.putInt("rush", rushBest);
            for (int i = 0; i < NCHAP; i++) { pr.putBoolean("cmd" + i, chapDone[i]); pr.putInt("cmb" + i, chapBest[i]); }
            pr.putLong("accOwn", accOwn);
            for (int c = 0; c < NACC; c++) pr.putInt("acc" + c, accSel[c]);
            pr.putDouble("lDist", lifeDist);
            pr.putDouble("lSecs", lifeSecs);
            pr.putInt("lPax", lifePax);
            pr.putInt("lEarn", lifeEarned);
            pr.putInt("lRuns", lifeRuns);
            pr.putInt("lWins", lifeWins);
            pr.putInt("lTix", lifeTickets);
            pr.putInt("lFines", lifeFines);
            pr.putInt("lCrash", lifeCrashes);
            pr.putInt("lReqOk", lifeReqOk);
            pr.putInt("lReqFail", lifeReqFail);
            pr.putInt("lHazHit", lifeHazHit);
            pr.putInt("lDodged", lifeDodged);
            pr.putInt("lAnimals", lifeAnimals);
            pr.putInt("lChgOk", lifeChangeOk);
            pr.putInt("lChainOk", lifeChainOk);
            pr.putInt("wStreak", winStreak);
            pr.putLong("ach", achMask);
            pr.putInt("mBea", moodBea);
            pr.putInt("mMisis", moodMisis);
            pr.putInt("sFund", schoolFund);
            pr.putInt("sDue", schoolDue);
            pr.putInt("sFees", feesPaid);
            pr.putInt("hDays", homeDays);
            pr.putInt("licNo", licNo);
            pr.putLong("licSince", licSince);
            pr.putInt("demerits", demerits);
            pr.putBoolean("licSusp", licSuspended);
            pr.putInt("lDemer", lifeDemerits);
            pr.putInt("lSusp", lifeSuspensions);
            pr.putDouble("sMusic", musicVol);
            pr.putDouble("sSfx", sfxVol);
            pr.putBoolean("sRadio", radioOn);
            pr.putBoolean("sCb", colorBlind);
            pr.putBoolean("sShake", shakeOn);
            pr.flush();
        } catch (Exception ignored) { }
    }

    void startMode(Mode m, int lvl) {
        mode = m;
        level = m == Mode.RUSH ? 30 : m == Mode.ENDLESS ? 0 : Math.max(0, Math.min(MAX_LV, lvl));
        totalMoney = 0;
        startRun();
    }

    int bestFor() { return mode == Mode.STORY ? chapBest[chap] : mode == Mode.RUSH ? rushBest : endlessBest; }

    int fareFor() {
        int base = 20 + 5 * rnd.nextInt(7); // 20 - 50
        return mode == Mode.RUSH ? (int) (Math.round(base * 1.5 / 5.0) * 5) : base;
    }

    void finishRun(boolean win) {
        lifeRuns++;
        if (win) lifeWins++;
        winStreak = win ? winStreak + 1 : 0;
        achRunEnd(win);
        if (win) {
            moment(8 + (int) timeLeft / 6, "Natapos ang biyahe na may " + (int) timeLeft + " segundo pang natitira!");
            if (lifeCrashes == runCrash0) moment(13, "Walang banggaan sa buong biyahe!");
        }
        runNote = "";
        resultTitle = "";
        schoolPassed = schoolFailed = false;
        if (school) {
            if (win) {
                licSuspended = false;
                demerits = 4;
                schoolPassed = true;
                resultTitle = "SCHOOL PASSED!";
                runNote = "License reinstated! Probation: 4/12 demerits.";
            } else {
                schoolFailed = true;
                resultTitle = "SCHOOL FAILED";
                runNote = pendingEnd == 2 ? "You got a citation. License still SUSPENDED." : "License still SUSPENDED. Try Traffic School again.";
            }
        } else if (pendingEnd == 1) {
            resultTitle = "LICENSE SUSPENDED!";
            runNote = "12 demerit points reached. Traffic School is next.";
        } else if (win && runDemerits == 0 && demerits > 0) {
            demerits = Math.max(0, demerits - 2);
            runNote = "Clean driving: -2 demerits (now " + demerits + "/" + DEMERIT_MAX + ")";
        }
        pendingEnd = 0;
        endRunMoney();
        homePending = hasExpenses();
        if (mode == Mode.STORY) {
            chapBest[chap] = Math.max(chapBest[chap], (int) money);
            if (win) chapDone[chap] = true;
            if (win && chap == 4) wallet = Math.max(0, wallet - 80);          // the medicine from the botika
        } else if (mode == Mode.RUSH) {
            rushBest = Math.max(rushBest, (int) money);
        } else if (mode == Mode.ENDLESS) {
            endlessBest = Math.max(endlessBest, (int) scoreFares);
        }
        save();
        state = win ? State.WIN : State.LOSE;
        buildResultMenu();
        sfx(win ? 6 : 7);
    }

    void buildResultMenu() {
        resSel = 0;
        resView = 0;
        boolean win = state == State.WIN;
        List<String> o = new ArrayList<>();
        if (mode == Mode.SCHOOL) {
            o.add(win ? "PLAY AGAIN" : "TRY AGAIN");
        } else if (mode == Mode.STORY) {
            o.add(win ? "CONTINUE" : "TRY AGAIN");
            if (win) o.add("PLAY AGAIN");
            o.add("CHAPTERS");
        } else {
            o.add("PLAY AGAIN");
        }
        if (hasExpenses()) o.add("UMUWI SA BAHAY");
        o.add("TRIP CARD");
        o.add("GARAGE");
        o.add("MAIN MENU");
        resOpts = o.toArray(new String[0]);
    }

    void togglePause() {
        if (state != State.PLAY) return;
        paused = !paused;
        kL = kR = kU = kD = false;
        if (paused) {
            resOpts = new String[]{"RESUME", "RESTART", "SETTINGS", "GARAGE", "MAIN MENU"};
            resSel = 0;
        }
    }

    void resAction(String a) {
        switch (a) {
            case "PLAY AGAIN": case "TRY AGAIN": case "RESTART": go(this::startRun); break;
            case "CHAPTERS": goState(State.CHAPSEL); break;
            case "CONTINUE": chapterOutro(); break;
            case "SETTINGS": settingsFrom = State.PLAY; goState(State.SETTINGS); break;
            case "UMUWI SA BAHAY": homeOpen(); break;
            case "TRIP CARD": resView = 2; cardMsg = ""; sfx(1); break;
            case "GARAGE": goState(State.GARAGE); break;
            case "MAIN MENU": goState(State.HUB); break;
            case "RESUME": paused = false; break;
            default: break;
        }
    }

    Rectangle optRect(int i, int n) {
        int ph = 230 + n * 48 + 24;
        int py = (H - ph) / 2;
        return new Rectangle(W / 2 - 200, py + 230 + i * 48, 400, 40);
    }

    int target() { return mode == Mode.RUSH ? 700 : mode == Mode.ENDLESS ? Integer.MAX_VALUE : mode == Mode.STORY ? Math.max(1, CHAPS[chap].target) : 200; }
    double timeMax() { return mode == Mode.RUSH ? 110 : mode == Mode.ENDLESS ? 60 : mode == Mode.STORY ? CHAPS[chap].time : 100; }

    void endRunMoney() {
        totalMoney += (int) money;
        lifeEarned += (int) money;
        settleDay();
        wallet += ledShow ? ledTake : (int) money;
        save();
    }

    // ================================================================ transitions
    void go(Runnable r) {
        if (transPhase == 1) return;      // already fading out toward something; a fade-in can be cut short (e.g. SKIP pressed)
        transPhase = 1;
        transT = 0;
        transAct = r;
    }

    void goState(State st) {
        go(() -> {
            state = st;
            if (st == State.TITLE) titleT = 0;
            if (st == State.MAINMENU) sunset.onShowMenu();
            if (st == State.HUB) fromMenu = false;
        });
    }

    /** Where "back" goes from Garage / Jeep & Driver. */
    State home() { return fromMenu ? State.MAINMENU : State.HUB; }

    void drawTransition(Graphics2D g) {
        if (transPhase == 0) return;
        double a = transPhase == 1 ? transT / TR : 1 - transT / TR;
        a = clamp(a, 0, 1);
        g.setColor(new Color(0, 0, 0, (int) (255 * a)));
        g.fillRect(0, 0, W, H);
    }

    /** A fixed 60 Hz heartbeat. javax.swing.Timer(16) fires late and unevenly (15.6 ms OS clock on Windows), which felt like lag. */
    void startLoop() {
        loopThread = new Thread(() -> {
            long next = System.nanoTime();
            final long step = 16_666_667L;
            while (true) {
                next += step;
                long wait = next - System.nanoTime();
                if (wait > 0) java.util.concurrent.locks.LockSupport.parkNanos(wait);
                else if (wait < -step * 4) next = System.nanoTime();
                if (!tickPending) {
                    tickPending = true;
                    SwingUtilities.invokeLater(() -> { try { actionPerformed(null); } finally { tickPending = false; } });
                }
            }
        }, "game-loop");
        loopThread.setDaemon(true);
        loopThread.setPriority(Thread.MAX_PRIORITY - 1);
        loopThread.start();
    }

    @Override
    public void actionPerformed(ActionEvent e) {
        long now = System.nanoTime();
        double dt = Math.min(0.05, (now - lastNano) / 1e9);
        lastNano = now;
        uiClock += dt;
        garageMsgT -= dt;
        if (state == State.TITLE || state == State.MAINMENU || state == State.HUB || state == State.CHAPSEL || state == State.LOGIN || state == State.PROFILE) sunset.tick(dt, state == State.MAINMENU || state == State.HUB || state == State.CHAPSEL);
        if (transPhase != 0) {
            transT += dt;
            if (transPhase == 1 && transT >= TR) {
                Runnable r = transAct;
                transAct = null;
                transPhase = 2;
                transT = 0;
                if (r != null) r.run();
                lastNano = System.nanoTime();
            } else if (transPhase == 2 && transT >= TR) {
                transPhase = 0;
            }
        } else {
            switch (state) {
                case TITLE: titleT += dt; break;
                case PLAY: if (!paused) update(dt); break;
                case SCENE: updateScene(dt); break;
                case STORY: updateStory(dt); break;
                case PAY: updatePay(dt); break;
                case FUEL: updateFuel(dt); break;
                case TERMINAL: updateTerminal(dt); break;
                default: break;
            }
        }
        engOn = state == State.PLAY && !paused && fuel > 0 && !cStall;
        ambOn = state == State.PLAY || state == State.SCENE || state == State.PAY || state == State.FUEL || state == State.TERMINAL;
        ambBusy = Math.min(1.0, cars.size() / 8.0);
        ambCond = curCond;
        engSpeed = speed;
        repaint();
        Toolkit.getDefaultToolkit().sync();
    }

    // ---------------------------------------------------------------- road geometry
    /** Horizontal shift of the road centre at screen-y y (this is what makes the curves). */
    double roadShift(double y) {
        double w = scroll + (JEEP_Y - y);
        double a = curveAmp;
        return a * (0.62 * Math.sin(w / 540.0) + 0.38 * Math.sin(w / 230.0 + 1.3));
    }

    int light(Inter in) {
        double cyc = lvGreen(level) + YELLOW + lvRed(level);
        double m = in.t % cyc;
        return m < lvGreen(level) ? 0 : m < lvGreen(level) + YELLOW ? 1 : 2;
    }

    double redElapsed(Inter in) {
        double cyc = lvGreen(level) + YELLOW + lvRed(level);
        return (in.t % cyc) - (lvGreen(level) + YELLOW);
    }

    int cycleLight(double t) {
        double cyc = lvGreen(level) + YELLOW + lvRed(level);
        double m = t % cyc;
        return m < lvGreen(level) ? 0 : m < lvGreen(level) + YELLOW ? 1 : 2;
    }

    /** Car light for a pedestrian lane (0 green, 1 yellow, 2 red). */
    int cwLight(Crosswalk cw) { return cw.in != null ? light(cw.in) : cycleLight(cw.t); }

    double cwRed(Crosswalk cw) {
        double cyc = lvGreen(level) + YELLOW + lvRed(level);
        double tt = cw.in != null ? cw.in.t : cw.t;
        return (tt % cyc) - (lvGreen(level) + YELLOW);
    }

    /** Pedestrian signal: 0 = DON'T WALK, 1 = flashing (finish crossing), 2 = WALK (cars must be stopped). */
    int pedSig(Crosswalk cw) {
        if (cwLight(cw) != 2) return 0;
        double re = cwRed(cw);
        if (re < 0.5) return 0;
        return re < lvRed(level) - 2.5 ? 2 : 1;
    }

    String evidence(String reason) {
        if (reason.contains("red")) return "Pula po ang ilaw pero tumuloy pa rin po kayo, sir.";
        if (reason.contains("tumatawid")) return "May tumatawid po sa pedestrian lane pero hindi po kayo huminto, sir.";
        if (reason.contains("counterflow")) return "Nasa kabilang lane po kayo, sir. Sa kanan lang po dapat.";
        if (reason.contains("bangketa")) return "Bangketa po iyan, sir, hindi po kalsada.";
        if (reason.contains("Overloading")) return "May nakasabit po sa likod ng jeep ninyo, sir. Bawal po iyan.";
        if (reason.contains("ambulansya")) return "Hindi po kayo nagbigay-daan sa ambulansya, sir.";
        if (reason.contains("Overspeeding")) return "Lampas po kayo sa speed limit na " + (int) SPEED_LIMIT + ", sir.";
        return "";
    }

    boolean nearFeature(double y, double clr) {
        for (Inter i : inters) if (Math.abs(i.y - y) < 200 + clr) return true;
        for (Crosswalk c : cws) if (Math.abs(c.y - y) < 60 + clr) return true;
        for (Gas gs : gases) if (Math.abs(gs.y - y) < 120 + clr) return true;
        for (Shed sh : sheds) if (Math.abs(sh.y - y) < 100 + clr) return true;
        for (Ev e : evs) if (e.type <= EV_WORKS && Math.abs(e.y - y) < e.half + 40 + clr) return true;
        for (Term tm : terms) if (Math.abs(tm.y - y) < 130 + clr) return true;
        return false;
    }

    void update(double dt) {
        double f = dt * 60;
        boolean stalled = fuel <= 0 || cStall;

        // ---- driving
        if (!stalled && kU) speed += accel() * f;
        else if (kD) speed -= brakeF() * f;
        else if (stalled) speed -= 0.04 * f;
        else if (speed > 0.4) speed += (3.5 - speed) * 0.012 * f;
        else speed = Math.max(0, speed - 0.05 * f);
        double cap = Math.min(maxSpeed(), speedCap());
        if (speed > cap) speed = Math.max(cap, speed - 0.3 * f);
        speed = clamp(speed, 0, maxSpeed());
        double steer = (kR ? 1 : 0) - (kL ? 1 : 0);
        jx += steer * (3.2 + speed * 0.35) * (0.8 + 0.2 * grip()) * Math.min(1, speed / 1.5) * f;
        scroll += speed * f;
        lifeDist += speed * f;
        lifeSecs += dt;
        timeLeft -= dt;
        if (mode == Mode.ENDLESS) {
            int zone = Math.min(2, (int) (scroll / 14000));
            if (zone != scn) { scn = zone; say("Bagong zone! Mas mahirap na ang daan!"); }
            level = Math.min(45, (int) (scroll / 700));
            intensity = Math.min(2.2, 1 + scroll / 40000.0);
            curCond = cond0(5 + 4 * (int) (scroll / 9000));
        }
        if (curCond != lastCond) {
            lastCond = curCond;
            if (curCond != C_CLEAR || mode != Mode.ENDLESS) say("Nagbabago ang panahon: " + COND_NAME[curCond] + " - " + COND_INFO[curCond]);
        }
        if (curCond == C_STORM) {
            thunderT -= dt;
            if (thunderT <= 0) { thunderT = 6 + rnd.nextDouble() * 8; flashT = 0.35; sfx(12); }
            jx += Math.sin(uiClock * 0.9) * 0.32 * Math.min(1, speed / 2) * f;
        }
        flashT = Math.max(0, flashT - dt);
        hornCD = Math.max(0, hornCD - dt);
        for (java.util.Iterator<Exiter> it = exiters.iterator(); it.hasNext(); ) {
            Exiter e = it.next();
            e.t += dt;
            if (e.t > 4.5) { it.remove(); continue; }
            if (!e.warned && e.t < 2.4 && speed > 3.0) {
                e.warned = true;
                money = Math.max(0, money - 30);
                timeLeft -= 3;
                floatText(jx, JEEP_Y + 60, "DELIKADO! -P30", new Color(255, 90, 90));
                say("Muntik mo nang masagasaan ang bumaba! Tingnan muna ang salamin (V)!");
                sfx(11);
            }
        }
        curveAmp += (lvCurve(level) - curveAmp) * 0.003 * f;
        invul = Math.max(0, invul - dt);
        shake = Math.max(0, shake - 0.6 * f);
        msgT -= dt;

        // ---- fuel
        if (!stalled) fuel = Math.max(0, fuel - (0.45 + 0.17 * speed) * dt);
        if (fuel <= 0) {
            if (!stalled) { say("WALANG GAS! Namatay ang makina!"); sfx(5); }
            stallT += dt;
            if (stallT > 7) {
                fuel = fuelCap * 0.2;
                stallT = 0;
                money = Math.max(0, money - 40);
                timeLeft -= 5;
                say("Hinila ka ng towing! -P40, -5 seconds");
                floatText(jx, JEEP_Y - 70, "TOWING -P40", new Color(255, 120, 90));
                sfx(2);
            }
        } else {
            stallT = 0;
            if (fuel < fuelCap * 0.25 && !lowWarned) {
                lowWarned = true;
                say("Paubos na ang gas! Maghanap ng gasolinahan!");
                sfx(5);
            }
        }

        // ---- road edges
        double rc = 620 + roadShift(JEEP_Y);
        double rel = jx - rc;
        if (Math.abs(rel) > 212) {
            speed = Math.min(speed, 3.2);
            offT += dt;
            if (offT > 1.3) { offT = -2; violation("Nagmaneho sa bangketa!", 50); }
            if (Math.abs(rel) > 262) {
                jx = rc + Math.signum(rel) * 200;
                speed = Math.max(0.8, speed * 0.35);
                if (invul <= 0) {
                    timeLeft -= bumpTime();
                    invul = 1.2;
                    shake = 12;
                    say("Bumangga ka sa gilid ng kalsada!");
                    dropHangers(0.4, "Nalaglag ang nakasabit sa bangketa!");
                    sfx(2);
                }
            }
        } else {
            offT = Math.max(0, offT - dt);
        }
        // ---- speed limit
        if (speed > SPEED_LIMIT) {
            overT += dt;
            if (overT > 2.5) { overT = -3; violation("Overspeeding!", 40); }
        } else {
            overT = Math.max(0, overT - dt);
        }

        // ---- keep right (two-way road)
        if (jx < rc - 22) {
            ccT += dt;
            if (ccT > 1.5) { ccT = -3; violation("Nasa maling lane (counterflow)!", 70); }
        } else {
            ccT = Math.max(0, ccT - dt);
        }

        // ---- waiting sheds + gas stations
        for (Shed sh : sheds) sh.y += speed * f;
        sheds.removeIf(sh -> sh.y > H + 140);
        passT -= dt;
        if (passT <= 0) {
            passT = lvShedGap(level) / (mode == Mode.RUSH ? 1.4 : 1.0) * (0.8 + rnd.nextDouble() * 0.5);
            if (!noPaxNow()) spawnShed(-120);
        }
        for (Gas gs : gases) gs.y += speed * f;
        gases.removeIf(gs -> gs.y > H + 160);
        stationT -= dt;
        if (fuel < fuelCap * 0.35 && stationT > 2.5) stationT = 2.5;
        if (stationT <= 0) {
            if (spawnGas(-170)) stationT = 17 + rnd.nextDouble() * 8; else stationT = 1.0;
        }
        shopT -= dt;                                                    // vulcanizing shops and karinderyas along the road
        if (shopT <= 0 && (mode != Mode.STORY || chap >= 2)) {
            int kd = wantKind > 0 ? wantKind : (energy < 55 ? 2 : (rnd.nextDouble() < 0.5 ? 1 : 2));
            if (spawnStop(-170, kd)) { wantKind = 0; shopT = 38 + rnd.nextDouble() * 22; } else shopT = 1.0;
        }

        // ---- intersections, traffic lights, cross traffic
        if (scroll >= nextInterAt && !nearFeature(-140, 100)) {
            spawnIntersection(-140);
            nextInterAt = scroll + lvInterGap(level) * (0.8 + rnd.nextDouble() * 0.5);
        }
        for (Inter in : inters) {
            in.y += speed * f;
            in.t += dt;
            int ls = light(in);
            if (ls == 2) {
                double re = redElapsed(in);
                in.xT -= dt;
                if (re > 1.0 && re < lvRed(level) - 3.0 && in.xT <= 0 && in.y > -100 && in.y < H + 60) {
                    spawnXCar(in);
                    in.xT = 0.8 + rnd.nextDouble() * 1.0;
                }
            }
            double stopY = in.y + 104, frontY = JEEP_Y - 55;
            if (in.lastStop < frontY && stopY >= frontY && ls == 2) violation("Nag-red light!", 80);
            in.lastStop = stopY;
        }
        for (XCar x : xcars) x.x += x.dir * x.v * f;
        xcars.removeIf(x -> x.x < -80 || x.x > 1320);
        inters.removeIf(in -> in.y > H + 260);
        xcars.removeIf(x -> !inters.contains(x.in));

        // ---- crosswalks, pedestrian signals + pedestrians
        if (scroll >= nextCwAt && !nearFeature(-100, 60)) {
            spawnCrosswalk(-100, null);
            nextCwAt = scroll + 2400 + rnd.nextDouble() * 1400;
        }
        for (Crosswalk cw : cws) {
            cw.y += speed * f;
            cw.t += dt;
            cw.spawnT -= dt;
            if (pedSig(cw) == 2 && cw.spawnT <= 0 && cw.y > -60 && cw.y < JEEP_Y - 200) {
                spawnPeds(cw);
                cw.spawnT = 1.4 + rnd.nextDouble() * 1.6;
            }
            for (Ped p : cw.peds) p.x += p.dir * p.v * f;
            cw.peds.removeIf(p -> p.x < 300 || p.x > 940);
            double bot = cw.y + 16, frontY = JEEP_Y - 55;
            boolean pedsOn = false;
            for (Ped p : cw.peds) if (p.x > ROAD_L - 10 && p.x < ROAD_R + 10) pedsOn = true;
            // mid-block pedestrian light: red for cars means stop at the line
            if (cw.in == null) {
                double stopY = cw.y + 40;
                if (cw.prevStop < frontY && stopY >= frontY && cwLight(cw) == 2) violation("Nag-red light sa pedestrian lane!", 80);
                cw.prevStop = stopY;
            }
            // people are crossing: you must come to a FULL STOP before the lane
            if (!cw.cited && pedsOn && bot < frontY && bot > frontY - 70 && speed > 0.6) {
                cw.cited = true;
                violation("Hindi huminto nang ganap sa tumatawid!", 60);
            }
            if (cw.prevBot < frontY && bot >= frontY && pedsOn && !cw.cited) {
                cw.cited = true;
                violation("Hindi nagbigay sa tumatawid!", 60);
            }
            cw.prevBot = bot;
        }
        cws.removeIf(cw -> cw.y > H + 120);

        // ---- traffic
        aiCars(f);
        for (Car c : cars) c.y += (c.opp ? speed + c.v : speed - c.v) * f;
        cars.removeIf(c -> c.y > H + 500 || c.y < -500);
        carT -= dt;
        if (carT <= 0) {
            carT = lvCarGap(level) / intensity * (0.6 + rnd.nextDouble() * 0.8);
            spawnCar(false);
        }
        if (lvBack(level) > 0) {
            backT -= dt;
            if (backT <= 0) {
                backT = 3 + rnd.nextDouble() * 3;
                if (rnd.nextDouble() < lvBack(level) * 2) spawnCar(true);
            }
        }

        // ---- collisions
        if (invul <= 0) {
            Rectangle2D jr = new Rectangle2D.Double(jx - 24, JEEP_Y - 50, 48, 100);
            boolean hitDone = false;
            for (int i = 0; i < cars.size() && !hitDone; i++) {
                Car c = cars.get(i);
                double cxs = c.x + roadShift(c.y);
                Rectangle2D cr = new Rectangle2D.Double(cxs - c.w / 2.0 + 3, c.y - c.h / 2.0 + 3, c.w - 6, c.h - 6);
                if (jr.intersects(cr)) {
                    hit(cxs, "ARAY! Nabangga ka!");
                    if (c.type == 2) cars.remove(i);
                    hitDone = true;
                }
            }
            for (int i = 0; i < xcars.size() && !hitDone; i++) {
                XCar x = xcars.get(i);
                Rectangle2D cr = new Rectangle2D.Double(x.x - 46, x.in.y + x.off - 21, 92, 42);
                if (jr.intersects(cr)) { hit(x.x, "ARAY! Nasalpok ng sasakyang tumatawid!"); hitDone = true; }
            }
            for (Crosswalk cw : cws) {
                if (hitDone) break;
                for (int i = 0; i < cw.peds.size(); i++) {
                    Ped p = cw.peds.get(i);
                    double px = p.x + roadShift(cw.y), py = cw.y + p.off;
                    if (jr.intersects(new Rectangle2D.Double(px - 9, py - 9, 18, 18))) {
                        cw.peds.remove(i);
                        timeLeft -= bumpTime() + 2;
                        speed = Math.max(0.8, speed * 0.3);
                        invul = 1.8;
                        shake = 16;
                        money = Math.max(0, money - 30);
                        say("NAKASAGASA ka ng tumatawid! -P30");
                        floatText(jx, JEEP_Y - 70, "-P30", new Color(255, 90, 90));
                        sfx(2);
                        sfx(3);
                        violation("Nakasagasa ng pedestrian!", 120);
                        hitDone = true;
                        break;
                    }
                }
            }
        }

        updatePolice(dt, f);
        updateEvents(dt, f);
        updateHazards(dt, f);
        updateTerminals(dt, f);
        updateExtras(dt, f);
        updateRequests(dt);
        updateVehicle(dt);
        updateRadio(dt);
        updateRoute(dt);

        // ---- payment starts by itself right after the passenger is seated
        if (autoPayRider != null) {
            boolean still = false;
            for (Rider q : seats) if (q == autoPayRider && q.st == 1 && !q.cheat) still = true;
            if (!still) autoPayRider = null;
            else if (transPhase == 0 && state == State.PLAY && !paused) {
                autoPayT -= dt;
                if (autoPayT <= 0) { Rider q = autoPayRider; autoPayRider = null; startPay(q); return; }
            }
        }
        // ---- passengers inside the jeep
        for (int i = 0; i < seats.length; i++) {
            Rider r = seats[i];
            if (r == null) continue;
            if (r.cargo) {                                    // goods leave with their owner
                boolean here = false;
                for (Rider o : seats) if (o == r.owner) here = true;
                if (!here) seats[i] = null;
                continue;
            }
            r.t += dt;
            if (r.st == 0 && r.t >= r.readyAt) {
                r.st = 1;
                if (r.cheat) {
                    floatText(jx, JEEP_Y - 40, "Ayaw magbayad!", new Color(255, 100, 100));
                    sfx(5);
                } else if (r.auto) {
                    r.st = 2;
                    if (r.disc != 0) discGiven += r.regular - r.fare;
                    money += r.fare;
                    scoreFares += r.fare;
                    if (mode == Mode.ENDLESS) timeLeft = Math.min(120, timeLeft + 2);
                    floatText(jx, JEEP_Y - 40, "+P" + r.fare + " (sakto)", new Color(255, 215, 60));
                    sfx(0);
                } else {
                    floatText(jx, JEEP_Y - 40, "Bayad po! P" + r.fare, new Color(255, 225, 90));
                    sfx(10);
                    if (autoPayRider == null) { autoPayRider = r; autoPayT = 0.7; }
                }
            }
            if (!r.wantOff && r.t >= r.total) {
                r.wantOff = true;
                r.offT = 0;
                floatText(jx, JEEP_Y - 30, "Para po!" + (r.wantKind >= 0 ? " (" + SHED_NAME[r.wantKind] + ")" : ""), new Color(120, 235, 255));
                say("\"Para po!\" - huminto sa " + (r.wantKind >= 0 ? SHED_NAME[r.wantKind] : "isang waiting shed") + "!");
                sfx(9);
            }
            if (r.wantOff) {
                r.offT += dt;
                if (r.offT > r.offLimit) {
                    money = Math.max(0, money - r.latePen);
                    floatText(jx, JEEP_Y - 30, (r.style == ST_OFFICE ? "Na-late sila! -P" : "Nalagpasan! -P") + r.latePen, new Color(255, 90, 90));
                    say((r.style == ST_OFFICE ? "Na-late ang empleyado! -P" : "Nalagpasan mo ang bababa! -P") + r.latePen);
                    seats[i] = null;
                }
            }
        }

        // stopping (slow) next to a shed lets the "Para po!" passengers get off
        boolean anyOff = false;
        for (Rider r : seats) if (r != null && !r.cargo && r.wantOff) anyOff = true;
        wrongT -= dt;
        if (anyOff && speed <= 2.5) {
            Shed stop = nearestShed();
            if (stop != null) {
                List<Rider> off = offAt(stop);
                if (!off.isEmpty()) { startAlight(off, stop); return; }
                wrongStopHint(stop);
            }
        }

        // effects
        for (FT t : fts) { t.y -= 0.9 * f; t.life -= dt; }
        fts.removeIf(t -> t.life <= 0);
        for (Flyer fl : flyers) { fl.x += fl.vx * f; fl.y += speed * f * 0.6; fl.rot += 0.45 * f; fl.life -= dt; }
        flyers.removeIf(fl -> fl.life <= 0);

        if (pendingEnd != 0) { finishRun(false); return; }     // licence suspended / traffic school failed

        if (mode == Mode.STORY) { storyTick(dt); if (state != State.PLAY) return; }
        // win / lose
        if (mode != Mode.ENDLESS && mode != Mode.STORY && money >= target()) {
            finishRun(true);
        } else if (timeLeft <= 0) {
            timeLeft = 0;
            finishRun(false);
        }
    }
}
