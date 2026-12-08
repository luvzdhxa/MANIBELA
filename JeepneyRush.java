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
 * MAIN LOGIC  - game loop, update(), spawning, input (keyboard/mouse), scenes, story flow, main().
 * This is the entry point: run JeepneyRush.
 */
public class JeepneyRush extends JeepneyLogin {


    // ================================================================ setup
    public JeepneyRush() {
        setPreferredSize(new Dimension(W, H));
        setFocusable(true);
        setFocusTraversalKeysEnabled(false);
        addKeyListener(this);
        addMouseListener(this);
        addMouseMotionListener(this);


        loadSave();
        timer = new javax.swing.Timer(16, this);          // kept for compatibility; the precise loop (startLoop) drives the game
        startMusic();
        startEngine();
        startAmbience();
    }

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

    int famMood() { return (moodBea + moodMisis) / 2; }
    double startEnergy() { return Math.min(100, 55 + 0.45 * famMood()); }
    double energyMul() { return energy < 12 ? 0.7 : energy < 30 ? 0.85 : 1.0; }
    double breakFactor() { return Math.max(0.2, 1 - 0.2 * up[3]) * (tuneT > 0 ? 0.5 : 1.0); }
    boolean breakEnabled() { return mode == Mode.RUSH || mode == Mode.ENDLESS || (mode == Mode.STORY && chap >= 2); }
    void moment(int score, String text) { if (score > momScore) { momScore = score; momText = text; } }
    void clampMoods() { moodBea = Math.max(0, Math.min(100, moodBea)); moodMisis = Math.max(0, Math.min(100, moodMisis)); }

    /** a random breakdown while driving: a flat tyre or an overheating engine */
    void randomBreakdown() {
        breakT = (75 + rnd.nextDouble() * 60) / breakFactor();
        if (flatT > 0 || overheatT > 0) return;
        if (rnd.nextBoolean()) {
            flatT = 12;
            say("FLAT TYRE! Pumutok ang gulong - humanap ng vulcanizing shop.");
            shake = Math.max(shake, 8);
            sfx(2);
        } else {
            heat = Math.max(heat, 94);
            say("Umuusok ang makina! Bagalan mo, o humanap ng mekaniko.");
            sfx(5);
        }
        wantKind = 1;
        shopT = Math.min(shopT, 3.0);
    }

    boolean spawnStop(double y, int kind) {
        for (Gas gs : gases) if (gs.y < H + 100) return false;
        if (nearFeature(y, 90)) return false;
        Gas gs = new Gas();
        gs.left = false;
        gs.y = y;
        gs.kind = kind;
        gases.add(gs);
        return true;
    }

    int shopCost(int kind, int i) {
        double sc = mode == Mode.SCHOOL ? 1.0 : 1.15;
        return round5(SHOP_BASE[kind][i] * sc);
    }

    boolean shopUseful(int kind, int i) {
        if (kind == 1) return i == 0 ? flatT > 0 : i == 1 ? (heat > 40 || overheatT > 0) : true;
        return energy < 98;
    }

    void startShop(Gas gs) {
        fuelGas = gs;
        shopMsg = gs.kind == 1 ? "Ano po ang ipapagawa, boss?" : "Kain muna tayo, boss! Anong order mo?";
        go(() -> { state = State.FUEL; kL = kR = kU = kD = false; });
    }

    void shopBuy(int i) {
        if (fuelGas == null || fuelGas.kind == 0 || i < 0 || i > 2) return;
        int kd = fuelGas.kind, cost = shopCost(kd, i);
        if (!shopUseful(kd, i)) {
            shopMsg = kd == 1 ? (i == 0 ? "Wala namang butas ang gulong, boss!" : "Malamig pa naman ang makina, boss!") : "Busog ka pa, boss!";
            sfx(2);
            return;
        }
        if (money < cost) { shopMsg = "Kulang ang pera mo, boss. P" + cost + " ang bayad."; sfx(2); return; }
        money -= cost;
        if (kd == 1) {
            if (i == 0) { flatT = 0; shopMsg = "Ayos na ang gulong! -P" + cost; }
            else if (i == 1) { overheatT = 0; heat = 15; shopMsg = "Malamig na ang makina! -P" + cost; }
            else { tuneT = 90; flatT = 0; overheatT = 0; heat = Math.min(heat, 25); breakT = Math.max(breakT, 60); shopMsg = "Tune-up tapos na! Mas matibay ang jeep ng 90 segundo. -P" + cost; }
            moment(i < 2 ? 12 : 7, "Naayos ang jeep sa vulcanizing ni Mang Tonyo");
        } else {
            energy = Math.min(100, energy + MEAL_GAIN[i]);
            shopMsg = "Ang sarap! +" + MEAL_GAIN[i] + " energy. -P" + cost;
            moment(9, "Kumain sa karinderya ni Ate Luz");
        }
        sfx(0);
    }

    void endShop() {
        go(() -> { state = State.PLAY; stallT = 0; say("Salamat po! Balik kayo ulit."); });
    }

    void shopClick(Point p) {
        for (int i = 0; i < 3; i++) if (shopRow(i).contains(p)) { shopBuy(i); return; }
        if (shopLeave().contains(p)) endShop();
    }

    void homeOpen() {
        int base = hasExpenses() ? Math.max(200, Math.min(target(), 1500)) : 400;
        groceryCost = round5(Math.max(40, Math.min(150, base * 0.10)));
        schoolInst = round5(Math.max(50, Math.min(120, base * 0.12)));
        homeGroc = false;
        homeChoice = -1;
        homeMsg = "Welcome home, Tay!";
        List<Integer> ok = new ArrayList<>();
        for (int i = 0; i < DILS.length; i++) if (i != homeLastDil && (!DILS[i].needDebt || debt > 0)) ok.add(i);
        homeDil = ok.get(rnd.nextInt(ok.size()));
        resView = 1;
        sfx(1);
    }

    void homeBuyGroc() {
        if (homeGroc) return;
        if (wallet < groceryCost) { homeMsg = "Kulang ang pera para sa grocery."; sfx(2); return; }
        wallet -= groceryCost;
        homeGroc = true;
        moodMisis += 12;
        clampMoods();
        homeMsg = "Masayang nag-grocery si Misis!  Misis +12";
        sfx(0);
    }

    void homeSchool() {
        if (wallet < schoolInst) { homeMsg = "Kulang ang pera para sa school fee."; sfx(2); return; }
        wallet -= schoolInst;
        schoolFund += schoolInst;
        moodBea += 4;
        if (schoolFund >= SCHOOL_GOAL) {
            schoolFund -= SCHOOL_GOAL;
            feesPaid++;
            schoolDue = 5;
            moodBea += 15;
            homeMsg = "BAYAD NA ANG SCHOOL FEE ni Bea! Proud na proud siya sa iyo.  Bea +19";
            sfx(8);
        } else {
            homeMsg = "Naipon para sa school fee: P" + schoolFund + " / P" + SCHOOL_GOAL + "  Bea +4";
            sfx(0);
        }
        clampMoods();
    }

    void homeChoose(int j) {
        if (homeChoice >= 0 || homeDil < 0) return;
        Dil d = DILS[homeDil];
        int cost = j == 0 ? d.costA : d.costB;
        if (wallet < cost) { homeMsg = "Kulang ang pera mo para diyan."; sfx(2); return; }
        wallet -= cost;
        int db = j == 0 ? d.beaA : d.beaB, dm = j == 0 ? d.misA : d.misB;
        moodBea += db;
        moodMisis += dm;
        debt = Math.max(0, debt + (j == 0 ? d.debtA : d.debtB));
        clampMoods();
        homeChoice = j;
        homeLastDil = homeDil;
        homeMsg = (db != 0 ? "Bea " + sg(db) + "   " : "") + (dm != 0 ? "Misis " + sg(dm) : "") + (db == 0 && dm == 0 ? "Walang nagbago sa mood ng pamilya." : "");
        sfx(cost > 0 ? 0 : 1);
    }

    /** the day is over: unmet needs lower the family's mood; skipping the trip home hurts more */
    void homeSettle(boolean visited) {
        if (visited) {
            if (!homeGroc) moodMisis -= 8;
            if (homeChoice < 0) { moodBea -= 3; moodMisis -= 3; }
            moodBea -= 3;
            moodMisis -= 3;
        } else {
            moodBea -= 8;
            moodMisis -= 8;
        }
        schoolDue--;
        if (schoolDue <= 0) {
            if (schoolFund < SCHOOL_GOAL) moodBea -= 20;
            schoolDue = 5;
        }
        clampMoods();
        homeDays++;
        homePending = false;
        save();
    }

    void homeLeave() {
        homeSettle(true);
        resView = 0;
        sfx(1);
    }

    void savePhoto(boolean fullScreen) {
        try {
            java.io.File dir = new java.io.File(System.getProperty("user.home"), "JeepneyRush_Photos");
            dir.mkdirs();
            String name = (fullScreen ? "screenshot_" : "biyahe_") + new java.text.SimpleDateFormat("yyyyMMdd_HHmmss").format(new java.util.Date()) + ".png";
            java.awt.image.BufferedImage im;
            if (fullScreen) {
                im = new java.awt.image.BufferedImage(Math.max(1, getWidth()), Math.max(1, getHeight()), java.awt.image.BufferedImage.TYPE_INT_RGB);
                Graphics2D gg = im.createGraphics();
                paint(gg);
                gg.dispose();
            } else {
                im = new java.awt.image.BufferedImage(800, 540, java.awt.image.BufferedImage.TYPE_INT_ARGB);
                Graphics2D gg = im.createGraphics();
                drawTripCard(gg, 800, 540);
                gg.dispose();
            }
            javax.imageio.ImageIO.write(im, "png", new java.io.File(dir, name));
            photoMsg = "Na-save: JeepneyRush_Photos/" + name;
            cardMsg = "Na-save sa  " + dir.getAbsolutePath();
            sfx(8);
        } catch (Exception ex) {
            photoMsg = "Hindi ma-save ang litrato.";
            cardMsg = photoMsg;
        }
        photoMsgT0 = uiClock;
    }

    // ---------------------------------------------------------------- input for the home screen and the trip card
    void resViewKey(KeyEvent e) {
        int k = e.getKeyCode();
        if (resView == 1) {
            if (k == KeyEvent.VK_1) homeBuyGroc();
            else if (k == KeyEvent.VK_2) homeSchool();
            else if (k == KeyEvent.VK_3) homeChoose(0);
            else if (k == KeyEvent.VK_4) homeChoose(1);
            else if (k == KeyEvent.VK_ENTER || k == KeyEvent.VK_SPACE || k == KeyEvent.VK_ESCAPE) homeLeave();
        } else if (resView == 2) {
            if (k == KeyEvent.VK_P || k == KeyEvent.VK_S) savePhoto(false);
            else if (k == KeyEvent.VK_ESCAPE || k == KeyEvent.VK_ENTER || k == KeyEvent.VK_SPACE) { resView = 0; sfx(1); }
        }
    }

    void resViewClick(Point p) {
        if (resView == 1) {
            if (homeRow(0).contains(p)) homeBuyGroc();
            else if (homeRow(1).contains(p)) homeSchool();
            else if (homeOpt(0).contains(p)) homeChoose(0);
            else if (homeOpt(1).contains(p)) homeChoose(1);
            else if (homeLeaveBtn().contains(p)) homeLeave();
        } else if (resView == 2) {
            if (cardSaveBtn().contains(p)) savePhoto(false);
            else if (cardBackBtn().contains(p)) { resView = 0; sfx(1); }
        }
    }                                // PROFILE screen: showing the badge wall

    boolean achOn(int i) { return (achMask & (1L << i)) != 0; }

    int achCount() {
        int c = 0;
        for (int i = 0; i < ACH_N; i++) if (achOn(i)) c++;
        return c;
    }

    int achGoal(int i) { return i == 16 ? Math.max(1, NCHAP) : ACH_GOAL[i]; }

    int achCur(int i) {
        int v;
        switch (i) {
            case 0: v = lifeRuns; break;
            case 1: case 2: v = lifePax; break;
            case 5: v = winStreak; break;
            case 6: v = lifeChangeOk; break;
            case 7: case 8: v = lifeChainOk; break;
            case 10: v = lifeDodged; break;
            case 11: v = (int) lifeKm(); break;
            case 15: v = lifeWins; break;
            case 16: v = 0; for (boolean b : chapDone) if (b) v++; break;
            case 17: v = lifeEarned; break;
            default: v = achOn(i) ? 1 : 0; break;
        }
        return achOn(i) ? achGoal(i) : Math.min(v, achGoal(i));
    }

    void achUnlock(int i) {
        if (achOn(i)) return;
        achMask |= 1L << i;
        achQueue.add(i);
        sfx(8);
        save();
    }

    /** unlocks every counter-based badge whose goal has been reached */
    void checkAch() {
        for (int i = 0; i < ACH_N; i++) if (!ACH_EVT[i] && !achOn(i) && achCur(i) >= achGoal(i)) achUnlock(i);
    }

    /** a passenger just boarded: Siksikan! (10 riders at once) */
    void achBoard() {
        int c = 0;
        for (Rider q : seats) if (q != null && !q.cargo) c++;
        if (c >= 8) moment(10 + c, "Siksikan! " + c + " pasahero sa iisang jeep");
        if (c >= 10) achUnlock(12);
        checkAch();
    }

    /** the run just ended (money is still this run's takings) */
    void achRunEnd(boolean win) {
        if (win) {
            int pax = lifePax - runPax0;
            if (lifeCrashes == runCrash0 && pax >= 3) achUnlock(3);                                   // Zero Crash Run
            if (runDemerits == 0 && lifeTickets == runTix0 && pax >= 5) achUnlock(4);                 // Walang Ticket
            if (money >= 400) achUnlock(9);                                                           // Boundary Boss
            if (curCond == C_STORM || lastCond == C_STORM) achUnlock(13);                             // Bagyo Survivor
            if (curCond == C_NIGHT || lastCond == C_NIGHT) achUnlock(14);                             // Gabi Driver
        }
        checkAch();
    }

    boolean setOn(int i) { return i == 6 ? FULL : i == 2 ? radioOn : i == 3 ? colorBlind : i == 4 ? shakeOn : muted; }

    void setAdjust(int i, int d) {
        if (i == 0) musicVol = clamp(Math.round((musicVol + d * 0.1) * 10) / 10.0, 0, 1);
        else if (i == 1) { sfxVol = clamp(Math.round((sfxVol + d * 0.1) * 10) / 10.0, 0, 1); sfx(0); }
        else setFlip(i);
        save();
    }

    void setFlip(int i) {
        switch (i) {
            case 2: radioOn = !radioOn; if (!radioOn) radioShow = 0; break;
            case 3: colorBlind = !colorBlind; break;
            case 4: shakeOn = !shakeOn; break;
            case 5: toggleMute(); break;
            case 6: setFullscreen(!FULL); break;
            default: break;
        }
        sfx(1);
        save();
    }

    void settingsKey(int k) {
        if (k == KeyEvent.VK_UP || k == KeyEvent.VK_W) { setSel = (setSel + NSET - 1) % NSET; sfx(1); }
        else if (k == KeyEvent.VK_DOWN || k == KeyEvent.VK_S) { setSel = (setSel + 1) % NSET; sfx(1); }
        else if (k == KeyEvent.VK_LEFT || k == KeyEvent.VK_A) setAdjust(setSel, -1);
        else if (k == KeyEvent.VK_RIGHT || k == KeyEvent.VK_D) setAdjust(setSel, 1);
        else if ((k == KeyEvent.VK_ENTER || k == KeyEvent.VK_SPACE) && setSel >= 2) setFlip(setSel);
    }

    void settingsClick(Point p) {
        if (backBtn().contains(p)) { save(); goState(settingsFrom); return; }
        for (int i = 0; i < NSET; i++) {
            if (!setRow(i).contains(p)) continue;
            setSel = i;
            if (i < 2) {
                if (setMinus(i).contains(p)) setAdjust(i, -1);
                else if (setPlus(i).contains(p)) setAdjust(i, 1);
            } else if (setToggle(i).contains(p)) {
                setFlip(i);
            }
        }
    }

    boolean spawnTerminal(double y) {
        if (nearFeature(y, 180)) return false;
        Term tm = new Term();
        tm.y = y;
        for (int i = 0; i < 4; i++) tm.pj[i] = rnd.nextInt(JEEP_COL.length - 1);
        terms.add(tm);
        say("TERMINAL sa kanan! Pumasok at hintayin ang barker para mapuno ang jeep.");
        return true;
    }

    void updateTerminals(double dt, double f) {
        for (Term tm : terms) tm.y += speed * f;
        terms.removeIf(tm -> tm.y > H + 220);
        termT -= dt;
        if (termT <= 0) {
            if (terms.isEmpty() && spawnTerminal(-230)) termT = 50 + rnd.nextDouble() * 30;
            else termT = 1.5;
        }
    }

    Term nearestTerminal() {
        Term best = null;
        double bd = 1e9;
        for (Term tm : terms) {
            double cx = CURB_R + roadShift(tm.y);
            double dx = Math.abs(cx - jx), dy = Math.abs(tm.y - JEEP_Y);
            if (dx < 140 && dy < 110 && dy < bd) { best = tm; bd = dy; }
        }
        return best;
    }

    void startTerminal(Term tm) {
        curTerm = tm;
        tQueue.clear();
        int n = 3 + rnd.nextInt(3);
        for (int i = 0; i < n; i++) tQueue.add(newWaiting(pickArchHere(), -1, null));
        tAhead = 1 + rnd.nextInt(2);
        tAheadT = 2.4;
        tBoardT = 0.5;
        tArriveT = 1.0;
        tClock = 0;
        tWait = 0;
        tBoarded = 0;
        tHang = false;
        tFull = false;
        tLine = "Pila muna po! May " + tAhead + " pang jeep na nauuna sa inyo.";
        tLineT = 2.4;
        go(() -> { state = State.TERMINAL; kL = kR = kU = kD = false; sfx(1); });
    }

    void updateTerminal(double dt) {
        tClock += dt;
        tWait += dt;
        timeLeft -= dt;                                  // waiting for passengers costs time!
        if (timeLeft <= 0) { timeLeft = 0; endTerminal(); return; }
        tLineT -= dt;
        tArriveT -= dt;
        if (tArriveT <= 0) {
            tArriveT = 1.0 + rnd.nextDouble() * 1.4;
            if (tQueue.size() < 6) tQueue.add(newWaiting(pickArchHere(), -1, null));
        }
        if (tAhead > 0) {                                // other jeepneys load first
            tAheadT -= dt;
            if (tAheadT <= 0) {
                tAhead--;
                tAheadT = 2.4;
                tLine = tAhead > 0 ? "Isa pa bago kayo, kabayan. Hintay lang po!" : "Kayo na po, kabayan! Sakay na! Bayan, bayan!";
                tLineT = 2.4;
                sfx(9);
            }
            return;
        }
        tBoardT -= dt;
        if (tBoardT > 0) return;
        tBoardT = 0.75 + rnd.nextDouble() * 0.45;
        for (int i = 0; i < tQueue.size(); i++) {
            Rider r = boardOne(tQueue.get(i), tHang);
            if (r == null) continue;
            tQueue.remove(i);
            tBoarded++;
            tFull = false;
            sfx(1);
            tLine = reqActive(r) ? "\"" + reqLine(r) + "\"" : BARKER[rnd.nextInt(BARKER.length)];
            tLineT = reqActive(r) ? 2.6 : 1.6;
            return;
        }
        if (!tQueue.isEmpty()) {                         // somebody is waiting but nobody fits
            tFull = true;
            if (tLineT <= 0) {
                tLine = (tHang || findExtraSlot() < 0) ? "Puno na po! Alis na, driver!" : "Puno na ang upuan! Pasabitin ba ang iba? (SPACE)";
                tLineT = 2.4;
            }
        } else if (tLineT <= 0) {
            tLine = BARKER[rnd.nextInt(BARKER.length)];
            tLineT = 2.0;
        }
    }

    void toggleHang() {
        tHang = !tHang;
        tFull = false;
        tLine = tHang ? "Sige, sabit na po sa likod! Kapit mabuti!" : "Sige, uupo na lang po ang sasakay.";
        tLineT = 2.2;
        sfx(1);
    }

    void endTerminal() {
        if (curTerm != null) curTerm.used = true;
        int seated = 0;
        for (int i = 0; i < NSEAT; i++) if (seats[i] != null) seated++;
        final int fee = tBoarded > 0 ? 10 : 0;
        final int bonus = seated >= NSEAT ? 30 : 0;
        money = Math.max(0, money - fee) + bonus;
        scoreFares += bonus;
        final String m = tBoarded == 0 ? "Umalis ka sa terminal nang walang nasakay."
                : "Alis na! " + tBoarded + " ang nasakay" + (bonus > 0 ? " - FULL! +P30" : "") + (fee > 0 ? " (-P10 kay barker)" : "")
                + (hangCount() > 0 ? ". Ingat, may nakasabit!" : "");
        hangPrompt = null;
        go(() -> {
            state = State.PLAY;
            say(m);
            if (bonus > 0) floatText(jx, JEEP_Y - 70, "FULL! +P30", new Color(255, 215, 60));
        });
    }

    // ================================================================ standing + hanging passengers
    // Slots 0-7 are the benches, 8-9 are standing in the aisle (tayo) and 10-11 hang on the rear step (sabit).
    // Extra riders pay +P5, but the jeep gets slower, hangers can fall off and traffic police fine overloaded jeeps.
    int freeSeatCount() {
        int n = 0;
        for (int i = 0; i < NSEAT; i++) if (seats[i] == null) n++;
        return n;
    }

    int findExtraSlot() {
        for (int i = NSEAT; i < NSLOT; i++) if (seats[i] == null) return i;
        return -1;
    }

    int extraCount() {
        int n = 0;
        for (int i = NSEAT; i < NSLOT; i++) if (seats[i] != null) n++;
        return n;
    }

    int hangCount() {
        int n = 0;
        for (int i = NSEAT + NSTAND; i < NSLOT; i++) if (seats[i] != null) n++;
        return n;
    }

    /** Seat (or, if allowed, stand/hang) one waiting person. Returns the new rider, or null when there is no room. */
    Rider boardOne(Waiting w, boolean allowExtra) {
        int need = seatsNeeded(w.style);
        int slot = findSlot(need);
        boolean extra = false;
        if (slot < 0 && allowExtra && need == 1) {
            slot = findExtraSlot();
            extra = slot >= 0;
        }
        if (slot < 0) return null;
        Rider r = new Rider();
        int reg = w.regular + (extra ? 5 : 0);
        r.regular = reg;
        r.disc = w.disc;
        r.fare = w.disc != 0 ? reg * 4 / 5 : reg;
        r.cheat = w.cheat;
        r.auto = !w.cheat && rnd.nextDouble() < 0.4;
        r.shirt = w.shirt;
        r.skin = w.skin;
        r.style = w.style;
        r.dest = w.dest;
        r.wantKind = w.wantKind;
        r.readyAt = 1.2 + rnd.nextDouble() * 1.5;
        r.total = r.readyAt + 5 + rnd.nextDouble() * 5;
        if (r.style == ST_OFFICE) { r.total = r.readyAt + 3 + rnd.nextDouble() * 3; r.offLimit = 8; r.latePen = 20; }
        if (r.style == ST_TOURIST) { r.total = r.readyAt + 8 + rnd.nextDouble() * 4; r.offLimit = 22; }
        seats[slot] = r;
        lifePax++;
        achBoard();
        storyBoard(r);
        assignRequest(r);
        if (need == 2) {
            Rider c = new Rider();
            c.cargo = true; c.owner = r; c.st = 2; c.style = ST_VENDOR; c.shirt = r.shirt; c.skin = r.skin; c.total = 1e9;
            seats[slot + 1] = c;
        }
        return r;
    }

    void fall(int i, String why) {
        Rider r = seats[i];
        if (r == null) return;
        seats[i] = null;
        Flyer fl = new Flyer();
        fl.x = jx + SLOT_X[i];
        fl.y = JEEP_Y + 64;
        fl.vx = rnd.nextBoolean() ? -2.5 : 2.5;
        fl.life = 1.6;
        fl.shirt = r.shirt;
        fl.skin = r.skin;
        flyers.add(fl);
        money = Math.max(0, money - 40);
        timeLeft -= 3;
        shake = Math.max(shake, 10);
        floatText(jx, JEEP_Y + 80, "NAHULOG! -P40", new Color(255, 90, 90));
        say(why + " -P40 pang-ospital, -3s");
        sfx(3);
    }

    void dropHangers(double p, String why) {
        for (int i = NSEAT + NSTAND; i < NSLOT; i++) {
            if (seats[i] != null && rnd.nextDouble() < p) fall(i, why);
        }
    }

    void updateExtras(double dt, double f) {
        // standing riders take a bench as soon as one frees up; hanging ones move inside a little later
        for (int i = NSEAT; i < NSLOT; i++) {
            Rider r = seats[i];
            if (r == null || r.cargo) continue;
            boolean stand = i < NSEAT + NSTAND;
            if (r.t < (stand ? 0.8 : 3.0)) continue;
            int s = findSlot(1);
            if (s >= 0) {
                seats[s] = r;
                seats[i] = null;
                floatText(jx, JEEP_Y + 10, stand ? "Umupo na!" : "Pumasok na sa loob!", new Color(150, 235, 170));
            }
        }
        int hang = hangCount();
        if (hang > 0) {
            double steer = (kR ? 1 : 0) - (kL ? 1 : 0);
            double p = 0;
            if (kD && speed > 5.5) p += 0.28;                       // slamming the brakes
            if (steer != 0 && speed > 8.0) p += 0.12;               // swerving fast
            if (curCond == C_RAIN || curCond == C_STORM) p *= 1.5;
            if (p > 0) {
                for (int i = NSEAT + NSTAND; i < NSLOT; i++) {
                    if (seats[i] != null && rnd.nextDouble() < p * dt) fall(i, "Nahulog ang nakasabit sa biglang galaw!");
                }
            }
            // traffic enforcers spot overloaded jeepneys
            if (pol == null && polCool <= 0 && rnd.nextDouble() < dt * 0.012 * hang * (1 + level * 0.01)) {
                violation("Overloading - may nakasabit sa likod!", 100);
            }
        }
    }

    // ---------------------------------------------------------------- police + traffic violations
    void violation(String why, int fine) {
        if (school && pendingEnd == 0) { pendingEnd = 2; say("Citation! Traffic school failed."); }
        if (pol != null) {
            if (pol.st < 2) { pol.fine += fine / 2; say(why + " Dagdag multa!"); }
            return;
        }
        if (polCool > 0) { say(why + " (buti na lang walang pulis)"); return; }
        pol = new Police();
        pol.x = jx;
        pol.y = H + 170;
        pol.st = 0;
        pol.reason = why;
        pol.fine = fine;
        sirenT = 0;
        say(why + " Hinahabol ka ng pulis!");
        sfx(5);
    }

    void updatePolice(double dt, double f) {
        polCool -= dt;
        if (pol == null) return;
        Police p = pol;
        if (p.st == 3) return;
        if (p.st < 2) {
            sirenT -= dt;
            if (sirenT <= 0) {
                sirenT = 0.7;
                sirenFlip = !sirenFlip;
                if (sirenFlip) tone(900, 700, 0.3, 0.16, 1); else tone(700, 900, 0.3, 0.16, 1);
            }
        }
        if (p.st == 0) {
            p.y -= (2.8 + Math.min(1.5, level * 0.03)) * f;
            p.x += clamp(jx - p.x, -3.5 * f, 3.5 * f);
            if (p.y <= JEEP_Y + 110) { p.st = 1; p.t = 0; p.stopT = 0; say("PULIS! HUMINTO! Bagalan hanggang tumigil!"); }
        } else if (p.st == 1) {
            p.y += (JEEP_Y + 110 - p.y) * 0.2 * f;
            p.x += clamp(jx - p.x, -3.5 * f, 3.5 * f);
            p.t += dt;
            if (speed <= 0.3) p.stopT += dt; else p.stopT = Math.max(0, p.stopT - dt);
            if (p.stopT >= 1.2) {
                startTicket(p, false);
            } else if (p.t > 11) {
                timeLeft -= bumpTime() + 2;
                shake = 16;
                sfx(2);
                startTicket(p, true);
            }
        } else if (p.st == 2) {
            p.y -= 9 * f;
            if (p.y < -260) pol = null;
        }
    }

    void startTicket(Police p, boolean rammed) {
        int fine = rammed ? p.fine * 2 : p.fine;
        ticketFine = fine;
        p.st = 3;
        sceneLines = new ArrayList<>();
        line("P", "Magandang araw po, sir. Pakipakita po ng lisensya at rehistro.");
        line("D", "Eto po, sir. Ano po ba ang nagawa ko?");
        line("P", rammed ? "Sir, hindi po kayo huminto agad nang pinahinto namin kayo. Doble po ang multa." : "Nilabag po ninyo ang batas-trapiko: " + p.reason);
        String ev = evidence(p.reason);
        if (!ev.isEmpty()) line("P", ev);
        line("P", "P" + fine + " po ang multa. Sa susunod, mag-ingat po tayo.");
        if (!school) line("P", "May " + ticketPts(fine) + " demerit point po ito sa lisensya ninyo (" + Math.min(DEMERIT_MAX, demerits + ticketPts(fine)) + "/" + DEMERIT_MAX + ").");
        line("D", "Opo, sir. Pasensya na po, hindi na po mauulit.");
        Rider cop = new Rider();
        cop.skin = SKINS[2];
        cop.shirt = new Color(40, 70, 160);
        cop.style = 2;
        Shed hid = new Shed();
        hid.hidden = true;
        hid.roof = Color.GRAY;
        go(() -> beginScene(2, java.util.Collections.singletonList(cop), hid));
    }

    // ---------------------------------------------------------------- fuel station scene
    void startFuel(Gas gs) {
        if (heat > 40 || overheatT > 0) { overheatT = 0; heat = 20; say("Binuhusan ng tubig ang makina - lumamig na! (Sa vulcanizing ang flat tyre.)"); }
        fuelGas = gs;
        fuelCost = 0;
        pumpDone = false;
        fuelClick = 0;
        go(() -> { state = State.FUEL; kL = kR = kU = kD = false; });
    }

    void updateFuel(double dt) {
        if (fuelGas != null && fuelGas.kind != 0) return;                 // shops have no pump
        if (pumpDone) return;
        double add = Math.min(16 * dt, fuelCap - fuel);
        double cost = add * gasPrice();
        if (cost > money) {
            add = money / gasPrice();
            cost = money;
            pumpDone = true;
        }
        fuel += add;
        money -= cost;
        fuelCost += cost;
        fuelClick -= dt;
        if (fuelClick <= 0 && add > 0) { fuelClick = 0.22; tone(300, 340, 0.05, 0.12, 1); }
        if (fuel >= fuelCap - 0.01) { fuel = fuelCap; pumpDone = true; }
        if (pumpDone) sfx(8);
    }

    void endFuel() {
        if (fuelCost > 0) refuels++;
        String m = fuelCost > 0 ? "Nagpagas ka! -P" + (int) Math.round(fuelCost) : "Hindi ka nagpagas.";
        go(() -> {
            state = State.PLAY;
            lowWarned = fuel < fuelCap * 0.25;
            stallT = 0;
            say(m);
        });
    }

    // ---------------------------------------------------------------- fare + change scene
    void startPay(Rider r) {
        payRider = r;
        for (int pz : new int[]{16 | 32, 16 | 32 | 4}) npcSprite(r.skin, r.shirt, r.style, pz, false);   // pre-build so the pay screen never hitches
        payFare = r.fare;
        int[] dens = {20, 50, 100, 200, 500};
        List<Integer> opts = new ArrayList<>();
        for (int d : dens) if (d >= payFare && (level >= 8 || d <= 100) && (level >= 20 || d <= 200)) opts.add(d);
        int bill;
        if (opts.contains(payFare) && rnd.nextDouble() < 0.15) {
            bill = payFare;
        } else {
            List<Integer> o2 = new ArrayList<>(opts);
            o2.remove(Integer.valueOf(payFare));
            bill = o2.isEmpty() ? payFare : o2.get(rnd.nextInt(o2.size()));
        }
        payBill = bill;
        payChange = bill - payFare;
        payInput.setLength(0);
        payPhase = 0;
        payT = 0;
        payResT = 0;
        payOk = false;
        payMsg = "";
        payChain.clear();
        payIsChain = false;
        payHandSeen = 0;
        java.util.Arrays.fill(trayCnt, 0);
        trayOrder.clear();
        int ps = -1;
        for (int i = 0; i < seats.length; i++) if (seats[i] == r) ps = i;
        if (ps >= 0 && rnd.nextDouble() < 0.55) {            // "Pakibayad po!" - the fare comes through the riders sitting nearer the driver
            List<Integer> cand = new ArrayList<>();
            for (int j = 0; j < seats.length; j++) if (j != ps && seats[j] != null && !seats[j].cargo && SLOT_Y[j] < SLOT_Y[ps]) cand.add(j);
            cand.sort((a, b) -> SLOT_Y[b] - SLOT_Y[a]);
            for (int j = 0; j < cand.size() && payChain.size() < 3; j++) payChain.add(seats[cand.get(j)]);
            payIsChain = !payChain.isEmpty();
        }
        payPassDur = payIsChain ? 1.0 + 0.7 * payChain.size() : 1.6;

        // Exact fare: accept it immediately. There is no change to calculate,
        // so keep the player in the driving view instead of opening the PAY screen.
        if (payChange == 0) {
            payRider.st = 2;
            runPaid++;
            if (payRider.disc != 0) discGiven += payRider.regular - payRider.fare;
            scoreFares += payFare;
            money += payFare;
            if (mode == Mode.ENDLESS) timeLeft = Math.min(120, timeLeft + 4);
            lifeChangeOk++;
            rnPayOk++;
            payOk = true;
            payMsg = "Sakto! Walang sukli. +P" + payFare;
            floatText(jx, JEEP_Y - 40, "SAKTO! +P" + payFare, new Color(110, 235, 150));
            sfx(0);
            checkAch();
            payRider = null;
            return;
        }

        go(() -> { state = State.PAY; kL = kR = kU = kD = false; requestFocusInWindow(); sfx(10); });
    }

    void updatePay(double dt) {
        payT += dt;
        if (payPhase == 0 && payT > payPassDur) payPhase = 1;
        if (payIsChain && (payPhase == 0 || payPhase == 2)) {             // a little tick every time the money changes hands
            int nn = payChain.size();
            double pr = payPhase == 0 ? clamp((payT - 0.25) / Math.max(0.2, payPassDur - 0.25), 0, 1) : clamp(payResT / (0.55 + 0.45 * nn), 0, 1);
            int hop = (int) (pr * (nn + 1));
            if (hop > payHandSeen && pr < 1) { payHandSeen = hop; tone(520 + 70 * hop, 560 + 70 * hop, 0.05, 0.13, 0); }
        }
        if (payPhase == 2) {
            payResT += dt;
            if (payResT > 3.4) endPay();
        }
    }

    void padPress(String k) {
        if (payIsChain) {                                                  // coin purse instead of the keypad
            if (payPhase == 2) endPay();
            else if (payPhase == 1 && k.equals("OK")) submitPay();
            else if (payPhase == 1 && k.equals("DEL")) coinUndo();
            return;
        }
        if (payPhase == 2) { endPay(); return; }
        if (payPhase != 1) return;
        if (k.equals("DEL")) {
            if (payInput.length() > 0) payInput.setLength(payInput.length() - 1);
        } else if (k.equals("OK")) {
            submitPay();
        } else if (payInput.length() < 4) {
            payInput.append(k);
            tone(600, 600, 0.04, 0.12, 0);
        }
    }


    // ---------------------------------------------------------------- "Pakibayad po" chain
    int trayTotal() {
        int t = 0;
        for (int i = 0; i < COIN_D.length; i++) t += COIN_D[i] * trayCnt[i];
        return t;
    }

    void coinPick(int i) {
        if (payPhase != 1 || i < 0 || i >= COIN_D.length || trayTotal() + COIN_D[i] > 999) return;
        trayCnt[i]++;
        trayOrder.add(i);
        tone(700 + i * 90, 900 + i * 90, 0.05, 0.14, 0);
    }

    void coinUndo() {
        if (payPhase != 1 || trayOrder.isEmpty()) return;
        int i = trayOrder.remove(trayOrder.size() - 1);
        trayCnt[i]--;
        tone(420, 300, 0.05, 0.12, 0);
    }

    void chainClick(Point p) {
        if (payPhase == 2) { endPay(); return; }
        if (payPhase != 1) return;
        for (int i = 0; i < COIN_D.length; i++) if (coinRect(i).contains(p)) { coinPick(i); return; }
        if (coinUndoRect().contains(p)) coinUndo();
        else if (coinOkRect().contains(p)) submitPay();
    }

    void submitPay() {
        if (!payIsChain && payInput.length() == 0) return;
        int given = payIsChain ? trayTotal() : Integer.parseInt(payInput.toString());
        payRider.st = 2;
        runPaid++;
        if (payRider.disc != 0) discGiven += payRider.regular - payRider.fare;
        scoreFares += payFare;
        if (given == payChange) {
            if (mode == Mode.ENDLESS) timeLeft = Math.min(120, timeLeft + 4);
            money += payFare;
            payOk = true;
            lifeChangeOk++;
            rnPayOk++;
            if (payIsChain) {
                lifeChainOk++;
                rnChain++;
                moment(14 + payChain.size() * 3, "Tamang sukli sa Pakibayad po - " + (payChain.size() + 1) + " kamay ang dinaanan!");
            }
            payMsg = payChange == 0 ? "Sakto! Walang sukli. +P" + payFare : "Tama ang sukli! +P" + payFare;
            sfx(0);
        } else if (given > payChange) {
            int diff = given - payChange;
            money = Math.max(0, money + payFare - diff);
            payMsg = "Sobra ang sukli mo! Tama: P" + payChange + "  (-P" + diff + ")";
            sfx(5);
        } else {
            money = Math.max(0, money + payFare - 10);
            payMsg = "Kulang ang sukli! Tama: P" + payChange + "  (-P10)";
            sfx(5);
        }
        payPhase = 2;
        payResT = 0;
        payHandSeen = 0;
        checkAch();
    }

    void endPay() {
        go(() -> state = State.PLAY);
    }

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
    }                                  // garage tab: 0 = upgrades + designs, 1 = dekorasyon

    boolean accOwned(int c, int i) { return i == 0 || (accOwn & (1L << (c * 8 + i))) != 0; }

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

    // ================================================================ input
    void menuKeys(int k, boolean enter) {
        int n = resOpts.length;
        if (n == 0) return;
        if (k == KeyEvent.VK_UP || k == KeyEvent.VK_W) resSel = (resSel + n - 1) % n;
        if (k == KeyEvent.VK_DOWN || k == KeyEvent.VK_S) resSel = (resSel + 1) % n;
        if (enter) resAction(resOpts[Math.min(resSel, n - 1)]);
    }

    Point logical(Point p) {
        return new Point((int) ((p.x - viewX) / viewSX), (int) ((p.y - viewY) / viewSY));
    }

    @Override
    public void keyPressed(KeyEvent e) {
        int k = e.getKeyCode();
        if (k == KeyEvent.VK_F11) { setFullscreen(!FULL); return; }
        if (k == KeyEvent.VK_F10) { STRETCH = !STRETCH; repaint(); return; }
        if (k == KeyEvent.VK_F12) { savePhoto(true); return; }                         // photo mode: save a screenshot
        if (transPhase != 0) return;
        if ((state == State.WIN || state == State.LOSE) && resView != 0) { resViewKey(e); return; }
        if (state == State.LOGIN || state == State.PROFILE) { acKey(e); return; }   // account screens read their own keys (typing 'M' must not mute)
        if (k == KeyEvent.VK_M) { toggleMute(); return; }
        if (k == KeyEvent.VK_ESCAPE) { escape(); return; }
        boolean enter = k == KeyEvent.VK_ENTER || k == KeyEvent.VK_SPACE;
        switch (state) {
            case STORY:
                storyKey(k, enter);
                return;
            case TITLE:
                if (enter) acAfterTitle();
                return;
            case MAINMENU:
                if (k == KeyEvent.VK_UP || k == KeyEvent.VK_W) { sunset.move(-1); sfx(1); }
                else if (k == KeyEvent.VK_DOWN || k == KeyEvent.VK_S) { sunset.move(1); sfx(1); }
                else if (enter) activateMain(sunset.selected);
                return;
            case HUB:
                if (k == KeyEvent.VK_LEFT || k == KeyEvent.VK_A || k == KeyEvent.VK_UP || k == KeyEvent.VK_W) { hubSel = (hubSel + 2) % 3; sfx(1); }
                else if (k == KeyEvent.VK_RIGHT || k == KeyEvent.VK_D || k == KeyEvent.VK_DOWN || k == KeyEvent.VK_S) { hubSel = (hubSel + 1) % 3; sfx(1); }
                else if (enter) activateHub(hubSel);
                return;
            case CHAPSEL:
                if (k == KeyEvent.VK_UP || k == KeyEvent.VK_W || k == KeyEvent.VK_LEFT || k == KeyEvent.VK_A) { chapSel = (chapSel + NCHAP - 1) % NCHAP; sfx(1); }
                else if (k == KeyEvent.VK_DOWN || k == KeyEvent.VK_S || k == KeyEvent.VK_RIGHT || k == KeyEvent.VK_D) { chapSel = (chapSel + 1) % NCHAP; sfx(1); }
                else if (enter) activateChapter(chapSel);
                return;
            case MENU:
                if (k == KeyEvent.VK_LEFT || k == KeyEvent.VK_A) cycleJeep(-1);
                if (k == KeyEvent.VK_RIGHT || k == KeyEvent.VK_D) cycleJeep(1);
                if (k == KeyEvent.VK_UP || k == KeyEvent.VK_W) { drvSel = (drvSel + 3) % 4; save(); }
                if (k == KeyEvent.VK_DOWN || k == KeyEvent.VK_S) { drvSel = (drvSel + 1) % 4; save(); }
                if (enter) handleEnter();
                return;
            case SETTINGS: settingsKey(k); return;
            case GARAGE:
                if (k == KeyEvent.VK_TAB || k == KeyEvent.VK_T) { accTab = 1 - accTab; sfx(1); }
                else if (accTab == 0 && k >= KeyEvent.VK_1 && k <= KeyEvent.VK_4) buyUpgrade(k - KeyEvent.VK_1);
                return;
            case PAY: {
                char ch = e.getKeyChar();
                int digit = Character.isDigit(ch) ? Character.digit(ch, 10) : -1;
                if (digit < 0 && k >= KeyEvent.VK_NUMPAD0 && k <= KeyEvent.VK_NUMPAD9)
                    digit = k - KeyEvent.VK_NUMPAD0;
                if (payIsChain) {
                    if (digit >= 1 && digit <= 6) coinPick(digit - 1);
                    else if (k == KeyEvent.VK_BACK_SPACE) coinUndo();
                    else if (k == KeyEvent.VK_ENTER) padPress("OK");
                    return;
                }
                if (k == KeyEvent.VK_BACK_SPACE || k == KeyEvent.VK_DELETE) padPress("DEL");
                else if (k == KeyEvent.VK_ENTER) padPress("OK");
                else if (digit >= 0 && digit <= 9) padPress(Integer.toString(digit));
                return;
            }
            case FUEL:
                if (fuelGas != null && fuelGas.kind != 0) {
                    if (k >= KeyEvent.VK_1 && k <= KeyEvent.VK_3) shopBuy(k - KeyEvent.VK_1);
                    else if (k == KeyEvent.VK_ENTER || k == KeyEvent.VK_ESCAPE) endShop();
                    return;
                }
                if (enter) endFuel();
                return;
            case TERMINAL:
                if (k == KeyEvent.VK_ENTER) endTerminal();
                else if (k == KeyEvent.VK_SPACE || k == KeyEvent.VK_H) toggleHang();
                return;
            case WIN: case LOSE:
                menuKeys(k, enter);
                return;
            case INTRO: case SCENE:
                if (state == State.SCENE && sceneMode == 0 && scenePhase == 1 && sceneDecision == 0) {
                    if (k == KeyEvent.VK_Y) { answerAsk(0); return; }
                    if (k == KeyEvent.VK_N || k == KeyEvent.VK_ESCAPE) { answerAsk(1); return; }
                    if (k == KeyEvent.VK_UP || k == KeyEvent.VK_W) { askSel = 0; return; }
                    if (k == KeyEvent.VK_DOWN || k == KeyEvent.VK_S) { askSel = 1; return; }
                }
                if (enter) handleEnter();
                return;
            case PLAY:
                if (paused) {
                    if (k == KeyEvent.VK_P) togglePause(); else menuKeys(k, enter);
                    return;
                }
                break;
            default:
                return;
        }
        switch (k) {
            case KeyEvent.VK_LEFT: case KeyEvent.VK_A: kL = true; break;
            case KeyEvent.VK_RIGHT: case KeyEvent.VK_D: kR = true; break;
            case KeyEvent.VK_UP: case KeyEvent.VK_W: kU = true; break;
            case KeyEvent.VK_DOWN: case KeyEvent.VK_S: kD = true; break;
            case KeyEvent.VK_SPACE: pickup(); break;
            case KeyEvent.VK_C: collect(); break;
            case KeyEvent.VK_X: kick(); break;
            case KeyEvent.VK_V: cycleView(); break;
            case KeyEvent.VK_P: togglePause(); break;
            case KeyEvent.VK_B: honk(); break;
            case KeyEvent.VK_R: radioOn = !radioOn; if (!radioOn) radioShow = 0; say("Radio " + (radioOn ? "ON" : "OFF")); save(); break;
            default: break;
        }
    }

    @Override
    public void keyReleased(KeyEvent e) {
        switch (e.getKeyCode()) {
            case KeyEvent.VK_LEFT: case KeyEvent.VK_A: kL = false; break;
            case KeyEvent.VK_RIGHT: case KeyEvent.VK_D: kR = false; break;
            case KeyEvent.VK_UP: case KeyEvent.VK_W: kU = false; break;
            case KeyEvent.VK_DOWN: case KeyEvent.VK_S: kD = false; break;
            default: break;
        }
    }

    @Override public void keyTyped(KeyEvent e) { acTyped(e.getKeyChar()); }

    @Override
    public void mousePressed(MouseEvent e) {
        requestFocusInWindow();
        if (transPhase != 0) return;
        Point p = logical(e.getPoint());
        switch (state) {
            case STORY:
                storyClick(p);
                return;
            case TITLE:
                acAfterTitle();
                return;
            case LOGIN: case PROFILE:
                acClick(p);
                return;
            case MAINMENU: {
                int i = sunset.hit(p);
                if (i >= 0) { sunset.selected = i; activateMain(i); }
                return;
            }
            case HUB:
                for (int i = 0; i < 3; i++) if (hubRect(i).contains(p)) { hubSel = i; activateHub(i); return; }
                if (backBtn().contains(p)) goState(State.MAINMENU);
                return;
            case CHAPSEL:
                for (int i = 0; i < NCHAP; i++) if (chapRect(i).contains(p)) { chapSel = i; activateChapter(i); return; }
                if (backBtn().contains(p)) goState(State.HUB);
                return;
            case MENU:
                for (int i = 0; i < owned.length; i++) if (designRect(i, 190, 170).contains(p)) designClick(i, false);
                for (int i = 0; i < 4; i++) if (driverCard(i).contains(p)) { drvSel = i; save(); }
                if (startBtn().contains(p)) handleEnter();
                if (backBtn().contains(p)) goState(home());
                return;
            case GARAGE:
                if (tabBtn().contains(p)) { accTab = 1 - accTab; sfx(1); return; }
                if (accTab == 1) {
                    for (int c = 0; c < NACC; c++) for (int i = 0; i < ACC_NAME[c].length; i++) if (accRect(c, i).contains(p)) accClick(c, i);
                } else {
                    for (int i = 0; i < 4; i++) if (upBtn(i).contains(p)) buyUpgrade(i);
                    for (int i = 0; i < owned.length; i++) if (designRect(i, 415, 200).contains(p)) designClick(i, true);
                }
                if (backBtn().contains(p)) goState(home());
                return;
            case LICENSE:
                if (backBtn().contains(p)) goState(home());
                return;
            case SETTINGS:
                settingsClick(p);
                return;
            case PAY:
                if (payIsChain) { chainClick(p); return; }
                payClick(p);
                return;
            case FUEL:
                if (fuelGas != null && fuelGas.kind != 0) { shopClick(p); return; }
                endFuel();
                return;
            case TERMINAL:
                if (termGoBtn().contains(p)) endTerminal();
                else if (termHangBtn().contains(p)) toggleHang();
                return;
            case INTRO: case SCENE:
                if (state == State.SCENE && sceneMode == 0 && scenePhase == 1 && sceneDecision == 0) {
                    if (askAccept.contains(p)) answerAsk(0);
                    else if (askDecline.contains(p)) answerAsk(1);
                    return;
                }
                handleEnter();
                return;
            case WIN: case LOSE:
                if (resView != 0) { resViewClick(p); return; }
                for (int i = 0; i < resOpts.length; i++) if (optRect(i, resOpts.length).contains(p)) { resSel = i; resAction(resOpts[i]); return; }
                return;
            case PLAY:
                if (paused) {
                    for (int i = 0; i < resOpts.length; i++) if (optRect(i, resOpts.length).contains(p)) { resSel = i; resAction(resOpts[i]); return; }
                }
                break;
            default:
                break;
        }

    }

    @Override
    public void mouseReleased(MouseEvent e) { /* No on-screen HUD buttons remain. */ }

    @Override
    public void mouseMoved(MouseEvent e) {
        if (transPhase != 0) return;
        Point p = logical(e.getPoint());
        if (state == State.LOGIN || state == State.PROFILE) {
            acMouse = p;
        } else if (state == State.STORY) {
            storyHover(p);
        } else if (state == State.MAINMENU) {
            int i = sunset.hit(p);
            if (i >= 0 && i != sunset.selected) { sunset.selected = i; sfx(1); }
        } else if (state == State.HUB) {
            for (int i = 0; i < 3; i++) if (hubRect(i).contains(p) && hubSel != i) { hubSel = i; sfx(1); }
        } else if (state == State.CHAPSEL) {
            for (int i = 0; i < NCHAP; i++) if (chapRect(i).contains(p) && chapSel != i) { chapSel = i; sfx(1); }
        } else if (state == State.WIN || state == State.LOSE || (state == State.PLAY && paused)) {
            for (int i = 0; i < resOpts.length; i++) if (optRect(i, resOpts.length).contains(p)) resSel = i;
        }
    }

    @Override public void mouseDragged(MouseEvent e) { }
    @Override public void mouseClicked(MouseEvent e) { }
    @Override public void mouseEntered(MouseEvent e) { }
    @Override public void mouseExited(MouseEvent e) { }

    // ================================================================ painting
    @Override
    protected void paintComponent(Graphics gg) {
        super.paintComponent(gg);
        Graphics2D g = (Graphics2D) gg;
        g.setColor(Color.BLACK);
        g.fillRect(0, 0, getWidth(), getHeight());
        if (STRETCH) {
            viewSX = getWidth() / (double) W;
            viewSY = getHeight() / (double) H;
            viewX = 0;
            viewY = 0;
        } else {
            viewSX = viewSY = Math.min(getWidth() / (double) W, getHeight() / (double) H);
            viewX = (getWidth() - W * viewSX) / 2;
            viewY = (getHeight() - H * viewSY) / 2;
        }
        viewScale = viewSX;
        g.translate(viewX, viewY);
        g.scale(viewSX, viewSY);
        g.clipRect(0, 0, W, H);
        g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        paintState(g);
        drawAchToast(g);
        drawPhotoMsg(g);
        drawTransition(g);
    }

    void paintState(Graphics2D g) {
        switch (state) {
            case TITLE: drawTitle(g); return;
            case MAINMENU: sunset.drawMenu(g); musicPill(g); acDrawChip(g); return;
            case LOGIN: drawLogin(g); return;
            case PROFILE: drawProfile(g); return;
            case STORY: drawStory(g); return;
            case HUB: drawHub(g); return;
            case CHAPSEL: drawChapSel(g); return;
            case MENU: drawMenu(g); return;
            case GARAGE: drawGarage(g); return;
            case LICENSE: drawLicense(g); return;
            case SETTINGS: drawSettings(g); return;
            default: break;
        }
        Shape old = g.getClip();
        g.setClip(HUD_W, 0, W - HUD_W, H);
        if (state == State.SCENE) {
            if (sceneMode == 2) drawScene(g); else drawSceneCine(g);
        } else if (state == State.PAY) {
            drawPay(g);
        } else {
            int sx = 0, sy = 0;
            if (shakeOn && shake > 0 && state == State.PLAY) {
                sx = (int) ((rnd.nextDouble() - 0.5) * shake);
                sy = (int) ((rnd.nextDouble() - 0.5) * shake);
            }
            g.translate(sx, sy);
            if (pov) {
                drawPov(g);
            } else {
                g.translate(-WORLD_DX, 0);
                drawWorld(g);
                g.translate(WORLD_DX, 0);
                drawMsg(g, 66);
                drawAlerts(g, 108);
            }
            g.translate(-sx, -sy);
            drawAmbient(g);
            drawWeather(g);
            if (state == State.FUEL) drawFuelPanel(g);
            if (state == State.TERMINAL) drawTerminalPanel(g);
        }
        g.setClip(old);
        drawHud(g);
        if (state != State.SCENE && state != State.PAY && state != State.FUEL && state != State.TERMINAL) drawOverlay(g);
    }

    /** which drawn character a passenger style uses (-1 = none: barker, police, driver keep the old painted look) */
    int paxChar(int st, Color skin, Color shirt) {
        boolean fem = femOf(shirt, skin);
        int h = ((shirt.getRGB() * 31) ^ (skin.getRGB() * 7)) & 0x7fffffff;
        switch (st) {
            case ST_STUDENT: return fem ? 0 : 1;
            case ST_OFFICE: return fem ? 3 : 2;
            case ST_MARKET: return fem ? ((h & 1) == 0 ? 6 : 4) : 5;
            case ST_TOURIST: return fem ? 8 : 7;
            case ST_VENDOR: return 9;
            default: return -1;
        }
    }

    /** a stable first name for a passenger (cosmetic only - it never touches the passenger logic). */
    String passName(Rider r) {
        if (r == null) return "Pasahero";
        int h = ((r.shirt.getRGB() * 31) ^ r.skin.getRGB()) & 0x7fffffff;
        return femOf(r.shirt, r.skin) ? NAMES_F[h % NAMES_F.length] : NAMES_M[h % NAMES_M.length];
    }

    // ---------------------------------------------------------------- HUD (overlay on the full-screen game)
    String modeTitle() {
        switch (mode) {
            case ENDLESS: return "ENDLESS MODE";
            case RUSH: return "RUSH HOUR";
            case STORY: return "KABANATA " + (chap + 1);
            default: return school ? "TRAFFIC SCHOOL" : "BARANGAY ROAD";
        }
    }

    String upEffect(int i) {
        if (up[i] >= 3) return "MAXED OUT";
        switch (i) {
            case 0: return String.format("Top speed %.1f -> %.1f", maxSpeed(), MAX_SPEED + 0.8 * (up[0] + 1));
            case 1: return String.format("Braking %.2f -> %.2f", brakeF(), 0.22 + 0.08 * (up[1] + 1));
            case 2: return "Tank " + (int) tankCap() + " -> " + (int) (60 + 15 * (up[2] + 1)) + " L";
            default: return String.format("Crash penalty %.1fs -> %.1fs", bumpTime(), 3.0 * (1 - 0.25 * (up[3] + 1)));
        }
    }

    /** mouse: the six money slots add their value to the change, DEL / OK as on the box */
    void payClick(Point p) {
        if (payPhase == 2) { endPay(); return; }
        if (payPhase != 1) return;
        if (payDelRect().contains(p)) { padPress("DEL"); return; }
        if (payOkRect().contains(p)) { padPress("OK"); return; }
        for (int i = 0; i < COIN_D.length; i++) {
            if (!paySlotRect(i).contains(p)) continue;
            int cur = payInput.length() == 0 ? 0 : Integer.parseInt(payInput.toString());
            if (cur + COIN_D[i] > 999) return;
            payInput.setLength(0);
            payInput.append(cur + COIN_D[i]);
            tone(700 + i * 90, 900 + i * 90, 0.05, 0.14, 0);
            return;
        }
    }

    boolean chase() { return pov && !cockpit; }
    double zMin() { return chase() ? -170 : 4; }   // zoomed-out shot: the whole jeep, the stop and the passengers

    void setView(int v) {
        camView = Math.floorMod(v, 3);
        pov = camView != 2;
        cockpit = camView == 1;
    }

    void cycleView() { setView((camView + 1) % 3); }

    /** Pick the camera rig for this frame. The chase camera floats behind the jeep, trails it sideways and eases between presets. */
    void setCam() {
        if (chase()) {
            double dt = clamp(uiClock - camT, 0, 0.1);
            camT = uiClock;
            camJx += (jx - camJx) * (1 - Math.exp(-dt * 5.5));
            double[] tg = RIGS[0];
            if (state == State.SCENE && sceneMode != 2) tg = SCENE_RIG;          // passenger interaction / boarding: ease in a little
            double k = 1 - Math.exp(-dt * 4.0);
            for (int i = 0; i < 4; i++) rig[i] += (tg[i] - rig[i]) * k;
            POV_HY = (int) Math.round(rig[0]); POV_EYE = rig[1]; POV_CAM = rig[2]; POV_F = rig[3];
            POV_DRV = clamp(jx - camJx, -90, 90);
        } else {
            POV_HY = 262; POV_F = 560; POV_EYE = 58; POV_CAM = 14; POV_DRV = 12;
        }
    }

    // ---------------------------------------------------------------- campaign progress
    boolean chapUnlocked(int i) { return i == 0 || chapDone[i - 1]; }
    int chapFurthest() { int i = 0; while (i < NCHAP - 1 && chapDone[i]) i++; return i; }
    int chapsDone() { int n = 0; for (boolean b : chapDone) if (b) n++; return n; }

    void activateChapter(int i) {
        if (!chapUnlocked(i)) { sfx(5); return; }
        chapSel = i;
        beginChapter(i);
    }

    /** opening cinematic, then the drive itself */
    void beginChapter(int c) {
        chap = c;
        Chapter ch = CHAPS[c];
        playScenes(ch.pre, () -> go(() -> startMode(Mode.STORY, CHAPS[chap].lvl)));
    }

    /** ending cinematic after a won chapter; the last chapter finishes with the campaign-complete screen */
    void chapterOutro() {
        Chapter ch = CHAPS[chap];
        boolean last = chap == NCHAP - 1;
        playScenes(ch.win, () -> go(() -> {
            if (last) { state = State.STORY; stScene = 20; stT = 0; stBg = 0; stSel = 0; stQ.clear(); stLine = ""; stWho = ""; stChainEnd = null; stDone = null; sfx(6); }
            else { chapSel = chapFurthest(); state = State.CHAPSEL; }
        }));
    }

    /** play a list of shots one after another with a fade between them, then run `end`. Never call from inside go(). */
    void playScenes(Sc[] ss, Runnable end) {
        stChainEnd = end;
        if (ss == null || ss.length == 0) { Runnable e = stChainEnd; stChainEnd = null; e.run(); return; }
        go(() -> startShot(ss, 0));
    }

    void startShot(Sc[] ss, int i) {
        Sc s = ss[i];
        state = State.STORY;
        stScene = 10; stBg = s.bg; stG1 = s.a; stG2 = s.b; stMood = s.mood; stCam = s.cam; stProp = s.prop; stSnd = s.snd;
        stDone = () -> {
            if (i + 1 < ss.length) go(() -> startShot(ss, i + 1));
            else { Runnable e = stChainEnd; stChainEnd = null; if (e != null) e.run(); }
        };
        stT = 0; stAmbT = 0; stWho = ""; stLine = ""; stChars = 0; stPrompt = "";
        stOpts = new String[0]; stSel = 0; stQ.clear(); stAfter = null; stWalk = 0; stFace = 1;
        kL = kR = kU = kD = false;
        stSay(this::endStory, s.lines);
    }

    /** SKIP: jump to the end of the whole cinematic; the mission logic that follows still runs */
    void skipStory() {
        stQ.clear(); stAfter = null; stLine = ""; stWho = ""; stOpts = new String[0];
        kL = kR = false;
        if (stChainEnd != null) {
            Runnable e = stChainEnd; stChainEnd = null; stDone = null; e.run();
        } else endStory();
    }

    boolean campaign() { return mode == Mode.STORY; }
    Phase phase() { Chapter c = CHAPS[chap]; return c.ph[Math.max(0, Math.min(cPhase, c.ph.length - 1))]; }
    boolean noPaxNow() { return campaign() && phase().noPax; }
    double phaseDist() { return scroll - cPhaseScroll; }

    void resetCampaign() {
        runBoarded = runPaid = refuels = 0;
        java.util.Arrays.fill(runStyle, 0);
        java.util.Arrays.fill(runDisc, 0);
        java.util.Arrays.fill(runSaid, false);
        cAdv = false; cStall = false; rallyT = 0; cTestT = 0;
        cPhase = 0;
        if (campaign()) {
            fuel = fuelCap * CHAPS[chap].fuel0;
            enterPhase(0, true);
        }
    }

    void enterPhase(int idx, boolean first) {
        cPhase = idx;
        Phase p = phase();
        cPhaseScroll = scroll; cTestT = 0; cAdv = false;
        java.util.Arrays.fill(cLatch, false);
        cStall = p.stall;
        if (p.noPax) { sheds.clear(); shedWait = null; }
        if (cStall) {
            for (int i = 0; i < seats.length; i++) if (seats[i] != null) { seats[i].st = 2; seats[i] = null; }   // nobody is left unpaid when the engine dies
            sfx(5);
        }
        if (chap == 4 && idx == 1) wallet = Math.max(0, wallet - 50);          // health-center consultation
        if (chap == 4 && idx == 2) {}
        if (chap == 5 && idx == 2) { int cost = 180; int fromSavings = Math.min(wallet, cost); wallet -= fromSavings; debt = Math.min(DEBT_CAP, debt + (cost - fromSavings)); }
        if (chap == 4 && idx == 2) wallet = Math.max(0, wallet - 0);
        if (chap == 9 && idx == 1) stationT = 2.5;
        if (chap == 8) {                                                        // rally: wide cinematic camera for the convoy
            if (idx == 1) { prevView = camView; setView(0); spawnRally(4); } else if (idx == 2) spawnRally(3); else if (idx == 0) { }
            if (idx == 2 && prevView >= 0) { setView(prevView); prevView = -1; }
        }
        if (chap == 9 && idx == 0) stationT = 2.5;
        if (!first) { say(p.note); }
        else if (p.note != null) say(p.note);
    }

    boolean objDone(int k, Obj o) {
        if (cLatch[k]) return true;
        boolean ok;
        switch (o.type) {
            case O_BOARD: ok = runBoarded >= o.n; break;
            case O_PAID: ok = runPaid >= o.n; break;
            case O_MONEY: ok = money >= o.n; break;
            case O_DIST: ok = phaseDist() >= o.n; break;
            case O_STOP: ok = cStall && speed < 0.35; break;
            case O_TEST: ok = cTestT >= o.n; break;
            case O_FUEL: ok = refuels >= o.n; break;
            case O_STYLE: ok = runStyle[o.a] >= o.n; break;
            case O_DISC: ok = runDisc[o.a] >= o.n; break;
            default: ok = false;
        }
        if (ok) { cLatch[k] = true; floatText(jx, JEEP_Y - 120, "NAKUMPLETO: " + o.txt, new Color(130, 240, 160)); sfx(8); }
        return ok;
    }

    /** called every frame of the drive while the campaign is running */
    void storyTick(double dt) {
        if (!campaign() || cAdv) return;
        Chapter ch = CHAPS[chap];
        if (speed > 2.0 && !cStall) cTestT += dt;
        if (chap == 8 && cPhase >= 1) {                                         // keep a convoy of jeeps around the player
            rallyT -= dt;
            if (rallyT <= 0) { rallyT = 5.5; spawnRally(1); }
        }
        Phase p = phase();
        boolean all = true;
        for (int k = 0; k < p.objs.length; k++) if (!objDone(k, p.objs[k])) all = false;
        if (!all) return;
        cAdv = true;
        if (cPhase >= ch.ph.length - 1) { finishRun(true); return; }
        kL = kR = kU = kD = false;
        final int nxt = cPhase + 1;
        if (p.after != null && p.after.length > 0) {
            playScenes(p.after, () -> go(() -> { state = State.PLAY; kL = kR = kU = kD = false; enterPhase(nxt, false); }));
        } else {
            sfx(6);
            enterPhase(nxt, false);
        }
    }

    void spawnRally(int n) {
        Color[] jc = {new Color(250, 200, 50), new Color(70, 170, 220), new Color(230, 90, 90), new Color(110, 200, 120)};
        for (int i = 0; i < n; i++) {
            int lane = 1 + rnd.nextInt(3);
            double y = -150 - i * 130 - rnd.nextDouble() * 80;
            boolean clash = false;
            for (Car c : cars) if (Math.abs(c.x - LANE_X[lane]) < 50 && Math.abs(c.y - y) < 130) clash = true;
            if (clash) continue;
            Car c = new Car();
            c.x = LANE_X[lane]; c.tx = c.x; c.opp = false; c.y = y; c.type = 0; c.w = 52; c.h = 100;
            c.v = 4.0; c.vt = 4.0; c.c = jc[rnd.nextInt(jc.length)]; c.variant = rnd.nextInt(3);
            cars.add(c);
        }
    }

    /** short passenger lines when somebody boards during the story, and the "bonus" tips */
    void storyBoard(Rider r) {
        if (!campaign()) return;
        runBoarded++;
        if (r.style >= 0 && r.style < runStyle.length) runStyle[r.style]++;
        if (r.disc >= 0 && r.disc < runDisc.length) runDisc[r.disc]++;
        if (r.disc == 2 && !runSaid[0]) { runSaid[0] = true; say("Lola: Salamat, iho.   Mang Driver: Walang anuman po. Ingat tayo."); }
        else if (r.style > 2 && r.style < SAY_BOARD.length && !runSaid[r.style] && !SAY_BOARD[r.style].isEmpty()) {
            runSaid[r.style] = true;
            say(ARCH_NAME[r.style] + ": " + SAY_BOARD[r.style]);
        }
        if (CHAPS[chap].bonus && rnd.nextDouble() < 0.22) {
            money += 10;
            floatText(jx, JEEP_Y - 80, "BONUS NA PASAHERO +P10", new Color(255, 225, 100));
            sfx(0);
        }
    }

    /** steers shed spawning toward the passenger types a chapter objective is still asking for */
    int storyBias() {
        if (!campaign() || noPaxNow()) return 0;
        Phase p = phase();
        for (int k = 0; k < p.objs.length; k++) {
            Obj o = p.objs[k];
            if (cLatch[k]) continue;
            if (o.type == O_STYLE && runStyle[o.a] < o.n) return o.a;
            if (o.type == O_DISC && o.a == 2 && runDisc[2] < o.n) return -2;
        }
        return 0;
    }

    void buildChapMap() {
        java.awt.geom.Path2D.Double path = new java.awt.geom.Path2D.Double();
        int n = MAP_PTS.length;
        path.moveTo(MAP_PTS[0][0], MAP_PTS[0][1]);
        for (int i = 0; i < n - 1; i++) {
            double[] p0 = MAP_PTS[Math.max(0, i - 1)], p1 = MAP_PTS[i], p2 = MAP_PTS[i + 1], p3 = MAP_PTS[Math.min(n - 1, i + 2)];
            path.curveTo(p1[0] + (p2[0] - p0[0]) / 6, p1[1] + (p2[1] - p0[1]) / 6, p2[0] - (p3[0] - p1[0]) / 6, p2[1] - (p3[1] - p1[1]) / 6, p2[0], p2[1]);
        }
        java.util.ArrayList<double[]> pts = new java.util.ArrayList<>();
        java.awt.geom.PathIterator it = path.getPathIterator(null, 0.35);
        double[] c = new double[6];
        while (!it.isDone()) { it.currentSegment(c); pts.add(new double[]{c[0], c[1]}); it.next(); }
        cmPoly = pts.toArray(new double[0][]);
        cmLen = new double[cmPoly.length];
        for (int i = 1; i < cmPoly.length; i++) cmLen[i] = cmLen[i - 1] + Math.hypot(cmPoly[i][0] - cmPoly[i - 1][0], cmPoly[i][1] - cmPoly[i - 1][1]);
        cmNode = new int[NCHAP];
        for (int k = 0; k < NCHAP; k++) {
            double[] q = MAP_PTS[CH_IDX[k]]; double best = 1e18;
            for (int i = 0; i < cmPoly.length; i++) { double d = Math.hypot(cmPoly[i][0] - q[0], cmPoly[i][1] - q[1]); if (d < best) { best = d; cmNode[k] = i; } }
        }

        BufferedImage im = new BufferedImage(MAP_W, MAP_H, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = im.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_STROKE_CONTROL, RenderingHints.VALUE_STROKE_PURE);
        g.clip(new RoundRectangle2D.Double(0, 0, MAP_W, MAP_H, 34, 34));
        g.setPaint(new GradientPaint(0, 0, new Color(160, 220, 78), 0, MAP_H, new Color(92, 182, 54)));
        g.fillRect(0, 0, MAP_W, MAP_H);
        java.util.Random rnd = new java.util.Random(11);
        for (int k = 0; k < 16; k++) {
            double w = 120 + rnd.nextInt(170);
            g.setColor(new Color(205, 248, 128, 36));
            g.fill(new Ellipse2D.Double(rnd.nextInt(MAP_W) - w / 2, rnd.nextInt(MAP_H) - w / 3, w, w * 0.6));
        }
        g.setStroke(new BasicStroke(1.6f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        for (int k = 0; k < 170; k++) {
            double x = rnd.nextInt(MAP_W), y = rnd.nextInt(MAP_H);
            g.setColor(new Color(64, 148, 40, 90));
            g.draw(new Line2D.Double(x, y, x - 2, y - 5)); g.draw(new Line2D.Double(x, y, x + 2.5, y - 5));
        }
        // the road: pale kerb, dark edge, asphalt, dashed centre line
        g.setStroke(new BasicStroke(46f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND)); g.setColor(new Color(236, 232, 208)); g.draw(path);
        g.setStroke(new BasicStroke(41f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND)); g.setColor(new Color(30, 26, 52)); g.draw(path);
        g.setStroke(new BasicStroke(33f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND)); g.setColor(new Color(66, 62, 98)); g.draw(path);
        g.setStroke(new BasicStroke(3f, BasicStroke.CAP_BUTT, BasicStroke.JOIN_ROUND, 10f, new float[]{9f, 11f}, 0f)); g.setColor(new Color(255, 214, 80)); g.draw(path);
        // scenery, kept off the road
        java.util.ArrayList<double[]> put = new java.util.ArrayList<>();
        int houses = 0, palms = 0;
        for (int tries = 0; tries < 6000 && put.size() < 46; tries++) {
            double x = 44 + rnd.nextInt(MAP_W - 88), y = 26 + rnd.nextInt(MAP_H - 30);
            double dr = 1e9;
            for (int i = 0; i < cmPoly.length; i += 2) dr = Math.min(dr, Math.hypot(cmPoly[i][0] - x, cmPoly[i][1] - y));
            int type = rnd.nextInt(11);
            boolean tall = type == 5 || type == 6 || type == 7;                   // palms and houses need room above and beside them
            if (dr < (tall ? 62 : 44)) continue;
            if (y < (type == 5 || type == 6 ? 96 : type == 7 ? 62 : 38)) continue;
            boolean clash = false;
            for (double[] o : put) if (Math.hypot(o[0] - x, (o[1] - y) * 1.4) < 36) { clash = true; break; }
            if (clash) continue;
            if (type == 5 || type == 6) { if (palms >= 6) continue; palms++; type = 5; }
            if (type == 7) { if (houses >= 4) continue; houses++; }
            put.add(new double[]{x, y, type, 0.85 + rnd.nextDouble() * 0.4});
        }
        put.sort((p, q) -> Double.compare(p[1], q[1]));
        Color[] greens = {new Color(112, 204, 62), new Color(138, 214, 70), new Color(98, 192, 78)};
        for (double[] o : put) {
            int type = (int) o[2]; double x = o[0], y = o[1], s = o[3];
            if (type <= 3) mapBush(g, x, y, s, greens[(int) (x + y) % 3]);
            else if (type == 4) mapBush(g, x, y, s, new Color(140, 76, 186));
            else if (type == 5) mapPalm(g, x, y, s);
            else if (type == 7) mapHouse(g, x, y, s, new Color(244, 214, 164), (int) x % 2 == 0 ? new Color(214, 92, 70) : new Color(78, 140, 200));
            else if (type == 8) mapRock(g, x, y, s);
            else mapFlowers(g, x, y, s);
        }
        // soft vignette so the board feels lit from the centre
        g.setPaint(new RadialGradientPaint(MAP_W / 2f, MAP_H / 2f, MAP_W * 0.62f, new float[]{0.6f, 1f}, new Color[]{new Color(0, 0, 0, 0), new Color(10, 40, 30, 70)}));
        g.fillRect(0, 0, MAP_W, MAP_H);
        g.dispose();
        cmArt = im;
    }

    void endStory() {
        stQ.clear();
        stAfter = null;
        kL = kR = false;
        Runnable d = stDone;
        stDone = null;
        if (d != null) d.run(); else goState(State.HUB);
    }

    void stGoScene(int s) {
        go(() -> {
            stScene = s; stT = 0; stTarget = -1; stOpts = new String[0]; stSel = 0;
            stWho = ""; stLine = ""; stQ.clear(); stAfter = null; stWalk = 0;
            if (s == 1) stX = 620;
            if (s == 2) {
                stX = 130; stFace = 1;
                stSay(null, "", "Umaga na sa bahay. Amoy kape at pandesal. Nasa hapag-kainan na ang pamilya mo.");
            }
            if (s == 3) {
                stDriveT = 0; stDriving = false; stReady = false;
                stSay(() -> stReady = true,
                        "", "Sumikat na ang araw. Nasa harap na ng bahay ang jeep mo.",
                        KID, "Bye po, Tay! Ingat po kayo!",
                        WIFE, "Ingat ka sa daan, mahal. Hihintayin ka namin.",
                        ME, "Para sa inyo ang bawat biyahe. Simulan na natin ang pamamasada!");
            }
        });
    }

    /** who, text, who, text ... ("" = narration). after runs when the last line is dismissed. */
    void stSay(Runnable after, String... pairs) {
        stQ.clear();
        for (int i = 0; i + 1 < pairs.length; i += 2) stQ.add(new String[]{pairs[i], pairs[i + 1]});
        stAfter = after;
        stNext();
    }

    void stNext() {
        if (stQ.isEmpty()) {
            stWho = ""; stLine = ""; stChars = 0;
            Runnable a = stAfter;
            stAfter = null;
            if (a != null) a.run();
            return;
        }
        String[] l = stQ.remove(0);
        stWho = l[0]; stLine = l[1]; stChars = 0;
    }

    void stAdvance() {
        if (stOpts.length > 0) { stChoose(stSel); return; }
        if (!stLine.isEmpty()) {
            if (stChars < stLine.length()) stChars = stLine.length(); else stNext();
            return;
        }
        switch (stScene) {
            case 0: stGoScene(1); break;
            case 1: if (!stAlarmOff) stWake(); break;
            case 2: stGreetNearest(); break;
            case 3: if (stReady) { stReady = false; stDriving = true; stDriveT = 0; } break;
            default: break;
        }
    }

    void stWake() {
        stAlarmOff = true;
        stWakeT = 0;
        stSay(() -> stGoScene(2),
                "", "Kring! Kring! ... Alas-singko na ng umaga.",
                ME, "Hay... gising na. May pamamasada pa ako ngayon.");
    }

    void stGreetNearest() {
        if (!stKidDone && Math.abs(stX - KID_X) < 150) {
            stTalkTo = 1; stFace = 1;
            stPrompt = "Ano ang sasabihin mo kay " + KID + " (anak mo)?";
            stOpts = new String[]{"Good morning, anak! Kumain ka na ba?", "Good morning, " + KID + "! Galingan mo sa school ha.", "Halika nga, yakap si Tatay!"};
            stSel = 0;
        } else if (!stWifeDone && Math.abs(stX - WIFE_X) < 150) {
            stTalkTo = 2; stFace = 1;
            stPrompt = "Ano ang sasabihin mo kay " + WIFE + " (asawa mo)?";
            stOpts = new String[]{"Good morning, mahal ko!", "Salamat sa kape, mahal.", "Ingat ka rin dito sa bahay, mahal."};
            stSel = 0;
        }
    }

    void stChoose(int i) {
        int who = stTalkTo;
        stOpts = new String[0];
        stSel = 0;
        if (who == 1) {
            String[] rep = {"Good morning po, Tay! Opo, kumain na po ako ng pandesal!",
                    "Opo, Tay! Mag-aaral po ako nang mabuti!",
                    "Yakap po, Tay! I love you!"};
            if (i == 2) stHeart = 2.2;
            stSay(() -> { stKidDone = true; stAfterGreet(); },
                    KID, rep[i],
                    KID, "Tay, may project po kami bukas sa school. Kailangan po ng P100 pambili ng materyales.",
                    ME, "Sige, anak. Bahala si Tatay.",
                    KID, "Salamat po! Ingat po kayo sa pamamasada!");
        } else {
            String[] rep = {"Good morning, mahal. Heto na ang kape mo at baon.",
                    "Walang anuman. Heto, uminom ka muna bago ka umalis.",
                    "Salamat, mahal. Ikaw ang mag-ingat sa daan."};
            stSay(() -> { stWifeDone = true; stAfterGreet(); },
                    WIFE, rep[i],
                    WIFE, "Mahal, konti na lang ang pera natin. Kailangan natin ng P500 ngayong araw para sa kuryente at tubig.",
                    ME, "Huwag kang mag-alala. Kakayanin ko 'yan.",
                    WIFE, "Sige. Ingat ka sa kalsada, ha.");
        }
    }

    void stAfterGreet() {
        if (stKidDone && stWifeDone) {
            stSay(() -> stGoScene(3), "", "Kinuha mo ang susi ng jeep. Oras na para mamasada.");
        }
    }

    void updateStory(double dt) {
        stT += dt;
        cineAmbient(dt);
        boolean talking = !stLine.isEmpty();
        if (talking && stChars < stLine.length()) stChars += dt * 42;
        if (stHeart > 0) stHeart -= dt;
        if (stScene == 0 && stT > 3.4) stGoScene(1);
        if (stScene == 1) { if (!stAlarmOff) stAlarmT += dt; else stWakeT += dt; }
        if (stScene == 2 && !talking && stOpts.length == 0) {
            double dir = (kR ? 1 : 0) - (kL ? 1 : 0);
            if (dir == 0 && stTarget >= 0) {
                double d = stTarget - stX;
                if (Math.abs(d) < 6) stTarget = -1; else dir = Math.signum(d);
            } else if (dir != 0) {
                stTarget = -1;
            }
            if (dir != 0) {
                stX = clamp(stX + dir * 250 * dt, 70, 940);
                stFace = dir;
                stWalk += dt * 11;
            }
        }
        if (stScene == 3 && stDriving) {
            stDriveT += dt;
            if (stDriveT > 3.8) endStory();
        }
    }

    void storyKey(int k, boolean enter) {
        if (stScene == 20) {
            if (stT < 4) return;
            if (k == KeyEvent.VK_UP || k == KeyEvent.VK_W) stSel = (stSel + 2) % 3;
            else if (k == KeyEvent.VK_DOWN || k == KeyEvent.VK_S) stSel = (stSel + 1) % 3;
            else if (enter) campEndAct(stSel);
            return;
        }
        if (k == KeyEvent.VK_ESCAPE) { skipStory(); return; }
        if (stOpts.length > 0) {
            int n = stOpts.length;
            if (k == KeyEvent.VK_UP || k == KeyEvent.VK_W) stSel = (stSel + n - 1) % n;
            if (k == KeyEvent.VK_DOWN || k == KeyEvent.VK_S) stSel = (stSel + 1) % n;
            if (k >= KeyEvent.VK_1 && k < KeyEvent.VK_1 + n) stChoose(k - KeyEvent.VK_1);
            else if (enter) stChoose(stSel);
            return;
        }
        if (k == KeyEvent.VK_LEFT || k == KeyEvent.VK_A) kL = true;
        if (k == KeyEvent.VK_RIGHT || k == KeyEvent.VK_D) kR = true;
        if (enter) stAdvance();
    }

    void storyClick(Point p) {
        if (stScene == 20) {
            if (stT < 4) return;
            for (int i = 0; i < 3; i++) if (campEndBtn(i).contains(p)) { stSel = i; campEndAct(i); return; }
            return;
        }
        if (stSkipBtn().contains(p)) { skipStory(); return; }
        if (stOpts.length > 0) {
            for (int i = 0; i < stOpts.length; i++) if (stOptRect(i).contains(p)) { stChoose(i); return; }
            return;
        }
        if (!stLine.isEmpty() || stScene == 0 || stScene == 3) { stAdvance(); return; }
        if (stScene == 1) {
            if (stAlarmRect().contains(p)) stAdvance();
        } else if (stScene == 2) {
            boolean onKid = new Rectangle(KID_X - 70, 250, 140, 230).contains(p);
            boolean onWife = new Rectangle(WIFE_X - 80, 200, 160, 280).contains(p);
            if (onKid || onWife) {
                double tx = onKid ? KID_X : WIFE_X;
                if (Math.abs(stX - tx) < 150) stGreetNearest(); else stTarget = tx - 110;
            } else {
                stTarget = clamp(p.x, 70, 940);
            }
        }
    }

    void storyHover(Point p) {
        for (int i = 0; i < stOpts.length; i++) if (stOptRect(i).contains(p)) stSel = i;
    }

    boolean stTalker(String name) { return !stLine.isEmpty() && stChars < stLine.length() && stWho.equals(name); }

    void campEndAct(int i) {
        if (i == 0) { chapSel = 0; beginChapter(0); }
        else if (i == 1) { chapSel = 0; goState(State.CHAPSEL); }
        else goState(State.HUB);
    }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> {
            JFrame f = new JFrame("Manibela");
            f.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
            JeepneyRush game = new JeepneyRush();
            f.setContentPane(game);
            FRAME = f;
            f.pack();
            f.setLocationRelativeTo(null);   // starts in a normal window; full screen is optional (SETTINGS or F11, F10 = stretch / keep aspect)
            f.setVisible(true);
            game.requestFocusInWindow();
            game.startLoop();
        });
    }
}
