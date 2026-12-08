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

public class JeepneyRush extends JPanel implements ActionListener, KeyListener, MouseListener, MouseMotionListener {

    // ------------------------------------------------------------ layout
    static final int W = 1000, H = 720, HUD_W = 0, WORLD_DX = 120, STAGE_X = 120;
    static final int ROAD_L = 380, ROAD_R = 860, LANE_W = 120;
    static final int CURB_L = 355, CURB_R = 885;
    static final int JEEP_Y = H - 160;
    static final int[] LANE_X = {440, 560, 680, 800};
    static final double MAX_SPEED = 9.0, PICKUP_SPEED = 5.5;
    static final float SR = 22050f;

    enum Mode { SCHOOL, ENDLESS, RUSH, STORY }
    enum State { TITLE, MAINMENU, STORY, CHAPSEL, HUB, MENU, GARAGE, INTRO, PLAY, SCENE, PAY, FUEL, TERMINAL, WIN, LOSE, LICENSE, SETTINGS, LOGIN, PROFILE }

    // ------------------------------------------------------------ customization
    static final String[] JEEP_NAMES = {"Itim (Black)", "Puti (White)", "Dilaw (Yellow)", "Pula (Red)", "Asul (Blue)", "Berde (Green)", "Rosas (Pink)", "Ginto (Gold)", "Pinoy Art"};
    static final Color[] JEEP_COL = {new Color(32, 32, 38), new Color(244, 244, 244), new Color(250, 200, 25), new Color(212, 40, 52),
            new Color(40, 100, 210), new Color(40, 150, 80), new Color(240, 120, 180), new Color(225, 180, 50), new Color(245, 245, 245)};
    static final Color[] JEEP_ACC = {new Color(255, 190, 40), new Color(30, 110, 220), new Color(220, 40, 40), new Color(255, 215, 60),
            new Color(255, 210, 60), new Color(255, 235, 120), new Color(130, 60, 170), new Color(70, 45, 10), new Color(230, 60, 60)};
    static final int[] DESIGN_COST = {0, 0, 0, 0, 150, 150, 200, 400, 500};
    static final String[] UP_NAMES = {"Mas Mabilis na Makina (Faster Engine)", "Mas Magandang Preno (Better Brakes)", "Mas Malaking Tangke (Bigger Fuel Tank)", "Mas Matibay na Jeep (Stronger Jeepney)"};
    static final String[] UP_DESC = {"Higher top speed and quicker acceleration", "Stop faster at sheds, red lights and for the police", "More fuel capacity - fewer gas stops", "Crashes cost you less time"};
    static final int[][] UP_COST = {{150, 300, 500}, {100, 200, 350}, {120, 250, 400}, {150, 300, 500}};

    // ------------------------------------------------------------ difficulty curve
    // Every mode picks a point on one curve: 0 = easiest ... MAX_LV = hardest (Story: per chapter, Endless: grows with distance, Rush Hour: fixed).
    static final int MAX_LV = 99;
    static final int C_CLEAR = 0, C_RAIN = 1, C_FOG = 2, C_NIGHT = 3, C_STORM = 4;
    static final String[] COND_NAME = {"MALINAW", "ULAN", "HAMOG", "GABI", "BAGYO"};
    static final String[] COND_INFO = {"Clear skies - normal road", "Rain - slippery road, longer braking", "Fog - you can't see far ahead",
            "Night - dark road, watch the lights", "Storm - slippery, gusty wind, dark"};

    static double lvT(int l) { return Math.min(1, Math.max(0, l / (double) MAX_LV)); }
    static double lvCurve(int l) { return 38 + 90 * Math.pow(lvT(l), 0.8); }
    static double lvInterGap(int l) { return 4800 - 2400 * lvT(l); }
    static double lvGreen(int l) { return 7.0 - 2.5 * lvT(l); }
    static double lvRed(int l) { return 5.0 + 2.0 * lvT(l); }
    static double lvCarGap(int l) { return 1.5 * Math.pow(0.2, Math.pow(lvT(l), 0.8)); }
    static double lvCheat(int l) { return 0.15 + 0.25 * lvT(l); }
    static double lvVmin(int l) { return 1.8 + 3.2 * lvT(l); }
    static double lvVmax(int l) { return 3.4 + 4.6 * lvT(l); }
    static double lvBack(int l) { return Math.min(0.5, 0.9 * lvT(l)); }
    static double lvShedGap(int l) { return 4.5 - 2.5 * lvT(l); }
    static int lvShedMax(int l) { return 2 + (int) (4 * lvT(l)); }
    static double lvKm(int l) { return Math.round((1.5 + 0.18 * l) * 10) / 10.0; }
    static int cond0(int l) {
        if (l < 5) return C_CLEAR;
        int[] cyc = {0, 1, 0, 2, 3, 1, 0, 3, 2, 1};
        if (l >= 30 && l % 7 == 6) return C_STORM;
        return cyc[(l / 2) % 10];
    }
    static final double YELLOW = 1.8, SPEED_LIMIT = 8.0, GAS_PRICE = 0.8;
    static final String[] DRV_NAMES = {"Kuya Itim", "Kuya Puti", "Kuya Kalbo", "Kuya Cap"};
    static final String[] DRV_DESC = {"Black / dark skin", "White / fair skin", "Bald", "Wears a cap"};
    static final Color[] DRV_SKIN = {new Color(88, 56, 36), new Color(255, 226, 204), new Color(198, 146, 104), new Color(198, 146, 104)};
    static final int[] DRV_STYLE = {0, 0, 1, 2}; // 0 = hair, 1 = bald, 2 = cap

    // ------------------------------------------------------------ passengers / props
    static final String[] DESTS = {"Palengke", "Plaza", "Simbahan", "Paaralan", "Ospital", "Bayan", "Terminal"};
    static final double CPS = 38, LINE_GAP = 1.0;

    static final Color[] SKINS = {new Color(88, 56, 36), new Color(140, 95, 65), new Color(198, 146, 104), new Color(255, 226, 204), new Color(225, 175, 135)};
    static final Color[] SHIRTS = {new Color(230, 70, 70), new Color(60, 140, 230), new Color(80, 200, 120), new Color(250, 190, 50),
            new Color(170, 90, 220), new Color(255, 130, 60), new Color(240, 120, 180)};
    static final Color[] CAR_COLS = {new Color(200, 50, 50), new Color(50, 110, 200), new Color(60, 170, 90), new Color(230, 230, 235),
            new Color(60, 60, 70), new Color(240, 140, 40), new Color(150, 80, 190)};
    static final String[] SHOPS = {"SARI-SARI", "PANADERIA", "TINDAHAN", "CARINDERIA", "LOMIHAN", "HALO-HALO", "PALENGKE"};

    // seat slots inside the jeep (relative to jeep centre)
    // slots 0-7 benches, 8-9 standing in the aisle, 10-11 hanging on the rear step
    static final int NSEAT = 8, NSTAND = 2, NHANG = 2, NSLOT = 12;
    static final int[] SLOT_X = {-14, -14, -14, -14, 14, 14, 14, 14, -5, 5, -11, 11};
    static final int[] SLOT_Y = {4, 17, 30, 43, 4, 17, 30, 43, 16, 34, 60, 60};


    // ------------------------------------------------------------ state
    State state = State.TITLE;
    final TitleMenu sunset = new TitleMenu("Manibela", "Sakay na, kabayan!");
    boolean fromMenu;   // Garage / Jeep screens opened from the main menu go back to it (not the mode hub)
    Mode mode = Mode.STORY;
    boolean figNoLeftArm;
    boolean figNoRightArm;
    boolean figSeated;
    int figFace;                     // walking direction for the passenger sprites: -1 left, +1 right, 0 = toward / away from us
    Rider autoPayRider; double autoPayT;      // the paying passenger's turn starts by itself once they are seated
    double viewScale = 1, viewX, viewY, viewSX = 1, viewSY = 1;
    static boolean STRETCH = true;   // true = fill the whole screen, false = keep aspect ratio (black bars)
    static JFrame FRAME;
    static boolean FULL;
    double intensity = 1, curveAmp = 38;
    int hubSel;   // highlighted card on the mode screen
    String[] resOpts = new String[0];
    int resSel;
    double scoreFares;
    int endlessBest, rushBest;
    final List<Exiter> exiters = new ArrayList<>();
    final boolean[] chapDone = new boolean[NCHAP];   // story chapters finished
    final int[] chapBest = new int[NCHAP];
    int chap, chapSel;
    int scn, curCond, lastCond = -1;
    double thunderT = 6, flashT, hornCD;
    int wallet;
    final int[] up = new int[4];
    final boolean[] owned = new boolean[9];
    double fuel, fuelCap, stallT, overT, offT, polCool, sirenT, nextInterAt, nextCwAt, stationT;
    boolean lowWarned, pov = true, sirenFlip;
    double ccT;
    Police pol;
    int ticketFine;
    final List<Inter> inters = new ArrayList<>();
    final List<Crosswalk> cws = new ArrayList<>();
    final List<XCar> xcars = new ArrayList<>();
    final List<Gas> gases = new ArrayList<>();
    final List<Ev> evs = new ArrayList<>();
    final List<Term> terms = new ArrayList<>();
    double evT, termT, evSirenT;
    Shed hangPrompt;
    // transitions + menus
    int transPhase;
    double transT, uiClock, titleT, garageMsgT;
    Runnable transAct;
    static final double TR = 0.22;
    String garageMsg = "";
    // pay / fuel scenes
    Rider payRider;
    int payBill, payFare, payChange, payPhase;
    double payT, payResT;
    final StringBuilder payInput = new StringBuilder();
    boolean payOk;
    String payMsg = "";

    // ---- "Pakibayad po": a passenger at the back hands the fare forward hand to hand, and the change travels back the same way
    final List<Rider> payChain = new ArrayList<>();   // riders between the payer and the driver, the one nearest the payer first
    boolean payIsChain;
    double payPassDur = 1.6;                          // seconds the fare takes to reach the driver
    int payHandSeen;                                  // hand-over sound bookkeeping
    static final int[] COIN_D = {1, 5, 10, 20, 50, 100};
    final int[] trayCnt = new int[COIN_D.length];     // coins / bills picked up so far for the change
    final List<Integer> trayOrder = new ArrayList<>();
    Gas fuelGas;
    double fuelCost, fuelClick;
    boolean pumpDone;
    int level = 0;   // difficulty step on the lvXxx() curve (0 = easiest, MAX_LV = hardest), set by startMode() / Endless
    int jeepSel = 2, drvSel = 0, totalMoney = 0;
    boolean muted = false, paused = false;
    double jx, speed, money, timeLeft, scroll, invul, shake, msgT, passT, carT, backT;
    String msg = "";
    boolean kL, kR, kU, kD;
    long lastNano = System.nanoTime();

    final Random rnd = new Random();
    final List<Shed> sheds = new ArrayList<>();
    // first-person scene state
    int sceneMode, scenePhase, sceneIdx;
    double stepT;
    double phaseT, lineT, sceneClock;
    List<String[]> sceneLines = new ArrayList<>();
    final List<Actor> sceneActors = new ArrayList<>();
    int sceneDecision;            // 0 = asking, 1 = accepted, 2 = declined / nobody fits
    int askSel;                   // highlighted answer (0 = accept)
    boolean sceneAllowExtra;
    Rectangle askAccept = new Rectangle(), askDecline = new Rectangle();
    List<Rider> scenePeople = new ArrayList<>();
    Shed sceneShed;
    final List<Car> cars = new ArrayList<>();
    final Rider[] seats = new Rider[NSLOT];
    final List<FT> fts = new ArrayList<>();
    final List<Flyer> flyers = new ArrayList<>();
    SourceDataLine musicLine;
    volatile double engSpeed;
    volatile boolean engOn, ambOn;
    volatile double ambBusy;
    volatile int ambCond;
    javax.swing.Timer timer;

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

    // ================================================================ main loop
    volatile boolean tickPending;
    Thread loopThread;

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

    // ================================================================ boundary + daily bills
    // The jeepney is rented from the operator, so every day you owe the BOUNDARY first, then the household bills.
    // Whatever is left (the "iuuwi") goes to the wallet. A short day becomes UTANG, paid first on the next run.
    static final String[] BILL_NAME = {"Boundary", "Kuryente", "Tubig", "Baon ni Bea"};
    static final double[] BILL_PCT = {0.25, 0.08, 0.05, 0.07};
    static final int DEBT_CAP = 300;
    int debt;                                          // saved between sessions
    final int[] ledAmt = new int[4], ledPaid = new int[4];
    int ledEarned, ledDebtOld, ledDebtPaid, ledTake, ledDebtNew, ledDisc;
    boolean ledShow, expensesHit;
    double discGiven;

    static int round5(double v) { return Math.max(5, (int) (Math.round(v / 5.0) * 5)); }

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

    // ================================================================ discount fares
    // Students, senior citizens and PWD pay 20% less. The fare on the card is the regular one: work out the discount.
    static final String[] DISC_SHORT = {"", "ST", "SC", "PWD"};

    String discSay() {
        if (payRider == null || payRider.disc == 0) return "";
        return payRider.disc == 1 ? "Estudyante po ako, may discount. " : payRider.disc == 2 ? "Senior citizen po ako, may discount. " : "PWD po ako, may discount. ";
    }

    // ================================================================ route progress (minimap)
    static final double KM_PX = 9000;                  // how many pixels of road make one kilometre
    static final String[] LANDMARK = {"Hall", "Palengke", "Eskwela", "Simbahan", "Plaza", "TERMINAL"};
    int lap, termLap = -1;
    double lastPos;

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

    // ================================================================ road events
    // BAHA (flood): slow down or the engine dies.     ROADWORKS: one lane is closed, change lane.
    // AMBULANSYA: it comes up behind you, give way.   LIBING: a slow funeral convoy, do not honk.
    static final int EV_FLOOD = 0, EV_WORKS = 1, EV_AMBU = 2, EV_FUNERAL = 3;
    static final Color FUNERAL_COL = new Color(24, 24, 30);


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

    // ================================================================ road hazards
    // BUTAS (pothole) and nahulog na KARGAMENTO sit in a lane; a stray ASO and a flock of MANOK run across the road.
    // Other drivers swerve around the lane hazards and stop for the animals. Press B to scare the animals away.
    static final int HZ_POTHOLE = 0, HZ_DEBRIS = 1, HZ_TRIKE = 2, HZ_DOG = 3, HZ_CHICKS = 4, HZ_CARABAO = 5, HZ_MOTO = 6, NHZ = 7;
    static final String[] HZ_HINT = {
            "BABALA: may butas sa kalsada! Bagalan o lumihis ng lane.",
            "BABALA: may nahulog na kargamento sa daan! Iwasan ito.",
            "BABALA: may nasirang tricycle sa daan! Lumihis nang maaga.",
            "BABALA: may asong tumatawid! Preno, o busina (B) para tumakbo.",
            "BABALA: tumatawid ang mga manok! Dahan-dahan lang po.",
            "BABALA: may kalabaw na tumatawid! Malaki at mabagal - huminto!",
            "BABALA: may motor na paliko-liko sa unahan! Bantayan ito."};


    final List<Hazard> hazards = new ArrayList<>();
    final boolean[] hzHinted = new boolean[NHZ];
    double hazT, hzGap;
    int hzType;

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

    // ================================================================ passenger requests (hiling ng pasahero)
    // DAHAN-DAHAN: a senior / PWD / nervous rider wants a gentle ride - stay under SLOW_LIM and avoid potholes.
    // WAG BUMUSINA: a sleeping baby on board - do not honk until the request ends.
    // PAKIBILISAN: somebody is late - keep your speed up for half of the window.
    // Waiting at a shed: "Sandali lang po!" - somebody wants you to wait (stopped) for a friend before boarding.
    static final int RQ_NONE = 0, RQ_SLOW = 1, RQ_QUIET = 2, RQ_FAST = 3;
    static final double SLOW_LIM = 5.0, FAST_MIN = 6.4, SHED_WAIT = 4.0;
    static final String[] RQ_TITLE = {"", "DAHAN-DAHAN", "WAG BUMUSINA", "PAKIBILISAN"};
    static final int[] RQ_TIP = {0, 15, 15, 20}, RQ_PEN = {0, 10, 15, 10};
    Shed shedWait;
    double shedWaitT;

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

    // ================================================================ lifetime stats (driver licence)
    double lifeDist, lifeSecs;
    int lifePax, lifeEarned, lifeRuns, lifeWins, lifeTickets, lifeFines, lifeCrashes, lifeReqOk, lifeReqFail, lifeHazHit, lifeDodged, lifeAnimals;
    int licNo;
    long licSince;

    double lifeKm() { return lifeDist / KM_PX; }

    // ================================================================ licence demerits + traffic school
    // Tickets and reckless driving add demerit points. At 12 the licence is suspended: the run ends and the next
    // run is TRAFFIC SCHOOL (the short beginner route, any citation fails it). A clean win removes 2 points.
    static final int DEMERIT_MAX = 12;
    int demerits, runDemerits, lifeDemerits, lifeSuspensions, pendingEnd;      // pendingEnd: 1 = just suspended, 2 = failed school
    boolean licSuspended, school, schoolPassed, schoolFailed;
    String runNote = "", resultTitle = "";

    static int ticketPts(int fine) { return fine <= 60 ? 1 : fine <= 120 ? 2 : 3; }

    static Color demeritColor(int d) {
        return d >= 10 ? new Color(235, 70, 60) : d >= 7 ? new Color(245, 160, 50) : d >= 4 ? new Color(245, 215, 70) : new Color(110, 220, 130);
    }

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

    // ================================================================ vehicle trouble: flat tyre + overheating
    double flatT, heat, overheatT;
    boolean heatWarned;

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

    /** small status chips on the right of the HUD; returns the y where the next panel can start */
    // ================================================================ new hazards: drawing
    static boolean isCrosser(int t) { return t == HZ_DOG || t == HZ_CHICKS || t == HZ_CARABAO; }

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

    // ================================================================ radio: Radyo Manibela 99.5 FM
    // Between stops the DJ reads traffic news (hazards that are not on screen yet), weather and a bit of banter.
    boolean radioOn = true;
    double radioT = 20, radioShow, radioCool;
    String radioText = "";
    static final String[] RADIO_DJ = {
            "Magandang biyahe, mga kabayan! Kayo ay nakikinig sa Radyo Manibela, 99.5!",
            "Para sa mga tsuper: ang sukli ay tama, ang ngiti ay libre!",
            "Sponsored by Garage ni Mang Tonyo: palit-langis, palit-gulong, palit-ngiti!",
            "Shoutout kay Aling Nena sa palengke: ang saging mo raw ay sobrang tamis!",
            "Request ng isang pasahero: sana raw mas kaunti ang butas sa kalsada. Kami rin po!",
            "Ang pamasahe ay hindi sinasalo ng hangin, mga kabayan. Bayad po!",
            "Mga tsuper, ingat sa mga batang tumatawid at sa mga lolo't lola!",
            "Kung may baby sa jeep, huwag bumusina. Sshh! Tulog si bunso.",
            "Tandaan: ang tsuper na maingat, laging maaga ang uwi!",
            "Mainit ang makina? Bagalan lang, hindi ka hinahabol ng aso. Teka, baka nga hinahabol!"};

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



    // ================================================================ BREAKDOWNS + ENERGY + ROADSIDE STOPS + HOME + TRIP CARD
    //  * flat tyres / overheating happen at random (less often with the Stronger Jeepney upgrade or a tune-up)
    //  * a vulcanizing shop (Mang Tonyo) fixes them for a fee, a karinderya (Ate Luz) refills the driver's energy
    //  * after each shift you can go home: groceries, Bea's school fee and a small money dilemma decide the family's mood,
    //    and a happy family means you start the next shift with more energy
    //  * every finished run has a trip card (stats + best moment) that can be saved as a picture
    double energy = 100;
    boolean tiredWarned;
    double tuneT, breakT, shopT;
    int wantKind;                                  // 1 = something just broke: a vulcanizing shop shows up soon
    int moodBea = 60, moodMisis = 60, schoolFund, schoolDue = 5, feesPaid, homeDays;
    static final int SCHOOL_GOAL = 400;
    boolean homePending;                           // the last shift has not been "taken home" yet
    int resView;                                   // result screen: 0 = menu, 1 = home, 2 = trip card
    String shopMsg = "";
    int rnTips, rnTipBest, rnPayOk, rnChain, runDodge0;
    double runDist0;
    int momScore;
    String momText = "";
    String photoMsg = "", cardMsg = "";
    double photoMsgT0 = -99;

    int famMood() { return (moodBea + moodMisis) / 2; }
    double startEnergy() { return Math.min(100, 55 + 0.45 * famMood()); }
    double energyMul() { return energy < 12 ? 0.7 : energy < 30 ? 0.85 : 1.0; }
    double breakFactor() { return Math.max(0.2, 1 - 0.2 * up[3]) * (tuneT > 0 ? 0.5 : 1.0); }
    boolean breakEnabled() { return mode == Mode.RUSH || mode == Mode.ENDLESS || (mode == Mode.STORY && chap >= 2); }
    void moment(int score, String text) { if (score > momScore) { momScore = score; momText = text; } }
    void clampMoods() { moodBea = Math.max(0, Math.min(100, moodBea)); moodMisis = Math.max(0, Math.min(100, moodMisis)); }
    static String sg(int v) { return (v >= 0 ? "+" : "") + v; }

    static Color stopCol(int kind, int which) {
        Color[][] c = {{new Color(215, 40, 40), new Color(250, 200, 40)}, {new Color(40, 110, 200), new Color(255, 150, 40)}, {new Color(60, 160, 80), new Color(250, 250, 250)}};
        return c[kind][which];
    }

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

    // ---------------------------------------------------------------- roadside shop scene (vulcanizing / karinderya)
    static final String[] SHOP_TITLE = {"", "VULCANIZING NI MANG TONYO", "KARINDERYA NI ATE LUZ"};
    static final String[][] SHOP_NAME = {{}, {"Patch ang gulong", "Palamigin ang makina", "Tune-up + palit-langis"}, {"Kape + pandesal", "Lugaw na may itlog", "Silog meal (turo-turo)"}};
    static final String[][] SHOP_DESC = {{}, {"Ayusin ang flat tyre", "Tubig at pahinga para sa makina", "Mas bihira ang sira sa loob ng 90 segundo"}, {"+15 energy", "+30 energy", "+65 energy"}};
    static final int[][] SHOP_BASE = {{}, {40, 30, 80}, {20, 35, 70}};
    static final int[] MEAL_GAIN = {15, 30, 65};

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

    Rectangle shopRow(int i) { return new Rectangle(W / 2 - 270, H / 2 - 210 + 96 + i * 72, 540, 64); }
    Rectangle shopLeave() { return new Rectangle(W / 2 + 60, H / 2 - 210 + 360, 210, 44); }

    void shopClick(Point p) {
        for (int i = 0; i < 3; i++) if (shopRow(i).contains(p)) { shopBuy(i); return; }
        if (shopLeave().contains(p)) endShop();
    }

    void drawShopPanel(Graphics2D g) {
        int kd = fuelGas.kind;
        int cx = HUD_W + (W - HUD_W) / 2;
        g.setColor(new Color(0, 0, 0, 170));
        g.fillRect(HUD_W, 0, W - HUD_W, H);
        int pw = 600, ph = 420, px = cx - pw / 2, py = H / 2 - ph / 2;
        g.setColor(new Color(30, 32, 50, 245));
        g.fillRoundRect(px, py, pw, ph, 30, 30);
        Color ac = kd == 1 ? new Color(90, 170, 255) : new Color(120, 220, 140);
        g.setColor(ac);
        g.setStroke(new BasicStroke(4));
        g.drawRoundRect(px, py, pw, ph, 30, 30);
        g.setStroke(new BasicStroke(1));
        ctext(g, SHOP_TITLE[kd], cx, py + 46, font(Font.BOLD, 28), new Color(255, 215, 70));
        String st = kd == 1 ? (flatT > 0 ? "Pumutok ang gulong!" : (overheatT > 0 || heat > 40) ? "Mainit ang makina!" : "Maayos pa ang jeep.") + "   Tune-up: " + (tuneT > 0 ? (int) tuneT + "s" : "wala")
                : "Energy: " + (int) energy + " / 100";
        ctext(g, st, cx, py + 74, font(Font.PLAIN, 15), new Color(200, 205, 230));
        for (int i = 0; i < 3; i++) {
            Rectangle r = shopRow(i);
            boolean useful = shopUseful(kd, i), afford = money >= shopCost(kd, i);
            g.setColor(new Color(60, 66, 100, useful ? 235 : 150));
            g.fillRoundRect(r.x, r.y, r.width, r.height, 16, 16);
            g.setColor(useful ? ac : new Color(255, 255, 255, 60));
            g.drawRoundRect(r.x, r.y, r.width, r.height, 16, 16);
            g.setColor(useful ? ac : new Color(90, 94, 120));
            g.fillOval(r.x + 12, r.y + 14, 36, 36);
            ctext(g, "" + (i + 1), r.x + 30, r.y + 39, font(Font.BOLD, 20), new Color(20, 24, 40));
            text(g, SHOP_NAME[kd][i], r.x + 62, r.y + 27, font(Font.BOLD, 18), Color.WHITE);
            text(g, SHOP_DESC[kd][i], r.x + 62, r.y + 48, font(Font.PLAIN, 13), new Color(200, 205, 230));
            ctext(g, "P" + shopCost(kd, i), r.x + r.width - 48, r.y + 40, font(Font.BOLD, 22), afford ? new Color(255, 225, 100) : new Color(255, 110, 100));
        }
        ctext(g, shopMsg, cx, py + 338, font(Font.BOLD, 15), new Color(255, 235, 190));
        text(g, "Pera: P" + (int) money, px + 30, py + 388, font(Font.BOLD, 18), new Color(255, 225, 100));
        gbutton(g, shopLeave(), "UMALIS  (ENTER)", false, new Color(130, 90, 74), 16);
    }

    /** dark vignette + heavy eyelids when the driver is worn out */
    void drawTired(Graphics2D g) {
        if (energy >= 30) return;
        double a = (30 - energy) / 30.0;
        RadialGradientPaint rp = new RadialGradientPaint(new java.awt.geom.Point2D.Float(W / 2f, H / 2f), W * 0.75f, new float[]{0.45f, 1f},
                new Color[]{new Color(0, 0, 0, 0), new Color(10, 5, 20, (int) (170 * a))});
        g.setPaint(rp);
        g.fillRect(0, 0, W, H);
        if (energy < 12) {
            double b = Math.max(0, Math.sin(uiClock * 1.1));
            int lid = (int) (H * 0.16 * b * (12 - energy) / 12.0 * 2);
            g.setColor(new Color(0, 0, 0, 200));
            g.fillRect(0, 0, W, lid);
            g.fillRect(0, H - lid, W, lid);
        }
    }


    static final Dil[] DILS = {
            new Dil("Hiningi ni Bea ang P150 para sa school project, pero naniningil na rin ang operator. Alin ang uunahin mo?", "Project ni Bea  (-P150)", 150, 15, 0, 0, "Boundary muna  (-P80)", 80, -8, 0, -80, true),
            new Dil("Inuubo si Misis. May P120 na pang-botika sa kanto.", "Bilhin ang gamot  (-P120)", 120, 0, 15, 0, "Pahinga muna siya", 0, 0, -8, 0, false),
            new Dil("Inaaya ka ng barkada na mag-inuman pagkatapos ng biyahe.", "Sumama  (-P100)", 100, -6, -10, 0, "Umuwi na lang", 0, 4, 6, 0, false),
            new Dil("May sale sa palengke: sako ng bigas, P90 na lang.", "Mag-stock  (-P90)", 90, 0, 10, 0, "Hindi muna", 0, 0, 0, 0, false),
            new Dil("Sira na ang sapatos ni Bea. P80 ang bago.", "Bilhan siya  (-P80)", 80, 10, 0, 0, "Ipaayos  (-P20)", 20, 3, 0, 0, false),
            new Dil("Gusto ni Bea ng ice cream pagkagaling sa eskwela.", "Libre mo  (-P30)", 30, 8, 2, 0, "Sa susunod na lang", 0, -3, 0, 0, false),
            new Dil("May utang ka pa sa operator. Bayaran ngayon, o ibigay kay Bea ang P100 pang-field trip?", "Bayaran ang utang  (-P100)", 100, -6, 0, -100, "Field trip ni Bea  (-P100)", 100, 12, 2, 0, true),
            new Dil("Birthday ni Misis bukas. May pambili ba ng pancit at keyk?", "Magpa-handa  (-P120)", 120, 4, 16, 0, "Simple lang, luto sa bahay", 0, 0, 3, 0, false)};

    boolean homeGroc;
    int homeDil = -1, homeLastDil = -1, homeChoice = -1, groceryCost, schoolInst;
    String homeMsg = "";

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

    Rectangle homeRow(int i) { return new Rectangle(340, 128 + i * 74, 620, 64); }
    Rectangle homeOpt(int j) { return new Rectangle(354 + j * 306, 396, 298, 56); }
    Rectangle homeLeaveBtn() { return new Rectangle(660, 626, 300, 52); }

    void faceIcon(Graphics2D g, int cx, int cy, int r, int mood, Color skin, Color hair) {
        g.setColor(skin);
        g.fillOval(cx - r, cy - r, 2 * r, 2 * r);
        g.setColor(hair);
        g.fillArc(cx - r, cy - r, 2 * r, 2 * r, 30, 120);
        g.setColor(new Color(40, 30, 30));
        g.fillOval(cx - r / 2 - 1, cy - r / 6, 4, 4);
        g.fillOval(cx + r / 2 - 3, cy - r / 6, 4, 4);
        g.setStroke(new BasicStroke(2));
        if (mood >= 60) g.drawArc(cx - r / 2, cy, r, r / 2, 190, 160);
        else if (mood >= 30) g.drawLine(cx - r / 3, cy + r / 2, cx + r / 3, cy + r / 2);
        else g.drawArc(cx - r / 2, cy + r / 3, r, r / 2, 10, 160);
        g.setStroke(new BasicStroke(1));
    }

    void moodBar(Graphics2D g, int x, int y, String name, int mood, Color skin, Color hair) {
        faceIcon(g, x + 20, y + 14, 18, mood, skin, hair);
        text(g, name, x + 50, y + 12, font(Font.BOLD, 15), Color.WHITE);
        g.setColor(new Color(0, 0, 0, 110));
        g.fillRoundRect(x + 50, y + 20, 190, 12, 8, 8);
        g.setColor(mood < 30 ? new Color(235, 80, 70) : mood < 60 ? new Color(245, 190, 70) : new Color(110, 225, 120));
        g.fillRoundRect(x + 50, y + 20, (int) (190 * mood / 100.0), 12, 8, 8);
        text(g, mood + "%", x + 246, y + 31, font(Font.BOLD, 12), new Color(220, 220, 240));
    }

    void homeRowBox(Graphics2D g, Rectangle r, String key, String title, String sub, String price, boolean on, boolean done) {
        g.setColor(new Color(58, 40, 100, done ? 150 : 225));
        g.fillRoundRect(r.x, r.y, r.width, r.height, 16, 16);
        g.setColor(done ? new Color(120, 240, 150) : on ? new Color(255, 205, 90) : new Color(255, 255, 255, 50));
        g.setStroke(new BasicStroke(2));
        g.drawRoundRect(r.x, r.y, r.width, r.height, 16, 16);
        g.setStroke(new BasicStroke(1));
        g.setColor(on && !done ? new Color(255, 205, 90) : new Color(100, 96, 130));
        g.fillOval(r.x + 12, r.y + 14, 36, 36);
        ctext(g, key, r.x + 30, r.y + 40, font(Font.BOLD, 20), new Color(30, 20, 50));
        text(g, title, r.x + 62, r.y + 28, font(Font.BOLD, 17), Color.WHITE);
        text(g, sub, r.x + 62, r.y + 49, font(Font.PLAIN, 13), new Color(210, 205, 235));
        ctext(g, done ? "BAYAD NA" : price, r.x + r.width - 66, r.y + 40, font(Font.BOLD, 20), done ? new Color(130, 240, 160) : on ? new Color(255, 225, 100) : new Color(255, 110, 100));
    }

    void drawHome(Graphics2D g) {
        g.setPaint(new GradientPaint(0, 0, new Color(24, 20, 60), 0, H, new Color(96, 50, 112)));
        g.fillRect(0, 0, W, H);
        for (int i = 0; i < 46; i++) {
            int sx = (i * 197 + 31) % W, sy = (i * 83 + 11) % 300;
            g.setColor(new Color(255, 255, 255, 90 + (int) (80 * Math.sin(uiClock * 2 + i))));
            g.fillOval(sx, sy, 2, 2);
        }
        ctext(g, "PAG-UWI SA BAHAY", W / 2 + 2, 60, font(Font.BOLD, 36), new Color(0, 0, 0, 120));
        ctext(g, "PAG-UWI SA BAHAY", W / 2, 58, font(Font.BOLD, 36), new Color(255, 215, 70));
        ctext(g, "Kita: P" + ledEarned + "     Iuuwi: P" + ledTake + "     Pera mo: P" + wallet + (debt > 0 ? "     Utang: P" + debt : ""), W / 2, 90, font(Font.BOLD, 16), new Color(255, 235, 190));
        // the house
        g.setColor(new Color(0, 0, 0, 70));
        g.fillOval(40, 296, 250, 26);
        g.setColor(new Color(214, 172, 120));
        g.fillRect(70, 196, 200, 104);
        g.setColor(new Color(150, 60, 60));
        g.fillPolygon(new int[]{52, 170, 288}, new int[]{200, 126, 200}, 3);
        g.setColor(new Color(110, 70, 40));
        g.fillRect(150, 238, 40, 62);
        int warm = 120 + famMood();
        for (int wx : new int[]{94, 214}) {
            g.setColor(new Color(255, Math.min(240, warm), 90));
            g.fillRect(wx, 218, 38, 36);
            g.setColor(new Color(90, 60, 40));
            g.drawRect(wx, 218, 38, 36);
            g.drawLine(wx + 19, 218, wx + 19, 254);
        }
        moodBar(g, 40, 336, "Misis", moodMisis, new Color(224, 172, 128), new Color(40, 28, 24));
        moodBar(g, 40, 380, "Bea", moodBea, new Color(232, 184, 140), new Color(30, 22, 20));
        text(g, "School fee ni Bea:  P" + schoolFund + " / P" + SCHOOL_GOAL, 40, 440, font(Font.BOLD, 14), Color.WHITE);
        g.setColor(new Color(0, 0, 0, 110));
        g.fillRoundRect(40, 448, 250, 12, 8, 8);
        g.setColor(new Color(120, 190, 255));
        g.fillRoundRect(40, 448, (int) (250 * Math.min(1, schoolFund / (double) SCHOOL_GOAL)), 12, 8, 8);
        text(g, "Due sa " + schoolDue + " araw     Bayad na: " + feesPaid + "x", 40, 480, font(Font.PLAIN, 13), new Color(210, 205, 235));
        text(g, "Masaya ang pamilya = mas malakas ang", 40, 520, font(Font.PLAIN, 13), new Color(255, 225, 170));
        text(g, "energy mo sa susunod na biyahe (" + (int) startEnergy() + "%).", 40, 538, font(Font.PLAIN, 13), new Color(255, 225, 170));
        // choices
        homeRowBox(g, homeRow(0), "1", "Pang-grocery ni Misis", "Bigas, ulam at sabon para sa bahay", "P" + groceryCost, wallet >= groceryCost, homeGroc);
        homeRowBox(g, homeRow(1), "2", "Pambayad sa eskwela ni Bea", "Hulugan ang school fee  (P" + schoolFund + "/P" + SCHOOL_GOAL + ")", "P" + schoolInst, wallet >= schoolInst, false);
        Rectangle dr = new Rectangle(340, 282, 620, 190);
        g.setColor(new Color(58, 40, 100, 225));
        g.fillRoundRect(dr.x, dr.y, dr.width, dr.height, 18, 18);
        g.setColor(new Color(255, 205, 90));
        g.drawRoundRect(dr.x, dr.y, dr.width, dr.height, 18, 18);
        text(g, "DESISYON", dr.x + 16, dr.y + 26, font(Font.BOLD, 14), new Color(255, 205, 90));
        if (homeDil >= 0) {
            Dil d = DILS[homeDil];
            g.setFont(font(Font.BOLD, 17));
            PxFM fm = pfm(g);
            List<String> ls = wrap(d.q, fm, 588);
            for (int i = 0; i < ls.size() && i < 3; i++) text(g, ls.get(i), dr.x + 16, dr.y + 54 + i * 24, font(Font.BOLD, 17), Color.WHITE);
            for (int j = 0; j < 2; j++) {
                int cost = j == 0 ? d.costA : d.costB;
                boolean can = homeChoice < 0 && wallet >= cost;
                Rectangle r = homeOpt(j);
                gbutton(g, r, (j + 3) + ".  " + (j == 0 ? d.a : d.b), homeChoice == j, homeChoice == j ? new Color(110, 220, 140) : can ? new Color(150, 110, 200) : new Color(90, 84, 110), 15);
            }
        }
        ctext(g, homeMsg, 650, 506, font(Font.BOLD, 15), new Color(255, 235, 190));
        text(g, "1  Grocery     2  School fee     3 / 4  Desisyon     ENTER  Tulog na", 340, 600, font(Font.PLAIN, 12), new Color(200, 205, 230));
        gbutton(g, homeLeaveBtn(), "TULOG NA  (ENTER)", true, new Color(60, 195, 100), 18);
    }

    // ---------------------------------------------------------------- TRIP CARD
    Rectangle cardSaveBtn() { return new Rectangle(W / 2 - 260, 640, 240, 46); }
    Rectangle cardBackBtn() { return new Rectangle(W / 2 + 20, 640, 240, 46); }

    void drawTripCardScreen(Graphics2D g) {
        g.setPaint(new GradientPaint(0, 0, new Color(18, 14, 46), 0, H, new Color(70, 36, 96)));
        g.fillRect(0, 0, W, H);
        int ox = (W - 800) / 2;
        g.translate(ox, 60);
        drawTripCard(g, 800, 540);
        g.translate(-ox, -60);
        gbutton(g, cardSaveBtn(), "SAVE PHOTO  (P)", true, new Color(255, 190, 60), 17);
        gbutton(g, cardBackBtn(), "BACK  (ESC)", false, new Color(130, 90, 74), 17);
        if (!cardMsg.isEmpty()) ctext(g, cardMsg, W / 2, 626, font(Font.PLAIN, 13), new Color(255, 235, 190));
    }

    void drawTripCard(Graphics2D g, int w, int h) {
        boolean win = state == State.WIN;
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setPaint(new GradientPaint(0, 0, new Color(255, 176, 96), 0, h, new Color(122, 52, 140)));
        g.fillRoundRect(0, 0, w, h, 36, 36);
        g.setColor(new Color(255, 255, 255, 230));
        g.setStroke(new BasicStroke(6));
        g.drawRoundRect(3, 3, w - 6, h - 6, 34, 34);
        g.setStroke(new BasicStroke(1));
        g.setColor(new Color(0, 0, 0, 70));
        g.fillRoundRect(22, 22, w - 44, 78, 22, 22);
        String who = curName == null || curName.isEmpty() ? "MANG DRIVER" : curName.toUpperCase();
        ctext(g, win ? "TAPOS NA ANG BIYAHE!" : "HANGGANG BUKAS, BOSS!", w / 2, 58, font(Font.BOLD, 32), new Color(255, 225, 110));
        ctext(g, who + "   -   " + modeTitle(), w / 2, 84, font(Font.PLAIN, 15), Color.WHITE);
        // the jeep and the day's takings
        drawJeepSide(g, 190, 232, 0.55, jeepSel, drvSel, uiClock, 0);
        ctext(g, "KINITA", 600, 140, font(Font.BOLD, 16), new Color(255, 235, 190));
        ctext(g, "P" + ledEarned, 600, 204, font(Font.BOLD, 70), new Color(255, 245, 160));
        if (ledShow) ctext(g, "Iuwi sa bahay: P" + ledTake, 600, 236, font(Font.BOLD, 16), new Color(190, 255, 205));
        // stats
        String[][] st = {{"PASAHERO", "" + (lifePax - runPax0)}, {"TAMANG SUKLI", "" + rnPayOk}, {"PAKIBAYAD", "" + rnChain},
                {"IWAS-DISGRASYA", "" + (lifeDodged - runDodge0)}, {"LAYO", String.format("%.1f km", (lifeDist - runDist0) / KM_PX)}, {"TIPS", "P" + rnTips}};
        for (int i = 0; i < 6; i++) {
            int bx = 40 + (i % 3) * 250, by = 290 + (i / 3) * 74;
            g.setColor(new Color(0, 0, 0, 80));
            g.fillRoundRect(bx, by, 230, 62, 16, 16);
            ctext(g, st[i][1], bx + 115, by + 32, font(Font.BOLD, 26), Color.WHITE);
            ctext(g, st[i][0], bx + 115, by + 52, font(Font.BOLD, 11), new Color(255, 215, 150));
        }
        // best moment
        g.setColor(new Color(255, 255, 255, 235));
        g.fillRoundRect(40, 440, w - 80, 66, 16, 16);
        text(g, "PINAKAMAGANDANG SANDALI", 58, 460, font(Font.BOLD, 12), new Color(150, 80, 30));
        String bm = momText.isEmpty() ? "Isang tahimik na biyahe - ingat lagi sa kalsada!" : momText;
        g.setFont(font(Font.BOLD, 18));
        List<String> ls = wrap(bm, pfm(g), w - 120);
        text(g, ls.get(0), 58, 487, font(Font.BOLD, 18), new Color(40, 24, 60));
        // stamp
        AffineTransform at = g.getTransform();
        g.translate(410, 215);
        g.rotate(-0.25);
        g.setColor(win ? new Color(60, 190, 100, 200) : new Color(220, 70, 70, 200));
        g.setStroke(new BasicStroke(4));
        g.drawRoundRect(-72, -22, 144, 44, 10, 10);
        g.setStroke(new BasicStroke(1));
        ctext(g, win ? "PASADO!" : "SAYANG!", 0, 10, font(Font.BOLD, 26), win ? new Color(60, 190, 100, 220) : new Color(220, 70, 70, 220));
        g.setTransform(at);
        ctext(g, "MANIBELA  -  " + new java.text.SimpleDateFormat("d MMM yyyy").format(new java.util.Date()) + (curUser != null ? "  -  @" + curUser : ""), w / 2, h - 14, font(Font.PLAIN, 11), new Color(255, 255, 255, 200));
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

    void drawPhotoMsg(Graphics2D g) {
        double a = uiClock - photoMsgT0;
        if (a < 0 || a > 3.5) return;
        g.setFont(font(Font.BOLD, 14));
        int w = g.getFontMetrics().stringWidth(photoMsg) + 36, x = W / 2 - w / 2, y = H - 70;
        g.setColor(new Color(0, 0, 0, 205));
        g.fillRoundRect(x, y, w, 34, 16, 16);
        g.setColor(new Color(255, 215, 70));
        g.drawRoundRect(x, y, w, 34, 16, 16);
        text(g, photoMsg, x + 18, y + 22, font(Font.BOLD, 14), Color.WHITE);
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
    }

    // ================================================================ ACHIEVEMENTS / BADGES
    //  Every account keeps its own badges (bit mask saved with the rest of the progress). They are shown on the
    //  PROFILE screen (BADGES button or B) and a "BADGE UNLOCKED" banner slides in when one is earned.
    static final int ACH_N = 18;
    static final String[] ACH_NAME = {"Unang Biyahe", "100 Pasahero", "500 Pasahero", "Zero Crash Run", "Walang Ticket", "Sunod-sunod",
            "Tamang Sukli", "Pakibayad Starter", "Pakibayad Master", "Boundary Boss", "Iwas-Butas", "Malayong Biyahe",
            "Siksikan!", "Bagyo Survivor", "Gabi Driver", "Kilalang Tsuper", "Kuwento ng Tsuper", "Kumikita"};
    static final String[] ACH_DESC = {"Finish your first run", "Carry 100 passengers", "Carry 500 passengers", "Win a run with no crash",
            "Win with no ticket or demerit", "Win 5 runs in a row", "Give correct change 50 times", "5 correct Pakibayad changes",
            "30 correct Pakibayad changes", "Earn P400 in a single run", "Avoid 50 road hazards", "Drive 50 km in total",
            "Carry 10 riders at once", "Win a run in a storm", "Win a run at night", "Win 10 runs",
            "Finish every story chapter", "Earn P5000 in total"};
    static final String[] ACH_SYM = {"1", "100", "500", "0", "T0", "5x", "P", "PB", "PB30", "400", "!", "50k", "10", "S", "N", "10", "K", "5K"};
    static final int[] ACH_TIER = {0, 0, 1, 1, 1, 1, 0, 0, 2, 1, 1, 1, 1, 1, 1, 1, 2, 2};            // 0 bronze, 1 silver, 2 gold
    static final int[] ACH_GOAL = {1, 100, 500, 1, 1, 5, 50, 5, 30, 1, 50, 50, 1, 1, 1, 10, 10, 5000};
    static final boolean[] ACH_EVT = {false, false, false, true, true, false, false, false, false, true, false, false, true, true, true, false, false, false};

    long achMask;
    final List<Integer> achQueue = new ArrayList<>();
    int achToast = -1;
    double achToastT0;
    int runCrash0, runTix0, runPax0;                 // counters at the start of the current run
    int lifeChangeOk, lifeChainOk, winStreak;
    boolean acBadges;                                // PROFILE screen: showing the badge wall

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

    void drawMedal(Graphics2D g, int i, int cx, int cy, int r, boolean on) {
        g.setColor(on ? new Color(210, 60, 70) : new Color(95, 85, 110));                             // ribbon tails
        g.fillPolygon(new int[]{(int) (cx - r * 0.7), (int) (cx - r * 0.1), (int) (cx - r * 0.3), (int) (cx - r * 0.55)},
                new int[]{(int) (cy + r * 0.3), (int) (cy + r * 0.6), (int) (cy + r * 1.3), (int) (cy + r * 1.1)}, 4);
        g.fillPolygon(new int[]{(int) (cx + r * 0.7), (int) (cx + r * 0.1), (int) (cx + r * 0.3), (int) (cx + r * 0.55)},
                new int[]{(int) (cy + r * 0.3), (int) (cy + r * 0.6), (int) (cy + r * 1.3), (int) (cy + r * 1.1)}, 4);
        Color[][] tc = {{new Color(236, 164, 100), new Color(150, 86, 40)}, {new Color(240, 243, 250), new Color(140, 150, 172)},
                {new Color(255, 230, 120), new Color(212, 146, 16)}};
        Color top = on ? tc[ACH_TIER[i]][0] : new Color(120, 112, 140), bot = on ? tc[ACH_TIER[i]][1] : new Color(70, 62, 92);
        g.setColor(new Color(0, 0, 0, 70));
        g.fillOval(cx - r + 2, cy - r + 3, 2 * r, 2 * r);
        g.setPaint(new GradientPaint(0, cy - r, top, 0, cy + r, bot));
        g.fillOval(cx - r, cy - r, 2 * r, 2 * r);
        g.setColor(new Color(255, 255, 255, on ? 170 : 50));
        g.setStroke(new BasicStroke(2));
        g.drawOval(cx - r + 4, cy - r + 4, 2 * r - 8, 2 * r - 8);
        g.setStroke(new BasicStroke(1));
        g.setColor(new Color(255, 255, 255, on ? 70 : 20));
        g.fillOval(cx - r + 6, cy - r + 4, r + 4, r * 2 / 3);
        String sy = ACH_SYM[i];
        int fs = sy.length() <= 2 ? (int) (r * 0.95) : sy.length() == 3 ? (int) (r * 0.78) : (int) (r * 0.62);
        ctext(g, sy, cx, cy + fs / 3 + 1, font(Font.BOLD, fs), on ? tint(bot, 0.55) : new Color(190, 180, 210, 140));
    }

    void drawBadges(Graphics2D g) {
        int x = 110, y = 158, w = 780, h = 474;
        gpanel(g, x, y, w, h, 28, new Color(86, 34, 140, 238), new Color(52, 18, 100, 238), new Color(255, 190, 80));
        ctext(g, "MGA BADGE   " + achCount() + " / " + ACH_N, W / 2, y + 46, font(Font.BOLD, 30), new Color(255, 215, 70));
        int cw = 236, ch = 58, gap = 12, vgap = 6;
        int x0 = x + (w - (3 * cw + 2 * gap)) / 2, y0 = y + 66;
        for (int i = 0; i < ACH_N; i++) {
            int cx0 = x0 + (i % 3) * (cw + gap), cy0 = y0 + (i / 3) * (ch + vgap);
            boolean on = achOn(i);
            g.setColor(on ? new Color(255, 236, 170, 52) : new Color(0, 0, 0, 70));
            g.fillRoundRect(cx0, cy0, cw, ch, 16, 16);
            g.setColor(on ? new Color(255, 205, 90) : new Color(255, 255, 255, 40));
            g.setStroke(new BasicStroke(on ? 2 : 1));
            g.drawRoundRect(cx0, cy0, cw, ch, 16, 16);
            g.setStroke(new BasicStroke(1));
            drawMedal(g, i, cx0 + 30, cy0 + 22, 19, on);
            text(g, ACH_NAME[i], cx0 + 58, cy0 + 20, font(Font.BOLD, 14), on ? Color.WHITE : new Color(205, 195, 225));
            text(g, ACH_DESC[i], cx0 + 58, cy0 + 36, font(Font.PLAIN, 11), on ? new Color(255, 235, 184) : new Color(170, 160, 195));
            int bx = cx0 + 58, by = cy0 + 43, bw = cw - 70;
            g.setColor(new Color(0, 0, 0, 90));
            g.fillRoundRect(bx, by, bw, 6, 6, 6);
            double f = achCur(i) / (double) achGoal(i);
            g.setColor(on ? new Color(120, 230, 150) : new Color(255, 190, 80));
            if (f > 0) g.fillRoundRect(bx, by, (int) Math.max(6, bw * f), 6, 6, 6);
            if (achGoal(i) > 1 && !on) {
                String ps = achCur(i) + "/" + achGoal(i);
                Font pf = font(Font.PLAIN, 10);
                text(g, ps, cx0 + cw - 10 - g.getFontMetrics(pf).stringWidth(ps), cy0 + 20, pf, new Color(255, 215, 130));
            } else if (on) {
                Font pf = font(Font.BOLD, 10);
                text(g, "DONE", cx0 + cw - 12 - g.getFontMetrics(pf).stringWidth("DONE"), cy0 + 20, pf, new Color(140, 240, 170));
            }
        }
        ctext(g, "Play, collect fares and drive safe to unlock every badge.      B / ESC back", W / 2, y + h - 14, font(Font.PLAIN, 12), new Color(255, 235, 184));
        smallButton(g, backBtn(), "< BACK (ESC)");
    }

    /** the "BADGE UNLOCKED" banner that slides in from the top (drawn over every screen) */
    void drawAchToast(Graphics2D g) {
        if (achToast < 0 && !achQueue.isEmpty()) { achToast = achQueue.remove(0); achToastT0 = uiClock; }
        if (achToast < 0) return;
        double a = uiClock - achToastT0;
        if (a > 4.0) { achToast = -1; return; }
        double slide = a < 0.4 ? ease(a / 0.4) : a > 3.6 ? 1 - ease((a - 3.6) / 0.4) : 1;
        int w = 390, h = 74, x = W / 2 - w / 2, y = (int) (-h + (h + 74) * slide);
        gpanel(g, x, y, w, h, 22, new Color(86, 34, 140, 244), new Color(52, 18, 100, 244), new Color(255, 205, 70));
        drawMedal(g, achToast, x + 46, y + 34, 24, true);
        text(g, "BADGE UNLOCKED!", x + 90, y + 28, font(Font.BOLD, 13), new Color(255, 215, 70));
        text(g, ACH_NAME[achToast], x + 90, y + 54, font(Font.BOLD, 21), Color.WHITE);
    }

    Rectangle acBadgeBtn() { return new Rectangle(146, 496, 190, 46); }

    // ================================================================ PLAYER ACCOUNTS  (Create / Read / Update / Delete + Login / Logout)
    //
    //  * Every player account is stored on this computer with java.util.prefs (no files or database needed):
    //        <package node> / accounts / <username> : user, name, salt, hash, created, prev, last, logins, id
    //        <package node> / accounts / <username> / game : all of that player's progress (money, story chapters, upgrades ...)
    //  * Passwords are never stored in plain text - only a salted SHA-256 hash.
    //  * Each account has its OWN save data, so two players on one computer do not share progress.


    static final int AC_X = 250, AC_W = 500, AC_Y = 165, AC_STEP = 66, AC_FH = 42;

    String curUser;                  // storage key (lower-case username) of the player who is logged in, null = nobody
    String curName = "";             // display name of the logged-in player
    final List<AcField> acFlds = new ArrayList<>();
    int acFocus;                     // which text box has the cursor
    int acAuth;                      // LOGIN screen:   0 = LOG IN, 1 = REGISTER
    int acProf;                      // PROFILE screen: 0 = view, 1 = edit name, 2 = change password, 3 = delete account
    boolean acShow;                  // show passwords as text
    String acMsg = "";
    boolean acOk;
    double acMsgUntil;
    Point acMouse;
    String[][] acRows = new String[0][];

    // ---------------------------------------------------------------- storage helpers
    static java.util.prefs.Preferences prefsRoot() { return java.util.prefs.Preferences.userNodeForPackage(JeepneyRush.class); }
    static java.util.prefs.Preferences acRoot() { return prefsRoot().node("accounts"); }

    boolean acExists(String key) {
        try { return acRoot().nodeExists(key); } catch (Exception e) { return false; }
    }

    /** Where the current player's progress lives (before anybody logs in this is the old, shared save). */
    java.util.prefs.Preferences gameNode() {
        if (curUser == null) return prefsRoot();
        return acRoot().node(curUser).node("game");
    }

    static String hex(byte[] b) {
        StringBuilder s = new StringBuilder();
        for (byte x : b) s.append(String.format("%02x", x));
        return s.toString();
    }

    static String acSalt() {
        byte[] b = new byte[12];
        new java.security.SecureRandom().nextBytes(b);
        return hex(b);
    }

    static String acHash(String salt, String pw) {
        try {
            return hex(java.security.MessageDigest.getInstance("SHA-256").digest((salt + ":" + pw).getBytes(java.nio.charset.StandardCharsets.UTF_8)));
        } catch (Exception e) { return pw; }
    }

    static String acDate(long t) { return new java.text.SimpleDateFormat("MMM d, yyyy  h:mm a").format(new java.util.Date(t)); }

    static String acCheckUser(String u) {
        if (u.length() < 3) return "Username must be at least 3 characters.";
        for (char c : u.toCharArray()) if (!((c < 128 && Character.isLetterOrDigit(c)) || c == '_')) return "Username: letters, numbers and _ only.";
        return null;
    }

    static String acCheckPass(String p) {
        if (p.length() < 4) return "Password must be at least 4 characters.";
        if (p.indexOf(' ') >= 0) return "Password cannot contain spaces.";
        return null;
    }

    // ---------------------------------------------------------------- CREATE
    /** Registers a new account and logs it in. Returns an error message, or null on success. */
    String acRegister(String user, String name, String pw, String pw2) {
        String e = acCheckUser(user);
        if (e != null) return e;
        e = acCheckPass(pw);
        if (e != null) return e;
        if (!pw.equals(pw2)) return "Passwords do not match.";
        String key = user.toLowerCase();
        if (acExists(key)) return "That username is already taken.";
        if (name.isEmpty()) name = user;
        boolean moved = false;
        try {
            java.util.prefs.Preferences root = acRoot();
            boolean first = root.childrenNames().length == 0;
            int id = root.getInt("nextId", 1);
            root.putInt("nextId", id + 1);
            java.util.prefs.Preferences a = root.node(key);
            String salt = acSalt();
            a.put("user", user);
            a.put("name", name);
            a.put("salt", salt);
            a.put("hash", acHash(salt, pw));
            a.putLong("created", System.currentTimeMillis());
            a.putLong("prev", 0);
            a.putLong("last", 0);
            a.putInt("logins", 0);
            a.putInt("id", id);
            if (first) moved = acClaimLegacy(a.node("game"));   // the very first account inherits the old single-player save
            a.flush();
            root.flush();
        } catch (Exception ex) {
            return "Could not create the account.";
        }
        acEnter(key, name, moved ? "Account created - your old progress was moved here!" : "Account created! Welcome, " + name + "!");
        return null;
    }

    /** Copies the pre-accounts save data (stored directly on the package node) into the first account, once. */
    boolean acClaimLegacy(java.util.prefs.Preferences dest) {
        try {
            java.util.prefs.Preferences root = prefsRoot();
            if (root.getBoolean("legacyClaimed", false)) return false;
            boolean any = false;
            for (String k : root.keys()) {
                if (k.equals("legacyClaimed") || k.equals("lastUser")) continue;
                String v = root.get(k, null);
                if (v != null) { dest.put(k, v); any = true; }
            }
            root.putBoolean("legacyClaimed", true);
            root.flush();
            return any;
        } catch (Exception ex) { return false; }
    }

    // ---------------------------------------------------------------- LOGIN
    String acLogin(String user, String pw) {
        if (user.isEmpty() || pw.isEmpty()) return "Enter your username and password.";
        if (acCheckUser(user) != null) return "Invalid username or password.";
        String key = user.toLowerCase();
        if (!acExists(key)) return "Invalid username or password.";
        try {
            java.util.prefs.Preferences a = acRoot().node(key);
            if (!acHash(a.get("salt", ""), pw).equals(a.get("hash", ""))) return "Invalid username or password.";
            acEnter(key, a.get("name", a.get("user", user)), null);
            return null;
        } catch (Exception ex) { return "Could not read the account."; }
    }

    /** Makes an account the active one: loads ITS progress and goes to the main menu. */
    void acEnter(String key, String name, String note) {
        curUser = key;
        curName = name;
        try {
            java.util.prefs.Preferences a = acRoot().node(key);
            a.putLong("prev", a.getLong("last", 0));
            a.putLong("last", System.currentTimeMillis());
            a.putInt("logins", a.getInt("logins", 0) + 1);
            prefsRoot().put("lastUser", a.get("user", key));
            a.flush();
            prefsRoot().flush();
        } catch (Exception ignored) { }
        loadSave();
        save();
        sunset.player = name;
        sunset.note = note;
        go(() -> { state = State.MAINMENU; sunset.selected = 0; sunset.onShowMenu(); acFlds.clear(); });
    }

    // ---------------------------------------------------------------- LOGOUT
    void acLogout() {
        save();
        curUser = null;
        curName = "";
        sunset.player = null;
        sunset.note = null;
        acOpenLogin("You have been logged out.", true);
    }

    // ---------------------------------------------------------------- READ
    void acRefresh() {
        String user = curUser;
        long created = 0, prev = 0;
        int logins = 0, id = 0;
        try {
            java.util.prefs.Preferences a = acRoot().node(curUser);
            user = a.get("user", curUser);
            created = a.getLong("created", 0);
            prev = a.getLong("prev", 0);
            logins = a.getInt("logins", 0);
            id = a.getInt("id", 0);
        } catch (Exception ignored) { }
        int ch = 0;
        for (boolean b : chapDone) if (b) ch++;
        acRows = new String[][]{
                {"ACCOUNT ID", String.format("#%04d", id)},
                {"USERNAME", user},
                {"DISPLAY NAME", curName},
                {"MEMBER SINCE", created == 0 ? "-" : acDate(created)},
                {"LAST LOGIN", prev == 0 ? "First time here!" : acDate(prev)},
                {"TIMES LOGGED IN", "" + logins},
                {"MONEY", "P" + wallet},
                {"STORY CHAPTERS", ch + " / " + NCHAP},
                {"RUNS  (WON)", lifeRuns + "  (" + lifeWins + ")"}};
    }

    // ---------------------------------------------------------------- UPDATE
    String acRename(String name) {
        name = name.trim();
        if (name.isEmpty()) return "Display name can't be empty.";
        try {
            java.util.prefs.Preferences a = acRoot().node(curUser);
            a.put("name", name);
            a.flush();
        } catch (Exception ex) { return "Could not save the change."; }
        curName = name;
        sunset.player = name;
        return null;
    }

    String acChangePw(String cur, String np, String np2) {
        try {
            java.util.prefs.Preferences a = acRoot().node(curUser);
            if (!acHash(a.get("salt", ""), cur).equals(a.get("hash", ""))) return "Current password is incorrect.";
            String e = acCheckPass(np);
            if (e != null) return e;
            if (!np.equals(np2)) return "New passwords do not match.";
            if (np.equals(cur)) return "New password must be different.";
            String salt = acSalt();
            a.put("salt", salt);
            a.put("hash", acHash(salt, np));
            a.flush();
            return null;
        } catch (Exception ex) { return "Could not save the change."; }
    }

    // ---------------------------------------------------------------- DELETE
    String acDelete(String pw) {
        try {
            java.util.prefs.Preferences a = acRoot().node(curUser);
            if (!acHash(a.get("salt", ""), pw).equals(a.get("hash", ""))) return "Incorrect password.";
            a.removeNode();
            acRoot().flush();
            java.util.prefs.Preferences root = prefsRoot();
            if (curUser.equalsIgnoreCase(root.get("lastUser", ""))) root.remove("lastUser");
            root.flush();
        } catch (Exception ex) { return "Could not delete the account."; }
        curUser = null;
        curName = "";
        sunset.player = null;
        sunset.note = null;
        return null;
    }

    // ---------------------------------------------------------------- screens: open / forms
    void acAfterTitle() {
        if (curUser == null) acOpenLogin("", true); else goState(State.MAINMENU);
    }

    void acOpenLogin(String msg, boolean ok) {
        go(() -> {
            state = State.LOGIN;
            acAuth = 0;
            acLoginForm();
            acMsg = msg;
            acOk = ok;
            acMsgUntil = uiClock + 5;
        });
    }

    void acLoginForm() {
        acFlds.clear();
        acFocus = 0;
        acShow = false;
        acMsg = "";
        acFlds.add(new AcField("USERNAME", 0, 16));
        if (acAuth == 1) acFlds.add(new AcField("DISPLAY NAME  (optional)", 2, 16));
        acFlds.add(new AcField("PASSWORD", 1, 24));
        if (acAuth == 1) acFlds.add(new AcField("CONFIRM PASSWORD", 1, 24));
        if (acAuth == 0) {
            String last = prefsRoot().get("lastUser", "");
            if (!last.isEmpty()) { acFlds.get(0).v.append(last); acFocus = 1; }
        }
    }

    void acOpenProfileScreen() {
        go(() -> { state = State.PROFILE; acOpenProfile(0); });
    }

    void acOpenProfile(int mode) {
        acProf = mode;
        acBadges = false;
        acFlds.clear();
        acFocus = 0;
        acShow = false;
        acMsg = "";
        if (mode == 0) acRefresh();
        else if (mode == 1) { AcField f = new AcField("DISPLAY NAME", 2, 16); f.v.append(curName); acFlds.add(f); }
        else if (mode == 2) {
            acFlds.add(new AcField("CURRENT PASSWORD", 1, 24));
            acFlds.add(new AcField("NEW PASSWORD", 1, 24));
            acFlds.add(new AcField("CONFIRM NEW PASSWORD", 1, 24));
        } else acFlds.add(new AcField("TYPE YOUR PASSWORD TO CONFIRM", 1, 24));
    }

    void acFail(String m) {
        acMsg = m;
        acOk = false;
        acMsgUntil = uiClock + 5;
        sfx(5);
    }

    void acGood(String m) {
        acMsg = m;
        acOk = true;
        acMsgUntil = uiClock + 5;
        sfx(8);
    }

    String acVal(int i) { return acFlds.get(i).v.toString(); }

    void acSubmit() {
        if (acFlds.isEmpty() || transPhase != 0) return;
        String err;
        if (state == State.LOGIN) {
            if (acAuth == 0) err = acLogin(acVal(0).trim(), acVal(1));
            else err = acRegister(acVal(0).trim(), acVal(1).trim(), acVal(2), acVal(3));
            if (err != null) acFail(err);
            else sfx(acAuth == 1 ? 6 : 8);
            return;
        }
        switch (acProf) {
            case 1:
                err = acRename(acVal(0));
                if (err != null) { acFail(err); return; }
                acOpenProfile(0);
                acGood("Display name updated!");
                break;
            case 2:
                err = acChangePw(acVal(0), acVal(1), acVal(2));
                if (err != null) { acFail(err); return; }
                acOpenProfile(0);
                acGood("Password changed!");
                break;
            case 3:
                err = acDelete(acVal(0));
                if (err != null) { acFail(err); return; }
                sfx(7);
                acOpenLogin("Your account was deleted.", true);
                break;
            default: break;
        }
    }

    // ---------------------------------------------------------------- keyboard / mouse
    void acKey(KeyEvent e) {
        int k = e.getKeyCode();
        if (state == State.PROFILE && acBadges) {                         // badge wall: any of these closes it
            if (k == KeyEvent.VK_ESCAPE || k == KeyEvent.VK_B || k == KeyEvent.VK_ENTER) { acBadges = false; sfx(1); }
            return;
        }
        boolean form = state == State.LOGIN || acProf != 0;
        if (k == KeyEvent.VK_ESCAPE) {
            if (state == State.LOGIN) goState(State.TITLE);
            else if (acProf != 0) { acOpenProfile(0); sfx(1); }
            else goState(State.MAINMENU);
            return;
        }
        if (!form) {                                         // profile page: shortcut keys
            switch (k) {
                case KeyEvent.VK_B: sfx(1); acBadges = true; break;
                case KeyEvent.VK_E: sfx(1); acOpenProfile(1); break;
                case KeyEvent.VK_P: sfx(1); acOpenProfile(2); break;
                case KeyEvent.VK_L: acLogout(); break;
                case KeyEvent.VK_D: case KeyEvent.VK_DELETE: sfx(1); acOpenProfile(3); break;
                case KeyEvent.VK_M: toggleMute(); break;
                default: break;
            }
            return;
        }
        if (state == State.LOGIN && (k == KeyEvent.VK_F1 || k == KeyEvent.VK_F2)) {
            int m = k == KeyEvent.VK_F1 ? 0 : 1;
            if (acAuth != m) { acAuth = m; acLoginForm(); sfx(1); }
            return;
        }
        if (acFlds.isEmpty()) return;
        int n = acFlds.size();
        if (e.isControlDown() && k == KeyEvent.VK_V) {       // paste
            try {
                String s = (String) Toolkit.getDefaultToolkit().getSystemClipboard().getData(java.awt.datatransfer.DataFlavor.stringFlavor);
                for (char c : s.toCharArray()) acType(c);
            } catch (Exception ignored) { }
            return;
        }
        if (k == KeyEvent.VK_TAB) { acFocus = (acFocus + (e.isShiftDown() ? n - 1 : 1)) % n; sfx(1); }
        else if (k == KeyEvent.VK_DOWN) { acFocus = (acFocus + 1) % n; sfx(1); }
        else if (k == KeyEvent.VK_UP) { acFocus = (acFocus + n - 1) % n; sfx(1); }
        else if (k == KeyEvent.VK_BACK_SPACE) {
            StringBuilder v = acFlds.get(acFocus).v;
            if (v.length() > 0) v.setLength(v.length() - 1);
        } else if (k == KeyEvent.VK_ENTER) {
            if (acFocus < n - 1) { acFocus++; sfx(1); } else acSubmit();
        }
    }

    void acTyped(char c) {
        if (transPhase != 0) return;
        if (!(state == State.LOGIN || (state == State.PROFILE && acProf != 0))) return;
        acType(c);
    }

    void acType(char c) {
        if (acFlds.isEmpty() || c < 32 || c == 127) return;
        AcField f = acFlds.get(acFocus);
        if (f.v.length() >= f.max) return;
        if (f.kind == 0 && !((c < 128 && Character.isLetterOrDigit(c)) || c == '_')) return;
        if (f.kind == 1 && c == ' ') return;
        f.v.append(c);
    }

    void acClick(Point p) {
        acMouse = p;
        if (state == State.PROFILE && acProf == 0 && acBadges) {
            if (backBtn().contains(p)) { acBadges = false; sfx(1); }
            return;
        }
        if (state == State.PROFILE && acProf == 0) {
            if (backBtn().contains(p)) { goState(State.MAINMENU); return; }
            if (acBadgeBtn().contains(p)) { sfx(1); acBadges = true; return; }
            for (int i = 0; i < 4; i++) {
                if (!acProfBtn(i).contains(p)) continue;
                sfx(1);
                switch (i) {
                    case 0: acOpenProfile(1); break;
                    case 1: acOpenProfile(2); break;
                    case 2: acLogout(); break;
                    default: acOpenProfile(3); break;
                }
                return;
            }
            return;
        }
        boolean login = state == State.LOGIN;
        if (login) {
            for (int i = 0; i < 2; i++) {
                if (!acTab(i).contains(p)) continue;
                if (acAuth != i) { acAuth = i; acLoginForm(); sfx(1); }
                return;
            }
        }
        for (int i = 0; i < acFlds.size(); i++) {
            if (acFlds.get(i).kind == 1 && acEye(i).contains(p)) { acShow = !acShow; sfx(1); return; }
            if (acFieldRect(i).contains(p)) { acFocus = i; sfx(1); return; }
        }
        if (acPrimary().contains(p)) { acSubmit(); return; }
        if (!login && (acCancel().contains(p) || backBtn().contains(p))) { acOpenProfile(0); sfx(1); }
    }

    // ---------------------------------------------------------------- layout
    Rectangle acTab(int i) { return new Rectangle(AC_X + 40 + i * 210, AC_Y + 18, 200, 40); }
    int acFy() { return AC_Y + (state == State.LOGIN ? 92 : acProf == 3 ? 138 : 112); }
    Rectangle acFieldRect(int i) { return new Rectangle(AC_X + 40, acFy() + i * AC_STEP, AC_W - 80, AC_FH); }
    Rectangle acEye(int i) { Rectangle r = acFieldRect(i); return new Rectangle(r.x + r.width - 70, r.y - 24, 70, 20); }
    int acBy() { return acFy() + acFlds.size() * AC_STEP + 4; }
    Rectangle acPrimary() { return new Rectangle(AC_X + 40, acBy(), state == State.LOGIN ? AC_W - 80 : 240, 50); }
    Rectangle acCancel() { return new Rectangle(AC_X + AC_W - 40 - 160, acBy(), 160, 50); }
    int acPanelH() { return acBy() + 50 + 52 - AC_Y; }
    Rectangle acProfBtn(int i) { return new Rectangle(146 + i * 181, 158 + 474 - 74, 165, 46); }

    boolean acHover(Rectangle r) { return acMouse != null && r.contains(acMouse); }

    // ---------------------------------------------------------------- drawing
    void drawLogin(Graphics2D g) {
        sunset.drawBackdrop(g);
        drawAcForm(g);
        musicPill(g);
        hintBar(g, new String[][]{{"TAB", "next box"}, {"ENTER", "continue"}, {"F1", "Log In"}, {"F2", "Register"}, {"ESC", "back"}}, W / 2, 686);
    }

    void drawProfile(Graphics2D g) {
        sunset.drawBackdrop(g);
        if (acBadges && acProf == 0) { drawBadges(g); return; }
        if (acProf != 0) {
            drawAcForm(g);
            smallButton(g, backBtn(), "< CANCEL (ESC)");
            return;
        }
        int x = 110, y = 158, w = 780, h = 474;
        gpanel(g, x, y, w, h, 28, new Color(86, 34, 140, 238), new Color(52, 18, 100, 238), new Color(255, 190, 80));
        ctext(g, "MY ACCOUNT", W / 2, y + 46, font(Font.BOLD, 32), new Color(255, 215, 70));
        // avatar card
        int ax = x + 36, ay = y + 74;
        Shape oc = g.getClip();
        g.clip(new RoundRectangle2D.Double(ax, ay, 190, 190, 22, 22));
        g.setPaint(new GradientPaint(0, ay, new Color(255, 214, 120), 0, ay + 190, new Color(255, 150, 90)));
        g.fillRect(ax, ay, 190, 190);
        drawAvatar(g, ax + 95, ay + 88, 50, drvSel);
        g.setClip(oc);
        g.setColor(new Color(255, 235, 170));
        g.setStroke(new BasicStroke(3));
        g.drawRoundRect(ax, ay, 190, 190, 22, 22);
        g.setStroke(new BasicStroke(1));
        ctext(g, curName, ax + 95, ay + 224, font(Font.BOLD, 20), Color.WHITE);
        ctext(g, "@" + (acRows.length > 1 ? acRows[1][1] : curUser), ax + 95, ay + 246, font(Font.PLAIN, 14), new Color(255, 226, 150));
        // information rows (READ)
        int rx = x + 270, ry = y + 92;
        for (int i = 0; i < acRows.length; i++) {
            int yy = ry + i * 30;
            if (i % 2 == 0) { g.setColor(new Color(255, 255, 255, 18)); g.fillRoundRect(rx - 12, yy - 20, w - 270 - 24, 28, 12, 12); }
            text(g, acRows[i][0], rx, yy, font(Font.BOLD, 13), new Color(255, 215, 110));
            text(g, acRows[i][1], rx + 190, yy, font(Font.BOLD, 17), Color.WHITE);
        }
        gbutton(g, acProfBtn(0), "EDIT NAME", acHover(acProfBtn(0)), new Color(230, 130, 40), 15);
        gbutton(g, acProfBtn(1), "CHANGE PASSWORD", acHover(acProfBtn(1)), new Color(120, 90, 210), 14);
        gbutton(g, acProfBtn(2), "LOG OUT", acHover(acProfBtn(2)), new Color(50, 160, 110), 15);
        gbutton(g, acProfBtn(3), "DELETE ACCOUNT", acHover(acProfBtn(3)), new Color(200, 60, 60), 14);
        gbutton(g, acBadgeBtn(), "BADGES  " + achCount() + "/" + ACH_N, acHover(acBadgeBtn()), new Color(220, 150, 30), 16);
        ctext(g, "B badges    E edit name    P password    L log out    D delete    ESC back", W / 2, y + h - 10, font(Font.PLAIN, 12), new Color(255, 235, 184));
        if (uiClock < acMsgUntil && !acMsg.isEmpty()) ctext(g, acMsg, W / 2, y + h + 28, font(Font.BOLD, 16), acOk ? new Color(170, 255, 190) : new Color(255, 180, 160));
        smallButton(g, backBtn(), "< BACK (ESC)");
    }

    /** The shared form panel: LOGIN / REGISTER tabs, or the edit-name / change-password / delete-account dialogs. */
    void drawAcForm(Graphics2D g) {
        boolean login = state == State.LOGIN;
        int h = acPanelH();
        uiCard(g, AC_X, AC_Y, AC_W, h, 24);
        if (login) {
            for (int i = 0; i < 2; i++) {
                Rectangle r = acTab(i);
                boolean on = i == acAuth;
                gbutton(g, r, i == 0 ? "LOG IN" : "REGISTER", on || acHover(r), on ? new Color(240, 140, 40) : new Color(110, 80, 160), 16);
            }
        } else {
            String[] ttl = {"", "EDIT NAME", "CHANGE PASSWORD", "DELETE ACCOUNT"};
            ctext(g, ttl[acProf], AC_X + AC_W / 2, AC_Y + 46, font(Font.BOLD, 28), acProf == 3 ? UI_RED : UI_NAVY);
            if (acProf == 1) ctext(g, "This is the name shown on the menu and your profile.", AC_X + AC_W / 2, AC_Y + 76, font(Font.PLAIN, 14), new Color(0x4A5A78));
            if (acProf == 2) ctext(g, "Use at least 4 characters, no spaces.", AC_X + AC_W / 2, AC_Y + 76, font(Font.PLAIN, 14), new Color(0x4A5A78));
            if (acProf == 3) {
                ctext(g, "This permanently erases your account and ALL your progress:", AC_X + AC_W / 2, AC_Y + 80, font(Font.BOLD, 14), UI_RED_D);
                ctext(g, "money, story progress, upgrades, jeepneys and your license.", AC_X + AC_W / 2, AC_Y + 100, font(Font.BOLD, 14), UI_RED_D);
            }
        }
        for (int i = 0; i < acFlds.size(); i++) {
            AcField f = acFlds.get(i);
            Rectangle r = acFieldRect(i);
            boolean foc = i == acFocus;
            text(g, f.label, r.x + 4, r.y - 8, uiFont(11), UI_NAVY);
            if (f.kind == 1) {
                Rectangle eye = acEye(i);
                ctext(g, acShow ? "HIDE" : "SHOW", eye.x + eye.width - 18, r.y - 8, uiFont(11), acHover(eye) ? UI_NAVY : UI_RED);
            }
            g.setColor(Color.WHITE);
            g.fillRoundRect(r.x, r.y, r.width, r.height, 14, 14);
            g.setColor(foc ? UI_BLUE : UI_NAVY);
            g.setStroke(new BasicStroke(foc ? 3f : 2f));
            g.drawRoundRect(r.x, r.y, r.width, r.height, 14, 14);
            g.setStroke(new BasicStroke(1));
            String s = f.v.toString();
            if (f.kind == 1 && !acShow) {
                StringBuilder dots = new StringBuilder();
                for (int k = 0; k < s.length(); k++) dots.append('\u2022');
                s = dots.toString();
            }
            Font ft = font(Font.PLAIN, 20);
            g.setFont(ft);
            g.setColor(UI_NAVY);
            g.drawString(s, r.x + 14, r.y + 28);
            if (foc && ((int) (uiClock * 2)) % 2 == 0) {
                int tw = g.getFontMetrics(ft).stringWidth(s);
                g.setColor(UI_RED);
                g.fillRect(r.x + 16 + tw, r.y + 9, 2, 24);
            }
        }
        String pl = login ? (acAuth == 0 ? "LOG IN" : "CREATE ACCOUNT") : acProf == 1 ? "SAVE NAME" : acProf == 2 ? "CHANGE PASSWORD" : "DELETE FOREVER";
        Color pc = !login && acProf == 3 ? new Color(205, 60, 60) : new Color(50, 170, 100);
        gbutton(g, acPrimary(), pl, acHover(acPrimary()), pc, 18);
        if (!login) gbutton(g, acCancel(), "CANCEL", acHover(acCancel()), new Color(130, 90, 120), 16);
        if (uiClock < acMsgUntil && !acMsg.isEmpty()) ctext(g, acMsg, AC_X + AC_W / 2, AC_Y + h - 20, font(Font.BOLD, 15), acOk ? new Color(0x1F7A3A) : UI_RED);
    }

    /** Small "who is playing" badge, top-right of the main menu. */
    void acDrawChip(Graphics2D g) {
        if (curUser == null) return;
        Font f = font(Font.BOLD, 15);
        g.setFont(f);
        int tw = g.getFontMetrics().stringWidth(curName);
        int w = tw + 62, x = W - w - 12, y = 44, h = 36;
        g.setColor(UI_NAVY_D);
        g.fillRoundRect(x + 2, y + 4, w, h, h, h);
        g.setColor(new Color(0x283851));
        g.fillRoundRect(x, y, w, h, h, h);
        g.setColor(UI_CREAM);
        g.setStroke(new BasicStroke(2f));
        g.drawRoundRect(x, y, w, h, h, h);
        g.setStroke(new BasicStroke(1));
        g.setColor(UI_YEL);
        g.fillOval(x + 8, y + 7, 22, 22);
        g.setColor(UI_NAVY);
        g.fillOval(x + 15, y + 11, 8, 8);
        g.fillArc(x + 12, y + 20, 14, 12, 0, 180);
        text(g, curName, x + 40, y + 24, f, UI_CREAM);
    }

    // ================================================================ settings
    volatile double musicVol = 1.0, sfxVol = 1.0;
    boolean colorBlind, shakeOn = true;
    State settingsFrom = State.MAINMENU;
    int setSel;
    static final int NSET = 7;
    static final String[] SET_LABEL = {"MUSIC VOLUME", "SOUND EFFECTS VOLUME", "RADIO BROADCASTS", "COLORBLIND TRAFFIC LIGHTS", "SCREEN SHAKE", "MUTE ALL SOUND", "FULL SCREEN"};
    static final String[] SET_DESC = {"Background music", "Engine, horns, coins, voices and ambience",
            "Traffic news, weather and DJ banter between stops  (R in game)", "Adds shapes to the lamps:  X = stop,  ! = slow,  tick = go",
            "Camera shake on crashes and potholes", "Silences everything  (M in game)", "Fill the whole screen instead of a window  (F11 anywhere)"};

    Rectangle setRow(int i) { return new Rectangle(90, 112 + i * 66, 820, 58); }
    Rectangle setMinus(int i) { return new Rectangle(560, 112 + i * 66 + 7, 50, 44); }
    Rectangle setPlus(int i) { return new Rectangle(850, 112 + i * 66 + 7, 50, 44); }
    Rectangle setToggle(int i) { return new Rectangle(560, 112 + i * 66 + 7, 340, 44); }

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

    void drawSettings(Graphics2D g) {
        menuBg(g);
        ctext(g, "SETTINGS", W / 2, 66, font(Font.BOLD, 38), new Color(255, 215, 70));
        for (int i = 0; i < NSET; i++) {
            Rectangle r = setRow(i);
            boolean sel = i == setSel;
            gpanel(g, r.x, r.y, r.width, r.height, 18, sel ? new Color(70, 78, 140, 240) : new Color(44, 48, 84, 220), new Color(20, 22, 44, 235), sel ? new Color(255, 205, 60) : new Color(255, 255, 255, 70));
            text(g, SET_LABEL[i], r.x + 24, r.y + 28, font(Font.BOLD, 19), Color.WHITE);
            text(g, SET_DESC[i], r.x + 24, r.y + 50, font(Font.PLAIN, 12), new Color(180, 188, 220));
            if (i < 2) {
                double v = i == 0 ? musicVol : sfxVol;
                gbutton(g, setMinus(i), "-", false, new Color(130, 90, 74), 24);
                gbutton(g, setPlus(i), "+", false, new Color(130, 90, 74), 24);
                for (int k = 0; k < 10; k++) {
                    g.setColor(k < Math.round(v * 10) ? new Color(110, 220, 130) : new Color(60, 66, 100));
                    g.fillRoundRect(624 + k * 21, r.y + 14, 17, 22, 5, 5);
                }
                ctext(g, (int) Math.round(v * 100) + "%", 737, r.y + 52, font(Font.BOLD, 11), new Color(200, 206, 235));
            } else {
                boolean on = setOn(i);
                boolean bad = i == 5;                                  // "mute" is on = silent
                gbutton(g, setToggle(i), on ? "ON" : "OFF", sel, on ? (bad ? new Color(200, 80, 70) : new Color(60, 170, 95)) : new Color(90, 96, 130), 18);
            }
        }
        ctext(g, "Up/Down choose   Left/Right change   Enter toggles   ESC back", W / 2, 612, font(Font.PLAIN, 13), new Color(190, 195, 220));
        smallButton(g, backBtn(), "< BACK (ESC)");
    }

    /** small shape on the lit lamp so that colour is not the only signal */
    void lampGlyph(Graphics2D g, double cx, double cy, int lit, double r) {
        if (!colorBlind || r < 3) return;
        g.setColor(new Color(20, 20, 24));
        g.setStroke(new BasicStroke((float) Math.max(1.2, r * 0.28), BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        int c = (int) cx, y = (int) cy, d = (int) (r * 0.55);
        if (lit == 0) {
            g.drawLine(c - d, y - d, c + d, y + d);
            g.drawLine(c - d, y + d, c + d, y - d);
        } else if (lit == 1) {
            g.drawLine(c, y - d, c, y + d / 3);
            g.fillOval(c - 1, y + d / 2, 3, 3);
        } else {
            g.drawLine(c - d, y, c - d / 3, y + d);
            g.drawLine(c - d / 3, y + d, c + d, y - d);
        }
        g.setStroke(new BasicStroke(1));
    }

    // ================================================================ terminal + barker (dispatcher)

    final List<Waiting> tQueue = new ArrayList<>();
    Term curTerm;
    int tAhead, tBoarded;
    double tClock, tBoardT, tArriveT, tAheadT, tLineT, tWait;
    boolean tHang, tFull;
    String tLine = "";
    static final String[] BARKER = {"Bayan, bayan, bayan! Isa pa!", "Dalawa pa! Dalawa pa po!", "Usog lang po sa dulo, may upuan pa!",
            "Palengke, plaza, bayan! Sakay na!", "Tuloy-tuloy po, wag mahiya!"};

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

    Rectangle termGoBtn() { return new Rectangle((W - 680) / 2 + 40, 96 + 462, 300, 54); }

    Rectangle termHangBtn() { return new Rectangle((W - 680) / 2 + 360, 96 + 462, 280, 54); }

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

    Rectangle coinRect(int i) { return paySlotRect(i); }
    Rectangle coinUndoRect() { return payDelRect(); }
    Rectangle coinOkRect() { return payOkRect(); }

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

    // ---------------------------------------------------------------- passenger variety
    // ESTUDYANTE  cheaper fare (-P10), always arrives in a group
    // EMPLEYADO   pays +P10 but is in a hurry: tip for a quick drop-off, -P20 if you pass their stop
    // MAMIMILI    the baseline passenger
    // TURISTA     wants a specific kind of stop; the right one pays a P20 tip
    // TINDERO     goods take 2 seats (+P10 cargo fee)
    final boolean[] hinted = new boolean[8];
    double wrongT;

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

    static String pickOf(Random r, String... a) { return a[r.nextInt(a.length)]; }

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

    // ================================================================ garage: dekorasyon (accessories)
    static final int ACC_CHARM = 0, ACC_LIGHT = 1, ACC_HORN = 2, ACC_SLOGAN = 3, ACC_ORN = 4, NACC = 5;
    static final String[] ACC_CAT = {"SALAMIN", "ILAW SA BUBONG", "BUSINA", "SLOGAN", "KABAYO"};
    static final String[] ACC_SUB = {"dash charm", "roof lights", "horn", "side panel", "hood ornament"};
    static final String[][] ACC_NAME = {
            {"Rosaryo", "Sampaguita", "Hula Girl", "Santo Nino", "Pusong Plush"},
            {"Dilaw", "Pasko", "Neon Asul", "Rosas", "Bahaghari"},
            {"Klasik", "Malambing", "Torotot", "Kuliglig"},
            {"God Bless", "Bayanihan", "Langit", "Sakay Na!", "Nanay"},
            {"Kabayo", "Kalabaw", "Agila", "Bituin"}};
    static final int[][] ACC_COST = {
            {0, 80, 120, 200, 150},
            {0, 150, 200, 200, 350},
            {0, 100, 150, 120},
            {0, 60, 80, 100, 120},
            {0, 120, 180, 250}};
    static final String[] SLOGAN_LONG = {"PARA PO!  *  GOD BLESS", "BAYANIHAN TAYO!  *  PARA PO", "BIYAHENG LANGIT  *  GOD BLESS", "SAKAY NA, KABAYAN!  *  PARA PO", "ANAK NI NANAY  *  ANG TSUPER"};
    static final String[] SLOGAN_PLATE = {"God Bless Po!", "Bayanihan!", "Biyaheng Langit", "Sakay Na!", "Anak ni Nanay"};
    final int[] accSel = new int[NACC];
    long accOwn;
    int accTab;                                  // garage tab: 0 = upgrades + designs, 1 = dekorasyon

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

    // ================================================================ driver licence (lifetime stats)
    static final String[] RANK_NAME = {"Rookie Driver", "Barangay Driver", "Veteran Driver", "King of the Road", "Legend of the Road"};
    static final int[] RANK_PTS = {0, 60, 200, 500, 1000};
    static final String[] STAMP_NAME = {"First Trip", "100 Passengers", "50 Kilometers", "Reliable", "Pothole Dodger", "Clean Record"};
    static final String[] STAMP_DESC = {"Finish 1 run", "Carry 100 riders", "Drive 50 km", "Fulfil 10 requests", "Avoid 25 hazards", "5 runs, no citations"};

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

    // ---------------------------------------------------------------- world (top-down)
    void drawWorld(Graphics2D g) {
        BufferedImage gtex = scn == 0 ? GRASS : scn == 1 ? CONC : DARK;
        g.setPaint(texAt(gtex, 0, (int) (scroll % gtex.getHeight())));
        g.fillRect(60, -20, 1140, H + 40);
        drawStrip(g, 60, 90, true);
        drawStrip(g, 1090, 90, false);
        drawStrip(g, 240, 90, true);
        drawStrip(g, 150, 90, true);
        drawStrip(g, 910, 90, false);
        drawStrip(g, 1000, 90, false);

        Color asphalt = new Color(56, 57, 64);
        int ay = (int) (scroll % 128), sy0 = (int) (scroll % 64);
        for (int y = -8; y < H + 8; y += 8) {
            int o = (int) Math.round(roadShift(y + 4));
            g.setPaint(texAt(SIDE, o, sy0));
            g.fillRect(330 + o, y, 50, 9);
            g.fillRect(860 + o, y, 50, 9);
            g.setColor(new Color(0, 0, 0, 40));
            g.fillRect(366 + o, y, 10, 9);
            g.fillRect(864 + o, y, 6, 9);
            g.setColor(new Color(205, 203, 197));
            g.fillRect(376 + o, y, 2, 9);
            g.setColor(new Color(90, 90, 92));
            g.fillRect(378 + o, y, 2, 9);
            g.fillRect(860 + o, y, 2, 9);
            g.setPaint(texAt(ASPH, o, ay));
            g.fillRect(380 + o, y, 480, 9);
            g.setColor(new Color(0, 0, 0, 38));
            g.fillRect(380 + o, y, 10, 9);
            g.fillRect(850 + o, y, 10, 9);
            g.setColor(new Color(0, 0, 0, 26));
            for (int lx : LANE_X) {
                g.fillRect(lx - 31 + o, y, 11, 9);
                g.fillRect(lx + 20 + o, y, 11, 9);
            }
            g.setColor(new Color(236, 236, 232, 235));
            g.fillRect(388 + o, y, 3, 9);
            g.fillRect(849 + o, y, 3, 9);
            g.setColor(new Color(255, 205, 40, 240));
            g.fillRect(616 + o, y, 3, 9);
            g.fillRect(622 + o, y, 3, 9);
        }
        // paving joints on the sidewalk
        g.setColor(new Color(150, 148, 142));
        int k0 = (int) Math.floor((scroll + JEEP_Y - H - 60) / 50.0), k1 = (int) Math.floor((scroll + JEEP_Y + 60) / 50.0);
        for (int k = k0; k <= k1; k++) {
            double y = JEEP_Y - (50.0 * k - scroll);
            if (y < -4 || y > H + 4) continue;
            int o = (int) roadShift(y);
            g.fillRect(330 + o, (int) y, 50, 2);
            g.fillRect(860 + o, (int) y, 50, 2);
        }
        // lane dashes
        int d0 = (int) Math.floor((scroll + JEEP_Y - H - 90) / 80.0), d1 = (int) Math.floor((scroll + JEEP_Y + 10) / 80.0);
        for (int k = d0; k <= d1; k++) {
            double yb = JEEP_Y - (80.0 * k - scroll);
            for (int sl = 0; sl < 40; sl += 8) {
                double y = yb - sl - 8;
                if (y < -10 || y > H + 10) continue;
                int o = (int) Math.round(roadShift(y + 4));
                for (int lane = 1; lane < 4; lane += 2) {
                    g.setColor(new Color(230, 230, 230));
                    g.fillRect(ROAD_L + LANE_W * lane - 2 + o, (int) y, 4, 9);
                }
            }
        }
        // intersections: cross road, stop line, traffic lights
        for (Inter in : inters) {
            int iy = (int) in.y;
            g.setColor(asphalt);
            g.fillRect(60, iy - 62, 1140, 124);
            g.setColor(new Color(235, 235, 235, 200));
            for (int x = 60; x < 1200; x += 56) g.fillRect(x, iy - 2, 30, 4);
            int ls = light(in);
            double stopY = in.y + 104;
            int o = (int) roadShift(stopY);
            g.setColor(ls == 2 ? new Color(255, 60, 60) : ls == 1 ? new Color(255, 210, 60) : new Color(240, 240, 240));
            g.fillRect(620 + o, (int) stopY - 3, 240, 6);
            g.setColor(new Color(240, 240, 240));
            int o2 = (int) roadShift(in.y - 104);
            g.fillRect(ROAD_L + o2, (int) (in.y - 104) - 3, 240, 6);
            drawSignal(g, CURB_R + (int) roadShift(in.y + 118), (int) in.y + 118, ls);
            drawSignal(g, CURB_L + (int) roadShift(in.y + 118), (int) in.y + 118, ls);
        }
        // pedestrian crossings with their own traffic lights + pedestrian signals
        for (Crosswalk cw : cws) {
            int o = (int) roadShift(cw.y);
            g.setColor(new Color(240, 240, 240, 235));
            for (int sx = ROAD_L + 6; sx < ROAD_R - 14; sx += 32) g.fillRect(sx + o, (int) cw.y - 14, 18, 28);
            int ps = pedSig(cw);
            drawPedSignal(g, CURB_L + o, (int) cw.y - 26, ps);
            drawPedSignal(g, CURB_R + o, (int) cw.y - 26, ps);
            if (cw.in == null) {
                int cl = cwLight(cw);
                double stopY = cw.y + 40;
                int o3 = (int) roadShift(stopY);
                g.setColor(cl == 2 ? new Color(255, 60, 60) : cl == 1 ? new Color(255, 210, 60) : new Color(240, 240, 240));
                g.fillRect(620 + o3, (int) stopY - 3, 240, 6);
                int o4 = (int) roadShift(cw.y - 40);
                g.fillRect(ROAD_L + o4, (int) (cw.y - 40) - 3, 240, 6);
                drawSignal(g, CURB_R + o3, (int) cw.y + 62, cl);
                drawSignal(g, CURB_L + o3, (int) cw.y + 62, cl);
            }
        }

        stripShadows(g, 60, 90, true);
        stripShadows(g, 1090, 90, false);
        stripShadows(g, 240, 90, true);
        stripShadows(g, 150, 90, true);
        stripShadows(g, 910, 90, false);
        stripShadows(g, 1000, 90, false);
        for (Ev e : evs) { if (e.type == EV_FLOOD) drawFlood(g, e); else if (e.type == EV_WORKS) drawWorks(g, e); }
        for (Hazard hz : hazards) drawHazard(g, hz);
        for (Term tm : terms) drawTerminal(g, tm);
        for (Gas gs : gases) drawGas(g, gs);
        for (Shed sh : sheds) drawShed(g, sh);
        for (Crosswalk cw : cws) for (Ped pd : cw.peds) drawPed(g, cw, pd);
        for (Car c : cars) { drawCar(g, c); if (c.funeral) drawFuneralMark(g, c); }
        for (Ev e : evs) if (e.type == EV_AMBU) drawAmbulance(g, e);
        for (XCar x : xcars) {
            Car tmp = new Car();
            tmp.w = 50; tmp.h = 96; tmp.type = 0; tmp.c = x.c;
            AffineTransform at = g.getTransform();
            g.translate(x.x, x.in.y + x.off);
            g.rotate(x.dir > 0 ? Math.PI / 2 : -Math.PI / 2);
            drawCarBody(g, tmp, 0, 0);
            g.setTransform(at);
        }
        if (pol != null && pol.st < 3) drawPolice(g);

        for (Flyer fl : flyers) {
            AffineTransform at = g.getTransform();
            g.translate(fl.x, fl.y);
            g.rotate(fl.rot);
            drawHeadTop(g, 0, 0, 7, fl.skin, 0, null);
            g.setColor(fl.shirt);
            g.fillOval(-9, 2, 18, 9);
            g.setTransform(at);
        }

        if (scn == 2) {
            g.setPaint(new GradientPaint(0, JEEP_Y - 55, new Color(255, 245, 190, 80), 0, JEEP_Y - 260, new Color(255, 245, 190, 0)));
            g.fillPolygon(new int[]{(int) jx - 20, (int) jx + 20, (int) jx + 78, (int) jx - 78}, new int[]{JEEP_Y - 55, JEEP_Y - 55, JEEP_Y - 260, JEEP_Y - 260}, 4);
        }
        boolean blink = invul > 0 && ((int) (invul * 12) % 2 == 0);
        if (!blink) drawJeep(g, jx, JEEP_Y, jeepSel, drvSel, seats);
        if (overheatT > 0) {                                         // steam from the hood
            for (int i = 0; i < 6; i++) {
                double u = (uiClock * 1.4 + i / 6.0) % 1.0;
                int r = (int) (8 + 16 * u);
                g.setColor(new Color(235, 235, 240, (int) (150 * (1 - u))));
                g.fillOval((int) (jx + Math.sin(i * 2.3 + uiClock * 3) * 10) - r / 2, (int) (JEEP_Y - 56 - u * 46) - r / 2, r, r);
            }
        }
        drawExiters(g);
        drawJeepBubbles(g);
        drawFts(g);
    }

    // ---------------------------------------------------------------- minimap: route progress + radar of what is ahead
    // ---------------------------------------------------------------- end-of-day ledger
    void drawLedger(Graphics2D g) {
        int px = W / 2 + 288, py = 120, pw = W - px - 8, ph = 372;
        panelBox(g, px, py, pw, ph);
        Color gold = new Color(255, 225, 100), dim = new Color(200, 206, 230), red = new Color(255, 120, 110), green = new Color(120, 240, 150);
        ctext(g, "RESIBO NG ARAW", px + pw / 2, py + 30, font(Font.BOLD, 16), gold);
        g.setColor(new Color(255, 255, 255, 50));
        g.fillRect(px + 14, py + 40, pw - 28, 1);
        int y = py + 66;
        ledgerRow(g, px, pw, y, "Kita", "P" + ledEarned, Color.WHITE, Color.WHITE);
        y += 26;
        for (int i = 0; i < 4; i++) {
            boolean ok = ledPaid[i] >= ledAmt[i];
            ledgerRow(g, px, pw, y, BILL_NAME[i], ok ? "-P" + ledAmt[i] : "P" + ledPaid[i] + "/" + ledAmt[i], dim, ok ? gold : red);
            y += 24;
        }
        if (ledDebtOld > 0) {
            boolean ok = ledDebtPaid >= ledDebtOld;
            ledgerRow(g, px, pw, y, "Lumang utang", ok ? "-P" + ledDebtOld : "P" + ledDebtPaid + "/" + ledDebtOld, dim, ok ? gold : red);
            y += 24;
        }
        g.setColor(new Color(255, 255, 255, 50));
        g.fillRect(px + 14, y - 8, pw - 28, 1);
        y += 18;
        ledgerRow(g, px, pw, y, "IUUWI", "P" + ledTake, green, green);
        y += 30;
        if (ledDebtNew > 0) {
            ctext(g, "UTANG: P" + ledDebtNew, px + pw / 2, y, font(Font.BOLD, 14), red);
            ctext(g, "Babayaran muna ito bukas", px + pw / 2, y + 18, font(Font.PLAIN, 11), dim);
            y += 40;
        } else {
            ctext(g, "Walang utang. Mabuhay!", px + pw / 2, y, font(Font.BOLD, 13), green);
            y += 24;
        }
        if (ledDisc > 0) {
            ctext(g, "Diskwento na ibinigay:", px + pw / 2, y + 12, font(Font.PLAIN, 11), dim);
            ctext(g, "P" + ledDisc + "  (estudyante, senior, PWD)", px + pw / 2, y + 28, font(Font.BOLD, 11), new Color(120, 225, 255));
        }
    }

    void ledgerRow(Graphics2D g, int px, int pw, int y, String label, String val, Color lc, Color vc) {
        text(g, label, px + 14, y, font(Font.PLAIN, 13), lc);
        g.setFont(font(Font.BOLD, 14));
        text(g, val, px + pw - 14 - pfm(g).stringWidth(val), y, font(Font.BOLD, 14), vc);
    }

    // ---------------------------------------------------------------- the discount ID on the counter (pay scene)
    void drawIdCard(Graphics2D g, int x, int y) {
        Rider r = payRider;
        String title = r.disc == 1 ? "STUDENT ID" : r.disc == 2 ? "SENIOR CITIZEN ID" : "PWD ID";
        Color head = r.disc == 1 ? new Color(60, 120, 215) : r.disc == 2 ? new Color(225, 140, 40) : new Color(40, 160, 150);
        AffineTransform at = g.getTransform();
        g.translate(x, y);
        g.rotate(-0.06);
        g.setColor(new Color(0, 0, 0, 80));
        g.fillRoundRect(4, 6, 176, 96, 12, 12);
        g.setColor(new Color(250, 250, 244));
        g.fillRoundRect(0, 0, 176, 96, 12, 12);
        g.setColor(head);
        g.fillRoundRect(0, 0, 176, 24, 12, 12);
        g.fillRect(0, 12, 176, 12);
        ctext(g, title, 88, 17, font(Font.BOLD, 13), Color.WHITE);
        g.setColor(new Color(215, 222, 232));
        g.fillRoundRect(10, 32, 46, 54, 6, 6);
        g.setColor(r.shirt);
        g.fillOval(15, 64, 36, 22);
        drawHeadTop(g, 33, 54, 13, r.skin, r.style, null);
        text(g, "REGULAR  P" + r.regular, 64, 48, font(Font.BOLD, 12), new Color(60, 60, 70));
        text(g, "DISKWENTO 20%", 64, 66, font(Font.BOLD, 12), head);
        text(g, "-P" + (r.regular - r.fare), 64, 86, font(Font.BOLD, 17), head.darker());
        g.setTransform(at);
    }

    // ---------------------------------------------------------------- road events: drawing (top-down)
    void drawFlood(Graphics2D g, Ev e) {
        for (int yy = (int) (e.y - e.half); yy < e.y + e.half; yy += 8) {
            int o = (int) Math.round(roadShift(yy + 4));
            double edge = Math.min(yy - (e.y - e.half), (e.y + e.half) - yy);
            int inset = (int) Math.max(0, 46 - edge * 0.9);
            g.setColor(new Color(70, 122, 152, 150));
            g.fillRect(ROAD_L - 14 + o + inset, yy, 508 - inset * 2, 9);
            g.setColor(new Color(215, 238, 250, 95));
            int rx = ROAD_L + 10 + o + (int) ((yy * 7 + uiClock * 40) % 430);
            g.fillRect(rx, yy + 3, 26, 2);
            g.fillRect(ROAD_L + 10 + o + (int) ((yy * 13 + uiClock * 25 + 200) % 430), yy + 6, 16, 2);
        }
        int o = (int) roadShift(e.y);
        AffineTransform at = g.getTransform();
        g.translate(620 + o, e.y);
        ctext(g, "BAHA", 0, 10, font(Font.BOLD, 34), new Color(255, 255, 255, 120));
        g.setTransform(at);
    }

    void drawWorks(Graphics2D g, Ev e) {
        int lx = LANE_X[e.lane];
        for (int yy = (int) (e.y - e.half); yy < e.y + e.half; yy += 8) {         // torn-up road
            int o = (int) Math.round(roadShift(yy + 4));
            g.setColor(new Color(118, 88, 58));
            g.fillRect(lx - 54 + o, yy, 108, 9);
        }
        int o0 = (int) roadShift(e.y);
        g.setColor(new Color(84, 62, 42));                                           // trench + dirt piles
        g.fillRoundRect(lx - 36 + o0, (int) e.y - 30, 72, 60, 14, 14);
        g.setColor(new Color(150, 115, 78));
        g.fillOval(lx - 46 + o0, (int) e.y - 78, 40, 24);
        g.fillOval(lx + 8 + o0, (int) e.y + 52, 38, 22);
        boolean blink = (System.currentTimeMillis() / 300) % 2 == 0;
        for (int end = 0; end < 2; end++) {                                          // striped barricades
            double by = end == 0 ? e.y + e.half - 8 : e.y - e.half;
            int o = (int) roadShift(by);
            for (int s = 0; s < 6; s++) {
                g.setColor(s % 2 == 0 ? new Color(236, 236, 236) : new Color(220, 50, 40));
                g.fillRect(lx - 54 + s * 18 + o, (int) by, 18, 14);
            }
            g.setColor(new Color(60, 60, 66));
            g.drawRect(lx - 54 + o, (int) by, 108, 14);
            g.setColor(blink ? new Color(255, 190, 40) : new Color(120, 90, 30));
            g.fillOval(lx - 58 + o, (int) by - 3, 9, 9);
            g.fillOval(lx + 49 + o, (int) by - 3, 9, 9);
        }
        double wy = e.y - 20;                                                        // worker with a hard hat
        int ow = (int) roadShift(wy);
        vfo(g, lx - 6 + ow, wy - 6, 18, 12, new Color(255, 130, 30));
        drawHeadTop(g, lx + 3 + ow, wy, 6, SKINS[1], 0, new Color(250, 210, 40));
        for (int i = 0; i < e.cx.length; i++) {                                      // cones
            if (e.gone[i]) continue;
            double cyw = e.y + e.cy[i];
            int cxw = (int) (lx + e.cx[i] + roadShift(cyw));
            g.setColor(new Color(0, 0, 0, 50));
            g.fillOval(cxw - 8, (int) cyw - 6, 18, 14);
            g.setColor(new Color(245, 120, 30));
            g.fillOval(cxw - 8, (int) cyw - 8, 16, 16);
            g.setColor(Color.WHITE);
            g.fillOval(cxw - 4, (int) cyw - 4, 8, 8);
            g.setColor(new Color(245, 120, 30));
            g.fillOval(cxw - 2, (int) cyw - 2, 4, 4);
        }
    }

    void drawAmbulance(Graphics2D g, Ev e) {
        double ex = e.x + roadShift(e.y);
        boolean fl = (System.currentTimeMillis() / 140) % 2 == 0;
        AffineTransform at = g.getTransform();
        g.translate(ex, e.y);
        g.setColor(fl ? new Color(255, 60, 60, 45) : new Color(60, 100, 255, 45));
        g.fillOval(-62, -76, 124, 152);
        g.setColor(new Color(0, 0, 0, 60));
        g.fillRoundRect(-27, -52, 56, 112, 14, 14);
        for (int sx = -1; sx <= 1; sx += 2) for (int wy : new int[]{-38, 24}) vfr(g, sx < 0 ? -31 : 25, wy, 7, 20, 4, new Color(34, 34, 40));
        vfr(g, -26, -56, 52, 112, 12, Color.WHITE);
        g.setColor(new Color(215, 40, 40));
        g.fillRect(-26, 2, 52, 9);
        vfr(g, -22, -50, 44, 14, 5, new Color(150, 205, 235));
        g.setColor(fl ? new Color(255, 50, 50) : new Color(120, 30, 30));
        g.fillRoundRect(-20, -30, 18, 7, 3, 3);
        g.setColor(fl ? new Color(40, 70, 130) : new Color(70, 130, 255));
        g.fillRoundRect(2, -30, 18, 7, 3, 3);
        g.setColor(new Color(215, 40, 40));                                          // red cross on the roof
        g.fillRect(-3, 20, 6, 24);
        g.fillRect(-12, 29, 24, 6);
        vfr(g, -26, 56, 52, 5, 3, new Color(214, 220, 230));
        g.setTransform(at);
    }

    void drawFuneralMark(Graphics2D g, Car c) {
        double cxs = c.x + roadShift(c.y);
        g.setColor(new Color(255, 255, 255, 230));
        g.fillRoundRect((int) cxs - 3, (int) c.y - 18, 6, 36, 3, 3);                 // white ribbon on the roof
        if (c.h > 100) {                                                             // the hearse carries the flowers
            Color[] fc = {new Color(250, 250, 250), new Color(255, 190, 60), new Color(240, 90, 120)};
            for (int i = 0; i < 6; i++) {
                g.setColor(fc[i % 3]);
                g.fillOval((int) cxs - 14 + (i % 3) * 10, (int) c.y - 16 + (i / 3) * 14, 9, 9);
            }
        }
        if ((System.currentTimeMillis() / 400) % 2 == 0) {                           // hazard blinkers
            g.setColor(new Color(255, 190, 40));
            g.fillOval((int) cxs - c.w / 2 - 1, (int) c.y - c.h / 2 + 2, 6, 6);
            g.fillOval((int) cxs + c.w / 2 - 5, (int) c.y - c.h / 2 + 2, 6, 6);
        }
    }

    // ---------------------------------------------------------------- road events: drawing (first-person view)
    void povEvent(Graphics2D g, Ev e) {
        double zN = JEEP_Y - 40 - (e.y + e.half), zF = JEEP_Y - 40 - (e.y - e.half);
        double z0 = Math.max(zN, 6), z1 = Math.min(zF, 800);
        if (z1 <= z0) return;
        boolean flood = e.type == EV_FLOOD;
        double xa = flood ? ROAD_L - 6 : LANE_X[e.lane] - 54, xb = flood ? ROAD_R + 6 : LANE_X[e.lane] + 54;
        int n = 10;
        for (int i = 0; i < n; i++) {
            double za = z0 + (z1 - z0) * i / n, zb = z0 + (z1 - z0) * (i + 1) / n;
            double ka = pk(za), kb = pk(zb), ya = JEEP_Y - 40 - za, yb = JEEP_Y - 40 - zb;
            double la = pxs(xa + roadShift(ya) - jx, ka), ra = pxs(xb + roadShift(ya) - jx, ka);
            double lb = pxs(xa + roadShift(yb) - jx, kb), rb = pxs(xb + roadShift(yb) - jx, kb);
            g.setColor(flood ? new Color(70, 122, 152, 150) : new Color(118, 88, 58, 235));
            g.fillPolygon(new int[]{(int) la, (int) ra, (int) rb, (int) lb}, new int[]{(int) pgy(ka), (int) pgy(ka), (int) pgy(kb), (int) pgy(kb)}, 4);
            if (flood && (i + (int) (uiClock * 3)) % 3 == 0) {
                g.setColor(new Color(220, 240, 250, 80));
                g.fillRect((int) (la + (ra - la) * 0.25), (int) pgy(ka) - 1, (int) ((ra - la) * 0.3), 2);
            }
        }
        if (flood) return;
        int lx = LANE_X[e.lane];
        if (zN >= 4) {                                                               // near barricade
            double k = pk(zN), y0 = pgy(k);
            double xl = pxs(lx - 54 + roadShift(e.y + e.half) - jx, k), xr = pxs(lx + 54 + roadShift(e.y + e.half) - jx, k);
            double seg = (xr - xl) / 6;
            for (int s = 0; s < 6; s++) {
                g.setColor(s % 2 == 0 ? new Color(236, 236, 236) : new Color(220, 50, 40));
                g.fillRect((int) (xl + seg * s), (int) (y0 - 30 * k), (int) Math.ceil(seg), (int) Math.max(2, 22 * k));
            }
            g.setColor(new Color(60, 60, 66));
            g.fillRect((int) xl, (int) (y0 - 30 * k), 2, (int) Math.max(2, 30 * k));
            g.fillRect((int) xr - 2, (int) (y0 - 30 * k), 2, (int) Math.max(2, 30 * k));
        }
        for (int i = 0; i < e.cx.length; i++) {                                      // cones
            if (e.gone[i]) continue;
            double cyw = e.y + e.cy[i], z = JEEP_Y - 40 - cyw;
            if (z < 4 || z > 800) continue;
            double k = pk(z), sx = pxs(lx + e.cx[i] + roadShift(cyw) - jx, k), gy = pgy(k);
            g.setColor(new Color(245, 120, 30));
            g.fillPolygon(new int[]{(int) (sx - 9 * k), (int) (sx + 9 * k), (int) sx}, new int[]{(int) gy, (int) gy, (int) (gy - 30 * k)}, 3);
            g.setColor(Color.WHITE);
            g.fillRect((int) (sx - 5 * k), (int) (gy - 15 * k), (int) Math.max(2, 10 * k), (int) Math.max(1, 5 * k));
        }
        double wz = JEEP_Y - 40 - (e.y - 20);                                        // worker
        if (wz >= 4 && wz <= 800) {
            double k = pk(wz);
            drawFigure(g, pxs(lx + 30 + roadShift(e.y - 20) - jx, k), pgy(k), 0.21 * k, SKINS[1], new Color(255, 130, 30), 0, 0, false, false);
        }
    }

    void povAmbulance(Graphics2D g, Ev e, double z) {
        double k = pk(z), s = POV_LAT * k;
        double sx = pxs(e.x + roadShift(e.y) - jx, k);
        int w = (int) (92 * s), h = (int) (58 * s);
        if (w < 3) return;
        int bx = (int) (sx - w / 2.0), by = (int) pgy(k) - h;
        boolean fl = (System.currentTimeMillis() / 140) % 2 == 0;
        g.setColor(new Color(0, 0, 0, 70));
        g.fillOval(bx, (int) pgy(k) - Math.max(2, (int) (4 * s)), w, Math.max(3, (int) (9 * s)));
        g.setColor(Color.WHITE);
        g.fillRoundRect(bx, by + h / 6, w, h * 5 / 6 - Math.max(1, (int) (4 * s)), 8, 8);
        g.setColor(new Color(215, 40, 40));
        g.fillRect(bx, by + h / 2, w, Math.max(2, h / 8));
        g.setColor(new Color(150, 195, 225));
        g.fillRect(bx + w / 6, by + h / 4, w * 2 / 3, h / 5);
        g.setColor(fl ? new Color(255, 50, 50) : new Color(70, 130, 255));
        g.fillRect(bx + w / 6, by, w / 3, Math.max(2, h / 6));
        g.setColor(fl ? new Color(70, 130, 255) : new Color(255, 50, 50));
        g.fillRect(bx + w / 2, by, w / 3, Math.max(2, h / 6));
        g.setColor(new Color(20, 20, 22));
        g.fillOval(bx + w / 8, by + h - h / 4, h / 3, h / 3);
        g.fillOval(bx + w - w / 8 - h / 3, by + h - h / 4, h / 3, h / 3);
    }

    // ---------------------------------------------------------------- terminal: drawing
    void drawTerminal(Graphics2D g, Term tm) {
        int o = (int) roadShift(tm.y), y = (int) tm.y, x = 862 + o;
        double dx = Math.abs(CURB_R + roadShift(tm.y) - jx), dy = Math.abs(tm.y - JEEP_Y);
        boolean near = dx < 140 && dy < 110;
        g.setColor(new Color(112, 114, 124));                                        // yard with painted bays
        g.fillRect(x, y - 104, 118, 208);
        g.setColor(new Color(240, 240, 235));
        for (int i = 0; i < 3; i++) g.fillRect(x + 1 + i * 58, y - 104, 3, 208);
        for (int i = 0; i < 4; i++) {                                                // jeepneys waiting their turn
            AffineTransform at = g.getTransform();
            g.translate(x + 30 + (i % 2) * 58, y - 50 + (i / 2) * 100);
            g.scale(0.8, 0.8);
            drawJeep(g, 0, 0, tm.pj[i], i % 3, null);
            g.setTransform(at);
        }
        g.setColor(new Color(236, 222, 176));                                        // office + waiting hall
        g.fillRect(x + 122, y - 96, 58, 192);
        g.setColor(new Color(200, 60, 50));
        g.fillRect(x + 122, y - 96, 58, 12);
        g.setColor(new Color(60, 60, 70));
        g.drawRect(x + 122, y - 96, 58, 192);
        AffineTransform at0 = g.getTransform();
        g.translate(x + 151, y);
        g.rotate(-Math.PI / 2);
        jtext(g, "TERMINAL", 0, 6, 18, new Color(40, 40, 52));
        g.setTransform(at0);
        int bx = x + 8, by = y + 6;                                                  // the barker and his megaphone
        vfo(g, bx - 9, by - 6, 18, 12, new Color(245, 140, 30));
        drawHeadTop(g, bx, by - 1, 6, SKINS[1], 2, new Color(30, 80, 170));
        g.setColor(new Color(235, 235, 235));
        g.fillPolygon(new int[]{bx - 7, bx - 26, bx - 26}, new int[]{by - 2, by - 9, by + 5}, 3);
        g.setColor(new Color(215, 40, 40));
        g.fillRect(bx - 28, by - 9, 3, 14);
        String shout = ((int) (uiClock * 1.4)) % 2 == 0 ? "BAYAN! BAYAN!" : "ISA PA!";
        g.setFont(font(Font.BOLD, 11));
        int sw = pfm(g).stringWidth(shout) + 10;
        g.setColor(Color.WHITE);
        g.fillRoundRect(bx - 20 - sw / 2, by - 34, sw, 17, 9, 9);
        g.setColor(new Color(40, 40, 50));
        ds(g, shout, bx - 15 - sw / 2, by - 21);
        if (near) {
            boolean ok = speed <= 2.5 && !tm.used;
            float pulse = (float) (0.5 + 0.5 * Math.sin(System.currentTimeMillis() / 120.0));
            Color c = ok ? new Color(80, 255, 140) : new Color(255, 150, 60);
            g.setColor(new Color(c.getRed(), c.getGreen(), c.getBlue(), (int) (110 + 120 * pulse)));
            g.setStroke(new BasicStroke(3));
            g.drawRoundRect(x - 4, y - 108, 190, 216, 14, 14);
            g.setStroke(new BasicStroke(1));
        }
        String label = near ? (speed > 2.5 ? "Bagalan!" : tm.used ? "Kaaalis lang ng barker" : "SPACE: Terminal!") : "TERMINAL";
        g.setFont(font(Font.BOLD, 11));
        int lw = pfm(g).stringWidth(label) + 12;
        g.setColor(Color.WHITE);
        g.fillRoundRect(x + 91 - lw / 2, y - 130, lw, 18, 10, 10);
        g.setColor(new Color(40, 40, 50));
        g.drawRoundRect(x + 91 - lw / 2, y - 130, lw, 18, 10, 10);
        ds(g, label, x + 91 - lw / 2 + 6, y - 117);
    }

    void povTerminal(Graphics2D g, Term tm, double z) {
        double k = pk(z), s = POV_LAT * k;
        double sx = pxs(CURB_R + 70 + roadShift(tm.y) - jx, k);
        int w = (int) (200 * s), h = (int) (120 * s);
        if (w < 4) return;
        int x = (int) (sx - w / 2.0), y = (int) pgy(k);
        g.setColor(new Color(112, 114, 124, 220));
        g.fillRect(x, y - Math.max(2, (int) (5 * s)), w, Math.max(2, (int) (5 * s)));
        for (int i = 0; i < 2; i++) {                                                // parked jeepneys
            Color jc = JEEP_COL[tm.pj[i]];
            int jw = (int) (52 * s), jh = (int) (46 * s), jxp = x + (int) (14 * s) + i * (int) (62 * s);
            g.setColor(jc);
            g.fillRoundRect(jxp, y - jh - (int) (6 * s), jw, jh, 6, 6);
            g.setColor(new Color(150, 200, 230));
            g.fillRect(jxp + jw / 8, y - jh - (int) (2 * s), jw * 3 / 4, Math.max(2, jh / 4));
            g.setColor(new Color(25, 25, 28));
            g.fillOval(jxp + jw / 8, y - (int) (14 * s), Math.max(2, jh / 3), Math.max(2, jh / 3));
            g.fillOval(jxp + jw - jw / 8 - jh / 3, y - (int) (14 * s), Math.max(2, jh / 3), Math.max(2, jh / 3));
        }
        g.setColor(new Color(236, 222, 176));                                        // office
        g.fillRect(x + w * 11 / 20, y - h * 3 / 4, w * 9 / 20, h * 3 / 4);
        g.setColor(new Color(200, 60, 50));
        g.fillRect(x + w * 11 / 20 - (int) (4 * s), y - h * 3 / 4 - Math.max(3, (int) (14 * s)), w * 9 / 20 + (int) (8 * s), Math.max(3, (int) (14 * s)));
        if (w > 60) ctext(g, "TERMINAL", x + w * 4 / 5, y - h * 3 / 4 - (int) (3 * s), font(Font.BOLD, Math.max(8, (int) (13 * s))), Color.WHITE);
        drawFigure(g, x + (int) (6 * s), y - 2, 0.21 * k, SKINS[1], new Color(245, 140, 30), 0, 0, true, true);   // barker
    }

    // ---------------------------------------------------------------- seat cells (HUD + terminal)
    // ---------------------------------------------------------------- terminal scene panel
    void drawTerminalPanel(Graphics2D g) {
        int pw = 680, ph = 540, px = (W - pw) / 2, py = 96, cx = px + pw / 2;
        g.setColor(new Color(0, 0, 0, 170));
        g.fillRect(0, 0, W, H);
        g.setColor(new Color(30, 32, 50, 245));
        g.fillRoundRect(px, py, pw, ph, 30, 30);
        g.setColor(new Color(255, 200, 50));
        g.setStroke(new BasicStroke(4));
        g.drawRoundRect(px, py, pw, ph, 30, 30);
        g.setStroke(new BasicStroke(1));
        ctext(g, "TERMINAL NG BAYAN", cx, py + 44, font(Font.BOLD, 30), new Color(255, 215, 70));
        ctext(g, "Si Mang Dado ang barker  |  habang naghihintay, tumatakbo ang oras!", cx, py + 70, font(Font.PLAIN, 14), new Color(200, 205, 230));
        int gy = py + 262;
        g.setColor(new Color(58, 62, 90));
        g.fillRoundRect(px + 20, py + 86, pw - 40, 200, 20, 20);
        g.setColor(new Color(200, 60, 50));
        g.fillRect(px + 20, py + 86, pw - 40, 22);
        ctext(g, "TERMINAL  |  BAYAN  |  PALENGKE  |  PLAZA", cx, py + 102, font(Font.BOLD, 13), Color.WHITE);
        g.setColor(new Color(112, 114, 126));
        g.fillRect(px + 20, gy + 14, pw - 40, 12);
        // barker + megaphone + shouting bubble
        drawFigure(g, px + 96, gy + 22, 0.30, SKINS[1], new Color(245, 140, 30), 0, 0, tLineT > 0, true);
        g.setColor(new Color(235, 235, 235));
        g.fillPolygon(new int[]{px + 106, px + 140, px + 140}, new int[]{gy - 46, gy - 58, gy - 34}, 3);
        g.setColor(new Color(215, 40, 40));
        g.fillRect(px + 140, gy - 58, 5, 24);
        g.setFont(font(Font.BOLD, 15));
        int bw = Math.min(pw - 220, pfm(g).stringWidth(tLine) + 28);
        int bxx = px + 168, byy = py + 120;
        g.setColor(Color.WHITE);
        g.fillRoundRect(bxx, byy, bw, 36, 16, 16);
        g.fillPolygon(new int[]{bxx + 6, bxx - 16, bxx + 22}, new int[]{byy + 28, byy + 52, byy + 32}, 3);
        g.setColor(new Color(40, 40, 50));
        ds(g, tLine, bxx + 14, byy + 24);
        // people waiting in the queue
        for (int i = 0; i < tQueue.size(); i++) {
            Waiting w = tQueue.get(i);
            drawFigure(g, px + 250 + i * 58, gy + 22, 0.27, w.skin, w.shirt, w.style, 0, false, false);
        }
        if (tAhead > 0) {                                                            // jeepneys loading ahead of us
            text(g, "PILA: " + tAhead + " jeep pa ang nauuna", px + 36, py + 150, font(Font.BOLD, 13), new Color(255, 225, 100));
        } else {
            text(g, tFull ? "FULL na!" : "KAYO NA!", px + 36, py + 150, font(Font.BOLD, 15), tFull ? new Color(255, 120, 100) : new Color(120, 240, 150));
        }
        // seat strip
        int sy = py + 322;
        text(g, "UPUAN", px + 28, sy - 8, font(Font.BOLD, 12), new Color(255, 226, 180));
        text(g, "TAYO", px + 28 + 8 * 50 + 24, sy - 8, font(Font.BOLD, 12), new Color(255, 225, 100));
        text(g, "SABIT (+P5)", px + 28 + 10 * 50 + 24, sy - 8, font(Font.BOLD, 12), new Color(255, 150, 120));
        for (int i = 0; i < NSLOT; i++) {
            int cxn = px + 28 + i * 50 + (i >= NSEAT ? 24 : 0);
            boolean locked = i >= NSEAT && !tHang;
            g.setColor(locked ? new Color(60, 44, 50, 230) : new Color(46, 50, 72, 230));
            g.fillRoundRect(cxn, sy, 46, 52, 10, 10);
            Rider r = seats[i];
            if (r == null) continue;
            if (r.cargo) {
                g.setColor(new Color(150, 106, 64));
                g.fillRoundRect(cxn + 6, sy + 12, 34, 26, 6, 6);
                continue;
            }
            g.setColor(r.shirt);
            g.fillOval(cxn + 8, sy + 28, 30, 18);
            drawHeadTop(g, cxn + 23, sy + 24, 10, r.skin, r.style, null);
            text(g, "P" + r.fare + (r.disc != 0 ? "%" : ""), cxn + 12, sy + 12, font(Font.BOLD, 11), r.disc != 0 ? new Color(120, 225, 255) : Color.WHITE);
        }
        String status = tAhead > 0 ? "Naghihintay ng turn sa pila..." : tFull ? "FULL na ang jeep - pindutin ang ALIS NA" : "Nagsasakay ang barker...";
        ctext(g, status, cx, py + 402, font(Font.BOLD, 17), new Color(255, 225, 100));
        boolean low = timeLeft < 15;
        ctext(g, "Sakay: " + tBoarded + "     Naghihintay: " + tQueue.size() + "     Oras: " + (int) Math.ceil(timeLeft) + "s     Hinintay: " + (int) tWait + "s",
                cx, py + 428, font(Font.BOLD, 15), low ? new Color(255, 120, 110) : Color.WHITE);
        ctext(g, "Bayad kay barker P10  |  FULL (8 upuan) bonus +P30  |  Sabit: delikado, baka may pulis o mahulog!", cx, py + 450, font(Font.PLAIN, 12), new Color(200, 205, 230));
        gbutton(g, termGoBtn(), "ALIS NA  (ENTER)", true, new Color(60, 195, 100), 18);
        gbutton(g, termHangBtn(), "SABIT: " + (tHang ? "ON" : "OFF") + "  (SPACE)", tHang, tHang ? new Color(230, 110, 70) : new Color(90, 100, 150), 18);
    }

    void drawFts(Graphics2D g) {
        for (FT t : fts) {
            float a = (float) Math.min(1, t.life / 0.5);
            g.setFont(font(Font.BOLD, 16));
            PxFM m = pfm(g);
            int tx = (int) t.x - m.stringWidth(t.s) / 2;
            g.setColor(new Color(0, 0, 0, (int) (160 * a)));
            ds(g, t.s, tx + 2, (int) t.y + 2);
            g.setColor(new Color(t.c.getRed(), t.c.getGreen(), t.c.getBlue(), (int) (255 * a)));
            ds(g, t.s, tx, (int) t.y);
        }
    }

    void drawMsg(Graphics2D g, int y0) {
        if (msgT > 0 && state == State.PLAY) {
            g.setFont(font(Font.BOLD, 18));
            if (pxWidth(msg, 18) + 30 > W - HUD_W - 20) g.setFont(font(Font.BOLD, 13));
            PxFM m = pfm(g);
            int mw = Math.min(W - HUD_W - 20, m.stringWidth(msg) + 30);
            int mx = HUD_W + (W - HUD_W) / 2 - mw / 2;
            g.setColor(new Color(0, 0, 0, 170));
            g.fillRoundRect(mx, y0, mw, 34, 16, 16);
            g.setColor(Color.WHITE);
            ds(g, msg, mx + 15, y0 + 24);
        }
    }

    void drawAlerts(Graphics2D g, int y0) {
        int cx = HUD_W + (W - HUD_W) / 2;
        boolean fl = (System.currentTimeMillis() / 250) % 2 == 0;
        int y = y0;
        if (pol != null && pol.st < 2) {
            String t = pol.st == 0 ? "PULIS HABOL!  " + pol.reason
                    : "HUMINTO! Bagalan hanggang tumigil  (" + (int) Math.max(0, 11 - pol.t) + ")";
            banner(g, t, cx, y, fl ? new Color(215, 40, 40, 235) : new Color(40, 80, 215, 235));
            y += 40;
        }
        if (fuel <= 0) {
            banner(g, "WALANG GAS!  Hintayin ang towing (" + (int) Math.max(0, 7 - stallT) + ")", cx, y, new Color(200, 40, 40, 235));
            y += 40;
        } else if (fuel < fuelCap * 0.25 && fl) {
            banner(g, "LOW FUEL!  Hanap ng gasolinahan", cx, y, new Color(235, 140, 30, 235));
            y += 40;
        }
        for (Crosswalk cw : cws) {
            double bot = cw.y + 16, frontY = JEEP_Y - 55;
            if (bot < frontY && bot > frontY - 260) {
                boolean pedsOn = false;
                for (Ped p : cw.peds) if (p.x > ROAD_L - 10 && p.x < ROAD_R + 10) pedsOn = true;
                if (pedsOn) { banner(g, "MAY TUMATAWID!  Huminto nang ganap!", cx, y, new Color(215, 90, 40, 235)); y += 40; break; }
                if (cw.in == null && cwLight(cw) == 2) { banner(g, "PULA ang ilaw sa pedestrian lane - HUMINTO!", cx, y, new Color(200, 40, 40, 235)); y += 40; break; }
            }
        }
        Ev amb = ambulance();
        if (amb != null && amb.y > JEEP_Y - 40) { banner(g, "AMBULANSYA SA LIKOD!  Lumipat ng lane - magbigay-daan!", cx, y, fl ? new Color(215, 40, 40, 235) : new Color(40, 80, 215, 235)); y += 40; }
        for (Ev e : evs) {
            if (e.type == EV_FLOOD && e.y > JEEP_Y - 760 && e.y < JEEP_Y + e.half + 20) { banner(g, "BAHA!  Bagalan (6 pababa) para hindi mamatay ang makina", cx, y, new Color(40, 110, 170, 235)); y += 40; }
            if (e.type == EV_WORKS && e.y > JEEP_Y - 860 && e.y < JEEP_Y + 60 && e.lane == jeepLane()) { banner(g, "ROADWORKS sa lane mo!  Lumipat ng lane", cx, y, new Color(225, 120, 30, 235)); y += 40; }
        }
        if (funeralNear()) { banner(g, "LIBING sa daan  -  huwag bumusina, dahan-dahan lang", cx, y, new Color(70, 70, 82, 235)); y += 40; }
        if (ccT > 0.4) { banner(g, "MALING LANE!  Bumalik sa kanan", cx, y, new Color(200, 40, 40, 235)); y += 40; }
        if (overT > 0.8) banner(g, "SPEED LIMIT " + (int) SPEED_LIMIT + "!  Bagalan!", cx, y, new Color(220, 170, 20, 235));
    }

    void banner(Graphics2D g, String t, int cx, int y, Color bg) {
        g.setFont(font(Font.BOLD, 17));
        int w = pfm(g).stringWidth(t) + 30;
        g.setColor(bg);
        g.fillRoundRect(cx - w / 2, y, w, 32, 16, 16);
        g.setColor(Color.WHITE);
        ds(g, t, cx - w / 2 + 15, y + 22);
    }

    void drawPedSignal(Graphics2D g, int x, int y, int st) {
        g.setColor(new Color(25, 25, 30));
        g.fillRoundRect(x - 11, y - 15, 22, 30, 8, 8);
        boolean flashOn = (System.currentTimeMillis() / 250) % 2 == 0;
        if (st == 2) {
            g.setColor(new Color(80, 240, 120));
            g.fillOval(x - 3, y - 12, 7, 7);
            g.setStroke(new BasicStroke(2));
            g.drawLine(x, y - 4, x, y + 3);
            g.drawLine(x, y - 2, x - 5, y + 2);
            g.drawLine(x, y - 2, x + 5, y);
            g.drawLine(x, y + 3, x - 4, y + 11);
            g.drawLine(x, y + 3, x + 4, y + 11);
            g.setStroke(new BasicStroke(1));
        } else if (st == 0 || flashOn) {
            g.setColor(new Color(255, 70, 60));
            g.fillRoundRect(x - 6, y - 8, 12, 16, 5, 5);
            g.setColor(new Color(25, 25, 30));
            g.fillRect(x - 3, y - 4, 6, 8);
        }
    }

    void drawSignal(Graphics2D g, int x, int y, int st) {
        g.setColor(new Color(25, 25, 30));
        g.fillRoundRect(x - 11, y - 30, 22, 60, 10, 10);
        int lit = st == 2 ? 0 : st == 1 ? 1 : 2;
        Color[] on = {new Color(255, 50, 50), new Color(255, 215, 60), new Color(70, 235, 110)};
        Color[] off = {new Color(70, 25, 25), new Color(70, 62, 25), new Color(25, 70, 35)};
        for (int i = 0; i < 3; i++) {
            g.setColor(i == lit ? on[i] : off[i]);
            g.fillOval(x - 7, y - 26 + i * 19, 14, 14);
        }
        lampGlyph(g, x, y - 19 + lit * 19, lit, 7);
        g.setColor(new Color(on[lit].getRed(), on[lit].getGreen(), on[lit].getBlue(), 60));
        g.fillOval(x - 22, y - 38 + lit * 19, 44, 44);
    }

    void drawGas(Graphics2D g, Gas gs) {
        int o = (int) roadShift(gs.y);
        int y = (int) gs.y;
        int x = (gs.left ? 292 : 862) + o;
        double dx = Math.abs((gs.left ? CURB_L : CURB_R) + roadShift(gs.y) - jx), dy = Math.abs(gs.y - JEEP_Y);
        boolean near = dx < 140 && dy < 90;
        // little shop behind
        g.setColor(new Color(235, 235, 225));
        g.fillRect(gs.left ? x - 46 : x + 84, y - 36, 46, 72);
        g.setColor(gs.kind == 0 ? new Color(200, 50, 50) : stopCol(gs.kind, 0));
        g.fillRect(gs.left ? x - 46 : x + 84, y - 36, 46, 10);
        // concrete + pumps
        g.setColor(new Color(150, 150, 155));
        g.fillRect(x, y - 66, 84, 132);
        int px = gs.left ? x + 56 : x + 16;
        for (int i = 0; i < (gs.kind == 0 ? 2 : 0); i++) {
            int py = y - 38 + i * 50;
            g.setColor(Color.WHITE);
            g.fillRoundRect(px, py, 14, 24, 4, 4);
            g.setColor(new Color(215, 40, 40));
            g.fillRect(px, py, 14, 8);
            g.setColor(new Color(120, 230, 150));
            g.fillRect(px + 3, py + 11, 8, 5);
        }
        if (gs.kind == 1) {                                            // a stack of tyres
            for (int i = 0; i < 3; i++) {
                g.setColor(new Color(30, 30, 34));
                g.fillOval(px - 4, y - 44 + i * 30, 28, 28);
                g.setColor(new Color(150, 150, 160));
                g.fillOval(px + 4, y - 36 + i * 30, 12, 12);
            }
        } else if (gs.kind == 2) {                                     // a carinderia table with steaming pots
            g.setColor(new Color(150, 100, 60));
            g.fillRoundRect(px - 8, y - 40, 34, 80, 6, 6);
            g.setColor(new Color(205, 205, 210));
            g.fillOval(px - 2, y - 28, 22, 22);
            g.fillOval(px - 2, y + 4, 22, 22);
            g.setColor(new Color(255, 255, 255, 140));
            g.drawArc(px + 2, y - 44, 6, 10, 0, 180);
            g.drawArc(px + 10, y - 44, 6, 10, 0, 180);
        }
        // canopy
        Color cano = gs.kind == 0 ? new Color(250, 200, 40, 150) : new Color(stopCol(gs.kind, 0).getRed(), stopCol(gs.kind, 0).getGreen(), stopCol(gs.kind, 0).getBlue(), 150);
        g.setColor(cano);
        g.fillRoundRect(x, y - 66, 84, 132, 10, 10);
        g.setColor(gs.kind == 0 ? new Color(215, 40, 40, 170) : new Color(stopCol(gs.kind, 1).getRed(), stopCol(gs.kind, 1).getGreen(), stopCol(gs.kind, 1).getBlue(), 170));
        for (int yy = y - 66; yy < y + 66; yy += 22) g.fillRect(x, yy, 84, 8);
        g.setColor(new Color(25, 25, 30));
        g.setStroke(new BasicStroke(2));
        g.drawRoundRect(x, y - 66, 84, 132, 10, 10);
        g.setStroke(new BasicStroke(1));
        AffineTransform at = g.getTransform();
        g.translate(x + 42, y);
        g.rotate(-Math.PI / 2);
        jtext(g, gs.kind == 0 ? "GASOLINAHAN" : gs.kind == 1 ? "VULCANIZING" : "KARINDERYA", 0, 5, 14, new Color(30, 30, 40));
        g.setTransform(at);
        if (near) {
            boolean ok = speed <= 2.5;
            float pulse = (float) (0.5 + 0.5 * Math.sin(System.currentTimeMillis() / 120.0));
            Color c = ok ? new Color(80, 255, 140) : new Color(255, 150, 60);
            g.setColor(new Color(c.getRed(), c.getGreen(), c.getBlue(), (int) (110 + 120 * pulse)));
            g.setStroke(new BasicStroke(3));
            g.drawRoundRect(x - 4, y - 70, 92, 140, 14, 14);
            g.setStroke(new BasicStroke(1));
        }
        String label = gs.kind != 0 ? (near ? (speed > 2.5 ? "Bagalan!" : "SPACE: " + (gs.kind == 1 ? "Ipaayos" : "Kumain")) : (gs.kind == 1 ? "VULCANIZING" : "KARINDERYA"))
                : near ? (speed > 2.5 ? "Bagalan!" : fuel >= fuelCap - 0.5 ? "Puno pa" : "SPACE: Magpagas!") : "GAS P" + gasPrice() + "/L";
        g.setFont(font(Font.BOLD, 11));
        int bw = pfm(g).stringWidth(label) + 12;
        int bx = x + 42 - bw / 2;
        g.setColor(Color.WHITE);
        g.fillRoundRect(bx, y - 92, bw, 18, 10, 10);
        g.setColor(new Color(40, 40, 50));
        g.drawRoundRect(bx, y - 92, bw, 18, 10, 10);
        ds(g, label, bx + 6, y - 79);
    }

    void drawPed(Graphics2D g, Crosswalk cw, Ped p) {
        int px = (int) (p.x + roadShift(cw.y)), py = (int) (cw.y + p.off);
        g.setColor(new Color(0, 0, 0, 60));
        g.fillOval(px - 9, py + 1, 18, 9);
        g.setColor(p.shirt);
        g.fillOval(px - 6, py - 9, 12, 17);
        drawHeadTop(g, px + p.dir * 2, py - 1, 5, p.skin, p.style, null);
    }

    void drawPolice(Graphics2D g) {
        Car tmp = new Car();
        tmp.w = 52; tmp.h = 100; tmp.type = 0; tmp.c = new Color(245, 245, 250);
        int x = (int) pol.x, y = (int) pol.y;
        boolean fl = (System.currentTimeMillis() / 150) % 2 == 0;
        g.setColor(fl ? new Color(255, 40, 40, 50) : new Color(60, 120, 255, 50));
        g.fillOval(x - 60, y - 60, 120, 120);
        drawCarBody(g, tmp, x, y);
        g.setColor(new Color(30, 60, 170));
        g.fillRect(x - 24, y + 14, 48, 8);
        g.setColor(fl ? new Color(255, 40, 40) : new Color(70, 70, 100));
        g.fillRoundRect(x - 15, y - 6, 13, 9, 4, 4);
        g.setColor(fl ? new Color(70, 70, 100) : new Color(70, 130, 255));
        g.fillRoundRect(x + 2, y - 6, 13, 9, 4, 4);
    }

    void drawStrip(Graphics2D g, int x0base, int w, boolean leftSide) { stripPass(g, x0base, w, leftSide, false); }

    void stripShadows(Graphics2D g, int x0base, int w, boolean leftSide) { stripPass(g, x0base, w, leftSide, true); }

    void drawAC(Graphics2D g, int x, int y) {
        g.setColor(new Color(0, 0, 0, 50));
        g.fillRect(x + 3, y + 3, 16, 12);
        g.setPaint(new GradientPaint(x, y, new Color(225, 228, 232), x + 16, y + 12, new Color(150, 155, 165)));
        g.fillRect(x, y, 16, 12);
        g.setColor(new Color(90, 95, 105));
        g.drawRect(x, y, 16, 12);
        g.drawOval(x + 3, y + 2, 8, 8);
        g.drawLine(x + 7, y + 2, x + 7, y + 10);
    }

    void drawCanopy(Graphics2D g, int cx, int cy, int r, boolean palm, Random rr) {
        if (palm) {
            g.setColor(new Color(34, 110, 50));
            for (int a = 0; a < 9; a++) {
                double ang = a * Math.PI * 2 / 9 + 0.2;
                AffineTransform at = g.getTransform();
                g.translate(cx, cy);
                g.rotate(ang);
                g.setColor(a % 2 == 0 ? new Color(36, 120, 54) : new Color(28, 96, 44));
                g.fillOval(2, -4, r + 4, 8);
                g.setColor(new Color(20, 70, 34));
                g.drawLine(2, 0, r + 6, 0);
                g.setTransform(at);
            }
            g.setColor(new Color(110, 78, 48));
            g.fillOval(cx - 4, cy - 4, 8, 8);
        } else {
            g.setColor(new Color(26, 92, 40));
            g.fillOval(cx - r, cy - r, 2 * r, 2 * r);
            g.setColor(new Color(40, 126, 56));
            g.fillOval(cx - r + 3, cy - r + 2, 2 * r - 8, 2 * r - 8);
            g.setColor(new Color(76, 164, 80, 200));
            g.fillOval(cx - r / 2 - 2, cy - r / 2 - 3, r, r - 2);
            g.setColor(new Color(120, 200, 110, 160));
            g.fillOval(cx - r / 3 - 3, cy - r / 2 - 2, r / 3, r / 4);
        }
    }

    /** One column of buildings along the road, seen from above (roofs), with their cast shadows in a second pass. */
    void stripPass(Graphics2D g, int x0base, int w, boolean leftSide, boolean shadows) {
        int step = 140;
        double off = scroll;
        int bMin = (int) Math.floor((off - H) / step) - 1;
        int bMax = (int) Math.floor(off / step) + 2;
        Color[] pal = scn == 0
                ? new Color[]{new Color(170, 84, 62), new Color(120, 134, 146), new Color(196, 118, 84), new Color(86, 124, 150), new Color(150, 150, 140)}
                : scn == 1 ? new Color[]{new Color(150, 146, 140), new Color(168, 120, 104), new Color(120, 136, 150), new Color(180, 170, 140), new Color(138, 138, 150)}
                : new Color[]{new Color(130, 120, 140), new Color(150, 106, 100), new Color(110, 118, 148), new Color(160, 130, 100)};
        for (int b = bMin; b <= bMax; b++) {
            int y = (int) (off - b * (double) step) - step;
            int x0 = x0base + (int) roadShift(y + 70);
            Random r = new Random(b * 7919L + (leftSide ? 13 : 57) + scn * 101L + x0base * 31L);
            Color roof = pal[r.nextInt(pal.length)];
            int bx, by, bw, bh;
            double hgt;
            if (scn == 0) {
                bx = x0 + 10 + r.nextInt(8); by = y + 24 + r.nextInt(14); bw = w - 26; bh = 58 + r.nextInt(22); hgt = 24;
            } else {
                bx = x0 + 5; by = y + 8; bw = w - 10; bh = 122; hgt = 36 + r.nextInt(100);
            }
            int nTrees = scn == 0 ? 1 + r.nextInt(2) : 0;
            int[] tx = new int[nTrees], ty = new int[nTrees], tr = new int[nTrees];
            boolean[] palm = new boolean[nTrees];
            for (int i = 0; i < nTrees; i++) {
                palm[i] = r.nextInt(3) != 0;
                tr[i] = palm[i] ? 26 : 17 + r.nextInt(6);
                tx[i] = x0 + (leftSide ? 8 + r.nextInt(w - 16) : 8 + r.nextInt(w - 16));
                ty[i] = y + 4 + r.nextInt(step - 8);
            }
            if (shadows) {
                double len = hgt * (scn == 2 ? 1.0 : scn == 0 ? 0.6 : 0.75);
                int dx = (int) (len * 0.8), dy = (int) (len * 0.45);
                g.setColor(new Color(0, 0, 0, scn == 2 ? 80 : 58));
                g.fillPolygon(new int[]{bx, bx + bw, bx + bw + dx, bx + bw + dx, bx + dx, bx},
                        new int[]{by, by, by + dy, by + bh + dy, by + bh + dy, by + bh}, 6);
                for (int i = 0; i < nTrees; i++) {
                    int sd = palm[i] ? 12 : 10;
                    g.fillOval(tx[i] - tr[i] + sd, ty[i] - tr[i] + sd / 2, 2 * tr[i], 2 * tr[i]);
                }
                continue;
            }
            drawBlockTop(g, bx, by, bw, bh, roof, r, leftSide);
            for (int i = 0; i < nTrees; i++) drawCanopy(g, tx[i], ty[i], tr[i], palm[i], r);
        }
    }


    static final Color[] TARPS = {new Color(220, 70, 60), new Color(244, 196, 60), new Color(60, 170, 170), new Color(238, 140, 60),
            new Color(70, 120, 200), new Color(100, 170, 90), new Color(226, 100, 140)};
    static final String[] STORE_SIGNS = {"SARI-SARI STORE", "TINDAHAN", "CARINDERIA", "PANADERIA", "LOMIHAN", "HALO-HALO", "PALUTO"};

    /** Roadside lot, seen from above: house, sari-sari store, public market stalls, fenced yard or concrete shop. */
    void drawBlockTop(Graphics2D g, int bx, int by, int bw, int bh, Color roof, Random r, boolean leftSide) {
        int k = r.nextInt(100);
        int kind = scn == 0 ? (k < 48 ? 0 : k < 72 ? 1 : k < 86 ? 2 : 3)
                : scn == 1 ? (k < 34 ? 4 : k < 60 ? 2 : k < 80 ? 1 : 0)
                : (k < 40 ? 4 : k < 60 ? 1 : k < 80 ? 0 : 2);
        switch (kind) {
            case 0: {   // bahay: tiled / thatch / tin roof
                Color[] roofs = {new Color(200, 84, 70), new Color(232, 140, 90), new Color(190, 158, 76), new Color(112, 132, 152), new Color(104, 170, 128)};
                int ri = r.nextInt(roofs.length);
                Color rc = roofs[ri];
                vfr(g, bx, by, bw, bh, 8, new Color(242, 208, 164));
                vfr(g, bx + 5, by + 5, bw - 10, bh - 10, 5, rc);
                g.setColor(tint(rc, 0.84));
                g.fillRect(bx + 6, by + bh / 2, bw - 12, bh / 2 - 6);
                g.setColor(tint(rc, 1.22));
                g.fillRect(bx + 6, by + bh / 2 - 2, bw - 12, 4);
                g.setColor(new Color(0, 0, 0, ri == 2 ? 55 : 38));
                for (int yy = by + 11; yy < by + bh - 7; yy += 7) g.drawLine(bx + 7, yy, bx + bw - 7, yy);
                if (ri == 2) { g.setColor(new Color(150, 120, 56)); for (int xx = bx + 8; xx < bx + bw - 8; xx += 9) g.fillRect(xx, by + bh - 8, 4, 6); }
                // porch step + door on the road side, laundry line out back
                int px = leftSide ? bx + bw - 3 : bx - 7;
                vfr(g, px, by + bh / 2 - 11, 10, 22, 2, new Color(196, 176, 150));
                g.setColor(new Color(120, 90, 60));
                g.drawLine(bx + 8, by + bh + 4, bx + bw - 8, by + bh + 4);
                Color[] cl = {new Color(250, 214, 70), new Color(80, 150, 230), new Color(238, 90, 100)};
                for (int i = 0; i < 4; i++) { g.setColor(cl[i % 3]); g.fillRect(bx + 12 + i * (bw - 34) / 4, by + bh + 4, 9, 7); }
                break;
            }
            case 1: {   // sari-sari store
                Color[] rf = {new Color(70, 150, 190), new Color(200, 80, 70), new Color(80, 160, 100), new Color(230, 180, 60)};
                Color rc = rf[r.nextInt(rf.length)];
                vfr(g, bx + 2, by + 2, bw - 4, bh - 4, 6, rc);
                g.setColor(new Color(255, 255, 255, 60));
                for (int xx = bx + 8; xx < bx + bw - 6; xx += 8) g.drawLine(xx, by + 4, xx, by + bh - 4);
                String sg = STORE_SIGNS[r.nextInt(STORE_SIGNS.length)];
                vfr(g, bx + 6, by + bh / 2 - 11, bw - 12, 22, 5, new Color(252, 238, 172));
                ctext(g, sg, bx + bw / 2, by + bh / 2 + 4, font(Font.BOLD, 10), new Color(170, 40, 40));
                int ax = leftSide ? bx + bw - 2 : bx - 13;
                for (int yy = by + 5; yy < by + bh - 8; yy += 10) {
                    g.setColor(((yy - by) / 10) % 2 == 0 ? new Color(214, 64, 56) : new Color(248, 246, 238));
                    g.fillRect(ax, yy, 14, 10);
                }
                g.setColor(new Color(120, 40, 36));
                g.drawRect(ax, by + 5, 14, ((bh - 13) / 10) * 10);
                int gx2 = leftSide ? ax + 15 : ax - 9;
                Color[] gc = {new Color(214, 64, 56), new Color(60, 110, 200), new Color(244, 196, 60), new Color(90, 170, 90)};
                for (int i = 0; i < 3; i++) vfr(g, gx2, by + 8 + i * 15, 8, 11, 2, gc[(i + r.nextInt(4)) % 4]);
                break;
            }
            case 2: {   // palengke stalls with tarps and umbrellas
                vfr(g, bx, by, bw, bh, 6, new Color(206, 202, 190));
                int cols = bw > 170 ? 3 : 2, rows = Math.max(2, (bh - 14) / 32);
                int sw = (bw - 10) / cols - 6, sh = (bh - 14) / rows - 5;
                for (int c = 0; c < cols; c++) for (int rr = 0; rr < rows; rr++) {
                    int sx = bx + 8 + c * (sw + 6), sy = by + 12 + rr * (sh + 5);
                    Color tc = TARPS[r.nextInt(TARPS.length)];
                    if (r.nextInt(3) == 0) {
                        vfo(g, sx, sy, sw, sh, tc);                      // beach umbrella
                        g.setColor(new Color(255, 255, 255, 150));
                        g.drawLine(sx, sy + sh / 2, sx + sw, sy + sh / 2);
                        g.drawLine(sx + sw / 2, sy, sx + sw / 2, sy + sh);
                    } else {
                        vfr(g, sx, sy, sw, sh, 4, tc);
                        g.setColor(new Color(255, 255, 255, 90));
                        for (int xx = sx + 6; xx < sx + sw - 2; xx += 10) g.fillRect(xx, sy + 1, 5, sh - 2);
                    }
                }
                ctext(g, "PALENGKE", bx + bw / 2, by + 10, font(Font.BOLD, 10), new Color(90, 40, 30));
                break;
            }
            case 3: {   // fenced yard with vegetables and a clothesline
                vfr(g, bx, by, bw, bh, 6, new Color(196, 214, 150));
                g.setColor(new Color(130, 92, 56));
                g.setStroke(new BasicStroke(2));
                for (int xx = bx + 2; xx < bx + bw; xx += 8) g.drawLine(xx, by + 1, xx, by + 5);
                g.drawRect(bx + 1, by + 1, bw - 2, bh - 2);
                g.setStroke(new BasicStroke(1));
                g.setColor(new Color(90, 160, 80));
                for (int rw = 0; rw < 3; rw++) for (int xx = bx + 10; xx < bx + bw - 12; xx += 9) g.fillOval(xx, by + 12 + rw * 14, 7, 6);
                Color[] cl = {new Color(250, 214, 70), new Color(80, 150, 230), new Color(238, 90, 100)};
                for (int i = 0; i < 4; i++) { g.setColor(cl[i % 3]); g.fillRect(bx + 14 + i * 22 % Math.max(20, bw - 30), by + bh - 14, 9, 7); }
                break;
            }
            default: {  // concrete shop with parapet, tank, aircon and striped awning
                vfr(g, bx, by, bw, bh, 4, tint(roof, 0.88));
                vfr(g, bx + 5, by + 5, bw - 10, bh - 10, 3, roof);
                int nAc = 1 + r.nextInt(3);
                for (int i = 0; i < nAc; i++) drawAC(g, bx + 10 + r.nextInt(Math.max(1, bw - 36)), by + 12 + r.nextInt(Math.max(1, bh - 36)));
                if (r.nextInt(5) < 2) vfo(g, bx + bw / 2 - 10 + r.nextInt(10) - 5, by + bh - 40, 20, 20, new Color(176, 180, 190));
                int ax = leftSide ? bx + bw - 3 : bx - 7;
                for (int yy = by + 20; yy < by + bh - 20; yy += 10) {
                    g.setColor(((yy - by) / 10) % 2 == 0 ? new Color(205, 60, 52) : new Color(240, 238, 230));
                    g.fillRect(ax, yy, 10, 10);
                }
                g.setColor(new Color(110, 40, 36));
                g.drawRect(ax, by + 20, 10, ((bh - 40) / 10) * 10);
                ctext(g, SHOPS[r.nextInt(SHOPS.length)], bx + bw / 2 - (leftSide ? 3 : -3), by + bh / 2 + 4, font(Font.BOLD, 11), new Color(255, 255, 255, 210));
            }
        }
    }

    /** Time-of-day tint plus a soft vignette. */
    BufferedImage ambImg;
    int ambScn = -9;

    void drawAmbient(Graphics2D g) {
        if (ambImg == null || ambScn != scn) {
            ambScn = scn;
            ambImg = new BufferedImage(W, H, BufferedImage.TYPE_INT_ARGB);
            Graphics2D a = ambImg.createGraphics();
            a.setPaint(new RadialGradientPaint(new Point2D.Float(W / 2f, H / 2f), W * 0.72f, new float[]{0.55f, 1f},
                    new Color[]{new Color(0, 0, 0, 0), new Color(0, 0, 0, scn == 2 ? 150 : 100)}));
            a.fillRect(0, 0, W, H);
            a.dispose();
        }
        // the vignette is clear in the middle, so only blend the four edge strips; the colour tint covers everything evenly
        g.setColor(scn == 0 ? new Color(255, 238, 195, 18) : scn == 1 ? new Color(195, 205, 220, 20) : new Color(255, 120, 40, 42));
        g.fillRect(0, 0, W, H);
        g.drawImage(ambImg, 0, 0, 250, H, 0, 0, 250, H, null);
        g.drawImage(ambImg, W - 250, 0, W, H, W - 250, 0, W, H, null);
        g.drawImage(ambImg, 250, 0, W - 250, 90, 250, 0, W - 250, 90, null);
        g.drawImage(ambImg, 250, H - 90, W - 250, H, 250, H - 90, W - 250, H, null);
    }

    void drawShed(Graphics2D g, Shed s) {
        int shf = (int) roadShift(s.y);
        int cx = (s.left ? CURB_L : CURB_R) + shf;
        int x = (s.left ? 318 : 862) + shf, y = (int) s.y;
        double dx = Math.abs(cx - jx), dy = Math.abs(s.y - JEEP_Y);
        boolean near = dx < 140 && dy < 90;
        boolean drop = false;
        for (Rider r : seats) if (r != null && r.wantOff) drop = true;
        boolean fast = speed > PICKUP_SPEED;
        int n = s.people.size();

        // bench + floor under the roof
        g.setColor(new Color(0, 0, 0, 45));
        g.fillRoundRect(x + 2, y - 60, 60, 124, 10, 10);
        g.setColor(new Color(130, 90, 55));
        g.fillRect(s.left ? x + 3 : x + 47, y - 40, 10, 80);

        // people standing in the shed
        for (int i = 0; i < n; i++) {
            Waiting w = s.people.get(i);
            int py = y - (n - 1) * 15 + i * 30;
            int dir = s.left ? 1 : -1;
            g.setColor(new Color(0, 0, 0, 60));
            g.fillOval(cx - 10, py + 2, 20, 10);
            g.setColor(w.skin);
            g.setStroke(new BasicStroke(3));
            g.drawLine(cx + dir * 7, py, cx + dir * 15, py - 11);
            g.setStroke(new BasicStroke(1));
            g.setColor(w.shirt);
            g.fillOval(cx - 9, py - 5, 18, 11);
            drawHeadTop(g, cx, py - 1, 6, w.skin, w.style, null);
        }

        // roof / covering that depends on the kind of stop
        Color rc = s.roof;
        switch (s.kind) {
            case 1: {   // sari-sari store: striped awning
                for (int yy = y - 62; yy < y + 60; yy += 14) {
                    g.setColor(((yy - y) / 14) % 2 == 0 ? new Color(214, 64, 56, 150) : new Color(248, 246, 238, 150));
                    g.fillRect(x, yy, 60, 14);
                }
                g.setColor(new Color(120, 40, 36));
                g.setStroke(new BasicStroke(2));
                g.drawRoundRect(x, y - 62, 60, 124, 10, 10);
                g.setStroke(new BasicStroke(1));
                int gxx = s.left ? x + 60 : x - 14;
                Color[] gc = {new Color(214, 64, 56), new Color(60, 110, 200), new Color(244, 196, 60)};
                for (int i = 0; i < 4; i++) vfr(g, gxx, y - 48 + i * 26, 12, 16, 3, gc[i % 3]);
                break;
            }
            case 2: {   // palengke: tarp stalls and crates
                for (int i = 0; i < 2; i++) {
                    Color tc = TARPS[(int) (Math.abs(s.y) / 100 + i * 3) % TARPS.length];
                    g.setColor(new Color(tc.getRed(), tc.getGreen(), tc.getBlue(), 150));
                    g.fillRoundRect(x + 2, y - 60 + i * 62, 56, 56, 12, 12);
                    g.setColor(new Color(255, 255, 255, 110));
                    for (int xx = x + 8; xx < x + 56; xx += 10) g.fillRect(xx, y - 58 + i * 62, 5, 52);
                    g.setColor(tint(tc, 0.6));
                    g.drawRoundRect(x + 2, y - 60 + i * 62, 56, 56, 12, 12);
                }
                int gxx = s.left ? x + 60 : x - 14;
                vfr(g, gxx, y - 30, 12, 12, 2, new Color(176, 124, 70));
                vfr(g, gxx, y + 12, 12, 12, 2, new Color(176, 124, 70));
                break;
            }
            case 3: {   // sulok / bahay: low fence with a gate, roof corner
                g.setColor(new Color(236, 206, 150, 140));
                g.fillRoundRect(x, y - 62, 60, 124, 10, 10);
                g.setColor(new Color(130, 92, 56));
                g.setStroke(new BasicStroke(2));
                int fx = s.left ? x + 58 : x + 2;
                for (int yy = y - 58; yy < y + 60; yy += 8) g.drawLine(fx - 3, yy, fx + 3, yy);
                g.drawLine(fx, y - 60, fx, y + 60);
                g.setStroke(new BasicStroke(1));
                g.setColor(new Color(200, 84, 70, 170));
                g.fillRoundRect(s.left ? x : x + 30, y - 62, 30, 40, 8, 8);
                g.setColor(new Color(60, 150, 70));
                g.fillOval(s.left ? x + 34 : x + 6, y + 30, 18, 18);
                break;
            }
            default: {  // see-through tin roof of a waiting shed
                g.setColor(new Color(rc.getRed(), rc.getGreen(), rc.getBlue(), 135));
                g.fillRoundRect(x, y - 62, 60, 124, 10, 10);
                g.setColor(new Color(255, 255, 255, 80));
                for (int yy = y - 56; yy < y + 60; yy += 12) g.drawLine(x + 3, yy, x + 57, yy);
                g.setColor(tint(rc, 0.5));
                g.setStroke(new BasicStroke(2));
                g.drawRoundRect(x, y - 62, 60, 124, 10, 10);
                g.setStroke(new BasicStroke(1));
            }
        }
        AffineTransform at = g.getTransform();
        g.translate(x + 30, y);
        g.rotate(-Math.PI / 2);
        jtext(g, SHED_NAME[s.kind], 0, 4, 11, s.kind == 1 ? new Color(90, 20, 20) : Color.WHITE);
        g.setTransform(at);

        // highlight ring when you can stop here
        if (near) {
            float pulse = (float) (0.5 + 0.5 * Math.sin(System.currentTimeMillis() / 120.0));
            Color rcol = drop ? new Color(100, 230, 255) : fast ? new Color(255, 150, 60) : new Color(80, 255, 140);
            g.setColor(new Color(rcol.getRed(), rcol.getGreen(), rcol.getBlue(), (int) (110 + 120 * pulse)));
            g.setStroke(new BasicStroke(3));
            g.drawRoundRect(x - 4, y - 66, 68, 132, 14, 14);
            g.setStroke(new BasicStroke(1));
        }

        // label bubble
        String label = null;
        Color bg = Color.WHITE;
        if (near && fast) { label = "Bagalan!"; bg = new Color(255, 215, 190); }
        else if (drop) { label = "BABA DITO!"; bg = new Color(170, 240, 255); }
        else if (n > 0) {
            int sum = 0;
            boolean dc = false;
            for (Waiting w : s.people) { sum += w.fare; if (w.disc != 0) dc = true; }
            label = (n == 1 ? "Para! P" + sum : "Para! x" + n + "  P" + sum) + (dc ? "  %" : "");
            if (s.waitReq && !s.waitDone) label = shedWait == s ? "Hintay... " + (int) Math.ceil(Math.max(0, SHED_WAIT - shedWaitT)) + "s" : "Sandali lang po...";
        }
        if (label != null) {
            g.setFont(font(Font.BOLD, 11));
            PxFM m = pfm(g);
            int bw = m.stringWidth(label) + 12;
            int bx = cx - bw / 2;
            g.setColor(bg);
            g.fillRoundRect(bx, y - 88, bw, 18, 10, 10);
            g.setColor(new Color(40, 40, 50));
            g.drawRoundRect(bx, y - 88, bw, 18, 10, 10);
            ds(g, label, bx + 6, y - 75);
        }
    }

    void drawCar(Graphics2D g, Car c) {
        int x = (int) (c.x + roadShift(c.y)), y = (int) c.y;
        if (c.opp) {
            AffineTransform at = g.getTransform();
            g.translate(x, y);
            g.rotate(Math.PI);
            drawCarBody(g, c, 0, 0);
            g.setTransform(at);
        } else {
            drawCarBody(g, c, x, y);
        }
    }

    void drawCarBody(Graphics2D g, Car c, int x, int y) {
        int hw = c.w / 2, hh = c.h / 2;
        g.setColor(new Color(0, 0, 0, 48));
        g.fillRoundRect(x - hw + 3, y - hh + 6, c.w, c.h, 18, 18);
        if (scn == 2 && c.type != 1) {        // headlight beams at dusk
            g.setPaint(new GradientPaint(0, y - hh, new Color(255, 245, 190, 70), 0, y - hh - 120, new Color(255, 245, 190, 0)));
            g.fillPolygon(new int[]{x - hw + 4, x + hw - 4, x + hw + 26, x - hw - 26}, new int[]{y - hh, y - hh, y - hh - 120, y - hh - 120}, 4);
        }
        Color col = c.c;
        Color glass = new Color(150, 205, 232);
        Color tire = new Color(32, 32, 38);
        switch (c.type) {
            case 1: { // tricycle: motorbike with a sidecar and canopy
                vfr(g, x - 4, y - hh - 4, 8, 16, 4, tire);
                vfr(g, x - hw - 2, y + 4, 6, 18, 4, tire);
                vfr(g, x + hw - 4, y + 4, 6, 18, 4, tire);
                vfr(g, x - hw, y - hh + 8, c.w, c.h - 8, 14, col);
                vfr(g, x - hw + 3, y - hh + 20, c.w - 6, c.h - 30, 10, new Color(170, 176, 186));   // canopy
                g.setColor(new Color(255, 255, 255, 110));
                g.fillRoundRect(x - hw + 6, y - hh + 24, 8, c.h - 38, 6, 6);
                vfr(g, x - 6, y - hh + 2, 12, 12, 4, new Color(70, 72, 84));                          // handlebar
                vfo(g, x - 3, y - hh, 6, 5, new Color(255, 246, 170));
                break;
            }
            case 3: { // delivery truck or a red city bus
                for (int k = 0; k < 3; k++) { vfr(g, x - hw - 2, y - hh + 16 + k * 40, 5, 22, 3, tire); vfr(g, x + hw - 3, y - hh + 16 + k * 40, 5, 22, 3, tire); }
                if (c.variant % 2 == 0) {
                    vfr(g, x - hw, y - hh + 34, c.w, c.h - 34, 6, new Color(88, 70, 124));
                    g.setColor(new Color(120, 100, 160));
                    for (int i = 0; i < 6; i++) g.fillRect(x - hw + 4, y - hh + 44 + i * 18, c.w - 8, 3);
                    vfr(g, x - hw, y - hh, c.w, 42, 14, new Color(246, 150, 50));
                    vfr(g, x - hw + 6, y - hh + 7, c.w - 12, 13, 5, glass);
                } else {
                    vfr(g, x - hw, y - hh, c.w, c.h, 14, new Color(214, 58, 56));
                    vfr(g, x - hw + 5, y - hh + 6, c.w - 10, 14, 5, glass);
                    g.setColor(new Color(255, 255, 255, 190));
                    g.fillRect(x - hw + 3, y - hh + 30, c.w - 6, 5);
                    for (int i = 0; i < 5; i++) vfr(g, x - hw + 8, y - hh + 40 + i * 19, c.w - 16, 12, 3, new Color(238, 240, 246));
                    vfr(g, x - 14, y + hh - 34, 28, 22, 5, new Color(190, 192, 202));
                }
                vfo(g, x - hw + 3, y - hh + 1, 8, 5, new Color(255, 246, 170));
                vfo(g, x + hw - 11, y - hh + 1, 8, 5, new Color(255, 246, 170));
                if (c.brake) {
                    g.setColor(new Color(255, 70, 60));
                    g.fillRect(x - hw + 3, y + hh - 5, 10, 4);
                    g.fillRect(x + hw - 13, y + hh - 5, 10, 4);
                }
                break;
            }
            default: { // sedan / white SUV / passenger van
                int v = c.variant % 3;
                for (int k = 0; k < 2; k++) {
                    vfr(g, x - hw - 2, y - hh + 12 + k * (c.h - 44), 5, 20, 3, tire);
                    vfr(g, x + hw - 3, y - hh + 12 + k * (c.h - 44), 5, 20, 3, tire);
                }
                if (v == 1) col = new Color(246, 246, 250);                  // Fortuner-type SUV, white
                if (v == 2) col = new Color(228, 230, 238);                  // van
                vfr(g, x - hw, y - hh, c.w, c.h, 18, col);
                // windscreen
                vfp(g, glass, x - hw + 6, y - hh + 30, x + hw - 6, y - hh + 30, x + hw - 9, y - hh + 14, x - hw + 9, y - hh + 14);
                g.setColor(new Color(255, 255, 255, 140));
                g.fillPolygon(new int[]{x - hw + 11, x - hw + 21, x - hw + 17, x - hw + 8}, new int[]{y - hh + 15, y - hh + 15, y - hh + 28, y - hh + 28}, 4);
                // roof
                if (v == 1) {
                    vfr(g, x - hw + 6, y - hh + 31, c.w - 12, c.h - 62, 8, new Color(46, 50, 62));
                    g.setColor(new Color(150, 156, 170));
                    g.drawLine(x - hw + 9, y - hh + 34, x - hw + 9, y + hh - 32);
                    g.drawLine(x + hw - 9, y - hh + 34, x + hw - 9, y + hh - 32);
                } else if (v == 2) {
                    vfr(g, x - hw + 4, y - hh + 31, c.w - 8, c.h - 54, 6, new Color(244, 245, 250));
                    g.setColor(new Color(190, 196, 208));
                    for (int k = 0; k < 4; k++) g.fillRect(x - hw + 8, y - hh + 40 + k * 12, c.w - 16, 3);
                    g.setColor(tint(c.c, 1.0));
                    g.fillRect(x - hw + 2, y - hh + 24, c.w - 4, 3);
                } else {
                    vfr(g, x - hw + 6, y - hh + 31, c.w - 12, c.h - 62, 10, tint(col, 1.12));
                    g.setColor(new Color(255, 255, 255, 80));
                    g.fillRoundRect(x - hw + 9, y - hh + 35, 8, c.h - 70, 8, 8);
                }
                // rear window
                vfp(g, glass, x - hw + 9, y + hh - 30, x + hw - 9, y + hh - 30, x + hw - 6, y + hh - 16, x - hw + 6, y + hh - 16);
                // mirrors + lights
                vfr(g, x - hw - 4, y - hh + 24, 6, 7, 3, tint(col, 0.8));
                vfr(g, x + hw - 2, y - hh + 24, 6, 7, 3, tint(col, 0.8));
                vfr(g, x - hw + 3, y - hh + 1, 10, 6, 4, new Color(255, 248, 190));
                vfr(g, x + hw - 13, y - hh + 1, 10, 6, 4, new Color(255, 248, 190));
                if (c.brake) {
                    g.setColor(new Color(255, 60, 50, 90));
                    g.fillOval(x - hw - 2, y + hh - 10, c.w + 4, 16);
                    g.setColor(new Color(255, 96, 76));
                    g.fillRoundRect(x - hw + 3, y + hh - 6, 11, 5, 3, 3);
                    g.fillRoundRect(x + hw - 14, y + hh - 6, 11, 5, 3, 3);
                } else {
                    g.setColor(new Color(170, 36, 36));
                    g.fillRoundRect(x - hw + 3, y + hh - 5, 10, 4, 3, 3);
                    g.fillRoundRect(x + hw - 13, y + hh - 5, 10, 4, 3, 3);
                }
                break;
            }
        }
    }

    void drawJeepBubbles(Graphics2D g) { drawJeepBubblesAt(g, jx, JEEP_Y - 92); }

    void drawJeepBubblesAt(Graphics2D g, double bxc, int byy) {
        int pay = 0, cheat = 0, off = 0;
        for (Rider r : seats) {
            if (r == null) continue;
            if (r.st == 1) { if (r.cheat) cheat++; else pay++; }
            if (r.wantOff) off++;
        }
        int cnt = (pay > 0 ? 1 : 0) + (cheat > 0 ? 1 : 0) + (off > 0 ? 1 : 0);
        if (cnt == 0) return;
        boolean flash = (System.currentTimeMillis() / 250) % 2 == 0;
        int x = (int) bxc - (cnt * 88 - 6) / 2;
        int y = byy;
        g.setFont(font(Font.BOLD, 12));
        if (pay > 0) {
            g.setColor(flash ? new Color(255, 215, 60) : new Color(220, 180, 40));
            g.fillRoundRect(x, y, 82, 22, 12, 12);
            g.setColor(new Color(50, 35, 0));
            ds(g, "C: Bayad x" + pay, x + 7, y + 15);
            x += 88;
        }
        if (cheat > 0) {
            g.setColor(flash ? new Color(255, 80, 80) : new Color(200, 50, 50));
            g.fillRoundRect(x, y, 82, 22, 12, 12);
            g.setColor(Color.WHITE);
            ds(g, "X: Alis x" + cheat, x + 8, y + 15);
            x += 88;
        }
        if (off > 0) {
            g.setColor(flash ? new Color(110, 225, 255) : new Color(70, 170, 205));
            g.fillRoundRect(x, y, 82, 22, 12, 12);
            g.setColor(new Color(0, 40, 60));
            ds(g, "Para po! x" + off, x + 6, y + 15);
        }
    }

    // ---------------------------------------------------------------- jeep & people
    /** Top-down jeepney with an open "cutaway" interior so you can see passengers seated. */
    void drawJeep(Graphics2D g, double cx, double cy, int jc, int dr, Rider[] occ) {
        Color body = JEEP_COL[jc], acc = JEEP_ACC[jc];
        Color chrome = new Color(214, 220, 230), chromeD = new Color(150, 158, 172);
        AffineTransform at = g.getTransform();
        g.translate(cx, cy);
        // flat shadow
        g.setColor(new Color(0, 0, 0, 55));
        g.fillRoundRect(-27, -48, 62, 118, 22, 22);
        if (accSel[ACC_LIGHT] != 0) {                                   // roof lights glow on the road
            Color gc = lightColor(accSel[ACC_LIGHT], 0, uiClock);
            g.setPaint(new RadialGradientPaint(new Point2D.Float(0, 0), 78f, new float[]{0f, 1f},
                    new Color[]{new Color(gc.getRed(), gc.getGreen(), gc.getBlue(), 70), new Color(gc.getRed(), gc.getGreen(), gc.getBlue(), 0)}));
            g.fillOval(-78, -78, 156, 156);
        }
        // wheels + fenders
        for (int sx = -1; sx <= 1; sx += 2) for (int wy : new int[]{-42, 24}) {
            vfr(g, sx < 0 ? -34 : 27, wy, 8, 22, 5, new Color(34, 34, 40));
            g.setColor(chromeD);
            g.fillOval(sx < 0 ? -33 : 28, wy + 8, 5, 6);
        }
        // body
        vfr(g, -28, -55, 56, 110, 16, body);
        if (jc == 8) {
            Shape oc = g.getClip();
            g.clip(new RoundRectangle2D.Double(-28, -55, 56, 110, 16, 16));
            Color[] rb = {new Color(230, 60, 60), new Color(250, 150, 40), new Color(250, 220, 50), new Color(70, 190, 90), new Color(60, 140, 230), new Color(140, 80, 200), new Color(230, 60, 60)};
            for (int q = 0; q < 7; q++) { g.setColor(rb[q]); g.fillRect(-28 + q * 8, -55, 9, 110); }
            g.setClip(oc);
            g.setColor(tint(body, 0.58));
            g.setStroke(new BasicStroke(2.2f));
            g.drawRoundRect(-28, -55, 56, 110, 16, 16);
            g.setStroke(new BasicStroke(1));
        }
        // classic side stripes (accent / white / accent) running along the body
        for (int sd = -1; sd <= 1; sd += 2) {
            int x0 = sd < 0 ? -28 : 20;
            g.setColor(acc); g.fillRect(x0, -26, 8, 78);
            g.setColor(Color.WHITE); g.fillRect(x0 + (sd < 0 ? 3 : 2), -26, 3, 78);
            g.setColor(tint(acc, 0.7));
            for (int zy = -24; zy < 50; zy += 10) g.fillPolygon(new int[]{x0 + (sd < 0 ? 8 : 0), x0 + (sd < 0 ? 8 : 0), x0 + (sd < 0 ? 4 : 4)}, new int[]{zy, zy + 8, zy + 4}, 3);
        }
        // hood with louvers
        vfr(g, -25, -56, 50, 28, 12, tint(body, 1.12));
        g.setColor(tint(body, 0.62));
        for (int i = 0; i < 3; i++) { g.drawLine(-22, -42 + i * 5, -13, -42 + i * 5); g.drawLine(13, -42 + i * 5, 22, -42 + i * 5); }
        g.setColor(new Color(255, 255, 255, 120));
        g.drawLine(0, -50, 0, -32);
        // chrome grille + bumper + round headlights
        vfr(g, -13, -60, 26, 9, 4, chrome);
        g.setColor(chromeD);
        for (int i = -10; i <= 10; i += 4) g.drawLine(i, -59, i, -52);
        vfr(g, -28, -63, 56, 5, 4, chrome);
        vfo(g, -25, -58, 11, 10, new Color(255, 246, 170));
        vfo(g, 14, -58, 11, 10, new Color(255, 246, 170));
        // chrome hood ornament (the jeepney "horse")
        if (accSel[ACC_ORN] == 0) vfp(g, chrome, 0, -46, 5, -38, 2, -38, 3, -33, -3, -33, -2, -38, -5, -38);
        else drawOrnament(g, accSel[ACC_ORN], 0, -40, 7);
        // side mirrors
        vfr(g, -34, -34, 6, 9, 3, chrome);
        vfr(g, 28, -34, 6, 9, 3, chrome);
        // windshield + sun-visor with the row of little yellow lights
        vfr(g, -23, -29, 46, 8, 4, new Color(150, 205, 235));
        g.setColor(new Color(255, 255, 255, 130));
        g.drawLine(-16, -27, -8, -23);
        vfr(g, -25, -33, 50, 5, 3, new Color(206, 60, 52));
        for (int i = 0; i < 6; i++) {
            g.setColor(lightColor(accSel[ACC_LIGHT], i, uiClock));
            g.fillOval(-20 + i * 8, -32, 4, 3);
        }
        if (accSel[ACC_LIGHT] != 0) {
            int q = 0;
            for (int py : new int[]{-22, 14, 49}) {
                g.setColor(lightColor(accSel[ACC_LIGHT], q++, uiClock));
                g.fillOval(-26, py, 4, 4);
                g.setColor(lightColor(accSel[ACC_LIGHT], q++, uiClock));
                g.fillOval(22, py, 4, 4);
            }
        }
        // open passenger area
        vfr(g, -23, -21, 46, 71, 8, new Color(122, 88, 62));
        for (int sd = -1; sd <= 1; sd += 2) vfr(g, sd < 0 ? -23 : 11, -2, 12, 52, 5, new Color(196, 138, 82));
        // roof posts + rails
        g.setColor(new Color(60, 56, 66));
        for (int py : new int[]{-22, 14, 49}) { g.fillRect(-26, py, 4, 4); g.fillRect(22, py, 4, 4); }
        g.setColor(new Color(60, 56, 66, 130));
        g.drawRect(-24, -22, 48, 72);
        // driver seat + wheel
        vfr(g, -20, -20, 16, 16, 5, new Color(70, 70, 84));
        g.setColor(new Color(30, 30, 30));
        g.setStroke(new BasicStroke(2));
        g.drawOval(-16, -27, 9, 5);
        g.setStroke(new BasicStroke(1));
        // driver
        g.setColor(DRV_SKIN[dr]);
        g.setStroke(new BasicStroke(3));
        g.drawLine(-16, -12, -13, -25);
        g.drawLine(-8, -12, -10, -25);
        g.setStroke(new BasicStroke(1));
        vfo(g, -19, -17, 14, 11, new Color(60, 90, 160));
        drawHeadTop(g, -12, -13, 7, DRV_SKIN[dr], DRV_STYLE[dr], new Color(30, 60, 140));
        // passengers
        if (occ != null) {
            for (int i = 0; i < occ.length; i++) {
                Rider r = occ[i];
                if (r == null) continue;
                if (r.cargo) { vfr(g, SLOT_X[i] - 7, SLOT_Y[i] - 4, 14, 9, 3, new Color(150, 106, 64)); continue; }
                if (i >= NSEAT + NSTAND) {                       // hanging on the rear step, hands on the rail
                    g.setColor(r.skin);
                    g.setStroke(new BasicStroke(2.5f));
                    g.drawLine(SLOT_X[i] - 5, SLOT_Y[i] - 2, SLOT_X[i] - 6, 52);
                    g.drawLine(SLOT_X[i] + 5, SLOT_Y[i] - 2, SLOT_X[i] + 6, 52);
                    g.setStroke(new BasicStroke(1));
                    vfo(g, SLOT_X[i] - 8, SLOT_Y[i] - 1, 16, 10, r.shirt);
                    drawHeadTop(g, SLOT_X[i], SLOT_Y[i] + 3, 5, r.skin, r.style, null);
                    continue;
                }
                if (i >= NSEAT) {                                // standing in the aisle
                    vfo(g, SLOT_X[i] - 9, SLOT_Y[i] - 5, 18, 11, r.shirt);
                    drawHeadTop(g, SLOT_X[i], SLOT_Y[i] - 1, 6, r.skin, r.style, null);
                    continue;
                }
                vfo(g, SLOT_X[i] - 7, SLOT_Y[i] - 4, 14, 9, r.shirt);
                drawHeadTop(g, SLOT_X[i], SLOT_Y[i], 5, r.skin, r.style, null);
            }
        }
        // rear: chrome bumper, tail lights, step
        vfr(g, -26, 52, 52, 5, 3, chrome);
        g.setColor(new Color(226, 44, 44));
        g.fillRoundRect(-25, 50, 8, 4, 2, 2);
        g.fillRoundRect(17, 50, 8, 4, 2, 2);
        g.setTransform(at);
    }


    // ---------------------------------------------------------------- Filipino everyday characters
    static final int ST_STUDENT = 3, ST_OFFICE = 4, ST_MARKET = 5, ST_TOURIST = 6, ST_VENDOR = 7;
    static final String[] ARCH_NAME = {"", "", "Pulis", "Estudyante", "Empleyado", "Mamimili", "Turista", "Tindero"};
    static final String[] SHED_NAME = {"WAITING SHED", "SARI-SARI STORE", "PALENGKE", "SULOK / BAHAY"};

    static int pickArch(Random r) {
        int v = r.nextInt(100);
        return v < 28 ? ST_STUDENT : v < 52 ? ST_OFFICE : v < 72 ? ST_MARKET : v < 84 ? ST_TOURIST : ST_VENDOR;
    }

    static Color shirtFor(int st, Random r) {
        Color[] p;
        switch (st) {
            case ST_STUDENT: p = new Color[]{new Color(246, 246, 250), new Color(210, 232, 250), new Color(250, 240, 220)}; break;
            case ST_OFFICE: p = new Color[]{new Color(52, 66, 110), new Color(92, 94, 104), new Color(150, 62, 70), new Color(70, 96, 130), new Color(120, 96, 76)}; break;
            case ST_MARKET: p = new Color[]{new Color(112, 174, 84), new Color(232, 140, 70), new Color(214, 96, 124), new Color(236, 190, 70)}; break;
            case ST_TOURIST: p = new Color[]{new Color(255, 214, 60), new Color(60, 190, 200), new Color(250, 120, 100), new Color(130, 210, 120)}; break;
            default: p = new Color[]{new Color(238, 150, 60), new Color(236, 110, 150), new Color(246, 206, 70), new Color(80, 130, 200)};
        }
        return p[r.nextInt(p.length)];
    }

    static String destFor(int st, Random r) {
        String[] pool;
        switch (st) {
            case ST_STUDENT: pool = new String[]{"Paaralan", "Paaralan", "Plaza"}; break;
            case ST_OFFICE: pool = new String[]{"Bayan", "Terminal", "Bayan"}; break;
            case ST_MARKET: pool = new String[]{"Palengke", "Palengke", "Simbahan"}; break;
            case ST_TOURIST: pool = new String[]{"Plaza", "Simbahan", "Plaza"}; break;
            default: pool = new String[]{"Palengke", "Terminal", "Palengke"};
        }
        return r.nextInt(100) < 75 ? pool[r.nextInt(pool.length)] : DESTS[r.nextInt(DESTS.length)];
    }

    static boolean femOf(Color shirt, Color skin) { return (((shirt.getRGB() * 31) + skin.getRGB()) >>> 5 & 1) == 1; }

    /** flat vector shape: clean fill with a very soft top-light gradient, no outline */
    void vf(Graphics2D g, Shape sh, Color c) {
        Rectangle2D b = sh.getBounds2D();
        g.setPaint(new GradientPaint((float) b.getX(), (float) b.getY(), tint(c, 1.06),
                (float) b.getX(), (float) (b.getY() + Math.max(1.0, b.getHeight())), tint(c, 0.94)));
        g.fill(sh);
    }
    void vfr(Graphics2D g, double x, double y, double w, double h, double arc, Color c) { vf(g, new RoundRectangle2D.Double(x, y, w, h, arc, arc), c); }
    void vfo(Graphics2D g, double x, double y, double w, double h, Color c) { vf(g, new Ellipse2D.Double(x, y, w, h), c); }
    void vfp(Graphics2D g, Color c, int... xy) {
        Path2D p = new Path2D.Double();
        p.moveTo(xy[0], xy[1]);
        for (int i = 2; i < xy.length; i += 2) p.lineTo(xy[i], xy[i + 1]);
        p.closePath();
        vf(g, p, c);
    }

    /** Head seen from above: face toward the top, hair/cap behind. */
    void drawHeadTop(Graphics2D g, double x, double y, double r, Color skin, int style, Color capCol) {
        double ir = r;
        Color hair = new Color(34, 28, 34);
        Color ol = new Color(0, 0, 0, 0);   // vector style: no outlines
        g.setStroke(new BasicStroke(1.4f));
        if (style == ST_STUDENT) {          // little red school backpack
            g.setColor(new Color(214, 70, 64));
            g.fillRoundRect((int) (x - ir * 0.9), (int) (y + ir * 0.2), (int) (ir * 1.8), (int) (ir * 1.5), 4, 4);
            g.setColor(ol);
            g.drawRoundRect((int) (x - ir * 0.9), (int) (y + ir * 0.2), (int) (ir * 1.8), (int) (ir * 1.5), 4, 4);
        }
        if (style == ST_TOURIST || style == ST_VENDOR) {
            // wide straw hat / salakot from above
            Color straw = style == ST_TOURIST ? new Color(244, 216, 140) : new Color(214, 172, 84);
            double hr = ir * (style == ST_TOURIST ? 1.55 : 1.4);
            g.setColor(straw);
            g.fill(new Ellipse2D.Double(x - hr, y - hr, 2 * hr, 2 * hr));
            g.setColor(tint(straw, 0.72));
            g.draw(new Ellipse2D.Double(x - hr, y - hr, 2 * hr, 2 * hr));
            g.draw(new Ellipse2D.Double(x - hr * 0.62, y - hr * 0.62, hr * 1.24, hr * 1.24));
            g.setColor(style == ST_TOURIST ? new Color(226, 80, 70) : tint(straw, 0.85));
            g.fill(new Ellipse2D.Double(x - hr * 0.38, y - hr * 0.38, hr * 0.76, hr * 0.76));
            g.setStroke(new BasicStroke(1));
            return;
        }
        if (style == 1) {
            g.setColor(skin);
            g.fill(new Ellipse2D.Double(x - ir, y - ir, 2 * ir, 2 * ir));
            g.setColor(ol);
            g.draw(new Ellipse2D.Double(x - ir, y - ir, 2 * ir, 2 * ir));
        } else if (style == 2) {
            g.setColor(skin);
            g.fill(new Ellipse2D.Double(x - ir, y - ir, 2 * ir, 2 * ir));
            g.setColor(capCol != null ? capCol : new Color(30, 60, 140));
            g.fill(new Ellipse2D.Double(x - ir, y - ir * 0.7, 2 * ir, ir * 1.7));
            g.fill(new RoundRectangle2D.Double(x - ir * 0.8, y - ir * 1.5, ir * 1.6, ir * 0.9, 4, 4));
        } else {
            g.setColor(hair);
            g.fill(new Ellipse2D.Double(x - ir, y - ir + r * 0.25, 2 * ir, 2 * ir));
            g.setColor(skin);
            g.fill(new Ellipse2D.Double(x - ir * 0.85, y - ir * 1.05, ir * 1.7, ir * 1.5));
            g.setColor(ol);
            g.draw(new Ellipse2D.Double(x - ir, y - ir + r * 0.25, 2 * ir, 2 * ir));
            if (style == ST_MARKET) {      // colourful headscarf
                g.setColor(new Color(226, 120, 60));
                g.fill(new Ellipse2D.Double(x - ir, y - ir * 0.2, 2 * ir, 2 * ir * 0.95));
                g.setColor(ol);
                g.draw(new Ellipse2D.Double(x - ir, y - ir * 0.2, 2 * ir, 2 * ir * 0.95));
            }
            if (style == ST_OFFICE) {      // neat side-parted hair
                g.setColor(new Color(255, 255, 255, 90));
                g.drawLine((int) (x - ir * 0.2), (int) (y + ir * 0.1), (int) (x - ir * 0.2), (int) (y + ir * 0.9));
            }
        }
        g.setStroke(new BasicStroke(1));
    }

    /** Front-facing character portrait for the menu. */
    void drawAvatar(Graphics2D g, int cx, int cy, int r, int d) {
        Color skin = DRV_SKIN[d];
        g.setColor(new Color(240, 200, 60));
        g.fillRoundRect(cx - r - 12, cy + r - 4, 2 * r + 24, r + 16, 28, 28);
        g.setColor(skin.darker());
        g.fillRect(cx - r / 3, cy + r - 10, 2 * r / 3, 14);
        g.setColor(skin);
        g.fillOval(cx - r - 3, cy - r / 4, 7, r / 2);
        g.fillOval(cx + r - 4, cy - r / 4, 7, r / 2);
        g.fillOval(cx - r, cy - r, 2 * r, 2 * r + 4);
        int style = DRV_STYLE[d];
        if (style == 0) {
            g.setColor(new Color(20, 20, 22));
            g.fillArc(cx - r - 2, cy - r - 4, 2 * r + 4, 2 * r - 4, 8, 164);
        } else if (style == 1) {
            g.setColor(new Color(255, 255, 255, 120));
            g.fillOval(cx - r / 2, cy - r + 4, r / 2, r / 4);
        } else {
            g.setColor(new Color(30, 60, 140));
            g.fillArc(cx - r - 3, cy - r - 6, 2 * r + 6, 2 * r - 4, 0, 180);
            g.fillRoundRect(cx - r - 8, cy - r / 4 - 4, 2 * r + 16, 9, 8, 8);
        }
        g.setColor(Color.WHITE);
        g.fillOval(cx - r / 2 - 4, cy - 2, 10, 8);
        g.fillOval(cx + r / 2 - 6, cy - 2, 10, 8);
        g.setColor(new Color(20, 20, 20));
        g.fillOval(cx - r / 2, cy, 4, 5);
        g.fillOval(cx + r / 2 - 2, cy, 4, 5);
        g.setStroke(new BasicStroke(2));
        g.drawArc(cx - r / 3, cy + r / 4, 2 * r / 3, r / 3, 200, 140);
        g.setStroke(new BasicStroke(1));
    }

    // ---------------------------------------------------------------- first-person scene drawing
    static double lerp(double a, double b, double t) { return a + (b - a) * t; }
    static double ease(double p) { p = clamp(p, 0, 1); return p * p * (3 - 2 * p); }

    static List<String> wrap(String s, PxFM m, int maxW) {
        List<String> out = new ArrayList<>();
        StringBuilder cur = new StringBuilder();
        for (String w : s.split(" ")) {
            String test = cur.length() == 0 ? w : cur + " " + w;
            if (m.stringWidth(test) > maxW && cur.length() > 0) {
                out.add(cur.toString());
                cur = new StringBuilder(w);
            } else {
                cur = new StringBuilder(test);
            }
        }
        if (cur.length() > 0) out.add(cur.toString());
        return out;
    }

    /** Front-facing person for the first-person scene. */
    static final Color[] PANTS = {new Color(48, 60, 100), new Color(74, 74, 82), new Color(104, 86, 64), new Color(40, 40, 48)};



    /** Detailed, shaded person (close-ups); distant people fall back to the light version. */
    // ---------------------------------------------------------------- editorial vector people
    // Tall adult proportions (about 7.5 heads), tapered limbs, shaded side, thin tinted outline.
    // Print style (halftone dots + slippers) is used for the street vendors and market people.
    boolean figLod;
    static final Color[] HAIRS = {new Color(34, 28, 32), new Color(34, 28, 32), new Color(72, 46, 36), new Color(108, 70, 44)};

    void vsh(Graphics2D g, Shape sp, Color c, boolean ht) {
        Rectangle2D b = sp.getBounds2D();
        g.setPaint(new GradientPaint((float) b.getX(), 0f, tint(c, 1.07), (float) (b.getX() + Math.max(1.0, b.getWidth())), 0f, tint(c, 0.84)));
        g.fill(sp);
        if (!figLod) {
            if (ht) {                                   // halftone shadow dots (editorial print look)
                Shape oc = g.getClip();
                g.clip(sp);
                g.setColor(tint(c, 0.66));
                double x0 = b.getX() + b.getWidth() * 0.55;
                for (double yy = b.getY(); yy < b.getMaxY(); yy += 4) {
                    double off = ((int) (yy / 4) % 2) * 2;
                    for (double xx = x0 + off; xx < b.getMaxX(); xx += 4) g.fill(new Ellipse2D.Double(xx, yy, 1.8, 1.8));
                }
                g.setClip(oc);
            }
            g.setColor(tint(c, 0.62));
            g.setStroke(new BasicStroke(1.1f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            g.draw(sp);
            g.setStroke(new BasicStroke(1));
        }
    }
    void vsr(Graphics2D g, double x, double y, double w, double h, double a, Color c, boolean ht) { vsh(g, new RoundRectangle2D.Double(x, y, w, h, a, a), c, ht); }
    void vso(Graphics2D g, double x, double y, double w, double h, Color c, boolean ht) { vsh(g, new Ellipse2D.Double(x, y, w, h), c, ht); }
    void vsp(Graphics2D g, Color c, boolean ht, double... xy) {
        Path2D q = new Path2D.Double();
        q.moveTo(xy[0], xy[1]);
        for (int i = 2; i < xy.length; i += 2) q.lineTo(xy[i], xy[i + 1]);
        q.closePath();
        vsh(g, q, c, ht);
    }
    void vLimb(Graphics2D g, double x1, double y1, double x2, double y2, double w, Color c) {
        Line2D l = new Line2D.Double(x1, y1, x2, y2);
        if (!figLod) {
            g.setColor(tint(c, 0.62));
            g.setStroke(new BasicStroke((float) (w + 2.4), BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            g.draw(l);
        }
        g.setColor(c);
        g.setStroke(new BasicStroke((float) w, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g.draw(l);
        g.setStroke(new BasicStroke(1));
    }
    void vLeg(Graphics2D g, double hx, double off, double y0, double y1, double w0, double w1, Color c, boolean ht) {
        vsp(g, c, ht, hx - w0 / 2, y0, hx + w0 / 2, y0, hx + off + w1 / 2, y1, hx + off - w1 / 2, y1);
    }

    /** gm: 0 shirt, 3 blazer, 6 uniform, 8 patterned shirt.  lower: 0 trousers, 1 shorts, 2 knee skirt, 5 long skirt.
     *  hs: 0 short hair, 1 bald, 2 cap, 3 long, 4 bun, 5 ponytail, 6 straw hat, 7 tourist hat, 8 headscarf, 9 police cap.
     *  acc: 1 backpack, 2 briefcase, 3 basket, 4 goods box + strap, 5 camera + sunglasses. */
    void vecFigure(Graphics2D g, boolean fem, Color skin, Color hair, int hs, Color top, Color bot, int gm, int lower, Color shoe,
                   int acc, double sw, boolean talk, boolean wave, boolean ht, boolean slip) {
        long ms = System.currentTimeMillis();
        Color skinD = tint(skin, 0.84), white = new Color(246, 246, 248);
        double sh = fem ? 21 : 25, hip = fem ? 18 : 17;
        double l1 = sw * 9, l2 = -sw * 9;
        g.setColor(new Color(0, 0, 0, 50));
        g.fill(new Ellipse2D.Double(-44, -8, 88, 16));
        // ---- behind the body
        if (acc == 1) vsr(g, -sh - 6, -182, 2 * sh + 12, 74, 18, new Color(214, 70, 64), ht);
        if (hs == 3) vsr(g, -17, -237, 34, 80, 16, hair, ht);
        // ---- legs
        boolean skirtL = lower == 2 || lower == 5;
        if (lower == 5) {
            // hidden by the long skirt
        } else if (skirtL) {
            vLeg(g, -8, l1 * 0.5, -70, -10, 14, 11, skin, ht);
            vLeg(g, 8, l2 * 0.5, -70, -10, 14, 11, skin, ht);
        } else if (lower == 1) {
            vLeg(g, -8.5, l1 * 0.5, -66, -10, 14, 11, skin, ht);
            vLeg(g, 8.5, l2 * 0.5, -66, -10, 14, 11, skin, ht);
            vLeg(g, -8.5, l1 * 0.2, -112, -62, 18, 17, bot, ht);
            vLeg(g, 8.5, l2 * 0.2, -112, -62, 18, 17, bot, ht);
        } else {
            vLeg(g, -8.5, l1 * 0.5, -112, -10, 18, 13, bot, ht);
            vLeg(g, 8.5, l2 * 0.5, -112, -10, 18, 13, bot, ht);
        }
        // ---- shoes / slippers
        double fx1 = -8.5 + l1 * 0.5, fx2 = 8.5 + l2 * 0.5;
        if (slip) {
            vso(g, fx1 - 7, -5, 17, 5, shoe, false);
            vso(g, fx2 - 7, -5, 17, 5, shoe, false);
        } else {
            vso(g, fx1 - 9, -10, 22, 10, shoe, ht);
            vso(g, fx2 - 9, -10, 22, 10, shoe, ht);
        }
        // ---- torso
        Path2D torso = new Path2D.Double();
        if (fem) {
            torso.moveTo(-sh, -180); torso.quadTo(0, -187, sh, -180);
            torso.lineTo(sh - 4, -138); torso.lineTo(hip, -110); torso.lineTo(-hip, -110); torso.lineTo(-sh + 4, -138);
        } else {
            torso.moveTo(-sh, -178); torso.quadTo(0, -188, sh, -178);
            torso.lineTo(sh - 2, -112); torso.lineTo(-sh + 2, -112);
        }
        torso.closePath();
        vsh(g, torso, top, ht);
        if (lower == 0 || lower == 1) {                     // belt
            vsr(g, -hip - 1, -116, 2 * hip + 2, 6, 3, new Color(36, 30, 34), false);
            if (!fem) vsr(g, -4, -116, 8, 6, 2, new Color(214, 184, 90), false);
        }
        // skirt / dress
        if (lower == 2) {
            vsp(g, bot, ht, -hip, -114, hip, -114, hip + 15 + l2 * 0.1, -56, -hip - 15 + l1 * 0.1, -56);
        } else if (lower == 5) {
            vsp(g, bot, ht, -hip, -114, hip, -114, hip + 24, -14, -hip - 24, -14);
        }
        // garment details
        if (gm == 3) {                                       // blazer: white shirt, lapels, tie
            vsp(g, white, false, -9, -184, 9, -184, 0, -140);
            if (!fem) vsp(g, new Color(200, 50, 60), false, -2.5, -180, 2.5, -180, 3.5, -150, 0, -142, -3.5, -150);
            vsp(g, tint(top, 1.16), ht, -sh, -176, -9, -184, 0, -140, -sh + 8, -118);
            vsp(g, tint(top, 1.16), ht, sh, -176, 9, -184, 0, -140, sh - 8, -118);
        } else if (gm == 6) {                                // uniform: collar, badge, pocket
            vsp(g, white, false, -10, -184, -1, -184, -6, -170);
            vsp(g, white, false, 10, -184, 1, -184, 6, -170);
            g.setColor(new Color(220, 184, 70));
            g.fill(new Ellipse2D.Double(7, -160, 9, 9));
            vsr(g, -18, -160, 11, 12, 2, tint(top, 1.18), false);
        } else if (gm == 8) {                                // loud pattern
            g.setColor(new Color(255, 255, 255, 120));
            for (int a = -16; a <= 16; a += 11) for (int b2 = -172; b2 <= -122; b2 += 12) g.fill(new Ellipse2D.Double(a - 2.5, b2, 6, 6));
        } else {                                             // simple collar / neckline
            if (fem) vsp(g, skin, false, -8, -184, 8, -184, 0, -170);
            else {
                vsp(g, tint(top, 1.2), false, -8, -184, -1, -184, -5, -172);
                vsp(g, tint(top, 1.2), false, 8, -184, 1, -184, 5, -172);
            }
        }
        if (acc == 5) {                                      // camera on chest
            vsr(g, -9, -150, 18, 12, 3, new Color(40, 40, 48), false);
            g.setColor(new Color(150, 170, 190));
            g.fill(new Ellipse2D.Double(-3.5, -148, 7, 7));
        }
        // neck
        vsr(g, -6, -204, 12, 25, 5, skinD, false);           // runs up under the head so the neck stays connected
        // ---- arms
        boolean longSleeve = gm == 3 || gm == 6;
        Color sleeve = top;
        double sx = sh - 2;
        if (!figNoLeftArm) {
            double hx = -sx - 5 - sw * 5, hy = -98;
            vLimb(g, -sx, -176, -sx - 4, -138, 12, sleeve);
            vLimb(g, -sx - 4, -138, hx, hy, 10, longSleeve ? sleeve : skin);
            vso(g, hx - 4.5, hy - 3, 9, 11, skin, false);
            if (acc == 2) vsr(g, hx - 16, hy + 6, 32, 24, 4, new Color(150, 100, 64), ht);      // briefcase
            if (acc == 3) {                                                                      // bayong basket with produce
                vso(g, hx - 22, hy + 4, 44, 32, new Color(206, 160, 90), ht);
                g.setColor(new Color(110, 180, 80)); g.fill(new Ellipse2D.Double(hx - 14, hy - 2, 13, 13));
                g.setColor(new Color(226, 80, 64)); g.fill(new Ellipse2D.Double(hx + 2, hy, 13, 13));
            }
        }
        if (wave) {
            double wv = Math.sin(ms / 110.0) * 7;
            vLimb(g, sx, -176, sx + 16, -198, 12, sleeve);
            vLimb(g, sx + 16, -198, sx + 14 + wv, -226, 10, longSleeve ? sleeve : skin);
            vso(g, sx + 9.5 + wv, -238, 9, 11, skin, false);
        } else if (!figNoRightArm) {
            double hx = sx + 5 + sw * 5, hy = -98;
            if (acc == 4) {                                                                      // goods box on a strap
                g.setColor(new Color(120, 84, 56));
                g.setStroke(new BasicStroke(3.4f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
                g.draw(new Line2D.Double(-sh + 4, -182, sh - 2, -112));
                g.setStroke(new BasicStroke(1));
            }
            vLimb(g, sx, -176, sx + 4, -138, 12, sleeve);
            vLimb(g, sx + 4, -138, hx, hy, 10, longSleeve ? sleeve : skin);
            vso(g, hx - 4.5, hy - 3, 9, 11, skin, false);
            if (acc == 4) {
                vsr(g, hx - 6, hy - 22, 44, 34, 4, new Color(80, 190, 130), ht);
                vsr(g, hx + 2, hy - 14, 28, 9, 2, new Color(250, 244, 230), false);
            }
        }
        // ---- head
        double cy = -215;
        vso(g, -16.5, cy - 5, 5, 10, skinD, false);
        vso(g, 11.5, cy - 5, 5, 10, skinD, false);
        vso(g, -13, cy - 19, 26, 38, skin, ht);
        // hair / hats
        switch (hs) {
            case 1: g.setColor(new Color(255, 255, 255, 80)); g.fill(new Ellipse2D.Double(-8, cy - 17, 11, 6)); break;
            case 2:
                vsh(g, new Arc2D.Double(-15, cy - 23, 30, 28, 0, 180, Arc2D.CHORD), new Color(40, 90, 200), ht);
                vsr(g, -15, cy - 8, 30, 5, 3, new Color(28, 62, 150), false);
                break;
            case 3:
                vsh(g, new Arc2D.Double(-15, cy - 23, 30, 30, 0, 180, Arc2D.CHORD), hair, ht);
                vsr(g, -15, cy - 12, 5, 26, 3, hair, false);
                vsr(g, 10, cy - 12, 5, 26, 3, hair, false);
                break;
            case 4:
                vsh(g, new Arc2D.Double(-15, cy - 23, 30, 30, 0, 180, Arc2D.CHORD), hair, ht);
                vso(g, -8, cy - 31, 16, 14, hair, ht);
                break;
            case 5:
                vsh(g, new Arc2D.Double(-15, cy - 23, 30, 30, 0, 180, Arc2D.CHORD), hair, ht);
                vsr(g, 12, cy - 12, 9, 34, 4, hair, ht);
                break;
            case 6:
                vso(g, -34, cy - 15, 68, 14, new Color(214, 172, 84), ht);
                vsh(g, new Arc2D.Double(-17, cy - 36, 34, 40, 0, 180, Arc2D.CHORD), new Color(226, 190, 104), ht);
                break;
            case 7:
                vso(g, -32, cy - 14, 64, 13, new Color(244, 216, 140), ht);
                vsr(g, -16, cy - 30, 32, 20, 10, new Color(244, 216, 140), ht);
                g.setColor(new Color(226, 80, 70)); g.fill(new Rectangle2D.Double(-16, cy - 17, 32, 5));
                break;
            case 8:
                vsh(g, new Arc2D.Double(-16, cy - 24, 32, 30, 0, 180, Arc2D.CHORD), new Color(226, 120, 60), ht);
                vso(g, 5, cy - 30, 12, 12, new Color(226, 120, 60), ht);
                break;
            case 9:
                vsh(g, new Arc2D.Double(-16, cy - 26, 32, 30, 0, 180, Arc2D.CHORD), new Color(34, 52, 110), ht);
                vsr(g, -18, cy - 10, 36, 6, 3, new Color(20, 36, 80), false);
                g.setColor(new Color(220, 184, 70)); g.fill(new Ellipse2D.Double(-3.5, cy - 21, 7, 7));
                break;
            default:
                vsh(g, new Arc2D.Double(-15, cy - 23, 30, 28, 5, 170, Arc2D.CHORD), hair, ht);
                vsr(g, -15, cy - 12, 4, 10, 2, hair, false);
                vsr(g, 11, cy - 12, 4, 10, 2, hair, false);
        }
        // face
        int ey = (int) cy - 1;
        if (acc == 5) {
            vsr(g, -12, ey - 4, 11, 7, 3, new Color(24, 24, 30), false);
            vsr(g, 1, ey - 4, 11, 7, 3, new Color(24, 24, 30), false);
            g.setColor(new Color(24, 24, 30)); g.fill(new Rectangle2D.Double(-2, ey - 3, 4, 2));
        } else {
            g.setColor(white);
            g.fill(new Ellipse2D.Double(-10, ey - 3, 8, 5.5));
            g.fill(new Ellipse2D.Double(2, ey - 3, 8, 5.5));
            g.setColor(new Color(60, 40, 30));
            g.fill(new Ellipse2D.Double(-8, ey - 3, 4.4, 5.2));
            g.fill(new Ellipse2D.Double(3.6, ey - 3, 4.4, 5.2));
            g.setColor(new Color(20, 16, 18));
            g.fill(new Ellipse2D.Double(-7, ey - 2, 2.4, 3));
            g.fill(new Ellipse2D.Double(4.6, ey - 2, 2.4, 3));
            g.setColor(hs == 1 || hs == 2 || hs >= 6 ? new Color(50, 38, 36) : hair);
            g.setStroke(new BasicStroke(fem ? 1.4f : 2f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            g.draw(new Line2D.Double(-11, ey - 7, -3, ey - 8));
            g.draw(new Line2D.Double(3, ey - 8, 11, ey - 7));
            if (fem) {                                       // lashes
                g.draw(new Line2D.Double(-10, ey - 3, -12, ey - 4));
                g.draw(new Line2D.Double(10, ey - 3, 12, ey - 4));
            }
            g.setStroke(new BasicStroke(1));
        }
        g.setColor(tint(skin, 0.7));                         // nose
        g.setStroke(new BasicStroke(1.3f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g.draw(new Line2D.Double(0, ey + 2, -1.5, ey + 8));
        g.draw(new Line2D.Double(-1.5, ey + 8, 1.5, ey + 8.5));
        g.setStroke(new BasicStroke(1));
        Color lip = stMix(skin, fem ? new Color(200, 60, 80) : new Color(160, 80, 76), fem ? 0.7 : 0.5);
        if (talk && (ms / 190) % 2 == 0) {
            g.setColor(new Color(120, 34, 44));
            g.fill(new Ellipse2D.Double(-4.5, ey + 12, 9, 7));
            g.setColor(new Color(236, 110, 120));
            g.fill(new Ellipse2D.Double(-2.5, ey + 16, 5, 3));
        } else {
            g.setColor(lip);
            g.fill(new RoundRectangle2D.Double(-4.5, ey + 12.5, 9, 3.6, 3.6, 3.6));
        }
    }

    // ================================================================ passenger sprites (hand-built art, atlases live in PaxData)
    // Each atlas is 12 frames x 4 layer rows (static, skin, shirt, hair). Skin / shirt / hair rows are grey and get tinted per passenger.
    static final String[] PAX_ID = {"estudyante_girl", "estudyante_boy", "empleyado_man", "empleyado_woman", "mamimili_woman", "mamimili_uncle", "mamimili_elder", "turista_man", "turista_woman", "tindero"};
    static final int PAX_NF = 12, PX_IDLE0 = 0, PX_IDLE1 = 1, PX_WALK = 2, PX_WALKF = 6, PX_SIT = 10, PX_SITNL = 11;
    static final double PAX_RES = 1.8;                                   // atlas pixels per drawing unit
    static final int PAX_FW = 216, PAX_FH = 324, PAX_FOOT_X = 108, PAX_FOOT_Y = 302;
    static final boolean[] PAX_TINT_SHIRT = {false, false, true, true, true, true, true, true, true, true};
    static final int[] PAX_DEF_SHIRT = {16316666, 16316666, 7247565, 12870276, 9866314, 9847392, 15504986, 3975344, 16761926, 4621000};
    static final boolean[] PAX_GRAY_HAIR = {false, false, false, false, false, true, true, false, false, false};
    final BufferedImage[] paxAtlas = new BufferedImage[PAX_ID.length];
    final boolean[] paxTried = new boolean[PAX_ID.length];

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

    BufferedImage paxAtlasOf(int ch) {
        if (!paxTried[ch]) {
            paxTried[ch] = true;
            try {
                StringBuilder sb = new StringBuilder();
                for (String s : PaxData.P[ch]) sb.append(s);
                BufferedImage im = javax.imageio.ImageIO.read(new java.io.ByteArrayInputStream(java.util.Base64.getDecoder().decode(sb.toString())));
                if (im != null && im.getWidth() == PAX_FW * PAX_NF && im.getHeight() == PAX_FH * 4) paxAtlas[ch] = im;
            } catch (Exception e) { paxAtlas[ch] = null; }
        }
        return paxAtlas[ch];
    }

    static BufferedImage paxTint(BufferedImage atlas, int frame, int row, Color c) {
        int[] px = atlas.getRGB(frame * PAX_FW, row * PAX_FH, PAX_FW, PAX_FH, null, 0, PAX_FW);
        int cr = c.getRed(), cg = c.getGreen(), cb = c.getBlue();
        for (int i = 0; i < px.length; i++) {
            int p = px[i], a = p >>> 24;
            if (a == 0) continue;
            int v = (p >> 8) & 255;
            px[i] = (a << 24) | ((v * cr / 255) << 16) | ((v * cg / 255) << 8) | (v * cb / 255);
        }
        BufferedImage im = new BufferedImage(PAX_FW, PAX_FH, BufferedImage.TYPE_INT_ARGB);
        im.setRGB(0, 0, PAX_FW, PAX_FH, px, 0, PAX_FW);
        return im;
    }

    static BufferedImage paxHalve(BufferedImage s) {
        BufferedImage d = new BufferedImage(Math.max(1, s.getWidth() / 2), Math.max(1, s.getHeight() / 2), BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = d.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
        g.drawImage(s, 0, 0, d.getWidth(), d.getHeight(), null);
        g.dispose();
        return d;
    }

    /** One tinted frame, placed in an image with the same size and foot anchor as the old painted figures (so nothing else changes). */
    BufferedImage paxSprite(int ch, int frame, Color skin, Color shirt, Color hair, boolean flip, boolean small) {
        BufferedImage atlas = paxAtlasOf(ch);
        BufferedImage fr = new BufferedImage(PAX_FW, PAX_FH, BufferedImage.TYPE_INT_ARGB);
        Graphics2D fg = fr.createGraphics();
        fg.drawImage(paxTint(atlas, frame, 1, skin), 0, 0, null);
        fg.drawImage(paxTint(atlas, frame, 2, PAX_TINT_SHIRT[ch] ? shirt : new Color(PAX_DEF_SHIRT[ch])), 0, 0, null);
        fg.drawImage(paxTint(atlas, frame, 3, hair), 0, 0, null);
        fg.drawImage(atlas.getSubimage(frame * PAX_FW, 0, PAX_FW, PAX_FH), 0, 0, null);
        fg.dispose();
        double res = small ? 0.6 : 1.5;
        double sf = 1.4726 * res / PAX_RES, ax = PAX_FOOT_X, ay = PAX_FOOT_Y;     // a drawn figure is ~146 units tall, the old ones ~215
        BufferedImage cur = fr;
        while (sf < 0.5) { cur = paxHalve(cur); sf *= 2; ax /= 2; ay /= 2; }
        BufferedImage im = new BufferedImage((int) (NPC_W * res), (int) (NPC_H * res), BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = im.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BICUBIC);
        g.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY);
        AffineTransform at = new AffineTransform();
        at.translate(NPC_OX * res, NPC_OY * res);
        if (flip) at.scale(-1, 1);
        at.scale(sf, sf);
        at.translate(-ax, -ay);
        g.drawImage(cur, at, null);
        g.dispose();
        return im;
    }

    // ================================================================ NPC illustration (cached sprites)
    // Every character is painted once into a small sprite (soft gradients, clean outline, simple face) and then re-used,
    // so even a crowded street costs a handful of drawImage calls instead of hundreds of shape fills.
    static final int NPC_W = 150, NPC_H = 250, NPC_OX = 75, NPC_OY = 238;
    final Map<Long, BufferedImage> npcCache = new HashMap<>();

    BufferedImage npcSprite(Color skin, Color shirt, int st, int pose, boolean small) {
        int pc = paxChar(st, skin, shirt);
        if (pc >= 0 && paxAtlasOf(pc) != null) {
            pose &= ~(4 | 8);                                   // the drawn sprites have no talk / wave frames
            if ((pose & 64) == 0) pose &= ~3;
            long pk = (1L << 62) | ((((long) skin.getRGB() & 0xffffff) * 31 + (shirt.getRGB() & 0xffffff)) * 8209 + (long) st * 2048 + pose) * 2 + (small ? 1 : 0);
            BufferedImage pim = npcCache.get(pk);
            if (pim != null) return pim;
            int h = ((shirt.getRGB() * 31) ^ (skin.getRGB() * 7)) & 0x7fffffff;
            int frame; boolean flip = false;
            if ((pose & 32) != 0) frame = (pose & 16) != 0 ? PX_SITNL : PX_SIT;
            else if ((pose & 64) != 0) {
                int w = pose & 3;
                if ((pose & 768) == 0) frame = PX_WALKF + w; else { frame = PX_WALK + w; flip = (pose & 512) != 0; }
            } else frame = (pose & 128) != 0 ? PX_IDLE1 : PX_IDLE0;
            Color hair = PAX_GRAY_HAIR[pc] ? new Color(196, 196, 202) : HAIRS[h % 4];
            pim = paxSprite(pc, frame, skin, shirt, hair, flip, small);
            if (npcCache.size() > 600) npcCache.clear();
            npcCache.put(pk, pim);
            return pim;
        }
        long key = (((long) skin.getRGB() & 0xffffff) * 31 + (shirt.getRGB() & 0xffffff)) * 131 + ((long) st * 128 + pose) * 2 + (small ? 1 : 0);
        BufferedImage im = npcCache.get(key);
        if (im != null) return im;
        double res = small ? 0.6 : 1.5;
        im = new BufferedImage((int) (NPC_W * res), (int) (NPC_H * res), BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = im.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_STROKE_CONTROL, RenderingHints.VALUE_STROKE_PURE);
        g.scale(res, res);
        g.translate(NPC_OX, NPC_OY);
        paintNpc(g, skin, shirt, st, pose);
        g.dispose();
        if (npcCache.size() > 600) npcCache.clear();
        npcCache.put(key, im);
        return im;
    }

    void limb(Graphics2D g, Color c, double x0, double y0, double x1, double y1, double w) {
        g.setStroke(new BasicStroke((float) (w + 2.6), BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g.setColor(shade(c, 0.6));
        g.draw(new Line2D.Double(x0, y0, x1, y1));
        g.setStroke(new BasicStroke((float) w, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g.setColor(c);
        g.draw(new Line2D.Double(x0, y0, x1, y1));
        g.setStroke(new BasicStroke((float) (w * 0.35), BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g.setColor(new Color(255, 255, 255, 40));
        g.draw(new Line2D.Double(x0 - w * 0.18, y0, x1 - w * 0.18, y1));
        g.setStroke(new BasicStroke(1));
    }

    void shape(Graphics2D g, Shape s, Color c) {
        Rectangle2D b = s.getBounds2D();
        g.setPaint(new GradientPaint((float) b.getMinX(), (float) b.getMinY(), lit(c, 1.08), (float) b.getMaxX(), (float) b.getMaxY(), shade(c, 0.86)));
        g.fill(s);
        g.setPaint(null);
        g.setColor(shade(c, 0.58));
        g.setStroke(new BasicStroke(1.7f));
        g.draw(s);
        g.setStroke(new BasicStroke(1));
    }

    /** Paints one character facing the viewer. Feet at (0,0), about 215 units tall. pose = walk frame (0-3) | 4 talking | 8 waving. */
    void paintNpc(Graphics2D g, Color skin, Color shirt, int st, int pose) {
        int h = ((shirt.getRGB() * 31) ^ (skin.getRGB() * 7)) & 0x7fffffff;
        boolean fem = femOf(shirt, skin);
        int walk = pose & 3;
        boolean talk = (pose & 4) != 0, wave = (pose & 8) != 0, noL = (pose & 16) != 0, seated = (pose & 32) != 0;
        double ph = walk == 1 ? 1 : walk == 3 ? -1 : 0;           // stride
        boolean elder = st == ST_MARKET || h % 7 == 0;
        Color hair = elder ? new Color(196, 196, 202) : HAIRS[h % 4];
        Color skinD = shade(skin, 0.86);
        Color top = shirt, bot = PANTS[h % 4], shoe = new Color(70, 60, 62);
        boolean skirt = false, dress = false, shorts = false, apron = false, tie = false, lanyard = false, pack = false, hat = false, cap = false, cop = st == 2;
        boolean longSleeve = false;
        if (st == ST_STUDENT) {
            top = new Color(248, 248, 250); pack = true; shoe = new Color(246, 246, 250);
            skirt = fem && (h & 2) != 0;
            bot = skirt ? new Color(146, 50, 70) : new Color(46, 66, 120);
        } else if (st == ST_OFFICE) {
            lanyard = true; tie = !fem; bot = new Color(52, 56, 74); skirt = fem; shoe = new Color(32, 30, 36);
        } else if (st == ST_MARKET) {
            dress = true; top = new Color(236, 150, 90); shoe = new Color(226, 96, 104);
        } else if (st == ST_TOURIST) {
            shorts = true; bot = new Color(232, 220, 190); cap = true; shoe = new Color(130, 90, 64);
        } else if (st == ST_VENDOR) {
            apron = true; hat = true; bot = new Color(70, 92, 134); shoe = new Color(66, 150, 200);
        } else if (cop) {
            top = new Color(40, 66, 140); bot = new Color(26, 40, 84); shoe = new Color(20, 20, 26); cap = true; longSleeve = true;
        } else {
            if (fem && h % 3 == 0) dress = true;
            else if (h % 5 == 0) shorts = true;
            pack = h % 4 == 1;
        }
        // ---- back hair
        boolean longHair = fem && !elder && (h % 3 != 2);
        if (longHair && !hat && !cap) shape(g, new RoundRectangle2D.Double(-22, -216, 44, 80, 30, 30), hair);
        // ---- legs
        double lx = seated ? 15 : 9, hipY = seated ? -54 : -100;
        double stride = 9 * ph;
        double[][] foot = {{-lx - stride * 0.6, -8}, {lx + stride * 0.6, -8}};
        for (int s = 0; s < 2; s++) {
            double fx = foot[s][0], fy = s == 0 ? -8 - (ph > 0 ? 4 : 0) : -8 - (ph < 0 ? 4 : 0);
            double kx = fx * 0.9, ky = -54;
            if (!(skirt || dress || shorts)) limb(g, bot, (s == 0 ? -lx : lx), hipY, fx, fy, 19);
            else {
                limb(g, skin, (s == 0 ? -lx * 0.9 : lx * 0.9), hipY, fx, fy, 15);
                if (shorts) limb(g, bot, (s == 0 ? -lx : lx), hipY, kx, -78, 20);
            }
            shape(g, new Ellipse2D.Double(fx - 12 + (s == 0 ? -2 : 2), fy - 3, 26, 13), shoe);
            g.setColor(new Color(255, 255, 255, 70));
            g.fill(new Ellipse2D.Double(fx - 8 + (s == 0 ? -2 : 2), fy - 1, 12, 4));
        }
        if (seated) g.translate(0, 46);
        // ---- torso
        Path2D.Double torso = new Path2D.Double();
        torso.moveTo(-26, -160); torso.curveTo(-28, -150, -22, -125, -21, -104);
        torso.lineTo(21, -104); torso.curveTo(22, -125, 28, -150, 26, -160);
        torso.curveTo(18, -168, -18, -168, -26, -160);
        torso.closePath();
        if (dress) {
            Color dc = top;
            Path2D.Double d = new Path2D.Double(torso);
            d.append(new Path2D.Double(new Polygon(new int[]{-21, 21, 34, -34}, new int[]{-110, -110, -62, -62}, 4)), false);
            shape(g, d, dc);
            g.setColor(new Color(255, 255, 255, 120));
            for (int i = 0; i < 9; i++) g.fill(new Ellipse2D.Double(-24 + (i * 37 % 48), -150 + (i * 23 % 86), 5, 5));
        } else {
            shape(g, torso, top);
            if (skirt) shape(g, new Polygon(new int[]{-22, 22, 30, -30}, new int[]{-108, -108, -66, -66}, 4), bot);
            else if (!shorts) { g.setColor(shade(bot, 0.9)); g.fill(new RoundRectangle2D.Double(-21, -108, 42, 9, 4, 4)); }
        }
        if (apron) { shape(g, new RoundRectangle2D.Double(-17, -134, 34, 58, 10, 10), new Color(246, 238, 218)); g.setColor(new Color(230, 150, 70)); g.fill(new RoundRectangle2D.Double(-9, -112, 18, 14, 4, 4)); }
        if (cop) { g.setColor(new Color(250, 210, 70)); g.fillOval(8, -148, 7, 7); g.setColor(new Color(240, 240, 250)); g.fillRect(-21, -112, 42, 4); }
        if (st == ST_STUDENT && !skirt) { g.setColor(new Color(46, 66, 120)); g.fillRect(-21, -106, 42, 4); }
        // collar / neckline
        g.setColor(shade(top, 0.72));
        g.fill(new Polygon(new int[]{-9, 0, 9, 6, 0, -6}, new int[]{-166, -150, -166, -168, -158, -168}, 6));
        if (tie) { g.setColor(new Color(180, 44, 56)); g.fill(new Polygon(new int[]{-3, 3, 5, 0, -5}, new int[]{-156, -156, -128, -120, -128}, 5)); }
        if (lanyard) { g.setColor(new Color(40, 110, 190)); g.setStroke(new BasicStroke(2f)); g.draw(new Line2D.Double(-8, -165, 0, -126)); g.draw(new Line2D.Double(8, -165, 0, -126)); g.setStroke(new BasicStroke(1)); shape(g, new RoundRectangle2D.Double(-5, -128, 10, 13, 3, 3), new Color(250, 250, 250)); }
        // ---- arms (sleeves + hands)
        Color sleeve = (longSleeve || st == ST_OFFICE && !fem) ? top : top;
        for (int s = 0; s < 2; s++) {
            if (noL && s == 0) continue;
            double dir = s == 0 ? -1 : 1;
            double sx = dir * 27, sy = -156;
            double hx = dir * 33 - dir * stride * 0.0, hy = -104;
            double swing = -dir * 8 * ph;
            double ex = dir * 33, ey = -128;
            if (wave && s == 1) { hx = 40; hy = -206 + (walk % 2) * 8; ex = 40; ey = -170; }
            else hy += Math.abs(swing) * 0.2;
            boolean longS = longSleeve || (st == ST_OFFICE && !fem);
            double sleeveEndX = sx + (hx - sx) * (longS ? 0.9 : 0.42), sleeveEndY = sy + (hy - sy) * (longS ? 0.9 : 0.42);
            if (wave && s == 1) { sleeveEndX = sx + (ex - sx) * 0.6; sleeveEndY = sy + (ey - sy) * 0.6; }
            if (wave && s == 1) {
                limb(g, skin, sx, sy, ex, ey, 11); limb(g, skin, ex, ey, hx, hy, 10);
                limb(g, top, sx, sy, sleeveEndX, sleeveEndY, 14);
            } else {
                limb(g, skin, sx, sy, hx + swing, hy, 11);
                limb(g, top, sx, sy, sleeveEndX + swing * 0.4, sleeveEndY, 14);
            }
            double px = (wave && s == 1) ? hx : hx + swing, py = (wave && s == 1) ? hy : hy;
            shape(g, new Ellipse2D.Double(px - 6, py - 4, 12, 13), skin);
        }
        if (pack) { g.setColor(shade(shirt.equals(top) ? new Color(70, 90, 170) : shirt, 0.9)); g.setStroke(new BasicStroke(5f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            g.draw(new Line2D.Double(-15, -162, -13, -118)); g.draw(new Line2D.Double(15, -162, 13, -118)); g.setStroke(new BasicStroke(1)); }
        // ---- neck + head
        shape(g, new RoundRectangle2D.Double(-6, -176, 12, 14, 6, 6), skin);
        g.setColor(new Color(0, 0, 0, 28)); g.fill(new Ellipse2D.Double(-8, -170, 16, 8));
        Ellipse2D.Double head = new Ellipse2D.Double(-17, -216, 34, 40);
        shape(g, new Ellipse2D.Double(-20, -200, 7, 11), skin);
        shape(g, new Ellipse2D.Double(13, -200, 7, 11), skin);
        g.setPaint(new GradientPaint(-10, -216, lit(skin, 1.12), 10, -176, shade(skin, 0.94)));
        g.fill(head);
        g.setPaint(null);
        g.setColor(shade(skin, 0.6)); g.setStroke(new BasicStroke(1.6f)); g.draw(head); g.setStroke(new BasicStroke(1));
        // face
        g.setColor(new Color(236, 110, 110, 70));
        g.fill(new Ellipse2D.Double(-15, -192, 9, 6)); g.fill(new Ellipse2D.Double(6, -192, 9, 6));
        Color ink = new Color(46, 30, 28);
        g.setColor(ink);
        g.fill(new Ellipse2D.Double(-10.5, -200, 6, 8)); g.fill(new Ellipse2D.Double(4.5, -200, 6, 8));
        g.setColor(Color.WHITE);
        g.fill(new Ellipse2D.Double(-8.5, -199, 2.2, 2.6)); g.fill(new Ellipse2D.Double(6.5, -199, 2.2, 2.6));
        g.setColor(shade(hair, 0.9)); g.setStroke(new BasicStroke(2f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g.draw(new Line2D.Double(-11, -205, -4.5, -206)); g.draw(new Line2D.Double(4.5, -206, 11, -205));
        g.setColor(shade(skin, 0.7)); g.setStroke(new BasicStroke(1.4f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g.draw(new Arc2D.Double(-2.5, -194, 5, 5, 200, 140, Arc2D.OPEN));
        if (talk) { g.setColor(new Color(120, 40, 46)); g.fill(new Ellipse2D.Double(-4, -187, 8, 6)); g.setColor(new Color(240, 130, 130)); g.fill(new Ellipse2D.Double(-2.5, -184, 5, 2.5)); }
        else { g.setColor(new Color(176, 70, 70)); g.draw(new Arc2D.Double(-5, -190, 10, 6, 210, 120, Arc2D.OPEN)); }
        g.setStroke(new BasicStroke(1));
        // ---- front hair, hats
        Path2D.Double fh = new Path2D.Double();
        fh.moveTo(-19, -194); fh.curveTo(-21, -222, 21, -222, 19, -194);
        fh.curveTo(15, -203, 12, -210, 4, -210); fh.curveTo(-6, -207, -13, -203, -19, -194);
        fh.closePath();
        if (!cop && !cap && !hat) {
            shape(g, fh, hair);
            if (fem && (h % 3 == 2)) { shape(g, new Ellipse2D.Double(-8, -229, 16, 14), hair); }                       // bun
            if (longHair) { shape(g, new RoundRectangle2D.Double(-24, -208, 9, 46, 8, 8), hair); shape(g, new RoundRectangle2D.Double(15, -208, 9, 46, 8, 8), hair); }
            if (!fem && h % 5 == 3) { g.setColor(shade(hair, 0.85)); g.fill(new Ellipse2D.Double(-10, -224, 20, 10)); }   // quiff
        } else if (hat) {
            Color straw = new Color(226, 190, 110);
            shape(g, new Ellipse2D.Double(-30, -214, 60, 17), straw);
            shape(g, new Arc2D.Double(-18, -232, 36, 34, 0, 180, Arc2D.CHORD), straw);
            g.setColor(new Color(190, 60, 50)); g.fillRect(-17, -216, 34, 4);
        } else {
            Color cc = cop ? new Color(30, 48, 110) : new Color(236, 90, 80);
            shape(g, new Arc2D.Double(-19, -224, 38, 34, 0, 180, Arc2D.CHORD), cc);
            shape(g, new RoundRectangle2D.Double(-19, -208, 40, 7, 6, 6), shade(cc, 0.9));
            if (cop) { g.setColor(new Color(250, 210, 70)); g.fillOval(-3, -216, 7, 7); }
        }
        if (talk) { g.setColor(new Color(255, 255, 255, 0)); }
    }

    /** Draws a cached, illustrated character. feetY is the ground contact; bob != 0 means walking. */
    void drawFigure(Graphics2D g, double x, double feetY, double sc, Color skin, Color shirt, int style,
                    double bob, boolean talking, boolean waving) {
        long ms = System.currentTimeMillis();
        boolean walking = Math.abs(bob) > 0.001;
        int pose = walking ? (int) ((ms / 140) % 4) : 0;
        if (talking && (ms / 190) % 2 == 0) pose |= 4;
        if (waving) { pose |= 8; pose = (pose & ~3) | (int) ((ms / 260) % 2); }
        if (figNoLeftArm) pose |= 16;
        if (figSeated) pose |= 32;
        // passenger sprites: 64 = walking, 256 / 512 = walking right / left (neither = toward us), 128 = second idle frame
        if (walking && !waving && !figSeated) { pose |= 64; if (figFace > 0) pose |= 256; else if (figFace < 0) pose |= 512; }
        else if (!walking && !figSeated && ((ms + (long) (x * 5)) / 650) % 2 == 1) pose |= 128;
        boolean small = sc < 0.55;
        BufferedImage im = npcSprite(skin, shirt, style, pose, small);
        double res = small ? 0.6 : 1.5;
        double s = sc / res * 1.04;
        AffineTransform at = g.getTransform();
        g.translate(x, feetY - Math.abs(bob));
        g.scale(s, s);
        g.drawImage(im, (int) (-NPC_OX * res), (int) (-NPC_OY * res), null);
        g.setTransform(at);
    }

    /** First-person view from the driver's seat while passengers board or get off at a waiting shed. */

    /** The stop as seen from the driver's seat: sari-sari store, palengke stall or a house at the street corner. */
    void drawSceneStop(Graphics2D g, int sx, int gy, Shed sh) {
        g.setColor(new Color(0, 0, 0, 45));
        g.fillPolygon(new int[]{sx - 108, sx + 112, sx + 190, sx - 40}, new int[]{gy + 4, gy + 4, gy + 26, gy + 26}, 4);
        g.setPaint(texAt(SIDE, sx, gy));
        g.fillRect(sx - 118, gy - 4, 236, 16);
        g.setColor(new Color(0, 0, 0, 50));
        g.fillRect(sx - 118, gy + 10, 236, 3);
        if (sh.kind == 1) {            // ---- sari-sari store
            vfr(g, sx - 106, 232, 212, gy - 236, 6, new Color(250, 222, 150));
            for (int i = 0; i < 12; i++) {
                g.setColor(i % 2 == 0 ? new Color(214, 64, 56) : new Color(248, 246, 238));
                g.fillArc(sx - 112 + i * 19, 236, 19, 30, 180, 180);
                g.fillRect(sx - 112 + i * 19, 224, 19, 24);
            }
            g.setColor(new Color(120, 40, 36));
            g.drawRect(sx - 112, 224, 228, 24);
            vfr(g, sx - 84, 196, 168, 26, 6, new Color(206, 40, 40));
            ctext(g, "SARI-SARI STORE", sx, 216, font(Font.BOLD, 17), new Color(255, 230, 90));
            vfr(g, sx - 90, 276, 180, 48, 4, new Color(60, 56, 70));          // window opening
            g.setColor(new Color(150, 150, 160));
            for (int xx = sx - 84; xx < sx + 88; xx += 10) g.drawLine(xx, 278, xx, 322);
            Color[] sc = {new Color(250, 200, 50), new Color(226, 70, 70), new Color(60, 150, 220), new Color(90, 190, 110), new Color(240, 140, 60)};
            for (int i = 0; i < 16; i++) { g.setColor(sc[i % sc.length]); g.fillRect(sx - 84 + i * 11, 282 + (i % 3) * 3, 8, 12); }          // hanging sachets
            vfr(g, sx - 96, 328, 192, 14, 3, new Color(176, 122, 70));        // counter
            for (int i = 0; i < 7; i++) vfr(g, sx - 90 + i * 26, 312, 16, 18, 3, sc[(i + 2) % sc.length]);   // bottles and cans
            for (int i = 0; i < 3; i++) vfr(g, sx - 96 + i * 30, gy - 36, 26, 30, 3, new Color(214, 64, 56));  // softdrink crates
            vfr(g, sx + 74, gy - 30, 22, 26, 4, new Color(80, 130, 200));
        } else if (sh.kind == 2) {     // ---- palengke stalls
            vfr(g, sx - 112, 216, 224, 28, 6, new Color(250, 236, 200));
            ctext(g, "PALENGKE", sx, 237, font(Font.BOLD, 19), new Color(150, 50, 40));
            for (int st = 0; st < 3; st++) {
                int x0 = sx - 108 + st * 74;
                Color tc = TARPS[(st * 2 + (int) (Math.abs(sh.y) / 80)) % TARPS.length];
                g.setColor(tc);
                g.fillPolygon(new int[]{x0, x0 + 70, x0 + 62, x0 + 8}, new int[]{262, 262, 282, 282}, 4);
                g.setColor(new Color(255, 255, 255, 120));
                for (int xx = x0 + 6; xx < x0 + 64; xx += 12) g.fillRect(xx, 264, 6, 16);
                g.setColor(tint(tc, 0.6));
                g.drawPolygon(new int[]{x0, x0 + 70, x0 + 62, x0 + 8}, new int[]{262, 262, 282, 282}, 4);
                g.setColor(new Color(110, 84, 60));
                g.fillRect(x0 + 8, 282, 4, gy - 292);
                g.fillRect(x0 + 58, 282, 4, gy - 292);
                vfr(g, x0 + 6, gy - 64, 58, 34, 3, new Color(186, 134, 80));
                Color[] pc = {new Color(226, 70, 64), new Color(100, 180, 80), new Color(244, 170, 50), new Color(150, 80, 170)};
                for (int i = 0; i < 5; i++) vfo(g, x0 + 10 + i * 10, gy - 78 + (i % 2) * 4, 13, 13, pc[(i + st) % 4]);
                g.setColor(new Color(120, 190, 90));
                for (int i = 0; i < 4; i++) g.fillRect(x0 + 16 + i * 11, 286, 4, 22);                    // hanging bundles
            }
        } else {                       // ---- house at the corner with a gate and street sign
            vfr(g, sx - 100, 250, 200, gy - 254, 6, new Color(168, 214, 176));
            vfp(g, new Color(200, 84, 70), sx - 118, 252, sx + 118, 252, sx + 84, 206, sx - 84, 206);
            g.setColor(new Color(0, 0, 0, 40));
            for (int xx = sx - 100; xx <= sx + 100; xx += 14) g.drawLine(xx, 208, xx - (xx - sx) / 6, 251);
            vfr(g, sx - 24, 282, 48, gy - 286, 4, new Color(150, 100, 60));      // door
            vfr(g, sx - 88, 276, 44, 40, 4, new Color(160, 210, 236));            // window with grill
            vfr(g, sx + 46, 276, 44, 40, 4, new Color(160, 210, 236));
            g.setColor(new Color(90, 90, 100));
            for (int i = 1; i < 4; i++) { g.drawLine(sx - 88 + i * 11, 276, sx - 88 + i * 11, 316); g.drawLine(sx + 46 + i * 11, 276, sx + 46 + i * 11, 316); }
            g.setColor(new Color(90, 62, 40));
            g.setStroke(new BasicStroke(3));
            for (int xx = sx - 112; xx <= sx + 112; xx += 10) g.drawLine(xx, gy - 44, xx, gy - 4);       // gate fence
            g.drawLine(sx - 112, gy - 40, sx + 112, gy - 40);
            g.setStroke(new BasicStroke(1));
            vfo(g, sx - 106, gy - 70, 28, 26, new Color(80, 170, 90));            // potted plants
            vfo(g, sx + 80, gy - 70, 28, 26, new Color(80, 170, 90));
            g.setColor(new Color(90, 90, 100));
            g.fillRect(sx + 120, 236, 5, gy - 236);
            vfr(g, sx + 96, 236, 54, 18, 3, new Color(40, 130, 76));
            ctext(g, "RIZAL ST.", sx + 123, 249, font(Font.BOLD, 9), Color.WHITE);
        }
        // name plate of the stop
        vfr(g, sx - 52, gy + 14, 104, 14, 5, new Color(255, 255, 255, 210));
        ctext(g, SHED_NAME[sh.kind], sx, gy + 25, font(Font.BOLD, 10), new Color(40, 40, 52));
    }

    void drawSceneShed(Graphics2D g, int sx, int gy, Shed sh) {
        if (sh.kind != 0) { drawSceneStop(g, sx, gy, sh); return; }
        Color roof = sh.roof;
        g.setColor(new Color(0, 0, 0, 55));
        g.fillPolygon(new int[]{sx - 108, sx + 112, sx + 190, sx - 40}, new int[]{gy + 4, gy + 4, gy + 26, gy + 26}, 4);
        g.setPaint(texAt(SIDE, sx, gy));
        g.fillRect(sx - 112, gy - 4, 224, 16);
        g.setColor(new Color(0, 0, 0, 60));
        g.fillRect(sx - 112, gy + 10, 224, 3);
        g.setPaint(new GradientPaint(0, 262, new Color(roof.getRed(), roof.getGreen(), roof.getBlue(), 120), 0, gy,
                new Color(roof.getRed() / 2, roof.getGreen() / 2, roof.getBlue() / 2, 120)));
        g.fillRect(sx - 102, 262, 204, gy - 262);
        g.setColor(new Color(255, 255, 255, 40));
        g.fillPolygon(new int[]{sx - 90, sx - 60, sx - 20, sx - 50}, new int[]{266, 266, gy - 8, gy - 8}, 4);
        g.setColor(new Color(245, 240, 225));
        g.fillRect(sx + 40, 296, 44, 62);
        g.setColor(new Color(210, 70, 60));
        g.fillRect(sx + 44, 300, 36, 22);
        g.setColor(new Color(60, 100, 170));
        g.fillRect(sx + 44, 326, 36, 6);
        g.setColor(new Color(90, 90, 90));
        g.fillRect(sx + 44, 336, 36, 3);
        g.fillRect(sx + 44, 342, 24, 3);
        g.setColor(new Color(60, 60, 66));
        g.fillRect(sx - 90, gy - 40, 5, 38);
        g.fillRect(sx + 82, gy - 40, 5, 38);
        for (int k = 0; k < 3; k++) {
            int by = gy - 62 + k * 7;
            g.setPaint(new GradientPaint(0, by, new Color(166, 116, 70), 0, by + 6, new Color(112, 76, 44)));
            g.fillRect(sx - 94, by, 188, 6);
            g.setColor(new Color(0, 0, 0, 45));
            g.drawLine(sx - 94, by + 6, sx + 94, by + 6);
        }
        for (int sd = -1; sd <= 1; sd += 2) {
            int px = sd < 0 ? sx - 110 : sx + 102;
            g.setPaint(new GradientPaint(px, 0, new Color(130, 132, 140), px + 8, 0, new Color(56, 58, 66)));
            g.fillRect(px, 258, 8, gy - 258);
        }
        int[] rx = {sx - 126, sx + 126, sx + 144, sx - 144}, ry = {226, 226, 262, 262};
        g.setPaint(new GradientPaint(0, 226, roof.brighter(), 0, 262, roof.darker()));
        g.fillPolygon(rx, ry, 4);
        for (int k = -118; k <= 118; k += 12) {
            int dx = k > 0 ? 6 : k < 0 ? -6 : 0;
            g.setColor(new Color(255, 255, 255, 70));
            g.drawLine(sx + k, 228, sx + k + dx, 261);
            g.setColor(new Color(0, 0, 0, 50));
            g.drawLine(sx + k + 3, 228, sx + k + 3 + dx, 261);
        }
        g.setColor(new Color(20, 20, 24));
        g.setStroke(new BasicStroke(3));
        g.drawPolygon(rx, ry, 4);
        g.setStroke(new BasicStroke(1));
        g.setColor(new Color(0, 0, 0, 70));
        g.fillRect(sx - 140, 262, 280, 5);
        g.setPaint(new GradientPaint(0, 262, new Color(0, 0, 0, 70), 0, 300, new Color(0, 0, 0, 0)));
        g.fillRect(sx - 102, 262, 204, 40);
        g.setColor(new Color(0, 0, 0, 60));
        g.fillRoundRect(sx - 70, 241, 144, 22, 8, 8);
        g.setPaint(new GradientPaint(0, 238, Color.WHITE, 0, 258, new Color(210, 212, 218)));
        g.fillRoundRect(sx - 72, 238, 144, 20, 8, 8);
        g.setColor(new Color(60, 60, 70));
        g.drawRoundRect(sx - 72, 238, 144, 20, 8, 8);
        ctext(g, "WAITING SHED", sx, 253, font(Font.BOLD, 13), new Color(30, 30, 40));
        g.setPaint(new GradientPaint(sx + 112, 0, new Color(70, 120, 80), sx + 132, 0, new Color(30, 60, 40)));
        g.fillRoundRect(sx + 112, gy - 38, 20, 36, 6, 6);
        g.setColor(new Color(20, 40, 28));
        g.fillRect(sx + 110, gy - 42, 24, 5);
    }

    void drawFrontCar(Graphics2D g, int x, int y, double k, int variant) {
        int w = (int) (150 * k), h = (int) (100 * k);
        if (w < 4) return;
        Color col = variant == 0 ? new Color(180, 54, 50) : new Color(60, 100, 170);
        g.setColor(new Color(0, 0, 0, 70));
        g.fillOval(x - w / 2 - 2, y - h / 8, w + 4, Math.max(3, h / 4));
        g.setPaint(new GradientPaint(0, y - h, col.brighter(), 0, y, col.darker()));
        g.fillRoundRect(x - w / 2, y - h * 6 / 10, w, h * 6 / 10, 8, 8);
        g.setPaint(new GradientPaint(0, y - h, col.brighter().brighter(), 0, y - h / 2f, col));
        g.fillRoundRect(x - w * 3 / 8, y - h, w * 3 / 4, h * 5 / 10, 8, 8);
        g.setPaint(new GradientPaint(0, y - h * 9 / 10f, new Color(176, 210, 232), 0, y - h / 2f, new Color(40, 64, 92)));
        g.fillRect(x - w * 5 / 16, y - h * 9 / 10, w * 5 / 8, h * 3 / 10);
        int lw = Math.max(2, w / 6), lh = Math.max(2, h / 8);
        g.setColor(new Color(255, 246, 190, 60));
        g.fillOval(x - w / 2 - w / 8, y - h / 2 - h / 6, w / 3, h / 2);
        g.fillOval(x + w / 2 - w / 4, y - h / 2 - h / 6, w / 3, h / 2);
        g.setColor(new Color(255, 246, 190));
        g.fillRoundRect(x - w * 7 / 16, y - h * 4 / 10, lw, lh, 3, 3);
        g.fillRoundRect(x + w * 7 / 16 - lw, y - h * 4 / 10, lw, lh, 3, 3);
        g.setColor(new Color(30, 30, 36));
        g.fillRect(x - w * 3 / 8, y - h / 6, w * 3 / 4, Math.max(2, h / 8));
    }

    void sceneCopCar(Graphics2D g, int x, int y, double t) {
        int w = 170, h = 64;
        g.setColor(new Color(0, 0, 0, 70));
        g.fillOval(x - 90, y + 30, 180, 20);
        g.setPaint(new GradientPaint(0, y - h, new Color(250, 250, 252), 0, y, new Color(190, 194, 204)));
        g.fillRoundRect(x - w / 2, y - h + 14, w, h - 14, 14, 14);
        g.setPaint(new GradientPaint(0, y - h, new Color(240, 244, 250), 0, y - h + 30, new Color(170, 180, 200)));
        g.fillRoundRect(x - 54, y - h, 108, 30, 14, 14);
        g.setPaint(new GradientPaint(0, y - h + 4, new Color(150, 190, 220), 0, y - h + 26, new Color(40, 66, 96)));
        g.fillRoundRect(x - 48, y - h + 4, 96, 22, 8, 8);
        g.setColor(new Color(30, 60, 170));
        g.fillRect(x - w / 2 + 4, y - 22, w - 8, 11);
        ctext(g, "POLISYA", x, y - 13, font(Font.BOLD, 10), Color.WHITE);
        g.setColor(new Color(16, 16, 18));
        g.fillRoundRect(x - 66, y - 8, 28, 22, 8, 8);
        g.fillRoundRect(x + 38, y - 8, 28, 22, 8, 8);
        boolean fl = ((int) (t * 6)) % 2 == 0;
        g.setColor(new Color(60, 60, 70));
        g.fillRoundRect(x - 34, y - h - 8, 68, 9, 4, 4);
        g.setColor(fl ? new Color(255, 50, 50) : new Color(90, 20, 20));
        g.fillRoundRect(x - 32, y - h - 7, 30, 7, 3, 3);
        g.setColor(fl ? new Color(30, 60, 110) : new Color(70, 130, 255));
        g.fillRoundRect(x + 2, y - h - 7, 30, 7, 3, 3);
        g.setPaint(new RadialGradientPaint(new Point2D.Double(x + (fl ? -17 : 17), y - h - 3), 70f, new float[]{0f, 1f},
                new Color[]{fl ? new Color(255, 60, 60, 120) : new Color(80, 140, 255, 120), new Color(0, 0, 0, 0)}));
        g.fillRect(x - 100, y - h - 80, 200, 160);
    }

    void drawScene(Graphics2D g) {
        final int gx = HUD_W, gw = W - HUD_W, cx = gx + gw / 2, hz = 300, gy = 430;
        double t = sceneClock;
        AffineTransform base = g.getTransform();
        g.translate(Math.sin(t * 2.0) * 2, Math.cos(t * 3.1) * 1.5);

        // ---- sky, sun and clouds
        Color s1 = scn == 0 ? new Color(110, 190, 250) : scn == 1 ? new Color(135, 165, 205) : new Color(110, 70, 150);
        Color s2 = scn == 0 ? new Color(225, 242, 255) : scn == 1 ? new Color(230, 226, 216) : new Color(255, 170, 90);
        g.setPaint(new GradientPaint(0, -10, s1, 0, hz, s2));
        g.fillRect(gx - 10, -10, gw + 20, hz + 12);
        double sunX = cx + 270;
        int sunY = scn == 2 ? hz - 36 : hz - 140;
        Color sunC = scn == 2 ? new Color(255, 190, 110) : new Color(255, 250, 225);
        g.setPaint(new RadialGradientPaint(new Point2D.Double(sunX, sunY), scn == 2 ? 240f : 160f, new float[]{0f, 0.25f, 1f},
                new Color[]{new Color(255, 255, 240, 235), new Color(sunC.getRed(), sunC.getGreen(), sunC.getBlue(), 120), new Color(sunC.getRed(), sunC.getGreen(), sunC.getBlue(), 0)}));
        g.fillRect(gx - 10, -10, gw + 20, hz + 12);
        g.setColor(scn == 2 ? new Color(255, 190, 150, 90) : new Color(255, 255, 255, scn == 1 ? 120 : 150));
        Random cr = new Random(7 + scn);
        for (int i = 0; i < 8; i++) {
            double cxn = ((cr.nextInt(1300) + t * (3 + i % 3)) % 1300) - 150;
            int cyn = 30 + cr.nextInt(140);
            for (int q = 0; q < 4; q++) g.fillOval((int) cxn + q * 26 - 20, cyn + (q % 2) * 6, 70 + cr.nextInt(40), 26 + cr.nextInt(12));
        }
        // ---- skyline with lit windows, palms in the barangay
        Color bg1 = scn == 0 ? new Color(80, 140, 90) : scn == 1 ? new Color(110, 120, 150) : new Color(70, 50, 100);
        Random sr = new Random(77 + scn);
        g.setColor(mix(bg1, s2, 0.55));
        for (int x = gx - 40; x < gx + gw + 40; x += 52) {
            int bh = 60 + sr.nextInt(110);
            g.fillRect(x, hz - bh, 50, bh + 2);
        }
        for (int x = gx - 10; x < gx + gw + 10; x += 46) {
            int bh = 40 + sr.nextInt(110);
            g.setColor(mix(bg1, s2, 0.2));
            g.fillRect(x, hz - bh, 44, bh + 2);
            for (int wy = hz - bh + 8; wy < hz - 8; wy += 14) {
                for (int wx = x + 6; wx < x + 38; wx += 12) {
                    boolean lit = scn == 2 && sr.nextInt(3) != 0;
                    g.setColor(lit ? new Color(255, 214, 120) : mix(new Color(140, 170, 200), s2, 0.35));
                    g.fillRect(wx, wy, 6, 8);
                }
            }
        }
        if (scn == 0) {
            Random pr = new Random(5);
            for (int i = 0; i < 10; i++) {
                int px = gx + 20 + pr.nextInt(gw - 40), ph2 = 100 + pr.nextInt(70);
                g.setColor(new Color(100, 72, 46));
                g.setStroke(new BasicStroke(5));
                g.drawLine(px, hz + 4, px + 5, hz - ph2);
                g.setStroke(new BasicStroke(1));
                for (int a2 = 0; a2 < 7; a2++) {
                    AffineTransform tt = g.getTransform();
                    g.translate(px + 5, hz - ph2);
                    g.rotate(a2 * 0.9 - 2.7);
                    g.setColor(a2 % 2 == 0 ? new Color(40, 126, 58) : new Color(30, 100, 46));
                    g.fillOval(0, -4, 40, 8);
                    g.setTransform(tt);
                }
            }
        }
        // ---- road, kerbs and ground in true perspective (camera sits in the outer lane, as in the driving view)
        BufferedImage gtex = scn == 0 ? GRASS : scn == 1 ? CONC : DARK;
        g.setPaint(texAt(gtex, 0, 0));
        g.fillRect(gx - 10, hz, gw + 20, H - hz + 10);
        for (int ry = hz + 1; ry < H + 6; ry += 2) {
            double k = (ry - hz) / 58.0;
            double z = 32480.0 / (ry - hz);
            int lw = Math.max(1, (int) (3 * k));
            g.setPaint(texAt(SIDE, 0, 0));
            int a1 = (int) (cx - 458 * k), a2 = (int) (cx - 408 * k);
            g.fillRect(a1, ry, a2 - a1 + 1, 3);
            int b1 = (int) (cx + 72 * k), b2 = (int) (cx + 122 * k);
            g.fillRect(b1, ry, b2 - b1 + 1, 3);
            g.setPaint(texAt(ASPH, 0, 0));
            g.fillRect(a2, ry, b1 - a2 + 1, 3);
            g.setColor(new Color(205, 203, 197));
            g.fillRect((int) (cx - 410 * k), ry, lw, 3);
            g.fillRect((int) (cx + 70 * k), ry, lw, 3);
            g.setColor(new Color(236, 236, 232));
            g.fillRect((int) (cx + 54 * k), ry, lw, 3);
            g.setColor(new Color(255, 205, 40));
            g.fillRect((int) (cx - 172 * k), ry, lw, 3);
            g.fillRect((int) (cx - 164 * k), ry, lw, 3);
            if (((int) (z / 70)) % 2 == 0) {
                g.setColor(new Color(236, 236, 232));
                g.fillRect((int) (cx - 62 * k), ry, lw, 3);
                g.fillRect((int) (cx - 290 * k), ry, lw, 3);
            }
        }
        g.setPaint(new GradientPaint(0, hz, new Color(s2.getRed(), s2.getGreen(), s2.getBlue(), 215), 0, hz + 120, new Color(s2.getRed(), s2.getGreen(), s2.getBlue(), 0)));
        g.fillRect(gx - 10, hz, gw + 20, 124);
        // ---- oncoming traffic far away, driving toward us in its own lanes
        for (int i = 0; i < 2; i++) {
            double z = 2700 - ((t * 420 + i * 1150) % 2400);
            double dyy = 32480.0 / z, k = dyy / 58.0;
            int lane = i == 0 ? -348 : -228;
            drawFrontCar(g, (int) (cx + lane * k), (int) (hz + dyy), k / 3.0, i);
        }
        // ---- the waiting shed (or the police car for a ticket)
        boolean left = sceneShed.left;
        int sx = left ? gx + 170 : gx + gw - 170;
        if (!sceneShed.hidden) {
            drawSceneShed(g, sx, gy, sceneShed);
            List<Waiting> rem = sceneShed.people;
            for (int j = 0; j < rem.size(); j++) {
                Waiting w = rem.get(j);
                drawFigure(g, sx + 70 + j * 30, gy - 6, 0.4, w.skin, w.shirt, w.style, 0, false, false);
            }
        } else {
            sceneCopCar(g, cx - 250, hz + 150, t);
        }

        // dialogue state
        String[] cur = (scenePhase == 1 && sceneIdx < sceneLines.size()) ? sceneLines.get(sceneIdx) : null;
        String full = cur == null ? "" : cur[1];
        int typed = cur == null ? 0 : Math.min(full.length(), (int) (lineT * CPS));
        boolean typing = cur != null && typed < full.length();
        boolean speakingP = cur != null && cur[0].equals("P") && typing;

        // the passengers
        int n = scenePeople.size();
        double dur0 = preDur(), dur2 = postDur();
        for (int i = 0; i < n; i++) {
            Rider rd = scenePeople.get(i);
            double x0 = sx - 45 + i * 45, y0 = gy - 8, s0 = 0.40;
            double xf = cx + (i - (n - 1) / 2.0) * 170, yf = 575, sf = 1.2;
            double x, y, sc, bob = 0;
            int face = 0;
            boolean walkIn = sceneMode != 1, walkOut = sceneMode != 0;
            if (scenePhase == 0) {
                if (walkIn) {
                    double p = ease(phaseT / dur0);
                    x = lerp(x0, xf, p); y = lerp(y0, yf, p); sc = lerp(s0, sf, p);
                    bob = Math.sin(phaseT * 14 + i) * 5 * sc;
                } else {
                    double q = ease(phaseT / dur0);
                    face = -1; x = xf + (1 - q) * (1 - q) * 520; y = yf + (1 - q) * 28; sc = sf * (1 - 0.22 * (1 - q)); bob = Math.sin(phaseT * 14 + i) * 5 * sc;
                }
            } else if (scenePhase == 1) {
                x = xf; y = yf; sc = sf;
            } else if (walkOut) {
                double p = ease(phaseT / dur2);
                x = lerp(xf, x0, p); y = lerp(yf, y0, p); sc = lerp(sf, s0, p);
                bob = Math.sin(phaseT * 14 + i) * 5 * sc;
            } else {
                double q = clamp(phaseT / dur2, 0, 1);
                face = 1; x = xf + q * q * 520; y = yf + q * 28; sc = sf * (1 - 0.22 * q); bob = Math.sin(phaseT * 14 + i) * 5 * sc;
            }
            if (i == 0 && scenePhase == 1 && cur != null && cur[0].equals("P")) continue;     // shown large on the dialogue card instead
            boolean wave = i == 0 && sceneMode != 2 && ((sceneMode == 0 && scenePhase == 0) || (sceneMode == 1 && scenePhase == 1 && sceneIdx == 0));
            figFace = face;
            drawFigure(g, x, y, sc, rd.skin, rd.shirt, rd.style, bob, i == 0 && speakingP, wave);
            figFace = 0;
        }

        drawAmbient(g);
        drawCockpit(g, t, 0);

        // dialogue - soft character card (passenger) / cream speech panel (driver)
        if (cur != null) {
            boolean pas = cur[0].equals("P");
            Rider spk = pas && !scenePeople.isEmpty() ? scenePeople.get(0) : null;
            drawTalk(g, pas, sceneMode == 2 ? "Pulis" : passName(spk), full, typed, typing, spk, sceneShed != null && sceneShed.left);
        }

        // title ribbon
        String title = sceneMode == 0 ? "SAKAY NA!  -  Sakay sa " + SHED_NAME[sceneShed.kind].toLowerCase() : sceneMode == 1 ? "PARA PO!  -  Baba na sa " + SHED_NAME[sceneShed.kind].toLowerCase() : "PULIS!  -  Ticket sa paglabag";
        ctext(g, title, cx, 20, font(Font.BOLD, 15), new Color(255, 210, 60));
        text(g, "ENTER / click = skip", gx + gw - 170, 20, font(Font.PLAIN, 11), new Color(160, 165, 185));

        g.setTransform(base);
    }

    // ================================================================ soft passenger dialogue card
    static final String[] NAMES_F = {"Liza", "Joy", "Aling Nena", "Bea", "Ate Cathy", "Lola Remy", "Angel", "Maricel", "Nanay Fe", "Trixie"};
    static final String[] NAMES_M = {"Marco", "Ramon", "Mang Totoy", "Carlo", "Kuya Ben", "JM", "Rico", "Lolo Islaw", "Paolo", "Tatay Dodong"};

    /** a stable first name for a passenger (cosmetic only - it never touches the passenger logic). */
    String passName(Rider r) {
        if (r == null) return "Pasahero";
        int h = ((r.shirt.getRGB() * 31) ^ r.skin.getRGB()) & 0x7fffffff;
        return femOf(r.shirt, r.skin) ? NAMES_F[h % NAMES_F.length] : NAMES_M[h % NAMES_M.length];
    }

    void drawTalk(Graphics2D g, boolean pas, String name, String full, int typed, boolean typing, Rider rd, boolean shedLeft) {
        drawTalk(g, pas, name, full, typed, typing, rd, shedLeft, false);
    }

    void drawTalk(Graphics2D g, boolean pas, String name, String full, int typed, boolean typing, Rider rd, boolean shedLeft, boolean ask) {
        final Color cream = new Color(250, 241, 228), brown = new Color(112, 62, 52), ink = new Color(66, 40, 36);
        g.setFont(font(Font.BOLD, 20));
        PxFM fm = pfm(g);
        if (!pas) {                                              // the driver talking: one wide cream panel at the bottom
            List<String> lines = wrap(full, fm, W - 260);
            int bw = W - 200, bh = lines.size() * 26 + 52, bx = 100, by = H - 150 - bh + 40;
            g.setColor(new Color(0, 0, 0, 50));
            g.fillRoundRect(bx + 3, by + 6, bw, bh, 30, 30);
            g.setColor(new Color(250, 241, 228, 245));
            g.fillRoundRect(bx, by, bw, bh, 30, 30);
            g.setColor(new Color(255, 255, 255, 160));
            g.setStroke(new BasicStroke(2));
            g.drawRoundRect(bx, by, bw, bh, 30, 30);
            g.setStroke(new BasicStroke(1));
            g.setColor(new Color(214, 150, 40));
            g.fillRoundRect(bx + 22, by - 17, 150, 32, 16, 16);
            text(g, DRV_NAMES[drvSel] + " (ikaw)", bx + 34, by + 5, font(Font.BOLD, 15), new Color(70, 38, 10));
            drawTalkText(g, lines, typed, bx + 26, by + 46, 26, ink);
            if (!typing && (System.currentTimeMillis() / 400) % 2 == 0) text(g, "ENTER >>", bx + bw - 100, by + bh - 14, font(Font.BOLD, 13), new Color(150, 110, 90));
            return;
        }
        int cw = 392, ch = 330, cy = 84;
        int cx0 = shedLeft ? W - cw - 22 : 176;
        // card: frosted street scene behind a soft rounded border
        Shape oldClip = g.getClip();
        RoundRectangle2D card = new RoundRectangle2D.Double(cx0, cy, cw, ch, 30, 30);
        g.setColor(new Color(0, 0, 0, 55));
        g.fill(new RoundRectangle2D.Double(cx0 + 3, cy + 7, cw, ch, 30, 30));
        g.clip(card);
        g.setPaint(new GradientPaint(0, cy, new Color(236, 200, 160, 235), 0, cy + ch, new Color(150, 100, 88, 235)));
        g.fillRect(cx0, cy, cw, ch);
        Random br = new Random(5);
        for (int i = 0; i < 6; i++) {                           // blurred tree/building bokeh
            g.setColor(new Color(120 + br.nextInt(100), 140 + br.nextInt(80), 100 + br.nextInt(60), 70));
            g.fillOval(cx0 + br.nextInt(cw - 60), cy + 20 + br.nextInt(180), 70 + br.nextInt(60), 70 + br.nextInt(60));
        }
        if (rd != null) {
            double bob = Math.sin(uiClock * 2.2) * 0.8;
            g.setColor(new Color(60, 30, 20, 60));
            g.fillOval(cx0 + 30, cy + ch - 24, 120, 18);
            drawFigure(g, cx0 + 88, cy + ch - 12 + bob, 1.25, rd.skin, rd.shirt, rd.style, 0, typing, false);
        }
        g.setClip(oldClip);
        g.setColor(new Color(255, 255, 255, 190));
        g.setStroke(new BasicStroke(2.5f));
        g.draw(card);
        g.setStroke(new BasicStroke(1));
        // name tag + speech bubble
        List<String> lines = wrap(full, fm, 190);
        int bx = cx0 + 160, bw = 216, bh = Math.max(70, lines.size() * 25 + 34), by = cy + 40;
        int nw = Math.max(70, fm.stringWidth(name) + 34);
        g.setColor(cream);
        g.fillRoundRect(bx, by + 6, bw, bh, 28, 28);
        g.fillPolygon(new int[]{bx + 2, bx - 12, bx + 6}, new int[]{by + 30, by + 44, by + 52}, 3);
        g.setColor(brown);
        g.fillRoundRect(bx + 12, by - 22, nw, 34, 17, 17);
        text(g, name, bx + 29, by + 1, font(Font.BOLD, 19), new Color(255, 240, 228));
        drawTalkText(g, lines, typed, bx + 16, by + 38, 25, ink);
        // destination + fare chips (information the passenger already gives in the dialogue / HUD)
        int py = Math.max(by + bh + 22, cy + 190);
        if (rd != null && rd.dest != null) {
            g.setColor(new Color(60, 40, 40, 190));
            g.fillRoundRect(bx, py, bw, 40, 20, 20);
            g.setColor(new Color(244, 190, 60));
            g.fillOval(bx + 12, py + 9, 22, 22);
            g.setColor(new Color(70, 38, 10));
            g.fillOval(bx + 19, py + 16, 8, 8);
            text(g, rd.dest, bx + 46, py + 26, font(Font.BOLD, 17), new Color(255, 244, 230));
        }
        if (rd != null && rd.fare > 0) {
            g.setColor(new Color(60, 40, 40, 190));
            g.fillRoundRect(bx, py + 48, bw, 40, 20, 20);
            g.setColor(new Color(250, 200, 70));
            g.fillOval(bx + 12, py + 57, 22, 22);
            ctext(g, "P", bx + 23, py + 74, font(Font.BOLD, 13), new Color(130, 80, 10));
            text(g, "P" + rd.fare + (rd.disc != 0 ? "  (discount)" : ""), bx + 46, py + 74, font(Font.BOLD, 17), new Color(255, 244, 230));
        }
        if (ask) {
            askAccept.setBounds(cx0 + 18, cy + ch + 12, cw - 36, 40);
            askDecline.setBounds(cx0 + 18, cy + ch + 60, cw - 36, 40);
            boolean s0 = askSel == 0;
            gbutton(g, askAccept, "Sige, sakay na!", s0, s0 ? UI_RED : UI_SKY, 17);
            gbutton(g, askDecline, "Pasensya na, puno na.", !s0, !s0 ? UI_RED : UI_SKY, 17);
            text(g, "Y / ENTER = sakay    N = puno na", cx0 + 36, cy + ch + 124, font(Font.PLAIN, 12), new Color(255, 240, 224));
        } else {
            gbutton(g, new Rectangle(cx0 + 18, cy + ch + 14, cw - 36, 38), typing ? "ENTER - laktawan" : "ENTER - tuloy  >>", false, UI_YEL, 16);
        }
    }

    void drawTalkText(Graphics2D g, List<String> lines, int typed, int x, int y, int lh, Color c) {
        g.setFont(font(Font.BOLD, 20));
        int remain = typed;
        for (int i = 0; i < lines.size(); i++) {
            String l = lines.get(i);
            String part = l.substring(0, Math.max(0, Math.min(l.length(), remain)));
            g.setColor(c);
            ds(g, part, x, y + i * lh);
            remain -= l.length() + 1;
        }
    }

    /** Windshield frame, dashboard, wheel, mirror - shared by the boarding scenes and the POV drive. */
    void drawCockpit(Graphics2D g, double t, double steerAng) {
        final int gx = HUD_W, gw = W - HUD_W, cx = gx + gw / 2;
        double dur2 = postDur();
        // windshield frame + dashboard
        g.setColor(new Color(22, 22, 26));
        g.fillRect(gx - 10, -10, gw + 20, 36);
        g.fillRect(gx - 10, -10, 26, H + 20);
        g.fillRect(gx + gw - 16, -10, 30, H + 20);
        int dy = H - 150;
        g.setPaint(new GradientPaint(0, dy, new Color(52, 52, 60), 0, H, new Color(22, 22, 28)));
        g.fill(new RoundRectangle2D.Double(gx - 10, dy, gw + 20, 170, 40, 40));
        g.setPaint(new GradientPaint(0, dy + 2, new Color(255, 255, 255, 55), 0, dy + 30, new Color(255, 255, 255, 0)));
        g.fillRect(0, dy + 2, W, 28);
        g.setColor(JEEP_ACC[jeepSel]);
        g.fillRect(gx - 10, dy + 6, gw + 20, 5);
        g.setColor(JEEP_COL[jeepSel]);
        g.fillRect(gx - 10, dy + 12, gw + 20, 8);
        if (state != State.PAY) {
        g.setColor(new Color(255, 160, 40));
        g.fillRoundRect(cx + 150, dy + 40, 180, 34, 10, 10);
        ctext(g, SLOGAN_PLATE[accSel[ACC_SLOGAN]], cx + 240, dy + 63, font(Font.BOLD, 17), new Color(60, 30, 0));
        g.setColor(new Color(210, 50, 50));
        g.fillRoundRect(cx + 180, dy + 84, 120, 26, 10, 10);
        ctext(g, "PARA PO", cx + 240, dy + 103, font(Font.BOLD, 15), Color.WHITE);
        }

        // steering wheel + hands
        int wx = cx - 190, wy = H - 50;
        AffineTransform wat = g.getTransform();
        g.rotate(steerAng + Math.sin(t * 1.5) * 0.03, wx, wy);
        g.setColor(new Color(16, 16, 18));
        g.setStroke(new BasicStroke(16));
        g.drawOval(wx - 95, wy - 95, 190, 190);
        g.setColor(new Color(255, 255, 255, 42));
        g.setStroke(new BasicStroke(4));
        g.drawArc(wx - 90, wy - 90, 180, 180, 110, 60);
        g.setColor(new Color(16, 16, 18));
        g.setStroke(new BasicStroke(16));
        g.setStroke(new BasicStroke(10));
        g.drawLine(wx, wy, wx - 85, wy - 8);
        g.drawLine(wx, wy, wx + 85, wy - 8);
        g.drawLine(wx, wy, wx, wy + 90);
        g.fillOval(wx - 24, wy - 24, 48, 48);
        g.setStroke(new BasicStroke(1));
        Color dskin = DRV_SKIN[drvSel];
        g.setColor(new Color(60, 90, 160));
        g.setStroke(new BasicStroke(24, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g.drawLine(wx - 140, H + 10, wx - 86, wy - 30);
        g.drawLine(wx + 140, H + 10, wx + 86, wy - 30);
        g.setStroke(new BasicStroke(1));
        g.setColor(dskin);
        g.fillOval(wx - 102, wy - 50, 32, 32);
        g.fillOval(wx + 70, wy - 50, 32, 32);
        g.setTransform(wat);

        // rear-view mirror: passengers, anyone stepping out behind us, and the police car
        int my = 50;
        if (state != State.PAY) {
            drawMirror(g, cx - 150, my, 300, 130);
            // dangling dash charm (rosary by default)
            drawCharm(g, accSel[ACC_CHARM], cx + 152, my + 10, Math.sin(t * 2.2) * 10, 1.0);
        }

        drawGauges(g, cx);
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


    // ---------------------------------------------------------------- shared UI helpers
    static Color tint(Color c, double f) {
        return new Color(Math.min(255, (int) (c.getRed() * f)), Math.min(255, (int) (c.getGreen() * f)), Math.min(255, (int) (c.getBlue() * f)), c.getAlpha());
    }

    // ---------------------------------------------------------------- Manibela UI theme (palette sampled from the supplied design)
    static final Color UI_NAVY = new Color(0x253859), UI_NAVY_D = new Color(0x1B2942), UI_NAVY_L = new Color(0x34507F),
            UI_CREAM = new Color(0xFFFCF1), UI_SKY = new Color(0xDDEBF8), UI_YEL = new Color(0xF3C430),
            UI_RED = new Color(0xC63E28), UI_RED_D = new Color(0x7A2B1D), UI_BLUE = new Color(0x2A70B6), UI_PILL = new Color(0x2A3E5F);
    static String uiFamily;
    static final Map<Integer, Font> UIF = new HashMap<>();

    static Font uiFont(int size) {
        Font f = UIF.get(size);
        if (f == null) {
            if (uiFamily == null) {
                uiFamily = Font.SANS_SERIF;
                String[] names = GraphicsEnvironment.getLocalGraphicsEnvironment().getAvailableFontFamilyNames();
                outer:
                for (String want : new String[]{"Montserrat ExtraBold", "Montserrat", "Arial Black", "Verdana", "Segoe UI"})
                    for (String n : names) if (n.equalsIgnoreCase(want)) { uiFamily = n; break outer; }
            }
            Map<TextAttribute, Object> m = new HashMap<>();
            m.put(TextAttribute.FAMILY, uiFamily);
            m.put(TextAttribute.WEIGHT, TextAttribute.WEIGHT_EXTRABOLD);
            m.put(TextAttribute.SIZE, (float) size);
            m.put(TextAttribute.TRACKING, 0.05f);
            f = new Font(m);
            UIF.put(size, f);
        }
        return f;
    }

    static double uiW(String s, Font f) {
        return new java.awt.font.TextLayout(s.isEmpty() ? " " : s, f, new java.awt.font.FontRenderContext(null, true, true)).getAdvance();
    }

    static void uiText(Graphics2D g, String s, double cx, double base, Font f, Color c) {
        g.setFont(f);
        g.setColor(c);
        g.drawString(s, (float) (cx - uiW(s, f) / 2), (float) base);
    }

    static final Map<String, Shape> UI_SHAPES = new HashMap<>();

    /** glyph outline at the origin, cached so menus do not rebuild text layouts every frame */
    static Shape uiShape(String s, Font f) {
        String key = f.getFamily() + "|" + f.getSize() + "|" + s;
        Shape sh = UI_SHAPES.get(key);
        if (sh == null) {
            sh = new java.awt.font.TextLayout(s, f, new java.awt.font.FontRenderContext(null, true, true)).getOutline(null);
            UI_SHAPES.put(key, sh);
        }
        return sh;
    }

    static void uiOutline(Graphics2D g, String s, double x, double base, Font f, Color fill, Color edge, float stroke) {
        Shape sh = uiShape(s, f);
        AffineTransform at = g.getTransform();
        g.translate(x, base);
        g.setColor(edge);
        g.setStroke(new BasicStroke(stroke, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g.draw(sh);
        g.setStroke(new BasicStroke(1));
        g.setColor(fill);
        g.fill(sh);
        g.setTransform(at);
    }

    /** MANIBELA wordmark: yellow letters, dark outline, navy underline bar. */
    static void drawLogo(Graphics2D g, int x, int base, int size) {
        Font f = uiFont(size);
        uiOutline(g, "MANIBELA", x, base + 3, f, UI_NAVY_D, UI_NAVY_D, size * 0.17f);
        uiOutline(g, "MANIBELA", x, base, f, UI_YEL, UI_RED_D, size * 0.14f);
        g.setColor(UI_NAVY);
        g.fillRoundRect(x + 4, base + size / 4 + 6, (int) (uiW("MANIBELA", f) * 0.84), Math.max(6, size / 8), 10, 10);
    }

    static void musicPill(Graphics2D g) {
        String s = "M = music";
        Font f = font(Font.BOLD, 12);
        g.setFont(f);
        int w = g.getFontMetrics().stringWidth(s) + 28, x = W - w - 12, y = 10;
        g.setColor(UI_PILL);
        g.fillRoundRect(x, y, w, 24, 24, 24);
        g.setColor(UI_NAVY);
        g.setStroke(new BasicStroke(2f));
        g.drawRoundRect(x, y, w, 24, 24, 24);
        g.setStroke(new BasicStroke(1));
        ctext(g, s, x + w / 2, y + 17, f, UI_CREAM);
    }

    /** navy key-hint pill: yellow key-caps with cream labels */
    static void hintBar(Graphics2D g, String[][] items, int cx, int cy) {
        Font kf = uiFont(11), lf = font(Font.BOLD, 12);
        g.setFont(lf);
        FontMetrics fm = g.getFontMetrics();
        double total = 26;
        for (String[] it : items) total += uiW(it[0], kf) + 18 + 8 + fm.stringWidth(it[1]) + 18;
        total -= 18;
        int h = 32;
        double x = cx - total / 2;
        g.setColor(UI_PILL);
        g.fillRoundRect((int) x, cy - h / 2, (int) total, h, h, h);
        g.setColor(UI_NAVY);
        g.setStroke(new BasicStroke(2f));
        g.drawRoundRect((int) x, cy - h / 2, (int) total, h, h, h);
        g.setStroke(new BasicStroke(1));
        x += 14;
        for (String[] it : items) {
            int kw = (int) uiW(it[0], kf) + 18;
            g.setColor(UI_YEL);
            g.fillRoundRect((int) x, cy - 11, kw, 22, 10, 10);
            uiText(g, it[0], x + kw / 2.0, cy + 4, kf, UI_NAVY);
            x += kw + 8;
            text(g, it[1], (int) x, cy + 4, lf, UI_CREAM);
            x += fm.stringWidth(it[1]) + 18;
        }
    }

    /** yellow pill heading (PILI NG MODE) */
    static void modePill(Graphics2D g, String label, int top) {
        Font f = uiFont(17);
        int w = (int) uiW(label, f) + 56, x = (W - w) / 2, h = 38;
        g.setColor(UI_NAVY);
        g.fillRoundRect(x, top + 4, w, h, 18, 18);
        g.setColor(UI_YEL);
        g.fillRoundRect(x, top, w, h, 18, 18);
        g.setColor(UI_NAVY);
        g.setStroke(new BasicStroke(3f));
        g.drawRoundRect(x, top, w, h, 18, 18);
        g.setStroke(new BasicStroke(1));
        uiText(g, label, W / 2.0, top + 25, f, UI_NAVY);
    }

    void walletPill(Graphics2D g) {
        int x = W - 224, y = 16, w = 208, h = 44;
        g.setColor(UI_NAVY_D);
        g.fillRoundRect(x + 2, y + 4, w, h, 18, 18);
        g.setColor(new Color(0x283851));
        g.fillRoundRect(x, y, w, h, 18, 18);
        g.setColor(UI_CREAM);
        g.setStroke(new BasicStroke(2.5f));
        g.drawRoundRect(x, y, w, h, 18, 18);
        g.setStroke(new BasicStroke(1));
        uiText(g, "WALLET  P" + wallet, x + w / 2.0, y + 29, uiFont(16), UI_CREAM);
    }

    /** cream card with the blue / yellow / red stripe and a navy outline (login form, hub cards) */
    static void uiCard(Graphics2D g, int x, int y, int w, int h, int arc) {
        g.setColor(UI_NAVY);
        g.fillRoundRect(x + 2, y + 6, w, h, arc + 2, arc + 2);
        g.setColor(UI_CREAM);
        g.fillRoundRect(x, y, w, h, arc, arc);
        Shape oc = g.getClip();
        g.clip(new RoundRectangle2D.Double(x, y, w, h, arc, arc));
        g.setColor(UI_BLUE);
        g.fillRect(x, y, w, 5);
        g.setColor(UI_YEL);
        g.fillRect(x, y + 5, w, 5);
        g.setColor(UI_RED);
        g.fillRect(x, y + 10, w, 3);
        g.setClip(oc);
        g.setColor(UI_NAVY);
        g.setStroke(new BasicStroke(3.5f));
        g.drawRoundRect(x, y, w, h, arc, arc);
        g.setStroke(new BasicStroke(1));
    }

    static int uiRole(Color b) {      // 0 = red (primary), 1 = yellow, 2 = sky blue (secondary)
        int r = b.getRed(), gr = b.getGreen(), bl = b.getBlue();
        if (gr > r + 15 && gr > bl + 15) return 0;
        if (r > 170 && gr < 110 && bl < 120) return 0;
        if (r > 190 && gr > 100 && bl < 130) return 1;
        return 2;
    }

    void gpanel(Graphics2D g, int x, int y, int w, int h, int arc, Color top, Color bot, Color border) {
        boolean sel = border.getAlpha() == 255 && border.getRed() > 240 && border.getGreen() > 200 && border.getBlue() < 130;
        int a = Math.max(150, Math.min(top.getAlpha(), 245));
        if (sel) {
            g.setColor(UI_YEL);
            g.fillRoundRect(x - 5, y - 5, w + 10, h + 10, arc + 8, arc + 8);
        }
        g.setColor(UI_NAVY_D);
        g.fillRoundRect(x + 2, y + 5, w, h, arc, arc);
        if (lumOf(top.getRGB()) > 170) g.setPaint(new GradientPaint(0, y, UI_CREAM, 0, y + h, new Color(0xFBE7A6)));   // light cards (licence, ID)
        else g.setPaint(new GradientPaint(0, y, new Color(0x34, 0x50, 0x7F, a), 0, y + h, new Color(0x25, 0x38, 0x59, a)));
        g.fillRoundRect(x, y, w, h, arc, arc);
        g.setColor(UI_NAVY);
        g.setStroke(new BasicStroke(3f));
        g.drawRoundRect(x, y, w, h, arc, arc);
        g.setStroke(new BasicStroke(1));
    }

    void gbutton(Graphics2D g, Rectangle r, String label, boolean sel, Color base, int size) {
        int role = uiRole(base);
        Color fill = role == 0 ? UI_RED : role == 1 ? UI_YEL : UI_SKY;
        Color ink = role == 0 ? UI_CREAM : UI_NAVY;
        int arc = Math.min(20, r.height / 2 + 2);
        if (sel) {
            g.setColor(role == 1 ? UI_CREAM : UI_YEL);
            g.fillRoundRect(r.x - 4, r.y - 3, r.width + 8, r.height + 10, arc + 6, arc + 6);
        }
        g.setColor(UI_NAVY);
        g.fillRoundRect(r.x, r.y + 4, r.width, r.height, arc, arc);
        g.setColor(sel ? tint(fill, 1.05) : fill);
        g.fillRoundRect(r.x, r.y, r.width, r.height, arc, arc);
        g.setColor(UI_NAVY);
        g.setStroke(new BasicStroke(3f));
        g.drawRoundRect(r.x, r.y, r.width, r.height, arc, arc);
        g.setStroke(new BasicStroke(1));
        int sz = size;
        Font f = uiFont(sz);
        while (sz > 9 && uiW(label, f) > r.width - 14) f = uiFont(--sz);
        uiText(g, label, r.x + r.width / 2.0, r.y + r.height / 2.0 + sz * 0.36, f, ink);
    }

    void menuBg(Graphics2D g) {
        sunset.paintCover(g);
        g.setColor(new Color(0x1B, 0x29, 0x42, 150));
        g.fillRect(0, 0, W, H);
    }

    void chip(Graphics2D g, int x, int y, int w, int h, String label, Color c, int size) {
        g.setColor(new Color(0x1B, 0x29, 0x42, 225));
        g.fillRoundRect(x, y, w, h, h, h);
        g.setColor(new Color(c.getRed(), c.getGreen(), c.getBlue(), 55));
        g.fillRoundRect(x, y, w, h, h, h);
        g.setColor(c);
        g.drawRoundRect(x, y, w, h, h, h);
        ctext(g, label, x + w / 2, y + h / 2 + size / 3 + 1, font(Font.BOLD, size), c);
    }

    static Color condColor(int c) {
        switch (c) {
            case C_RAIN: return new Color(120, 190, 255);
            case C_FOG: return new Color(205, 210, 220);
            case C_NIGHT: return new Color(170, 150, 255);
            case C_STORM: return new Color(255, 215, 90);
            default: return new Color(150, 235, 160);
        }
    }

    void stat(Graphics2D g, int x, int w, String label, String val, double frac, Color col, boolean alert) {
        text(g, label, x, 19, font(Font.BOLD, 11), alert ? new Color(255, 150, 120) : new Color(238, 208, 170));
        Font f = font(Font.BOLD, 14);
        g.setFont(f);
        int vw = pfm(g).stringWidth(val);
        text(g, val, x + w - vw, 20, f, alert ? new Color(255, 130, 110) : Color.WHITE);
        bar(g, x, 28, w, 12, frac, col);
    }

    // ---------------------------------------------------------------- weather / road conditions overlay
    void drawWeather(Graphics2D g) {
        int c = curCond;
        if (c == C_CLEAR) return;
        float cx = pov ? W / 2f : (float) (jx - WORLD_DX), cy = pov ? H * 0.66f : JEEP_Y - 90f;
        if (c == C_FOG) {
            g.setPaint(new GradientPaint(0, 0, new Color(222, 228, 235, 225), 0, JEEP_Y + 30, new Color(222, 228, 235, 0)));
            g.fillRect(0, 0, W, H);
            g.setColor(new Color(225, 230, 238, 38));
            g.fillRect(0, 0, W, H);
        }
        if (c == C_NIGHT || c == C_STORM) {
            int a = c == C_NIGHT ? 185 : 150;
            g.setPaint(new RadialGradientPaint(new Point2D.Float(cx, cy), 400f, new float[]{0f, 0.45f, 1f},
                    new Color[]{new Color(8, 12, 40, 0), new Color(8, 12, 40, (int) (a * 0.55)), new Color(6, 8, 30, a)}));
            g.fillRect(0, 0, W, H);
        }
        if (c == C_RAIN || c == C_STORM) {
            g.setColor(new Color(30, 45, 80, 38));
            g.fillRect(0, 0, W, H);
            int n = c == C_STORM ? 240 : 130;
            g.setColor(new Color(205, 220, 255, c == C_STORM ? 130 : 100));
            g.setStroke(new BasicStroke(1.4f));
            for (int i = 0; i < n; i++) {
                double px = (i * 97.3 + (i % 7) * 41) % (W + 40);
                double py = (i * 53.7 + uiClock * (c == C_STORM ? 1100 : 820) + (i % 5) * 90) % (H + 40) - 20;
                g.drawLine((int) px, (int) py, (int) px - (c == C_STORM ? 7 : 4), (int) py + 18);
            }
            g.setStroke(new BasicStroke(1));
        }
        if (flashT > 0) {
            g.setColor(new Color(255, 255, 255, (int) (200 * Math.min(1, flashT / 0.35))));
            g.fillRect(0, 0, W, H);
        }
    }

    final Map<Long, BufferedImage> panelCache = new HashMap<>();

    void panel(Graphics2D g, int x, int y, int w, int h) {
        long key = ((long) w << 20) | h;
        BufferedImage pi = panelCache.get(key);
        if (pi == null) {
            pi = new BufferedImage(w + 8, h + 10, BufferedImage.TYPE_INT_ARGB);
            Graphics2D pg = pi.createGraphics();
            pg.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            panelSlow(pg, 0, 0, w, h);
            pg.dispose();
            panelCache.put(key, pi);
        }
        g.drawImage(pi, x, y, null);
    }

    void panelSlow(Graphics2D g, int x, int y, int w, int h) {
        g.setColor(new Color(40, 20, 14, 50));
        g.fillRoundRect(x + 2, y + 4, w, h, 22, 22);
        g.setPaint(new GradientPaint(0, y, new Color(104, 66, 54, 190), 0, y + h, new Color(66, 40, 36, 190)));
        g.fillRoundRect(x, y, w, h, 22, 22);
        g.setColor(new Color(255, 236, 210, 120));
        g.setStroke(new BasicStroke(1.6f));
        g.drawRoundRect(x, y, w, h, 22, 22);
        g.setStroke(new BasicStroke(1));
    }

    /** Rounded, compact status bar used by the in-game HUD. */
    void drawHud(Graphics2D g) {
        if (state == State.SCENE || state == State.PAY) return;

        // Upper-right speedometer: green below the limit, red at or above it.
        boolean fast = speed >= SPEED_LIMIT;
        int sx = W - 174, sy = 14, sw = 158, sh = 98;
        Color speedColor = fast ? new Color(220, 55, 48) : new Color(45, 175, 95);
        g.setColor(new Color(20, 35, 48, 205));
        g.fillRoundRect(sx + 3, sy + 4, sw, sh, 25, 25);
        g.setColor(speedColor);
        g.fillRoundRect(sx, sy, sw, sh, 25, 25);
        g.setColor(new Color(255, 255, 255, 185));
        g.setStroke(new BasicStroke(2f));
        g.drawRoundRect(sx, sy, sw, sh, 25, 25);
        g.setStroke(new BasicStroke(1f));
        ctext(g, String.format("%.1f", speed), sx + sw / 2, sy + 55, font(Font.BOLD, 38), Color.WHITE);
        ctext(g, "KM/H  |  LIMIT " + (int) SPEED_LIMIT, sx + sw / 2, sy + 79, font(Font.BOLD, 10), Color.WHITE);

        // Upper-left trip HUD: fuel, earnings goal, and remaining time.
        // Keep these compact so they do not cover the road or the jeepney.
        int hx = 16, hw = 190, hh = 34, gap = 9;
        int fuelY = 14, goalY = fuelY + hh + gap, timeY = goalY + hh + gap;

        // Fuel bar.
        hudTrack(g, hx, fuelY, hw, hh);
        double fuelPct = fuelCap > 0 ? clamp(fuel / fuelCap, 0, 1) : 0;
        Color fuelColor = fuelPct <= 0.20 ? new Color(220, 65, 55)
                : fuelPct <= 0.40 ? new Color(235, 170, 45) : new Color(45, 185, 105);
        hudFill(g, hx + 4, fuelY + 4, hw - 8, hh - 8, fuelPct, fuelColor);
        ctext(g, "GAS", hx + 35, fuelY + 22, font(Font.BOLD, 13), Color.WHITE);
        ctext(g, (int) Math.ceil(fuel) + " / " + (int) Math.ceil(fuelCap), hx + hw - 35,
                fuelY + 22, font(Font.BOLD, 13), Color.WHITE);

        // Goal-money progress bar. Endless mode has no fixed earnings target.
        hudTrack(g, hx, goalY, hw, hh);
        int goal = target();
        double earnedPct = goal > 0 && goal < Integer.MAX_VALUE ? clamp(money / goal, 0, 1) : 0;
        hudFill(g, hx + 4, goalY + 4, hw - 8, hh - 8, earnedPct, new Color(242, 190, 55));
        String goalText = goal == Integer.MAX_VALUE ? "P" + (int) money
                : "P" + (int) money + " / P" + goal;
        ctext(g, "GOAL", hx + 37, goalY + 22, font(Font.BOLD, 12), Color.WHITE);
        ctext(g, goalText, hx + hw - 43, goalY + 22, font(Font.BOLD, 12), Color.WHITE);

        // Remaining-time pill, formatted as minutes:seconds.
        int seconds = Math.max(0, (int) Math.ceil(timeLeft));
        String clock = String.format("%d:%02d", seconds / 60, seconds % 60);
        int tw = 132, th = 38;
        g.setColor(new Color(38, 61, 78, 220));
        g.fillRoundRect(hx, timeY, tw, th, 18, 18);
        g.setColor(new Color(255, 255, 255, 100));
        g.drawRoundRect(hx, timeY, tw, th, 18, 18);
        g.setColor(Color.WHITE);
        g.setStroke(new BasicStroke(2f));
        g.drawOval(hx + 10, timeY + 9, 19, 19);
        g.drawLine(hx + 19, timeY + 12, hx + 19, timeY + 18);
        g.drawLine(hx + 19, timeY + 18, hx + 24, timeY + 21);
        g.setStroke(new BasicStroke(1f));
        ctext(g, clock, hx + 83, timeY + 26, font(Font.BOLD, 21),
                seconds <= 15 ? new Color(255, 115, 105) : Color.WHITE);

        // Keep the road-condition indicator below the speedometer.
        String cc = COND_NAME[curCond] + (mode == Mode.SCHOOL ? "  |  " + lvKm(level) + " km" : "");
        chip(g, W - 188, 120, 180, 24, cc, condColor(curCond), 12);
    }

    void hudTrack(Graphics2D g, int x, int y, int w, int h) {
        g.setColor(new Color(30, 48, 62, 210));
        g.fillRoundRect(x, y, w, h, 12, 12);
        g.setColor(new Color(225, 240, 248, 190));
        g.setStroke(new BasicStroke(2f));
        g.drawRoundRect(x, y, w, h, 12, 12);
        g.setStroke(new BasicStroke(1f));
    }

    void hudFill(Graphics2D g, int x, int y, int w, int h, double fraction, Color color) {
        int fw = Math.max(0, Math.min(w, (int) Math.round(w * clamp(fraction, 0, 1))));
        if (fw <= 0) return;
        g.setColor(color);
        g.fillRoundRect(x, y, fw, h, 9, 9);
        g.setColor(new Color(255, 255, 255, 55));
        g.fillRoundRect(x + 2, y + 1, Math.max(0, fw - 4), Math.max(2, h / 3), 8, 8);
    }

    void bar(Graphics2D g, int x, int y, int w, int h, double frac, Color c) {
        frac = clamp(frac, 0, 1);
        g.setColor(new Color(34, 18, 14, 140));
        g.fillRoundRect(x, y, w, h, h, h);
        g.setColor(c);
        g.fillRoundRect(x, y, (int) (w * frac), h, h, h);
        g.setColor(new Color(255, 255, 255, 60));
        g.fillRoundRect(x + 2, y + 1, Math.max(0, (int) (w * frac) - 4), Math.max(1, h / 3), h, h);
        g.setColor(new Color(255, 236, 210, 90));
        g.drawRoundRect(x, y, w, h, h, h);
    }

    // ---------------------------------------------------------------- overlays
    void panelBox(Graphics2D g, int px, int py, int pw, int ph) {
        gpanel(g, px, py, pw, ph, 30, new Color(110, 70, 58, 248), new Color(66, 40, 36, 248), new Color(244, 200, 110));
    }

    void drawResultPanel(Graphics2D g, String title, Color tc, String[] lines) {
        if (state == State.WIN || state == State.LOSE) {            // licence notes: suspension, traffic school, clean-driving bonus
            if (!resultTitle.isEmpty()) {
                title = resultTitle;
                tc = schoolPassed ? new Color(130, 240, 160) : new Color(255, 110, 110);
            }
            if (!runNote.isEmpty()) {
                String[] nl = new String[lines.length + 1];
                for (int i = 0; i < lines.length - 1; i++) nl[i] = lines[i];
                nl[lines.length - 1] = runNote;
                nl[lines.length] = lines[lines.length - 1];
                lines = nl;
            }
        }
        int n = resOpts.length;
        int pw = 560, ph = 230 + n * 48 + 24, px = (W - pw) / 2, py = (H - ph) / 2;
        Color gold = new Color(255, 225, 100);
        panelBox(g, px, py, pw, ph);
        ctext(g, title, W / 2 + 2, py + 64, font(Font.BOLD, 40), new Color(0, 0, 0, 120));
        ctext(g, title, W / 2, py + 62, font(Font.BOLD, 40), tc);
        g.setColor(new Color(255, 255, 255, 40));
        g.fillRect(px + 40, py + 78, pw - 80, 2);
        for (int i = 0; i < lines.length; i++)
            ctext(g, lines[i], W / 2, py + 110 + i * 30, font(Font.PLAIN, 17), i == lines.length - 1 ? gold : new Color(215, 220, 240));
        for (int i = 0; i < n; i++) {
            Rectangle r = optRect(i, n);
            gbutton(g, r, resOpts[i], i == resSel, i == resSel ? new Color(255, 205, 60) : new Color(130, 90, 74), 18);
        }
    }

    void drawIntroPanel(Graphics2D g) {
        int cx = W / 2;
        Color gold = new Color(255, 210, 60);
        String title, sub;
        switch (mode) {
            case ENDLESS: title = "ENDLESS MODE"; sub = "Walang katapusan"; break;
            case RUSH: title = "RUSH HOUR"; sub = "Surge fares x1.5"; break;
            case STORY: title = "KABANATA " + (chap + 1); sub = CHAPS[chap].title; break;
            default: title = school ? "TRAFFIC SCHOOL" : "BARANGAY ROAD"; sub = school ? "License suspended - finish with NO citations" : "Short practice route";
        }
        int pw = 520, ph = 260, px = (W - pw) / 2, py = (H - ph) / 2;
        panelBox(g, px, py, pw, ph);
        ctext(g, title, cx + 3, py + 85, font(Font.BOLD, 46), new Color(0, 0, 0, 110));
        ctext(g, title, cx, py + 82, font(Font.BOLD, 46), gold);
        ctext(g, sub, cx, py + 118, font(Font.PLAIN, 20), new Color(200, 205, 230));
        if (mode == Mode.STORY && !hasExpenses()) ctext(g, CHAPS[chap].blurb, cx, py + 150, font(Font.PLAIN, 15), new Color(255, 225, 170));
        if (hasExpenses()) ctext(g, "Target P" + target() + "   |   Boundary + bills P" + expensesTotal() + (debt > 0 ? "   |   Utang P" + debt : ""), cx, py + 150, font(Font.BOLD, 15), new Color(255, 190, 150));
        float pl = (float) (0.5 + 0.5 * Math.sin(uiClock * 4));
        gbutton(g, new Rectangle(cx - 150, py + ph - 86, 300, 52), "START  (ENTER)", true, new Color(60 + (int) (50 * pl), 195, 100), 20);
    }

    void drawOverlay(Graphics2D g) {
        if (state == State.PLAY) {
            if (!paused) { drawTired(g); return; }
            g.setColor(new Color(0, 0, 0, 150));
            g.fillRect(0, 0, W, H);
            drawResultPanel(g, "PAUSED", Color.WHITE,
                    new String[]{modeTitle(), "Piliin kung saan pupunta:"});
            return;
        }
        if ((state == State.WIN || state == State.LOSE) && resView != 0) {
            if (resView == 1) drawHome(g); else drawTripCardScreen(g);
            return;
        }
        g.setColor(new Color(0, 0, 0, 160));
        g.fillRect(0, 0, W, H);
        switch (state) {
            case INTRO: drawIntroPanel(g); break;
            case WIN: {
                String t = mode == Mode.STORY ? (chap == NCHAP - 1 ? "KATAPUSAN NG KWENTO!" : "CHAPTER COMPLETE!")
                        : mode == Mode.SCHOOL ? "ROUTE COMPLETE!" : "RUSH HOUR CLEARED!";
                drawResultPanel(g, t, new Color(130, 240, 160), new String[]{"Kumita ka ng P" + (int) money + "!",
                        "Time left: " + (int) timeLeft + "s" + (mode == Mode.SCHOOL ? "" : "     Best: P" + bestFor()), "Wallet: P" + wallet + "  (spend it in the Garage!)"});
                break;
            }
            case LOSE: {
                if (mode == Mode.ENDLESS) {
                    drawResultPanel(g, "SHIFT ENDED!", new Color(255, 190, 90), new String[]{"Total fares: P" + (int) scoreFares,
                            "Best: P" + endlessBest + (scoreFares >= endlessBest && endlessBest > 0 ? "   NEW BEST!" : ""),
                            "Wallet: P" + wallet + "  (kept for the Garage)"});
                } else {
                    drawResultPanel(g, "TIME'S UP!", new Color(255, 110, 110), new String[]{"You earned P" + (int) money + " of P" + target(),
                            "Sayang! Subukan ulit.", "Wallet: P" + wallet + "  (kept for the Garage)"});
                }
                break;
            }
            default: break;
        }
        if ((state == State.WIN || state == State.LOSE) && ledShow) drawLedger(g);
    }

    // ---------------------------------------------------------------- menus

    Rectangle designRect(int i, int y, int h) { return new Rectangle(59 + i * 98, y, 90, h); }
    Rectangle driverCard(int i) { return new Rectangle(50 + i * 235, 415, 200, 165); }
    Rectangle startBtn() { return new Rectangle(380, 612, 240, 54); }
    Rectangle backBtn() { return new Rectangle(40, 640, 150, 46); }
    Rectangle upBtn(int i) { return new Rectangle(780, 96 + i * 68 + 12, 150, 36); }
    void drawMenu(Graphics2D g) {
        menuBg(g);
        modePill(g, "PILI NG JEEP AT DRIVER", 30);
        ctext(g, "Jeepney design  (arrows left/right or click - locked ones are sold in the Garage)", W / 2, 172, font(Font.BOLD, 15), Color.WHITE);
        drawDesignRow(g, 190, 170, false);
        ctext(g, "Driver  (arrows up/down or click)", W / 2, 400, font(Font.BOLD, 15), Color.WHITE);
        for (int i = 0; i < 4; i++) {
            Rectangle r = driverCard(i);
            card(g, r, i == drvSel);
            drawAvatar(g, r.x + r.width / 2, r.y + 62, 30, i);
            ctext(g, DRV_NAMES[i], r.x + r.width / 2, r.y + 134, font(Font.BOLD, 15), Color.WHITE);
            ctext(g, DRV_DESC[i], r.x + r.width / 2, r.y + 153, font(Font.PLAIN, 12), new Color(235, 230, 245));
        }
        Rectangle b = startBtn();
        float pulse = (float) (0.5 + 0.5 * Math.sin(uiClock * 4));
        gbutton(g, b, "SAVE & BACK", true, new Color(60 + (int) (60 * pulse), 200, 100), 22);
        smallButton(g, backBtn(), "< BACK (ESC)");
        if (garageMsgT > 0) ctext(g, garageMsg, W / 2, 380, font(Font.BOLD, 16), new Color(255, 255, 160));
    }

    void smallButton(Graphics2D g, Rectangle r, String label) {
        gbutton(g, r, label, false, UI_RED, 14);
    }

    void drawDesignRow(Graphics2D g, int y, int h, boolean garage) {
        for (int i = 0; i < owned.length; i++) {
            Rectangle r = designRect(i, y, h);
            card(g, r, i == jeepSel);
            int cx = r.x + r.width / 2;
            drawJeep(g, cx, r.y + 72, i, drvSel, null);
            String nm = JEEP_NAMES[i];
            int sp = nm.indexOf(' ');
            String a = sp > 0 ? nm.substring(0, sp) : nm, b = sp > 0 ? nm.substring(sp + 1) : "";
            ctext(g, a, cx, r.y + h - 44, font(Font.BOLD, 13), Color.WHITE);
            ctext(g, b, cx, r.y + h - 29, font(Font.PLAIN, 10), new Color(235, 230, 245));
            if (!owned[i]) {
                g.setColor(new Color(0, 0, 0, 130));
                g.fillRoundRect(r.x, r.y, r.width, r.height, 22, 22);
                ctext(g, garage ? "P" + DESIGN_COST[i] : "LOCKED", cx, r.y + h - 10, font(Font.BOLD, 14), new Color(255, 215, 70));
                ctext(g, "LOCK", cx, r.y + 78, font(Font.BOLD, 14), new Color(255, 255, 255, 190));
            } else {
                ctext(g, i == jeepSel ? "SELECTED" : "OWNED", cx, r.y + h - 10, font(Font.BOLD, 11), i == jeepSel ? new Color(255, 225, 90) : new Color(170, 240, 190));
            }
        }
    }

    // ---------------------------------------------------------------- title / hub / garage / how-to
    void drawTitle(Graphics2D g) {
        sunset.drawTitle(g, 1, true);
        musicPill(g);
    }

    static final String[][] MODE_INFO = {
            {"STORY", "Ang buhay ni Mang Driver:", "10 chapters of one journey,", "from home to a new start."},
            {"ENDLESS", "Last as long as you can.", "Traffic gets heavier", "the farther you go"},
            {"RUSH HOUR", "Heavy traffic + surge", "fares x1.5. Beat the", "clock: earn P700!"}};

    Rectangle hubRect(int i) { return new Rectangle(34 + i * 318, 226, 300, 270); }

    void drawModeIcon(Graphics2D g, int i, int cx, int cy) {
        g.setStroke(new BasicStroke(4, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        switch (i) {
            case 0:   // story: open book
                g.setColor(UI_BLUE);
                g.drawLine(cx, cy - 22, cx, cy + 22);
                g.drawPolygon(new int[]{cx, cx - 44, cx - 44, cx}, new int[]{cy - 22, cy - 28, cy + 16, cy + 22}, 4);
                g.drawPolygon(new int[]{cx, cx + 44, cx + 44, cx}, new int[]{cy - 22, cy - 28, cy + 16, cy + 22}, 4);
                g.drawLine(cx - 34, cy - 10, cx - 10, cy - 6);
                g.drawLine(cx - 34, cy + 2, cx - 10, cy + 6);
                g.drawLine(cx + 10, cy - 6, cx + 34, cy - 10);
                g.drawLine(cx + 10, cy + 6, cx + 34, cy + 2);
                break;
            case 1: {  // endless: infinity loop
                g.setColor(UI_RED);
                g.setStroke(new BasicStroke(6, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
                Path2D p = new Path2D.Double();
                for (int k = 0; k <= 90; k++) {
                    double t = k / 90.0 * 2 * Math.PI, d = 1 + Math.sin(t) * Math.sin(t);
                    double px = cx + 46 * Math.cos(t) / d, py = cy + 46 * 1.5 * Math.sin(t) * Math.cos(t) / d;
                    if (k == 0) p.moveTo(px, py); else p.lineTo(px, py);
                }
                p.closePath();
                g.draw(p);
                break;
            }
            case 2:   // rush hour: stopwatch
                g.setColor(UI_BLUE);
                g.drawOval(cx - 26, cy - 24, 52, 52);
                g.drawLine(cx, cy + 2, cx, cy - 16);
                g.drawLine(cx, cy + 2, cx + 14, cy + 8);
                g.fillOval(cx - 4, cy - 2, 8, 8);
                g.drawLine(cx - 8, cy - 32, cx + 8, cy - 32);
                g.drawLine(cx, cy - 32, cx, cy - 25);
                break;
            default:
                break;
        }
        g.setStroke(new BasicStroke(1));
    }

    /** Game-mode screen, drawn in the Manibela design language. */
    void drawHub(Graphics2D g) {
        sunset.drawBackdrop(g);
        drawLogo(g, 40, 112, 56);
        walletPill(g);
        modePill(g, "PILI NG MODE", 176);

        String[] stat = {"Done " + chapsDone() + " / " + NCHAP, "BEST  P" + endlessBest, "BEST  P" + rushBest};
        for (int c = 0; c < 3; c++) {
            final int i = c;
            Rectangle r = hubRect(c);
            boolean sel = c == hubSel;
            if (sel) {
                g.setColor(UI_NAVY);
                g.fillRoundRect(r.x - 8, r.y - 8, r.width + 16, r.height + 16, 34, 34);
                g.setColor(UI_YEL);
                g.fillRoundRect(r.x - 5, r.y - 5, r.width + 10, r.height + 10, 30, 30);
            }
            uiCard(g, r.x, r.y, r.width, r.height, 26);
            drawModeIcon(g, i, r.x + r.width / 2, r.y + 76);
            uiText(g, MODE_INFO[i][0], r.x + r.width / 2.0, r.y + 134, uiFont(26), UI_NAVY);
            for (int k = 1; k <= 3; k++) ctext(g, MODE_INFO[i][k], r.x + r.width / 2, r.y + 142 + k * 20, font(Font.PLAIN, 14), UI_NAVY);
            gbutton(g, new Rectangle(r.x + 22, r.y + r.height - 58, r.width - 44, 38), stat[i], false, sel ? UI_RED : UI_SKY, 15);
        }
        gbutton(g, backBtn(), "< BACK", false, UI_RED, 16);
        hintBar(g, new String[][]{{"ARROWS", "select"}, {"ENTER", "or click: play"}, {"M", "music"}, {"F11", "full screen"}, {"ESC", "back"}}, 540, 663);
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

    void drawGarage(Graphics2D g) {
        menuBg(g);
        ctext(g, "GARAGE NI MANG TONYO", W / 2 - 110, 54, font(Font.BOLD, 34), new Color(255, 215, 70));
        walletPill(g);
        if (accTab == 1) {
            drawDeco(g);
            smallButton(g, backBtn(), "< BACK (ESC)");
            gbutton(g, tabBtn(), "< UPGRADES (T)", false, new Color(130, 90, 74), 14);
            if (garageMsgT > 0) ctext(g, garageMsg, W / 2, 634, font(Font.BOLD, 17), new Color(255, 255, 160));
            return;
        }
        for (int i = 0; i < 4; i++) {
            int y = 96 + i * 68;
            g.setColor(new Color(255, 255, 255, 22));
            g.fillRoundRect(50, y, 900, 60, 18, 18);
            g.setColor(new Color(255, 255, 255, 70));
            g.drawRoundRect(50, y, 900, 60, 18, 18);
            text(g, (i + 1) + ".  " + UP_NAMES[i], 66, y + 26, font(Font.BOLD, 18), Color.WHITE);
            text(g, UP_DESC[i], 66, y + 47, font(Font.PLAIN, 13), new Color(190, 195, 220));
            for (int k = 0; k < 3; k++) {
                g.setColor(k < up[i] ? new Color(110, 230, 130) : new Color(70, 75, 100));
                g.fillRoundRect(610 + k * 40, y + 12, 34, 14, 6, 6);
            }
            text(g, upEffect(i), 610, y + 48, font(Font.PLAIN, 12), new Color(255, 230, 140));
            Rectangle r = upBtn(i);
            boolean maxed = up[i] >= 3;
            int cost = maxed ? 0 : UP_COST[i][up[i]];
            boolean can = !maxed && wallet >= cost;
            gbutton(g, r, maxed ? "MAXED" : "UPGRADE  P" + cost, can, maxed ? new Color(80, 90, 112) : can ? new Color(70, 200, 110) : new Color(130, 70, 70), 14);
        }
        ctext(g, "NEW JEEPNEY DESIGNS  (click to buy or select)", W / 2, 400, font(Font.BOLD, 16), Color.WHITE);
        drawDesignRow(g, 415, 200, true);
        smallButton(g, backBtn(), "< BACK (ESC)");
        ctext(g, "Fares you earn go to your wallet.  Keys 1-4 also buy upgrades.", W / 2, 668, font(Font.PLAIN, 13), new Color(190, 195, 220));
        gbutton(g, tabBtn(), "DEKORASYON (T) >", true, new Color(200, 120, 40), 14);
        if (garageMsgT > 0) ctext(g, garageMsg, W / 2, 634, font(Font.BOLD, 17), new Color(255, 255, 160));
    }


    void drawWheel(Graphics2D g, int x, int y, int r, double ang) {
        g.setColor(new Color(20, 20, 22));
        g.fillOval(x - r, y - r, 2 * r, 2 * r);
        g.setColor(new Color(150, 150, 160));
        g.fillOval(x - r / 2, y - r / 2, r, r);
        g.setColor(new Color(60, 60, 70));
        g.setStroke(new BasicStroke(3));
        for (int k = 0; k < 4; k++) {
            double a = ang + k * Math.PI / 2;
            g.drawLine(x, y, (int) (x + Math.cos(a) * r / 2), (int) (y + Math.sin(a) * r / 2));
        }
        g.setStroke(new BasicStroke(1));
    }

    /** Side view jeepney facing right. (0,0) is the road under the middle of the jeep. */
    void drawJeepSide(Graphics2D g, double cx, double gy, double sc, int jc, int dr, double t, double spin) {
        AffineTransform at = g.getTransform();
        g.translate(cx, gy);
        g.scale(sc, sc);
        Color body = JEEP_COL[jc], acc = JEEP_ACC[jc];
        Color chrome = new Color(214, 220, 230);
        Color glass = new Color(160, 214, 238);
        g.setColor(new Color(0, 0, 0, 70));
        g.fillOval(-215, -8, 430, 20);
        // exhaust puffs
        for (int i = 0; i < 5; i++) {
            double u = (t * 1.4 + i * 0.2) % 1.0;
            int px = (int) (-205 - u * 120), py = (int) (-40 - u * 30), rr = (int) (6 + u * 14);
            g.setColor(new Color(210, 210, 214, (int) (130 * (1 - u))));
            g.fillOval(px - rr, py - rr, 2 * rr, 2 * rr);
        }
        double bounce = Math.sin(t * 16) * 1.4 * (spin > 0 ? 1 : 0);
        g.translate(0, bounce);
        // roof rack with luggage sacks
        g.setColor(new Color(70, 64, 74));
        g.setStroke(new BasicStroke(3));
        g.drawLine(-196, -196, 100, -196);
        for (int k = -190; k <= 90; k += 40) g.drawLine(k, -196, k, -176);
        g.setStroke(new BasicStroke(1));
        vfr(g, -170, -226, 70, 32, 14, new Color(214, 170, 96));
        vfr(g, -90, -216, 50, 22, 10, new Color(90, 150, 200));
        vfr(g, -20, -222, 60, 28, 12, new Color(226, 120, 80));
        // body shell
        vfr(g, -204, -176, 318, 20, 10, tint(body, 0.9));                  // roof
        vfr(g, -198, -158, 336, 122, 22, body);
        vfr(g, 98, -120, 110, 84, 20, body);                               // hood
        if (jc == 8) {
            Color[] rb = {new Color(230, 60, 60), new Color(250, 150, 40), new Color(250, 220, 50), new Color(70, 190, 90), new Color(60, 140, 230), new Color(140, 80, 200)};
            for (int k = 0; k < 9; k++) { g.setColor(rb[k % rb.length]); g.fillRect(-190 + k * 38, -104, 38, 56); }
        }
        // open side windows with metal bars and passengers
        for (int i = 0; i < 5; i++) {
            int x = -186 + i * 50;
            vfr(g, x, -150, 44, 50, 8, glass);
            Color sh = SHIRTS[(i * 3 + 1) % SHIRTS.length];
            vfo(g, x + 6, -112, 32, 22, sh);
            vfo(g, x + 13, -142, 18, 20, SKINS[(i * 2 + 1) % SKINS.length]);
            g.setColor(new Color(22, 22, 24));
            g.fillArc(x + 12, -144, 20, 16, 0, 180);
            g.setColor(new Color(90, 90, 100));
            for (int b = 1; b < 4; b++) g.drawLine(x + b * 11, -150, x + b * 11, -100);
        }
        // driver cab window
        vfr(g, 90, -152, 46, 50, 8, glass);
        g.setColor(new Color(60, 90, 160));
        g.fillOval(98, -114, 30, 22);
        drawDriverSide(g, 113, -128, dr);
        // windshield visor with the yellow light row
        vfr(g, 84, -168, 70, 14, 6, new Color(206, 60, 52));
        for (int k = 0; k < 7; k++) {
            g.setColor(lightColor(accSel[ACC_LIGHT], k, t));
            g.fillOval(90 + k * 9, -165, 6, 6);
        }
        if (accSel[ACC_LIGHT] != 0) {
            for (int k = 0; k < 15; k++) {
                g.setColor(lightColor(accSel[ACC_LIGHT], k + 3, t));
                g.fillOval(-196 + k * 20, -181, 7, 7);
            }
        }
        drawCharm(g, accSel[ACC_CHARM], 100, -152, Math.sin(t * 3) * 2, 0.3);
        // wheel arches + wheels
        g.setColor(new Color(25, 25, 30));
        g.fillArc(-156, -66, 72, 72, 0, 180);
        g.fillArc(76, -66, 72, 72, 0, 180);
        drawWheel(g, -120, -30, 30, t * spin);
        drawWheel(g, 112, -30, 30, t * spin);
        // painted stripes: accent / white / accent, with zig-zag trim
        g.setColor(acc);
        g.fillRect(-198, -76, 400, 8);
        g.setColor(Color.WHITE);
        g.fillRect(-198, -66, 400, 3);
        g.setColor(acc);
        g.fillRect(-198, -62, 400, 5);
        g.setColor(tint(acc, 0.7));
        for (int k = -196; k < 190; k += 14) g.fillPolygon(new int[]{k, k + 14, k + 7}, new int[]{-54, -54, -46}, 3);
        g.setFont(font(Font.BOLD, 17));
        g.setColor(jc == 1 || jc == 2 || jc == 8 ? new Color(40, 40, 50) : Color.WHITE);
        ds(g, SLOGAN_LONG[accSel[ACC_SLOGAN]], -180, -84);
        // front: grille, round headlight, chrome bumper, hood louvers, horse ornament
        g.setColor(tint(body, 0.62));
        for (int k = 0; k < 4; k++) g.drawLine(118, -104 + k * 7, 150, -104 + k * 7);
        vfr(g, 196, -100, 14, 50, 6, chrome);
        g.setColor(new Color(130, 138, 150));
        for (int k = -94; k < -54; k += 6) g.drawLine(198, k, 208, k);
        vfo(g, 184, -96, 20, 20, new Color(255, 246, 170));
        g.setColor(new Color(255, 245, 160, 60));
        g.fillPolygon(new int[]{204, 300, 300}, new int[]{-86, -112, -60}, 3);
        vfr(g, 186, -50, 36, 12, 8, chrome);
        if (accSel[ACC_ORN] == 0) vfp(g, chrome, 156, -126, 168, -132, 176, -122, 168, -112, 160, -112);
        else drawOrnament(g, accSel[ACC_ORN], 166, -122, 14);
        vfo(g, 150, -112, 14, 14, acc);
        // rear bumper + step
        vfr(g, -214, -50, 22, 10, 5, chrome);
        g.setColor(new Color(60, 60, 70));
        g.fillRect(-212, -40, 14, 8);
        // pennants along the roof edge
        for (int i = 0; i < 14; i++) {
            int x = -196 + i * 22;
            int sway = (int) (Math.sin(t * 8 + i) * 3);
            g.setColor(i % 3 == 0 ? new Color(230, 60, 60) : i % 3 == 1 ? new Color(250, 210, 50) : new Color(60, 140, 230));
            g.fillPolygon(new int[]{x, x + 18, x + 9 + sway}, new int[]{-156, -156, -140}, 3);
        }
        g.setTransform(at);
    }

    void drawDriverSide(Graphics2D g, int x, int y, int dr) {
        g.setColor(DRV_SKIN[dr]);
        g.fillOval(x - 12, y - 14, 24, 26);
        int st = DRV_STYLE[dr];
        if (st == 0) {
            g.setColor(new Color(22, 22, 24));
            g.fillArc(x - 13, y - 17, 26, 24, 0, 180);
        } else if (st == 2) {
            g.setColor(new Color(30, 60, 140));
            g.fillArc(x - 14, y - 19, 28, 26, 0, 180);
            g.fillRect(x + 4, y - 7, 16, 5);
        } else {
            g.setColor(new Color(255, 255, 255, 110));
            g.fillOval(x - 3, y - 11, 8, 5);
        }
        g.setColor(new Color(20, 20, 20));
        g.fillOval(x + 3, y - 2, 4, 5);
    }


    /** Philippine peso coins (1, 5, 10) in flat vector style. */
    void drawPesoCoin(Graphics2D g, int x, int y, int r, int denom) {
        Color silver = new Color(204, 210, 218), green = new Color(176, 198, 188), gold = new Color(228, 186, 72);
        g.setColor(new Color(0, 0, 0, 55));
        g.fillOval(x - r + 2, y - r + 4, 2 * r, 2 * r);
        Color base = denom == 5 ? green : silver;
        Shape outer;
        if (denom == 5) {                       // scalloped 5-piso
            Path2D p = new Path2D.Double();
            for (int i = 0; i <= 120; i++) {
                double a = i * Math.PI * 2 / 120, rr = r * (1 + 0.05 * Math.cos(a * 12));
                if (i == 0) p.moveTo(x + rr * Math.cos(a), y + rr * Math.sin(a)); else p.lineTo(x + rr * Math.cos(a), y + rr * Math.sin(a));
            }
            p.closePath();
            outer = p;
        } else {
            outer = new Ellipse2D.Double(x - r, y - r, 2 * r, 2 * r);
        }
        vf(g, outer, base);
        g.setColor(tint(base, 0.78));
        g.setStroke(new BasicStroke(1.6f));
        g.drawOval(x - r + 3, y - r + 3, 2 * r - 6, 2 * r - 6);
        if (denom == 10) {                      // bimetallic: gold centre
            vf(g, new Ellipse2D.Double(x - r * 0.66, y - r * 0.66, r * 1.32, r * 1.32), gold);
        }
        g.setStroke(new BasicStroke(1));
        // faceless profile bust on the left, value on the right
        Color ink = denom == 10 ? tint(gold, 0.6) : tint(base, 0.6);
        g.setColor(ink);
        g.fillOval((int) (x - r * 0.55), (int) (y - r * 0.5), (int) (r * 0.42), (int) (r * 0.48));
        g.fillArc((int) (x - r * 0.62), (int) (y - r * 0.02), (int) (r * 0.6), (int) (r * 0.7), 0, 180);
        ctext(g, "" + denom, x + (int) (r * 0.36), y + (int) (r * 0.3), font(Font.BOLD, Math.max(8, (int) (r * (denom == 10 ? 0.8 : 1.0)))), ink);
    }

    static Color billColor(int d) {
        return d == 20 ? new Color(240, 150, 96) : d == 50 ? new Color(232, 104, 100) : d == 100 ? new Color(150, 112, 200)
                : d == 200 ? new Color(140, 202, 112) : d == 500 ? new Color(250, 196, 70) : new Color(112, 152, 214);
    }

    /** A peso banknote in the flat style of the reference art: colour panels, faceless portrait(s), thread, value. */
    void drawBill(Graphics2D g, int x, int y, int w, int h, int d, double ang) {
        AffineTransform at = g.getTransform();
        g.translate(x, y);
        g.rotate(ang);
        Color c = billColor(d), dk = tint(c, 0.66);
        g.setColor(new Color(0, 0, 0, 60));
        g.fillRoundRect(-w / 2 + 4, -h / 2 + 7, w, h, 8, 8);
        vfr(g, -w / 2.0, -h / 2.0, w, h, 8, c);
        Shape oc = g.getClip();
        g.clip(new RoundRectangle2D.Double(-w / 2.0, -h / 2.0, w, h, 8, 8));
        g.setColor(tint(c, 1.3));
        g.fillRect(-w / 2, -h / 2, (int) (w * 0.15), h);                                               // pale left panel
        g.setColor(tint(c, 0.8));
        g.fillRect((int) (w * 0.22), -h / 2 + 5, (int) (w * 0.28), (int) (h * 0.1));                   // dark bar
        g.setColor(new Color(255, 255, 255, 46));
        g.fillPolygon(new int[]{(int) (-w * 0.05), (int) (w * 0.34), (int) (w * 0.16)}, new int[]{-h / 2, -h / 2, (int) (-h * 0.05)}, 3);   // wedge
        g.setColor(new Color(0, 0, 0, 24));
        g.fillPolygon(new int[]{(int) (w * 0.50), w / 2, w / 2}, new int[]{h / 2, (int) (h * 0.1), h / 2}, 3);
        if (d >= 100) {                                                                                 // dashed security thread
            g.setColor(dk);
            for (int yy = -h / 2 + 6; yy < h / 2 - 6; yy += 10) g.fillRect((int) (w * 0.2), yy, 4, 6);
        }
        if (d == 500) { g.setColor(dk); g.fillOval((int) (w * 0.38), -h / 4, h / 5, h / 5); }
        // faceless portrait(s)
        int n = d == 1000 ? 3 : d == 500 ? 2 : 1;
        Color skin = new Color(238, 206, 190), suit = tint(c, 0.52);
        for (int i = 0; i < n; i++) {
            double bxn = (d == 1000 ? -w * 0.12 + (i - 1) * h * 0.38 : d == 500 ? -w * 0.1 + (i - 0.5) * h * 0.4 : -w * 0.1);
            double sc = (d == 1000 && i == 1) ? 0.92 : (d == 1000 ? 1.0 : 1.0);
            double hy = h * 0.12 + (d == 1000 && i == 1 ? h * 0.1 : 0);
            g.setColor(suit);
            g.fill(new Ellipse2D.Double(bxn - h * 0.3 * sc, hy + h * 0.14, h * 0.6 * sc, h * 0.62 * sc));          // shoulders
            g.setColor(new Color(250, 250, 252));
            g.fillPolygon(new int[]{(int) (bxn - h * 0.07), (int) (bxn + h * 0.07), (int) bxn}, new int[]{(int) (hy + h * 0.17), (int) (hy + h * 0.17), (int) (hy + h * 0.32)}, 3);
            g.setColor(skin);
            g.fill(new Ellipse2D.Double(bxn - h * 0.14 * sc, hy - h * 0.2 * sc, h * 0.28 * sc, h * 0.36 * sc));    // head
            if (d == 20) { g.setColor(new Color(220, 90, 70)); g.fillPolygon(new int[]{(int) (bxn - 7), (int) (bxn + 7), (int) bxn}, new int[]{(int) (hy + h * 0.22), (int) (hy + h * 0.22), (int) (hy + h * 0.26)}, 3); }
        }
        g.setClip(oc);
        // values
        if (w >= 100) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.translate(-w / 2 + 11, 0);
            g2.rotate(-Math.PI / 2);
            ctext(g2, "" + d, 0, 6, font(Font.BOLD, Math.max(12, h / 4)), tint(c, 0.55));
            g2.dispose();
            ctext(g, "" + d, w / 2 - 22, h / 2 - 7, font(Font.BOLD, Math.max(11, h / 6)), tint(c, 0.55));
            ctext(g, "BANGKO SENTRAL NG PILIPINAS", (int) (w * 0.16), -h / 2 + (int) (h * 0.32), font(Font.BOLD, 6), tint(c, 0.5));
        } else {
            ctext(g, "" + d, (int) (w * 0.27), h / 5, font(Font.BOLD, Math.max(9, h / 2)), tint(c, 0.5));
        }
        g.setColor(tint(c, 0.58));
        g.setStroke(new BasicStroke(2.2f));
        g.drawRoundRect(-w / 2, -h / 2, w, h, 8, 8);
        g.setStroke(new BasicStroke(1));
        g.setTransform(at);
    }

    // ---------------------------------------------------------------- payment view: seen through the driver's eyes
    // The fare box floats right in front of the driver, the money lies on the dash tray to his right,
    // and the passenger only shows up as an arm reaching in from the right / a hanging speech sign.
    static final int PAYBOX_X = 292, PAYBOX_Y = 86, PAYBOX_W = 412, PAYBOX_H = 330;
    static final double PAY_HSX = W + 70, PAY_HSY = 330, PAY_HEX = 905, PAY_HEY = 478;   // hand: off-screen start / the tray

    Rectangle payDelRect() { return new Rectangle(PAYBOX_X - 2, PAYBOX_Y + PAYBOX_H + 8, 200, 76); }
    Rectangle payOkRect() { return new Rectangle(PAYBOX_X + 212, PAYBOX_Y + PAYBOX_H + 8, 202, 76); }
    Rectangle paySlotRect(int i) { return new Rectangle(732 + (i % 3) * 76, 560 + (i / 3) * 70, 70, 64); }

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

    void payBtn(Graphics2D g, Rectangle r, String label, Color c1, Color c2) {
        g.setColor(new Color(0, 0, 0, 90));
        g.fillRoundRect(r.x + 3, r.y + 8, r.width, r.height, 26, 26);
        g.setColor(new Color(48, 28, 66));
        g.fillRoundRect(r.x, r.y, r.width, r.height, 26, 26);
        g.setPaint(new GradientPaint(0, r.y + 5, c1, 0, r.y + r.height - 5, c2));
        g.fillRoundRect(r.x + 6, r.y + 6, r.width - 12, r.height - 12, 20, 20);
        g.setColor(new Color(255, 255, 255, 50));
        g.fillRoundRect(r.x + 14, r.y + 10, r.width - 28, 10, 8, 8);
        ctext(g, label, r.x + r.width / 2 + 2, r.y + r.height / 2 + 16, font(Font.BOLD, 38), new Color(60, 10, 10, 200));
        ctext(g, label, r.x + r.width / 2, r.y + r.height / 2 + 13, font(Font.BOLD, 38), Color.WHITE);
    }

    void payHand(Graphics2D g, double hx, double hy, Rider r) {
        double sx = W + 150, sy = 90;
        double ex = (sx + hx) / 2 + 30, ey = Math.max(sy, (sy + hy) / 2) + 50;
        limb(g, r.skin, ex, ey, hx, hy, 28);
        limb(g, r.shirt, sx, sy, ex, ey, 38);
        shape(g, new Ellipse2D.Double(hx - 17, hy - 17, 34, 36), r.skin);
    }

    void drawPay(Graphics2D g) {
        final int cx = W / 2;
        double t = uiClock;
        // the driver's seat camera: road, windshield, dash, wheel and gauges
        boolean sp = pov, sc = cockpit;
        pov = true;
        cockpit = true;
        try { drawPov(g); } finally { pov = sp; cockpit = sc; }
        drawAmbient(g);

        Rider r = payRider;
        boolean dcPay = r.disc != 0;
        boolean hideFare = dcPay && level >= 6;                                  // later on, work out the 20% yourself
        double pr = payPhase == 0 ? ease(clamp(payT / Math.max(0.4, payPassDur), 0, 1)) : 1;
        boolean arrived = payPhase >= 1;
        Color cLab = new Color(236, 230, 224);

        // ---------- money tray on the dash, to the driver's right
        Polygon tray = new Polygon(new int[]{706, W + 6, W + 6, 724}, new int[]{446, 438, 554, 558}, 4);
        g.setColor(new Color(0, 0, 0, 90));
        g.fillPolygon(new int[]{706, W + 6, W + 6, 724}, new int[]{454, 446, 562, 566}, 4);
        g.setPaint(new GradientPaint(0, 440, new Color(98, 94, 102), 0, 556, new Color(56, 52, 60)));
        g.fillPolygon(tray);
        g.setColor(new Color(150, 146, 158));
        g.setStroke(new BasicStroke(3));
        g.drawPolygon(tray);
        g.setStroke(new BasicStroke(1));
        drawBill(g, 884, 464, 66, 32, 20, -0.14);
        drawBill(g, 910, 470, 66, 32, 50, 0.05);
        drawBill(g, 946, 490, 70, 34, 100, -0.04);
        drawPesoCoin(g, 752, 472, 14, 1);
        drawPesoCoin(g, 796, 474, 16, 5);
        drawPesoCoin(g, 746, 502, 17, 20);
        drawPesoCoin(g, 776, 497, 11, 10);
        drawPesoCoin(g, 812, 506, 15, 10);
        drawPesoCoin(g, 850, 494, 19, 20);
        if (arrived) drawBill(g, 892, 480, 84, 42, payBill, 0.1);                // the bill the passenger handed over

        // ---------- the passenger's arm reaching in from the right
        double hx = -1, hy = 0;
        boolean carry = false;
        if (payPhase == 0) {
            hx = lerp(PAY_HSX, PAY_HEX, pr);
            hy = lerp(PAY_HSY, PAY_HEY, pr) - Math.sin(pr * Math.PI) * 40;
            carry = true;
        } else if (payPhase == 2) {
            double q = clamp(payResT / 1.4, 0, 1);
            if (q < 1) {
                double u = q < 0.4 ? ease(q / 0.4) : 1 - ease((q - 0.4) / 0.6);
                hx = lerp(PAY_HSX, PAY_HEX, u);
                hy = lerp(PAY_HSY, PAY_HEY, u) - Math.sin(u * Math.PI) * 40;
                carry = q >= 0.4;
            }
        }
        if (hx >= 0) {
            payHand(g, hx, hy, r);
            if (payPhase == 0) {
                drawBill(g, (int) hx - 8, (int) hy - 6, 84, 42, payBill, -0.2 + 0.06 * Math.sin(t * 8));
            } else if (carry && payChange > 0) {
                int nc = Math.min(6, 1 + payChange / 20);
                for (int i = 0; i < nc; i++) drawPesoCoin(g, (int) hx - 22 + i * 13, (int) hy - 8 - (i % 2) * 7, 13, i % 3 == 0 ? 10 : i % 3 == 1 ? 5 : 1);
            }
        }

        // ---------- six money slots (bottom right of the dash)
        g.setColor(new Color(0, 0, 0, 100));
        g.fillRoundRect(730, 560, 236, 146, 14, 14);
        g.setColor(new Color(28, 24, 40));
        g.fillRoundRect(726, 554, 236, 146, 14, 14);
        g.setColor(new Color(112, 78, 152));
        g.setStroke(new BasicStroke(3));
        g.drawRoundRect(726, 554, 236, 146, 14, 14);
        g.setStroke(new BasicStroke(1));
        for (int i = 0; i < COIN_D.length; i++) {
            Rectangle s = paySlotRect(i);
            int d = COIN_D[i];
            g.setColor(new Color(232, 238, 246));
            g.fillRoundRect(s.x, s.y, s.width, s.height, 8, 8);
            g.setColor(new Color(150, 160, 180));
            g.drawRoundRect(s.x, s.y, s.width, s.height, 8, 8);
            if (d >= 50) drawBill(g, s.x + s.width / 2, s.y + 27, 50, 25, d, 0);
            else drawPesoCoin(g, s.x + s.width / 2, s.y + 27, d == 1 ? 15 : d == 5 ? 17 : d == 10 ? 18 : 19, d);
            ctext(g, "P" + d, s.x + s.width / 2, s.y + s.height - 8, font(Font.BOLD, 13), new Color(70, 70, 84));
            if (payIsChain) text(g, "" + (i + 1), s.x + 6, s.y + 15, font(Font.BOLD, 12), new Color(70, 70, 84));
            if (payIsChain && trayCnt[i] > 0) text(g, "x" + trayCnt[i], s.x + s.width - 26, s.y + 15, font(Font.BOLD, 13), UI_RED);
        }

        // ---------- what the passenger says (chip under the fare box)
        String say;
        if (payPhase == 0) say = payIsChain ? (pr < 0.55 ? "Pakibayad po!" : "Bayad daw po, kuya!") : "Bayad po, kuya!";
        else if (payPhase == 1) say = discSay() + (payIsChain ? "P" + payBill + " po ang pinakibayad ko. Pakisukli po!" : "P" + payBill + " po ito. Magkano po ang sukli ko?");
        else say = payOk ? "Salamat po, kuya! Ingat po kayo!" : "Kuya, parang hindi po tama ang sukli ko...";
        g.setFont(font(Font.BOLD, 15));
        List<String> sl = wrap(say, pfm(g), 380);
        int cw = 0;
        for (String l : sl) cw = Math.max(cw, pfm(g).stringWidth(l));
        cw += 30;
        int chH = sl.size() * 19 + 14, chY = 512;
        g.setColor(new Color(255, 255, 255, 238));
        g.fillRoundRect(PAYBOX_X + PAYBOX_W / 2 - cw / 2, chY, cw, chH, 16, 16);
        g.setColor(new Color(40, 40, 50));
        g.setStroke(new BasicStroke(2.5f));
        g.drawRoundRect(PAYBOX_X + PAYBOX_W / 2 - cw / 2, chY, cw, chH, 16, 16);
        g.setStroke(new BasicStroke(1));
        for (int i = 0; i < sl.size(); i++) ctext(g, sl.get(i), PAYBOX_X + PAYBOX_W / 2, chY + 20 + i * 19, font(Font.BOLD, 15), new Color(30, 30, 40));

        // ---------- ID card for discounted fares (left of the box)
        if (dcPay) drawIdCard(g, 64, 196);

        // ---------- the fare box, floating right in front of the driver
        int bx = PAYBOX_X, by = PAYBOX_Y, bw = PAYBOX_W, bh = PAYBOX_H;
        g.setColor(new Color(0, 0, 0, 80));
        g.fillRect(bx + 6, by + 8, bw, bh);
        g.setColor(new Color(56, 52, 58, 240));
        g.fillRect(bx, by, bw, bh);
        for (int k = 0; k * 8 < bw; k++) {                                       // faint pixel-checker frame
            g.setColor(k % 2 == 0 ? new Color(84, 78, 86) : new Color(44, 40, 46));
            g.fillRect(bx + k * 8, by, 8, 8);
            g.setColor(k % 2 == 0 ? new Color(44, 40, 46) : new Color(84, 78, 86));
            g.fillRect(bx + k * 8, by + bh - 8, 8, 8);
        }
        for (int k = 1; k * 8 < bh - 8; k++) {
            g.setColor(k % 2 == 0 ? new Color(84, 78, 86) : new Color(44, 40, 46));
            g.fillRect(bx, by + k * 8, 8, 8);
            g.setColor(k % 2 == 0 ? new Color(44, 40, 46) : new Color(84, 78, 86));
            g.fillRect(bx + bw - 8, by + k * 8, 8, 8);
        }
        int tx = bx + 34;
        text(g, dcPay ? "PAMASAHE (fare)  -20% " + DISC_SHORT[r.disc] : "PAMASAHE (fare)", tx, by + 50, font(Font.PLAIN, 19), dcPay ? new Color(120, 225, 255) : cLab);
        text(g, hideFare ? "P?" : "P" + payFare, tx - 2, by + 110, font(Font.BOLD, 56), new Color(242, 172, 50));
        text(g, "BINAYAD (paid)", tx, by + 152, font(Font.PLAIN, 19), cLab);
        text(g, arrived ? "P" + payBill : "P...", tx - 2, by + 212, font(Font.BOLD, 56), arrived ? Color.WHITE : new Color(150, 146, 152));
        String val = payIsChain ? (trayTotal() > 0 ? "" + trayTotal() : "") : payInput.toString();
        text(g, "SUKLI (change) - " + val, tx, by + 246, font(Font.PLAIN, 19), cLab);
        g.setColor(new Color(22, 64, 40));
        g.fillRoundRect(bx + 14, by + 258, bw - 28, 64, 12, 12);
        g.setColor(new Color(70, 130, 92));
        g.setStroke(new BasicStroke(3));
        g.drawRoundRect(bx + 14, by + 258, bw - 28, 64, 12, 12);
        g.setStroke(new BasicStroke(1));
        String shown = val + (!payIsChain && payPhase == 1 && (int) (t * 2) % 2 == 0 ? "_" : "");
        text(g, shown, bx + 52, by + 307, font(Font.BOLD, 46), new Color(110, 228, 150));

        if (payPhase == 2) {                                                     // verdict replaces the buttons
            Rectangle br = new Rectangle(bx - 2, by + bh + 8, bw + 4, 76);
            g.setColor(payOk ? new Color(40, 150, 80, 240) : new Color(190, 50, 50, 240));
            g.fillRoundRect(br.x, br.y, br.width, br.height, 22, 22);
            g.setColor(new Color(255, 255, 255, 120));
            g.setStroke(new BasicStroke(3));
            g.drawRoundRect(br.x, br.y, br.width, br.height, 22, 22);
            g.setStroke(new BasicStroke(1));
            g.setFont(font(Font.BOLD, 18));
            PxFM fm2 = pfm(g);
            List<String> ml = wrap(payMsg, fm2, br.width - 36);
            int y0 = br.y + (ml.size() > 1 ? 30 : 42);
            for (int i = 0; i < ml.size(); i++) ctext(g, ml.get(i), br.x + br.width / 2, y0 + i * 24, font(Font.BOLD, 18), Color.WHITE);
        } else {
            payBtn(g, payDelRect(), "DEL", new Color(226, 38, 44), new Color(168, 16, 28));
            payBtn(g, payOkRect(), "OK", new Color(238, 98, 34), new Color(196, 54, 18));
        }
        String hint = payPhase == 2 ? "Click or press any key to continue"
                : payIsChain ? "Press 1-6 or click the coins. BACKSPACE = undo, ENTER = give"
                : "Type the change (or click the money). ENTER = OK";
        g.setFont(font(Font.PLAIN, 13));
        List<String> hl = wrap(hint, pfm(g), 220);
        g.setColor(new Color(10, 10, 16, 190));
        g.fillRoundRect(24, 440, 250, hl.size() * 18 + 14, 12, 12);
        for (int i = 0; i < hl.size(); i++) text(g, hl.get(i), 36, 460 + i * 18, font(Font.PLAIN, 13), new Color(225, 225, 235));

        // ---------- title strip on the windshield frame
        ctext(g, payIsChain ? "PAKIBAYAD PO!  -  Pick up the right coins for the change" : "SINGIL SA PAMASAHE  -  Compute the change!", cx, 22, font(Font.BOLD, 16), new Color(255, 210, 60));
    }

    void drawFuelPanel(Graphics2D g) {
        if (fuelGas != null && fuelGas.kind != 0) { drawShopPanel(g); return; }
        int cx = HUD_W + (W - HUD_W) / 2;
        g.setColor(new Color(0, 0, 0, 170));
        g.fillRect(HUD_W, 0, W - HUD_W, H);
        int pw = 600, ph = 420, px = cx - pw / 2, py = H / 2 - ph / 2;
        g.setColor(new Color(30, 32, 50, 245));
        g.fillRoundRect(px, py, pw, ph, 30, 30);
        g.setColor(new Color(255, 200, 50));
        g.setStroke(new BasicStroke(4));
        g.drawRoundRect(px, py, pw, ph, 30, 30);
        g.setStroke(new BasicStroke(1));
        ctext(g, "PUMPAHAN NI ALING NENA", cx, py + 48, font(Font.BOLD, 30), new Color(255, 215, 70));
        ctext(g, "Gas price: P" + gasPrice() + " per liter", cx, py + 76, font(Font.PLAIN, 15), new Color(200, 205, 230));
        // pump
        g.setColor(new Color(215, 40, 40));
        g.fillRoundRect(px + 50, py + 105, 110, 190, 18, 18);
        g.setColor(Color.WHITE);
        g.fillRect(px + 50, py + 105, 110, 24);
        g.setColor(new Color(20, 45, 30));
        g.fillRoundRect(px + 62, py + 138, 86, 44, 8, 8);
        ctext(g, String.format("%.1f", fuel), px + 105, py + 172, font(Font.BOLD, 28), new Color(120, 255, 160));
        g.setColor(new Color(30, 30, 35));
        g.setStroke(new BasicStroke(8, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g.drawLine(px + 160, py + 200, px + 240, py + 230);
        g.drawLine(px + 240, py + 230, px + 330, py + 210);
        g.setStroke(new BasicStroke(1));
        drawJeepSide(g, px + 440, py + 300, 0.5, jeepSel, drvSel, uiClock, 0);
        if (!pumpDone) {
            for (int i = 0; i < 4; i++) {
                double u = (uiClock * 2 + i * 0.25) % 1.0;
                g.setColor(new Color(255, 200, 60, (int) (220 * (1 - u))));
                g.fillOval(px + 328, py + 212 + (int) (u * 30), 8, 11);
            }
        }
        // fuel bar
        g.setColor(new Color(0, 0, 0, 150));
        g.fillRoundRect(px + 40, py + 320, 520, 30, 14, 14);
        g.setColor(fuel / fuelCap < 0.25 ? new Color(235, 70, 60) : new Color(110, 225, 120));
        g.fillRoundRect(px + 40, py + 320, (int) (520 * fuel / fuelCap), 30, 14, 14);
        g.setColor(Color.WHITE);
        g.drawRoundRect(px + 40, py + 320, 520, 30, 14, 14);
        ctext(g, "E", px + 52, py + 372, font(Font.BOLD, 14), Color.WHITE);
        ctext(g, "F", px + 548, py + 372, font(Font.BOLD, 14), Color.WHITE);
        ctext(g, (int) fuel + " / " + (int) fuelCap + " L     Bayad: P" + (int) Math.round(fuelCost) + "     Pera: P" + (int) money, cx, py + 372, font(Font.BOLD, 16), Color.WHITE);
        ctext(g, pumpDone ? (fuel >= fuelCap - 0.01 ? "FULL TANK!  Press ENTER" : "Walang pambayad!  Press ENTER") : "Nagpapagas...  (ENTER to stop)", cx, py + 405, font(Font.BOLD, 16), new Color(255, 225, 100));
    }

    // ---------------------------------------------------------------- first-person driving view
    // true pinhole camera at the driver's eyes: horizon POV_HY, focal length POV_F, eye height POV_EYE (world px)
    // (instance fields: the same pinhole drives the cockpit view and the 2.5D chase camera behind the jeep)
    int POV_HY = 262;
    double POV_F = 560, POV_EYE = 58, POV_LAT = 1.0, POV_CAM = 14, POV_DRV = 12;
    boolean cockpit;                 // pov && cockpit = driver's seat, pov && !cockpit = chase camera, !pov = original top-down
    double camJx = 620, camT;

    boolean chase() { return pov && !cockpit; }
    double zMin() { return chase() ? -170 : 4; }

    // Only three driving views: semi top-back chase, driver's-seat first person, and top-down.
    // 0 = rear chase, 1 = inside jeep (driver POV), 2 = top-down.
    int camView = 0;
    //                                  HY   EYE  CAM    F
    static final double[][] RIGS = {{226, 118, -232, 560}, {238, 92, -168, 600}, {206, 200, -372, 520}, {252, 74, -128, 640}};
    final double[] rig = {226, 118, -232, 560};
    static final double[] SCENE_RIG = {214, 168, -310, 540};   // zoomed-out shot: the whole jeep, the stop and the passengers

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

    /** z = distance ahead of the jeep reference line (JEEP_Y - 40); camera sits at the driver's seat. */
    double pk(double z) { return POV_F / Math.max(z + (40 - POV_CAM), 20); }
    double pgy(double k) { return POV_HY + POV_EYE * k; }
    double pxs(double rel, double k) { return HUD_W + (W - HUD_W) / 2.0 + (rel + POV_DRV) * k; }

    static Color mix(Color a, Color b, double t) {
        t = t < 0 ? 0 : Math.min(t, 1);
        return new Color((int) (a.getRed() + (b.getRed() - a.getRed()) * t), (int) (a.getGreen() + (b.getGreen() - a.getGreen()) * t),
                (int) (a.getBlue() + (b.getBlue() - a.getBlue()) * t));
    }

    Color shade(Color c, double f) {
        f = clamp(f, 0, 1);
        return new Color((int) (c.getRed() * f), (int) (c.getGreen() * f), (int) (c.getBlue() * f));
    }

    void drawPov(Graphics2D g) {
        setCam();
        if (chase()) { drawChase(g); return; }
        final int gx = HUD_W, gw = W - HUD_W, cx = gx + gw / 2;
        double bobY = Math.sin(scroll * 0.06) * Math.min(2.5, speed * 0.3);
        AffineTransform base = g.getTransform();
        g.translate(0, bobY);

        Color s1 = scn == 0 ? new Color(110, 190, 250) : scn == 1 ? new Color(135, 165, 205) : new Color(110, 70, 150);
        Color s2 = scn == 0 ? new Color(225, 242, 255) : scn == 1 ? new Color(230, 226, 216) : new Color(255, 170, 90);
        g.setPaint(new GradientPaint(0, -10, s1, 0, POV_HY, s2));
        g.fillRect(gx - 10, -12, gw + 20, POV_HY + 14);
        double sunX = cx + 230 - roadShift(JEEP_Y - 700) * 0.4 - (jx - 620) * 0.05;
        int sunY = scn == 2 ? POV_HY - 34 : POV_HY - 120;
        Color sunC = scn == 2 ? new Color(255, 190, 110) : new Color(255, 250, 225);
        g.setPaint(new RadialGradientPaint(new Point2D.Double(sunX, sunY), scn == 2 ? 230f : 150f, new float[]{0f, 0.25f, 1f},
                new Color[]{new Color(255, 255, 240, 235), new Color(sunC.getRed(), sunC.getGreen(), sunC.getBlue(), 120), new Color(sunC.getRed(), sunC.getGreen(), sunC.getBlue(), 0)}));
        g.fillRect(gx - 10, -12, gw + 20, POV_HY + 14);
        g.setColor(scn == 2 ? new Color(255, 190, 150, 90) : new Color(255, 255, 255, scn == 1 ? 120 : 150));
        Random cr = new Random(7 + scn);
        for (int i = 0; i < 9; i++) {
            double cxn = ((cr.nextInt(1400) + uiClock * (4 + i % 3)) % 1400) - 200;
            int cyn = 40 + cr.nextInt(120);
            for (int q = 0; q < 4; q++) g.fillOval((int) cxn + q * 26 - 20, cyn + (q % 2) * 6, 70 + cr.nextInt(40), 26 + cr.nextInt(12));
        }
        double far = roadShift(JEEP_Y - 600) * 0.3 - jx * 0.05;
        Color bg1 = scn == 0 ? new Color(80, 140, 90) : scn == 1 ? new Color(110, 120, 150) : new Color(70, 50, 100);
        Random sr = new Random(91 + scn);
        g.setColor(mix(bg1, s2, 0.6));
        for (int x = gx - 80; x < gx + gw + 80; x += 52) {
            int bh = 50 + sr.nextInt(100);
            g.fillRect((int) (x + far * 0.6), POV_HY - bh, 50, bh + 2);
        }
        g.setColor(mix(bg1, s2, 0.28));
        for (int x = gx - 60; x < gx + gw + 60; x += 40) {
            int bh = 30 + sr.nextInt(80);
            g.fillRect((int) (x + far), POV_HY - bh, 38, bh + 2);
        }
        Color grass = scn == 0 ? new Color(88, 160, 76) : scn == 1 ? new Color(112, 114, 124) : new Color(84, 70, 98);
        Color sidewalk = new Color(176, 174, 168), asphalt = new Color(56, 57, 64);

        // ground slices
        for (int sy = POV_HY + 2; sy < 640; sy += 3) {
            double dy = sy - POV_HY;
            double k = dy / POV_EYE;                       // screen pixels per world pixel on this row
            double zc = POV_F * POV_EYE / dy;              // distance ahead of the driver's eyes
            double yw = JEEP_Y - POV_CAM - zc;
            double rcen = pxs(620 + roadShift(yw) - jx, k);
            double w = scroll + POV_CAM + zc;
            double hw = 240 * POV_LAT * k, sw = 50 * POV_LAT * k;
            double wpp = 3 * zc / dy;
            g.setColor(grass);
            g.fillRect(gx - 10, sy, gw + 20, 4);
            g.setColor(sidewalk);
            g.fillRect((int) (rcen - hw - sw), sy, (int) (2 * (hw + sw)) + 1, 4);
            g.setColor(asphalt);
            g.fillRect((int) (rcen - hw), sy, (int) (2 * hw) + 1, 4);
            boolean inInter = false;
            for (Inter in : inters) if (Math.abs(yw - in.y) < 62) { inInter = true; break; }
            if (inInter) {
                g.setColor(asphalt);
                g.fillRect(gx - 10, sy, gw + 20, 4);
            } else {
                int ew = Math.max(1, (int) (3 * POV_LAT * k));
                g.setColor(new Color(235, 235, 235));
                g.fillRect((int) (rcen - 232 * POV_LAT * k), sy, ew, 4);
                g.fillRect((int) (rcen + 232 * POV_LAT * k), sy, ew, 4);
                int lw = Math.max(1, (int) (3 * POV_LAT * k));
                g.setColor(new Color(255, 205, 40));
                g.fillRect((int) (rcen - 4 * POV_LAT * k) - lw / 2, sy, lw, 4);
                g.fillRect((int) (rcen + 4 * POV_LAT * k) - lw / 2, sy, lw, 4);
                if (((w % 80) + 80) % 80 < 40) {
                    g.setColor(new Color(230, 230, 230));
                    for (int lane = -1; lane <= 1; lane += 2) g.fillRect((int) (rcen + lane * 120 * POV_LAT * k) - lw / 2, sy, lw, 4);
                }
            }
            for (Inter in : inters) {
                if (Math.abs(yw - (in.y + 104)) < Math.max(4, wpp * 0.6)) {
                    int ls = light(in);
                    g.setColor(ls == 2 ? new Color(255, 60, 60) : ls == 1 ? new Color(255, 210, 60) : new Color(240, 240, 240));
                    g.fillRect((int) rcen, sy, (int) hw, 4);
                }
            }
            for (Crosswalk cw : cws) {
                if (Math.abs(yw - cw.y) < Math.max(14, wpp * 0.6)) {
                    g.setColor(new Color(240, 240, 240));
                    for (double so = -230; so < 226; so += 32) {
                        g.fillRect((int) (rcen + so * POV_LAT * k), sy, Math.max(1, (int) (18 * POV_LAT * k)), 4);
                    }
                }
            }
        }

        // buildings along both sides
        double baseW = scroll + 40;
        Color[] pal = scn == 0
                ? new Color[]{new Color(215, 165, 110), new Color(200, 140, 100), new Color(225, 195, 130), new Color(170, 140, 110)}
                : scn == 1 ? new Color[]{new Color(170, 130, 120), new Color(120, 150, 180), new Color(190, 170, 110), new Color(140, 140, 160)}
                : new Color[]{new Color(150, 110, 150), new Color(110, 100, 160), new Color(180, 100, 90), new Color(100, 120, 150)};
        for (int j = 7; j >= 0; j--) {
            long bidx = (long) Math.floor(baseW / 120.0) + j;
            double zN = bidx * 120.0 - baseW, zF = zN + 120;
            if (zF < 8 || zN > 800) continue;
            zN = Math.max(zN, 4);
            for (int side = -1; side <= 1; side += 2) {
                Random br = new Random(bidx * 7919L + (side < 0 ? 13 : 57) + scn * 101L);
                double hh = scn == 0 ? 55 + br.nextInt(45) : 130 + br.nextInt(200);
                Color col = pal[br.nextInt(pal.length)];
                double k1 = pk(zN), k2 = pk(zF);
                double y1 = JEEP_Y - 40 - zN, y2 = JEEP_Y - 40 - zF;
                double xi1 = pxs(620 + roadShift(y1) + side * 300 - jx, k1), xi2 = pxs(620 + roadShift(y2) + side * 300 - jx, k2);
                double gy1 = pgy(k1), gy2 = pgy(k2);
                double h1 = hh * POV_LAT * k1 * 0.9, h2 = hh * POV_LAT * k2 * 0.9;
                g.setColor(mix(shade(col, 0.5 + 0.5 * k1), s2, clamp(zN / 2600.0, 0, 0.7)));
                g.fillPolygon(new int[]{(int) xi1, (int) xi2, (int) xi2, (int) xi1},
                        new int[]{(int) gy1, (int) gy2, (int) (gy2 - h2), (int) (gy1 - h1)}, 4);
                g.setColor(new Color(255, 255, 255, 45));
                for (int fl = 1; fl <= 3; fl++) {
                    double tt = fl / 4.0;
                    g.drawLine((int) xi1, (int) (gy1 - h1 * tt), (int) xi2, (int) (gy2 - h2 * tt));
                }
                Random wr = new Random(bidx * 131L + side * 17L + scn);
                int floors = Math.max(1, (int) (hh / (scn == 0 ? 50 : 38))), bays = 4;
                double fogW = clamp(zN / 2600.0, 0, 0.7);
                for (int fl2 = 0; fl2 < floors; fl2++) {
                    for (int bay = 0; bay < bays; bay++) {
                        double t0 = (bay + 0.22) / bays, t1 = (bay + 0.78) / bays;
                        double v0 = (fl2 + 0.28) / floors, v1 = (fl2 + 0.74) / floors;
                        double xa = xi1 + (xi2 - xi1) * t0, xb = xi1 + (xi2 - xi1) * t1;
                        double ga = gy1 + (gy2 - gy1) * t0, gb = gy1 + (gy2 - gy1) * t1;
                        double ha = h1 + (h2 - h1) * t0, hb = h1 + (h2 - h1) * t1;
                        boolean lit = scn == 2 ? wr.nextInt(3) != 0 : wr.nextInt(7) == 0;
                        Color wc = lit ? new Color(255, 222, 130) : new Color(120, 160, 190);
                        g.setColor(mix(shade(wc, 0.55 + 0.45 * k1), s2, fogW));
                        g.fillPolygon(new int[]{(int) xa, (int) xb, (int) xb, (int) xa},
                                new int[]{(int) (ga - ha * v0), (int) (gb - hb * v0), (int) (gb - hb * v1), (int) (ga - ha * v1)}, 4);
                    }
                }
                if (scn == 0 && br.nextInt(2) == 0) {
                    // coconut tree at the kerb
                    double zt = (zN + zF) / 2, kt = pk(zt), yt = JEEP_Y - 40 - zt;
                    double tx = pxs(620 + roadShift(yt) + side * 262 - jx, kt), ty = pgy(kt);
                    g.setColor(new Color(110, 75, 45));
                    g.setStroke(new BasicStroke(Math.max(1f, (float) (7 * kt))));
                    g.drawLine((int) tx, (int) ty, (int) tx, (int) (ty - 150 * kt * POV_LAT));
                    g.setColor(new Color(40, 130, 60));
                    g.fillOval((int) (tx - 38 * kt * POV_LAT), (int) (ty - 170 * kt * POV_LAT), (int) (76 * kt * POV_LAT), (int) (34 * kt * POV_LAT));
                    g.setStroke(new BasicStroke(1));
                }
            }
        }

        g.setPaint(new GradientPaint(0, POV_HY - 6, new Color(s2.getRed(), s2.getGreen(), s2.getBlue(), 230), 0, POV_HY + 120, new Color(s2.getRed(), s2.getGreen(), s2.getBlue(), 0)));
        g.fillRect(gx - 10, POV_HY - 6, gw + 20, 126);

        List<Spr> spr = povSprites(g);
        spr.sort((a, b) -> Double.compare(b.z, a.z));
        Composite oc2 = g.getComposite();
        for (Spr sp : spr) {
            float al = (float) clamp(1.15 - sp.z / 2400.0, 0.3, 1);
            g.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, al));
            sp.draw.run();
        }
        g.setComposite(oc2);

        g.setTransform(base);

        double steerAng = ((kR ? 1 : 0) - (kL ? 1 : 0)) * 0.45;
        drawWindshield(g, cx, sunX, sunY);
        drawHood(g, cx);
        drawCockpit(g, uiClock, steerAng);
        if (state == State.PAY) return;          // payment view: nothing but the cockpit behind the fare box

        drawMsg(g, 196);
        drawAlerts(g, 236);
        drawJeepBubblesAt(g, cx, 262);
        AffineTransform at = g.getTransform();
        g.translate(cx - jx, 470 - JEEP_Y);
        drawFts(g);
        g.setTransform(at);
        // prompts for things beside the jeep (they are out of sight in POV)
        String prompt = null;
        if (nearestGas() != null) prompt = "GASOLINAHAN sa tabi mo - bagalan at pindutin ang SPACE";
        else if (nearestTerminal() != null) prompt = "TERMINAL sa tabi mo - bagalan at pindutin ang SPACE";
        else {
            Shed ns = nearestShed();
            if (ns != null) prompt = "Waiting shed sa " + (ns.left ? "kaliwa" : "kanan") + " - bagalan at pindutin ang SPACE";
        }
        if (prompt != null && state == State.PLAY) banner(g, prompt, cx, 214, new Color(30, 130, 80, 235));
    }

    /** Everything that stands on the road (sheds, cars, hazards, signals, pedestrians...), unsorted. */
    List<Spr> povSprites(Graphics2D g) {
        // sprites (far to near)
        List<Spr> spr = new ArrayList<>();
        for (Shed sh0 : sheds) {
            final Shed sh = sh0;
            final double z = JEEP_Y - 40 - sh.y;
            if (z < zMin() || z > 800) continue;
            spr.add(new Spr(z, () -> povShed(g, sh, z)));
        }
        for (Gas gs0 : gases) {
            final Gas gs = gs0;
            final double z = JEEP_Y - 40 - gs.y;
            if (z < zMin() || z > 800) continue;
            spr.add(new Spr(z, () -> povGas(g, gs, z)));
        }
        for (Term tm0 : terms) {
            final Term tm = tm0;
            final double z = JEEP_Y - 40 - tm.y;
            if (z < zMin() || z > 800) continue;
            spr.add(new Spr(z, () -> povTerminal(g, tm, z)));
        }
        for (Ev e0 : evs) {
            final Ev e = e0;
            if (e.type == EV_FLOOD || e.type == EV_WORKS) {
                final double zF = JEEP_Y - 40 - (e.y - e.half), zN = JEEP_Y - 40 - (e.y + e.half);
                if (zF < zMin() || zN > 800) continue;
                spr.add(new Spr(Math.min(zF, 800), () -> povEvent(g, e)));
            } else if (e.type == EV_AMBU) {
                final double z = JEEP_Y - 40 - (e.y - 55);
                if (z < zMin() || z > 800) continue;
                spr.add(new Spr(z, () -> povAmbulance(g, e, z)));
            }
        }
        for (Hazard hz0 : hazards) {
            final Hazard hz = hz0;
            final double z = JEEP_Y - 40 - hz.y;
            if (z < zMin() || z > 800) continue;
            spr.add(new Spr(z, () -> povHazard(g, hz, z)));
        }
        for (Inter in0 : inters) {
            final Inter in = in0;
            final double z = JEEP_Y - 40 - (in.y + 118);
            if (z < zMin() || z > 800) continue;
            spr.add(new Spr(z, () -> povSignalAt(g, in.y + 118, light(in), z)));
        }
        for (Crosswalk cw0 : cws) {
            final Crosswalk cw = cw0;
            final double zp = JEEP_Y - 40 - (cw.y - 24);
            if (zp >= zMin() && zp <= 800) spr.add(new Spr(zp, () -> povPedSignal(g, cw, zp)));
            if (cw.in == null) {
                final double z2 = JEEP_Y - 40 - (cw.y + 60);
                if (z2 >= zMin() && z2 <= 800) spr.add(new Spr(z2, () -> povSignalAt(g, cw.y + 60, cwLight(cw), z2)));
            }
        }
        for (Crosswalk cw0 : cws) {
            for (Ped pd0 : cw0.peds) {
                final Crosswalk cw = cw0;
                final Ped pd = pd0;
                final double z = JEEP_Y - 40 - (cw.y + pd.off);
                if (z < zMin() || z > 800) continue;
                spr.add(new Spr(z, () -> {
                    double k = pk(z);
                    double sx = pxs(pd.x + roadShift(cw.y) - jx, k);
                    figFace = pd.dir > 0 ? 1 : pd.dir < 0 ? -1 : 0; drawFigure(g, sx, pgy(k), 0.21 * k, pd.skin, pd.shirt, pd.style, Math.sin(pd.x * 0.25) * 3 * k, false, false); figFace = 0;
                }));
            }
        }
        for (Car c0 : cars) {
            final Car c = c0;
            final double z = JEEP_Y - 40 - (c.y + c.h / 2.0);
            if (z < zMin() || z > 800) continue;
            spr.add(new Spr(z, () -> {
                double k = pk(z);
                double sx = pxs(c.x + roadShift(c.y) - jx, k);
                povCar(g, sx, pgy(k), k, c.type, c.w, c.c, c.opp, c.brake);
            }));
        }
        for (XCar x0 : xcars) {
            final XCar x = x0;
            final double z = JEEP_Y - 40 - (x.in.y + x.off);
            if (z < zMin() || z > 800) continue;
            spr.add(new Spr(z, () -> {
                double k = pk(z);
                double sx = pxs(x.x - jx, k);
                double s = POV_LAT * k;
                int w = (int) (96 * s), h = (int) (40 * s);
                int bx = (int) (sx - w / 2.0), by = (int) pgy(k) - h;
                g.setColor(new Color(0, 0, 0, 70));
                g.fillOval(bx, (int) pgy(k) - Math.max(2, (int) (4 * s)), w, Math.max(3, (int) (9 * s)));
                g.setColor(x.c);
                g.fillRoundRect(bx, by + h / 3, w, 2 * h / 3, 8, 8);
                g.setColor(x.c.darker());
                g.fillRoundRect(bx + w / 5, by, 3 * w / 5, h / 2, 8, 8);
                g.setColor(new Color(140, 190, 225));
                g.fillRect(bx + w / 4, by + h / 12, w / 2, h / 3);
                g.setColor(new Color(255, 240, 150));
                g.fillOval(x.dir > 0 ? bx + w - w / 8 : bx, by + h / 2, Math.max(2, w / 8), Math.max(2, h / 6));
                g.setColor(new Color(20, 20, 22));
                g.fillOval(bx + w / 8, by + h - h / 5, h / 3, h / 3);
                g.fillOval(bx + w - w / 8 - h / 3, by + h - h / 5, h / 3, h / 3);
            }));
        }
        return spr;
    }

    /** Glass tint, reflections, dust and sun glare on the windscreen. */
    void drawWindshield(Graphics2D g, int cx, double sunX, int sunY) {
        g.setPaint(new GradientPaint(0, 26, new Color(20, 40, 60, 70), 0, 230, new Color(20, 40, 60, 0)));
        g.fillRect(0, 26, W, 210);
        g.setColor(new Color(255, 255, 255, 22));
        g.fillPolygon(new int[]{cx - 420, cx - 330, cx - 90, cx - 180}, new int[]{26, 26, 560, 560}, 4);
        g.setColor(new Color(255, 255, 255, 14));
        g.fillPolygon(new int[]{cx - 300, cx - 250, cx - 10, cx - 60}, new int[]{26, 26, 560, 560}, 4);
        Random r = new Random(5);
        g.setColor(new Color(255, 255, 255, 26));
        for (int i = 0; i < 70; i++) {
            int x = r.nextInt(W), y = 470 + r.nextInt(100), d = 1 + r.nextInt(3);
            g.fillOval(x, y, d, d);
        }
        Color gl = scn == 2 ? new Color(255, 170, 90) : new Color(255, 250, 220);
        g.setPaint(new RadialGradientPaint(new Point2D.Double(sunX, sunY), 190f, new float[]{0f, 1f},
                new Color[]{new Color(gl.getRed(), gl.getGreen(), gl.getBlue(), scn == 1 ? 40 : 95), new Color(gl.getRed(), gl.getGreen(), gl.getBlue(), 0)}));
        g.fillRect(0, 26, W, 330);
        // --- Custom Jeepney Sign Board (Dynamic Physics-Based Sway, Sharp Edges) ---
    Graphics2D g2d = (Graphics2D) g.create();
    
    // Set font first to measure exact text dimensions
    g2d.setFont(font(Font.BOLD, 21));
    PxFM fm = pfm(g2d);
    
    String line1 = "ALABANG";
    String line2 = "kiss dyan?";
    
    // Padding to make the sign board slightly bigger than the text
    int paddingX = 36;
    int paddingY = 28;
    int textMaxWidth = Math.max(fm.stringWidth(line1), fm.stringWidth(line2));
    
    int signW = textMaxWidth + paddingX;
    int signH = (fm.getHeight() * 2) + paddingY;
    
    // Base lower right positioning on the windshield[cite: 1]
    boolean payView = state == State.PAY;
    int baseX = payView ? cx + 236 : cx + 160;
    int baseY = payView ? 172 : 325;

    // --- Dynamic Sway Based on Vehicle Speed ---
    double time = System.currentTimeMillis() / 1000.0;
    
    // Scale movement intensity by current speed (if speed is 0, movement smoothly settles/stops)
    double speedFactor = Math.min(1.0, speed / MAX_SPEED); 
    
    // Sway intensity dampens down to 0 when the jeepney stops completely
    int swayOffsetX = (int) (Math.sin(time * 6.0) * 4 * speedFactor);
    int swayOffsetY = (int) (Math.abs(Math.cos(time * 6.0)) * 2 * speedFactor);

    int signX = baseX + swayOffsetX;
    int signY = baseY + swayOffsetY;
    if (payView) {                                   // driver's pay view: bigger board hanging from the roof on two strings
        g2d.translate(baseX, baseY);
        g2d.scale(1.45, 1.45);
        g2d.translate(-baseX, -baseY);
        g2d.setColor(new Color(205, 205, 212));
        g2d.setStroke(new BasicStroke(2));
        g2d.drawLine(baseX + 12, -60, baseX + 12, baseY);
        g2d.drawLine(baseX + signW - 12, -60, baseX + signW - 12, baseY);
    }

    // Swing tilt angle scales down with speed as well
    double swingAngle = Math.sin(time * 6.0) * 0.03 * speedFactor; 
    g2d.rotate(swingAngle, signX + signW / 2.0, signY);

    // Draw sharp-edged black signboard background
    g2d.setColor(new Color(15, 15, 15)); 
    g2d.fillRect(signX, signY, signW, signH);

    // Draw a sharp black outline/border
    g2d.setColor(Color.BLACK);
    g2d.setStroke(new BasicStroke(2));
    g2d.drawRect(signX, signY, signW, signH);
    
    // Center text horizontally within the board width
    int textX1 = signX + (signW - fm.stringWidth(line1)) / 2;
    int textX2 = signX + (signW - fm.stringWidth(line2)) / 2;
    
    // Calculate vertical spacing so both lines sit cleanly in the middle of the board height
    int textStartY = signY + (signH - (fm.getHeight() * 2)) / 2 + fm.getHeight() - 4;
    
    // Draw "ALABANG" in Neon Green
    g2d.setColor(new Color(57, 255, 20)); 
    ds(g2d, line1, textX1, textStartY);
    
    // Draw "kiss dyan?" in Neon Pink
    g2d.setColor(new Color(255, 20, 147)); 
    ds(g2d, line2, textX2, textStartY + fm.getHeight());
    
    // --- Draw Hanging Pins / Suction Cups at the top corners (Anchored in place) ---
    int pinSize = 6;
    // Left pin
    g2d.setColor(new Color(200, 200, 200)); 
    g2d.fillOval(baseX + 12 - pinSize / 2, baseY - pinSize / 2, pinSize, pinSize);
    g2d.setColor(Color.BLACK);
    g2d.drawOval(baseX + 12 - pinSize / 2, baseY - pinSize / 2, pinSize, pinSize);
    
    // Right pin
    g2d.setColor(new Color(200, 200, 200));
    g2d.fillOval(baseX + signW - 12 - pinSize / 2, baseY - pinSize / 2, pinSize, pinSize);
    g2d.setColor(Color.BLACK);
    g2d.drawOval(baseX + signW - 12 - pinSize / 2, baseY - pinSize / 2, pinSize, pinSize);
    
    g2d.dispose();
    // End
    }


    void drawExiters(Graphics2D g) {
        for (Exiter e : exiters) {
            double u = Math.min(1, e.t / 1.8);
            double ex = e.x0 + u * 56, ey = JEEP_Y + 66 + (scroll - e.s0) + u * 4;
            if (ey > H + 20) continue;
            g.setColor(new Color(0, 0, 0, 50));
            g.fillOval((int) ex - 8, (int) ey + 2, 16, 8);
            vfo(g, ex - 6, ey - 5, 12, 10, e.shirt);
            drawHeadTop(g, ex, ey - 1, 5, e.skin, e.style, null);
        }
    }

    /** Rear-view mirror: shows who is still seated, who wants to get off, and anyone stepping out behind the jeep. */
    /** projection used inside the rear-view mirror: X = jeep-relative x, t = distance behind the driver, hh = height above the road */
    Point2D.Double mp(double cxm, double hy, double s0, double X, double t, double hh) {
        double k = 348 * s0 / (Math.max(t, 3) + 100);
        return new Point2D.Double(cxm + X * k * 2.2, hy + (62 - hh) * k);   // wide-angle: stretched sideways like a convex mirror
    }


    /** The rear-view mirror: the inside of the jeepney seen from the driver's seat looking back - benches, passengers,
     *  the rear step and the street behind, including people climbing in or out. */
    void drawMirror(Graphics2D g, int x, int y, int w, int h) {
        final int cx = x + w / 2;
        g.setColor(new Color(40, 42, 50));
        g.fillRect(cx - 4, 26, 8, Math.max(0, y - 26));
        vfr(g, x - 8, y - 8, w + 16, h + 16, 24, new Color(52, 54, 64));
        Shape old = g.getClip();
        g.clip(new RoundRectangle2D.Double(x, y, w, h, 16, 16));
        final double s0 = Math.min(w / 420.0, h / 185.0), cxm = cx, hy = y + h * 0.40;
        Color body = JEEP_COL[jeepSel], acc = JEEP_ACC[jeepSel];
        final double TR = 90;                                              // the open back is 70 units behind the driver
        Point2D.Double oTL = mp(cxm, hy, s0, -27, TR, 86), oTR = mp(cxm, hy, s0, 27, TR, 86), oBR = mp(cxm, hy, s0, 27, TR, 20), oBL = mp(cxm, hy, s0, -27, TR, 20);
        double ox = oTL.x, oy = oTL.y, ow = oTR.x - oTL.x, oh = oBL.y - oTL.y;
        g.setColor(new Color(60, 56, 66));
        g.fillRect(x, y, w, h);
        // ---- the street behind us, seen through the open back
        Shape pre = g.getClip();
        Path2D.Double opening = new Path2D.Double();
        opening.moveTo(oTL.x, oTL.y); opening.lineTo(oTR.x, oTR.y); opening.lineTo(oBR.x, oBR.y); opening.lineTo(oBL.x, oBL.y); opening.closePath();
        g.clip(opening);
        g.setPaint(new GradientPaint(0, (float) oy, scn == 2 ? new Color(150, 110, 190) : new Color(110, 180, 244), 0, (float) hy, scn == 2 ? new Color(255, 190, 130) : new Color(226, 240, 250)));
        g.fillRect((int) ox - 2, (int) oy - 2, (int) ow + 4, (int) (hy - oy) + 3);
        Random br = new Random(5 + scn);
        for (int bx = (int) ox - 6; bx < ox + ow + 6; bx += 14) {
            int bh = 6 + br.nextInt(20);
            g.setColor(mix(new Color(150, 170, 206), skyHaze, 0.3));
            g.fillRect(bx, (int) hy - bh, 12, bh + 1);
        }
        g.setColor(new Color(124, 176, 100));
        g.fillRect((int) ox - 2, (int) hy, (int) ow + 4, (int) oh);
        Path2D.Double road = new Path2D.Double();
        for (int i = 0; i <= 12; i++) { double t = TR + i * i * 12; Point2D.Double q = mp(cxm, hy, s0, -78, t, 0); if (i == 0) road.moveTo(q.x, q.y); else road.lineTo(q.x, q.y); }
        for (int i = 12; i >= 0; i--) { double t = TR + i * i * 12; Point2D.Double q = mp(cxm, hy, s0, 78, t, 0); road.lineTo(q.x, q.y); }
        road.closePath();
        g.setColor(new Color(92, 94, 108));
        g.fill(road);
        g.setColor(new Color(246, 190, 60));
        for (int i = 0; i < 9; i++) {
            Point2D.Double a = mp(cxm, hy, s0, 0, TR + i * i * 9, 0), b = mp(cxm, hy, s0, 0, TR + i * i * 9 + 14 + i * 4, 0);
            g.setStroke(new BasicStroke((float) Math.max(1, 3.2 * (a.y - hy) / (hy + 62 * 348 * s0 / (TR + 100) - hy + 1) * 2)));
            g.draw(new Line2D.Double(a, b));
        }
        g.setStroke(new BasicStroke(1));
        // police car / ambulance coming up behind us
        if (pol != null && pol.st < 2) {
            boolean pf = (System.currentTimeMillis() / 150) % 2 == 0;
            g.setColor(pf ? new Color(255, 50, 50) : new Color(60, 60, 90));
            g.fillRect((int) (ox + ow * 0.3), (int) (oy + oh * 0.5), (int) (ow * 0.2), 7);
            g.setColor(pf ? new Color(60, 60, 90) : new Color(70, 130, 255));
            g.fillRect((int) (ox + ow * 0.5), (int) (oy + oh * 0.5), (int) (ow * 0.2), 7);
            g.setColor(Color.WHITE);
            g.fillRect((int) (ox + ow * 0.3), (int) (oy + oh * 0.5) + 7, (int) (ow * 0.4), 12);
            ctext(g, "PULIS", (int) (ox + ow / 2), (int) (oy + oh * 0.5) + 17, font(Font.BOLD, 9), new Color(30, 60, 170));
        }
        Ev amb = ambulance();
        if (amb != null && amb.y > JEEP_Y - 10 && amb.y < JEEP_Y + 900) {
            double u = clamp((amb.y - JEEP_Y) / 900.0, 0, 1);
            boolean af = (System.currentTimeMillis() / 140) % 2 == 0;
            int aw = (int) (ow * (0.7 - 0.4 * u)), ah = (int) (oh * (0.4 - 0.22 * u));
            int acx = (int) (ox + ow / 2), ay = (int) (oy + oh * 0.75) - ah;
            g.setColor(Color.WHITE);
            g.fillRoundRect(acx - aw / 2, ay, aw, ah, 6, 6);
            g.setColor(af ? new Color(255, 50, 50) : new Color(70, 130, 255));
            g.fillRect(acx - aw / 2, ay, aw, Math.max(2, ah / 5));
        }
        // people on the ground behind the jeep (waiting to climb in, or walking away after getting off)
        List<MSpr> sp = new ArrayList<>();
        if (state == State.SCENE && sceneMode != 2) {
            int n = sceneActors.size();
            for (int i = 0; i < n; i++) {
                final Actor a = sceneActors.get(i);
                final APose ap = actorPose(a, i, n);
                if (ap.kind == 1) {
                    final double t = -10 - ap.z;
                    sp.add(new MSpr(t, () -> {
                        double k = 348 * s0 / (Math.max(t, 3) + 100);
                        Point2D.Double f = mp(cxm, hy, s0, ap.x, t, 0);
                        g.setColor(new Color(0, 0, 0, 50));
                        g.fill(new Ellipse2D.Double(f.x - 10 * k, f.y - 2 * k, 22 * k, 5 * k));
                        figFace = ap.face; drawFigure(g, f.x, f.y, 0.30 * k, a.skin, a.shirt, a.style, ap.walking ? 1 : 0, false, false); figFace = 0;
                    }));
                } else if (ap.kind == 2) {
                    final double t = -10 - ap.z;
                    sp.add(new MSpr(t, () -> {
                        double k = 348 * s0 / (Math.max(t, 3) + 100);
                        drawBust(g, a.skin, a.shirt, a.style, mp(cxm, hy, s0, ap.x, t, ap.h), 0.30 * k, false);
                    }));
                }
            }
        }
        for (Exiter e : exiters) {
            final double u = Math.min(1, e.t / 1.8);
            final double ez = -106 - (scroll - e.s0) - 4 * u, ex = e.x0 + u * 56 - jx;
            final double t = -10 - ez;
            if (t > 700) continue;
            final Exiter fe = e;
            sp.add(new MSpr(t, () -> {
                double k = 348 * s0 / (Math.max(t, 3) + 100);
                Point2D.Double f = mp(cxm, hy, s0, ex, t, 0);
                figFace = 1; drawFigure(g, f.x, f.y, 0.30 * k, fe.skin, fe.shirt, fe.style, u < 1 ? 1 : 0, false, false); figFace = 0;
            }));
        }
        sp.sort((a, b) -> Double.compare(b.t, a.t));
        for (MSpr m : sp) m.r.run();
        g.setClip(pre);
        // ---- floor, ceiling and walls of the cabin
        Color wall = lit(body, 0.74);
        for (int side = -1; side <= 1; side += 2) {
            fillP(g, wall, mp(cxm, hy, s0, side * 29, 22, 20), mp(cxm, hy, s0, side * 29, TR, 20), mp(cxm, hy, s0, side * 29, TR, 90), mp(cxm, hy, s0, side * 29, 22, 90));
            fillP(g, lit(acc, 0.85), mp(cxm, hy, s0, side * 29, 22, 36), mp(cxm, hy, s0, side * 29, TR, 36), mp(cxm, hy, s0, side * 29, TR, 42), mp(cxm, hy, s0, side * 29, 22, 42));
            for (double t0 = 26; t0 < TR - 14; t0 += 20) {                  // window panes with a sliver of street
                fillP(g, new Color(150, 200, 232), mp(cxm, hy, s0, side * 29, t0, 54), mp(cxm, hy, s0, side * 29, t0 + 17, 54), mp(cxm, hy, s0, side * 29, t0 + 17, 82), mp(cxm, hy, s0, side * 29, t0, 82));
                fillP(g, new Color(255, 255, 255, 70), mp(cxm, hy, s0, side * 29, t0 + 2, 56), mp(cxm, hy, s0, side * 29, t0 + 6, 56), mp(cxm, hy, s0, side * 29, t0 + 10, 80), mp(cxm, hy, s0, side * 29, t0 + 6, 80));
            }
        }
        fillP(g, new Color(122, 46, 56), mp(cxm, hy, s0, -29, 22, 20), mp(cxm, hy, s0, 29, 22, 20), mp(cxm, hy, s0, 29, TR, 20), mp(cxm, hy, s0, -29, TR, 20));
        for (double t0 = 28; t0 < TR; t0 += 9) fillP(g, new Color(0, 0, 0, 38), mp(cxm, hy, s0, -29, t0, 20), mp(cxm, hy, s0, 29, t0, 20), mp(cxm, hy, s0, 29, t0 + 1.2, 20), mp(cxm, hy, s0, -29, t0 + 1.2, 20));
        fillP(g, new Color(236, 232, 222), mp(cxm, hy, s0, -29, 22, 90), mp(cxm, hy, s0, 29, 22, 90), mp(cxm, hy, s0, 29, TR, 90), mp(cxm, hy, s0, -29, TR, 90));
        for (double t0 = 32; t0 < TR; t0 += 22) fillP(g, new Color(170, 168, 160), mp(cxm, hy, s0, -29, t0, 90), mp(cxm, hy, s0, 29, t0, 90), mp(cxm, hy, s0, 29, t0 + 2, 90), mp(cxm, hy, s0, -29, t0 + 2, 90));
        fillP(g, new Color(255, 244, 200), mp(cxm, hy, s0, -8, 32, 90), mp(cxm, hy, s0, 8, 32, 90), mp(cxm, hy, s0, 8, 60, 90), mp(cxm, hy, s0, -8, 60, 90));    // dome light
        // ---- benches along both sides
        Color bench = new Color(176, 110, 70);
        for (int side = -1; side <= 1; side += 2) {
            fillP(g, bench, mp(cxm, hy, s0, side * 9, 26, 28), mp(cxm, hy, s0, side * 27, 26, 28), mp(cxm, hy, s0, side * 27, TR, 28), mp(cxm, hy, s0, side * 9, TR, 28));
            fillP(g, lit(bench, 0.72), mp(cxm, hy, s0, side * 9, 26, 20), mp(cxm, hy, s0, side * 9, TR, 20), mp(cxm, hy, s0, side * 9, TR, 28), mp(cxm, hy, s0, side * 9, 26, 28));
            fillP(g, new Color(0, 0, 0, 40), mp(cxm, hy, s0, side * 9, 26, 28), mp(cxm, hy, s0, side * 11, 6, 28), mp(cxm, hy, s0, side * 11, TR, 28), mp(cxm, hy, s0, side * 9, TR, 28));
        }
        // ---- rear rail cage and the step
        g.setStroke(new BasicStroke((float) Math.max(1.5, 2.6 * 348 * s0 / (TR + 100))));
        g.setColor(new Color(222, 228, 238));
        for (int i = 0; i < 3; i++) g.draw(new Line2D.Double(mp(cxm, hy, s0, -17 + i * 17, TR, 14), mp(cxm, hy, s0, -17 + i * 17, TR, 56)));
        g.draw(new Line2D.Double(mp(cxm, hy, s0, -28, TR, 56), mp(cxm, hy, s0, 28, TR, 56)));
        g.draw(new Line2D.Double(mp(cxm, hy, s0, -28, TR, 36), mp(cxm, hy, s0, 28, TR, 36)));
        g.setStroke(new BasicStroke(1));
        // ---- passengers, far to near
        boolean wantOff = false;
        List<MSpr> in = new ArrayList<>();
        for (int i = 0; i < NSLOT; i++) {
            final Rider r = seats[i];
            if (r == null) continue;
            final double[] spz = seatPos(i);
            final double t = -10 - spz[1];
            final boolean hang = i >= NSEAT + NSTAND, stand = i >= NSEAT && !hang;
            if (r.cargo) {
                in.add(new MSpr(t, () -> {
                    double k = 348 * s0 / (Math.max(t, 3) + 100);
                    fillP(g, new Color(190, 140, 80), mp(cxm, hy, s0, spz[0] - 8, t, 28), mp(cxm, hy, s0, spz[0] + 8, t, 28), mp(cxm, hy, s0, spz[0] + 8, t, 46), mp(cxm, hy, s0, spz[0] - 8, t, 46));
                }));
                continue;
            }
            if (riderBusy(r)) continue;
            if (r.wantOff) wantOff = true;
            in.add(new MSpr(t, () -> {
                double k = 348 * s0 / (Math.max(t, 3) + 100);
                boolean spk = false;
                Point2D.Double hip = mp(cxm, hy, s0, spz[0], t, stand ? 20 : hang ? 14 : 30);
                if (stand || hang) drawFigure(g, hip.x, hip.y, 0.30 * k, r.skin, r.shirt, r.style, 0, false, false);
                else {
                    g.setColor(new Color(40, 20, 30, 40));
                    g.fill(new Ellipse2D.Double(hip.x - 11 * k, hip.y + 2 * k, 22 * k, 6 * k));
                    drawBust(g, r.skin, r.shirt, r.style, hip, 0.30 * k, false);
                }
                if (r.wantOff || r.st == 1) {
                    double ty = hip.y - (stand || hang ? 70 : 50) * k;
                    double tw = Math.max(16, 26 * k);
                    g.setColor(r.wantOff ? new Color(255, 190, 60) : new Color(255, 226, 110));
                    g.fill(new RoundRectangle2D.Double(hip.x - tw / 2, ty, tw, tw * 0.62, tw * 0.5, tw * 0.5));
                    ctext(g, r.wantOff ? "PARA" : "P" + r.fare, (int) hip.x, (int) (ty + tw * 0.46), font(Font.BOLD, Math.max(8, (int) (tw * 0.36))), new Color(90, 40, 0));
                }
            }));
        }
        // people stepping in or out right now are part of the same queue
        if (state == State.SCENE && sceneMode != 2) {
            int n = sceneActors.size();
            for (int i = 0; i < n; i++) {
                final Actor a = sceneActors.get(i);
                if (a.r == null) continue;
                final APose ap = actorPose(a, i, n);
                if (ap.kind != 2) continue;
                final double t = -10 - ap.z;
                in.add(new MSpr(t, () -> {
                    double k = 348 * s0 / (Math.max(t, 3) + 100);
                    drawBust(g, a.skin, a.shirt, a.style, mp(cxm, hy, s0, ap.x, t, ap.h), 0.30 * k, false);
                }));
            }
        }
        in.sort((a, b) -> Double.compare(b.t, a.t));
        for (MSpr m : in) m.r.run();
        // glass sheen + soft edge shading
        g.setColor(new Color(255, 255, 255, 40));
        g.fillPolygon(new int[]{x + 10, x + (int) (w * 0.16), x + (int) (w * 0.08), x}, new int[]{y, y, y + h, y + h}, 4);
        g.setPaint(new RadialGradientPaint(new Point2D.Double(cx, y + h * 0.5), (float) (w * 0.62), new float[]{0.6f, 1f}, new Color[]{new Color(0, 0, 0, 0), new Color(0, 0, 0, 90)}));
        g.fillRect(x, y, w, h);
        g.setClip(old);
        g.setColor(new Color(200, 206, 216));
        g.setStroke(new BasicStroke(2.5f));
        g.drawRoundRect(x - 4, y - 4, w + 8, h + 8, 20, 20);
        g.setStroke(new BasicStroke(1));
        boolean someoneOut = !exiters.isEmpty();
        String label = someoneOut ? "MAY BUMABABA - HINTAY!" : wantOff ? "MAY GUSTONG BUMABA" : "LIGTAS - WALANG BUMABABA";
        Color lc = someoneOut ? new Color(255, 190, 60) : wantOff ? new Color(100, 220, 255) : new Color(120, 235, 150);
        chip(g, cx - 110, y + h + 12, 220, 22, label, lc, 11);
    }

    /** The jeepney's own bonnet seen from the driver's seat. */
    void drawHood(Graphics2D g, int cx) {
        Color body = JEEP_COL[jeepSel], acc = JEEP_ACC[jeepSel];
        int[] xs = {cx - 270, cx + 270, cx + 185, cx - 185};
        int[] ys = {H - 146, H - 146, H - 208, H - 208};
        g.setPaint(new GradientPaint(0, H - 208, body.brighter(), 0, H - 146, body.darker()));
        g.fillPolygon(xs, ys, 4);
        g.setColor(body.darker().darker());
        g.setStroke(new BasicStroke(3));
        g.drawPolygon(xs, ys, 4);
        g.setStroke(new BasicStroke(1));
        g.setColor(new Color(255, 255, 255, 60));
        g.fillPolygon(new int[]{cx - 26, cx + 26, cx + 15, cx - 15}, new int[]{H - 148, H - 148, H - 206, H - 206}, 4);
        g.setColor(acc);
        g.fillRect(cx - 185, H - 210, 370, 4);
        g.setColor(Color.WHITE);
        g.fillOval(cx - 7, H - 224, 14, 14);
        g.setColor(acc);
        g.fillOval(cx - 4, H - 221, 8, 8);
    }

    // ================================================================ 2.5D chase camera
    // Soft, warm, cartoon Filipino neighbourhood. Everything is projected through the same pinhole as the cockpit view,
    // so the game logic (lanes, z-distances, collisions) is untouched - only the way it is drawn changes.
    static final Color[] BPAL = {new Color(246, 200, 120), new Color(238, 146, 124), new Color(158, 208, 192), new Color(244, 228, 196),
            new Color(164, 196, 232), new Color(236, 178, 196), new Color(206, 156, 114), new Color(196, 178, 226), new Color(250, 222, 140)};
    static final Color[] AWN = {new Color(226, 70, 62), new Color(60, 128, 200), new Color(60, 160, 100), new Color(240, 160, 50)};
    static final Color[] ROOFC = {new Color(196, 96, 70), new Color(70, 140, 150), new Color(120, 130, 90), new Color(150, 80, 80)};
    Color skyHaze = new Color(200, 230, 250);
    BufferedImage skyImg, hazeImg;
    int skyScn = -9, skyW;

    /** relX = world x relative to the jeep, z = distance ahead, h = height above the road. */
    Point2D.Double P(double relX, double z, double h) {
        double k = pk(z);
        return new Point2D.Double(pxs(relX, k), pgy(k) - h * POV_LAT * k);
    }

    /** a point beside the road: off = lateral offset from the road centre line. */
    Point2D.Double pt(double off, double z, double h) {
        return P(620 + roadShift(JEEP_Y - 40 - z) + off - jx, z, h);
    }

    void fillP(Graphics2D g, Color c, Point2D... p) {
        Path2D.Double path = new Path2D.Double();
        path.moveTo(p[0].getX(), p[0].getY());
        for (int i = 1; i < p.length; i++) path.lineTo(p[i].getX(), p[i].getY());
        path.closePath();
        g.setColor(c);
        Rectangle2D bb = path.getBounds2D();
        if (bb.getWidth() * bb.getHeight() < 700) {         // tiny shapes (windows, shelves...) don't need anti-aliasing: much cheaper
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_OFF);
            g.fill(path);
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        } else g.fill(path);
    }

    /** rectangle lying on a facade plane (constant lateral offset). */
    void fq(Graphics2D g, Color c, double off, double z0, double z1, double h0, double h1) {
        fillP(g, c, pt(off, z0, h0), pt(off, z1, h0), pt(off, z1, h1), pt(off, z0, h1));
    }

    Color hz(Color c, double z) { return mix(c, skyHaze, clamp(z / 1900.0, 0, 0.55)); }

    Color lit(Color c, double f) {
        f = Math.max(0, f);
        return new Color(Math.min(255, (int) (c.getRed() * f)), Math.min(255, (int) (c.getGreen() * f)), Math.min(255, (int) (c.getBlue() * f)));
    }

    /** A solid box seen from the chase camera: rear face (towards us), top face and the one side face we can see. */
    void box3d(Graphics2D g, Color c, double wx, double z0, double z1, double hw, double h0, double h1, boolean top, double haze) {
        double L = wx - hw - jx, R = wx + hw - jx;
        boolean seeRight = wx < camJx;
        Color cs = lit(c, 0.78), ct = lit(c, 1.12), cr = lit(c, 0.94);
        if (haze > 0) { cs = mix(cs, skyHaze, haze); ct = mix(ct, skyHaze, haze); cr = mix(cr, skyHaze, haze); }
        double sx = seeRight ? R : L;
        fillP(g, cs, P(sx, z0, h0), P(sx, z1, h0), P(sx, z1, h1), P(sx, z0, h1));
        fillP(g, cr, P(L, z0, h0), P(R, z0, h0), P(R, z0, h1), P(L, z0, h1));
        if (top) fillP(g, ct, P(L, z0, h1), P(R, z0, h1), P(R, z1, h1), P(L, z1, h1));
    }

    void blob(Graphics2D g, Color c, double x, double y, double r) {
        g.setColor(c);
        g.fill(new Ellipse2D.Double(x - r, y - r, 2 * r, 2 * r));
    }

    // ================================================================ boarding / alighting seen from the chase camera

    /** which way a walker faces on screen: sideways if the move is mostly across, otherwise toward/away (0) */
    static int faceOf(double dx, double dz) { return Math.abs(dx) > 0.8 * Math.abs(dz) ? (dx > 0 ? 1 : -1) : 0; }   // kind 0 = hidden, 1 = on the ground, 2 = climbing in/out (bust), 3 = seated

    static double ease3(double t) { t = Math.max(0, Math.min(1, t)); return t * t * (3 - 2 * t); }

    double[] seatPos(int slot) {                      // jeep-relative x, z, height of the hips
        if (slot < 0) return new double[]{0, -70, 30};
        if (slot < 8) return new double[]{slot < 4 ? -17 : 17, -40 - SLOT_Y[slot % 4], 30};
        if (slot < 10) return new double[]{SLOT_X[slot], -40 - SLOT_Y[slot], 38};
        return new double[]{SLOT_X[slot] * 1.3, -101, 30};
    }

    APose actorPose(Actor a, int i, int n) {
        APose p = new APose();
        double lead = (n - 1) / 2.0;
        double sx = (i - lead) * 20;                                    // where they wait behind the jeep
        double spotX = sx, spotZ = -128 - (i % 2) * 8;
        Shed sh = sceneShed;
        double shX = 0, shZ = -60;
        if (sh != null) {
            shX = (sh.left ? CURB_L : CURB_R) + roadShift(sh.y) + (sh.left ? -26 : 26) + (i - lead) * 12 - jx;
            shZ = JEEP_Y - 40 - sh.y;
        }
        if (sceneMode == 0) {
            if (scenePhase == 0) {
                double u = ease3((phaseT - 0.18 * i) / 1.0);
                p.kind = 1; p.x = shX + (spotX - shX) * u; p.z = shZ + (spotZ - shZ) * u; p.walking = u > 0 && u < 1; p.face = faceOf(spotX - shX, spotZ - shZ);
            } else if (scenePhase == 1) {
                p.kind = 1; p.x = spotX; p.z = spotZ;
            } else if (a.r != null) {
                double[] sp = seatPos(a.slot);
                double v = (phaseT - 0.5 * i) / 2.4;
                if (v >= 1) { p.kind = 3; return p; }
                if (v < 0.36) {                                                    // walk up to the rear step
                    double u = ease3(v / 0.36);
                    p.kind = 1; p.x = spotX + (sp[0] - spotX) * u; p.z = spotZ + (-106 - spotZ) * u; p.walking = v > 0; p.face = faceOf(sp[0] - spotX, -106 - spotZ);
                } else {                                                           // step up, move down the aisle, sit
                    double u = ease3((v - 0.36) / 0.64);
                    p.kind = 2; p.x = sp[0]; p.z = -106 + (sp[1] + 106) * u; p.h = 32 + (sp[2] - 32) * u + Math.sin(u * Math.PI) * 14;
                    p.walking = false;
                }
            } else {
                double u = ease3((phaseT - 0.1 * i) / 1.0);                       // nobody fits / declined: walk back
                p.kind = 1; p.x = spotX + (shX - spotX) * u; p.z = spotZ + (shZ - spotZ) * u; p.walking = u < 1; p.face = faceOf(shX - spotX, shZ - spotZ);
            }
        } else {
            double[] sp = seatPos(a.slot);
            if (scenePhase == 0) {
                double v = (phaseT - 0.25 * i) / 1.0;
                if (v <= 0) { p.kind = 3; return p; }
                if (v < 0.5) {
                    double u = ease3(v / 0.5);
                    p.kind = 2; p.x = sp[0]; p.z = sp[1] + (-106 - sp[1]) * u; p.h = sp[2] + (32 - sp[2]) * u + Math.sin(u * Math.PI) * 14;
                } else {
                    double u = ease3((v - 0.5) / 0.5);
                    p.kind = 1; p.x = sp[0] + (spotX - sp[0]) * u; p.z = -106 + (spotZ + 106) * u; p.walking = v < 1; p.face = faceOf(spotX - sp[0], spotZ + 106);
                }
            } else {
                double u = scenePhase == 1 ? 0 : ease3(phaseT / 0.9);
                double dir = sh != null && sh.left ? -1 : 1;
                p.kind = 1; p.x = spotX + dir * 26 * u; p.z = spotZ; p.walking = scenePhase == 2 && u < 1; p.face = (int) dir;
            }
        }
        return p;
    }

    Actor actorOf(Rider r) { for (Actor a : sceneActors) if (a.r == r) return a; return null; }

    /** Is this seated rider currently walking / climbing instead of sitting in the seat? */
    boolean riderBusy(Rider rd) {
        if (state != State.SCENE || sceneMode == 2) return false;
        Actor a = actorOf(rd);
        if (a == null) return false;
        int idx = sceneActors.indexOf(a);
        return actorPose(a, idx, sceneActors.size()).kind != 3;
    }

    /** Head and shoulders of a character (the visible part of someone sitting on the bench). */
    void drawBust(Graphics2D g, Color skin, Color shirt, int style, Point2D.Double hip, double sc, boolean talk) {
        boolean small = sc < 0.3;
        BufferedImage im = npcSprite(skin, shirt, style, talk ? 4 : 0, small);
        double res = small ? 0.6 : 1.5;
        double s = sc / res;
        int sy0 = (int) ((NPC_OY - 224) * res), sh0 = (int) (128 * res);          // from above the head down to the hips
        int sw0 = (int) (NPC_W * res);
        if (sy0 < 0) sy0 = 0;
        double dx = hip.x - NPC_OX * res * s, dy = hip.y - (NPC_OY - 100) * res * s - 0;
        g.drawImage(im, (int) dx, (int) (hip.y - 124 * sc), (int) (dx + sw0 * s), (int) (hip.y + 4 * sc), 0, sy0, sw0, sy0 + sh0, null);
    }


    /** Boarding / getting off is one cinematic zoomed-out shot from behind the jeep, whichever view the player picked.
     *  From the driver's seat the road ahead stays on screen and the rear-view mirror shows the inside of the jeep
     *  while people climb in. */
    void drawSceneCine(Graphics2D g) {
        if (!cockpit) {
            boolean sp = pov;
            pov = true;
            try { setCam(); drawSceneChase(g); }
            finally { pov = sp; }
            return;
        }
        drawPov(g);                                              // the normal driver's-seat view of the road
        drawMirror(g, HUD_W + (W - HUD_W) / 2 - 210, 48, 420, 185);   // big mirror: the interior and the boarding
    }

    void drawSceneChase(Graphics2D g) {
        drawChase(g);
        drawAmbient(g);
        if (sceneMode != 0 && scenePhase == 1 && sceneIdx < sceneLines.size()) {
            String[] cur = sceneIdx < sceneLines.size() ? sceneLines.get(sceneIdx) : null;
            if (cur != null) {
                String full = cur[1];
                int typed = Math.min(full.length(), (int) (lineT * CPS));
                boolean typing = typed < full.length();
                boolean pas = cur[0].equals("P");
                Actor a0 = sceneActors.isEmpty() ? null : sceneActors.get(0);
                Rider show = a0 != null ? (a0.r != null ? a0.r : null) : null;
                if (show == null && a0 != null) {                       // still just a waiting person: show them from their Waiting data
                    show = new Rider();
                    show.skin = a0.skin; show.shirt = a0.shirt; show.style = a0.style;
                    show.dest = a0.w != null ? a0.w.dest : null;
                    show.fare = a0.w != null ? (a0.w.disc != 0 ? a0.w.regular * 4 / 5 : a0.w.regular) : 0;
                    show.disc = a0.w != null ? a0.w.disc : 0;
                }
                boolean ask = sceneMode == 0 && sceneDecision == 0;
                drawTalk(g, pas, passName(show), full, typed, typing, show, sceneShed != null && sceneShed.left, ask);
            }
        }
        // cinematic letterbox with the shot title
        double e = Math.min(1, sceneClock / 0.45);
        if (scenePhase == 2) e = Math.min(e, Math.max(0, (postDur() - phaseT) / 0.4));
        e = ease3(e);
        int bar = (int) (58 * e);
        if (bar > 0) {
            g.setColor(new Color(10, 8, 16));
            g.fillRect(HUD_W, 0, W - HUD_W, bar);
            g.fillRect(HUD_W, H - bar, W - HUD_W, bar);
            g.setColor(new Color(255, 214, 120, (int) (200 * e)));
            g.fillRect(HUD_W, bar - 2, W - HUD_W, 2);
            g.fillRect(HUD_W, H - bar, W - HUD_W, 2);
            ctext(g, sceneMode == 0 ? "SAKAY NA!" : "PARA PO!", HUD_W + (W - HUD_W) / 2, bar - 20, font(Font.BOLD, 20), new Color(255, 236, 190, (int) (255 * e)));
        }
    }

    /** Ground-level sprites for people outside the jeep + the ones walking away behind it. */
    void chaseActorSprites(List<Spr> spr, Graphics2D g) {
        if (state == State.SCENE && sceneMode != 2) {
            int n = sceneActors.size();
            for (int i = 0; i < n; i++) {
                final Actor a = sceneActors.get(i);
                final APose p = actorPose(a, i, n);
                final boolean talkNow = scenePhase == 1 && i == 0 && sceneIdx < sceneLines.size() && sceneLines.get(sceneIdx)[0].equals("P");
                if (p.kind == 1) spr.add(new Spr(p.z, () -> {
                    double k = pk(p.z);
                    Point2D.Double pt0 = P(p.x, p.z, 0);
                    g.setColor(new Color(60, 30, 40, 55));
                    g.fill(new Ellipse2D.Double(pt0.x - 11 * k, pt0.y - 3 * k, 24 * k, 6 * k));
                    figFace = p.face; drawFigure(g, pt0.x, pt0.y, 0.30 * k * POV_LAT, a.skin, a.shirt, a.style, p.walking ? 1 : 0, talkNow, false); figFace = 0;
                }));
            }
        }
        for (Exiter e : exiters) {
            final double u = Math.min(1, e.t / 1.8);
            final double ez = -106 - (scroll - e.s0) - 4 * u, ex = e.x0 + u * 56 - jx;
            if (ez < zMin() + 10 || ez > 400) continue;
            final Exiter fe = e;
            spr.add(new Spr(ez, () -> {
                double k = pk(ez);
                Point2D.Double pt0 = P(ex, ez, 0);
                g.setColor(new Color(60, 30, 40, 55));
                g.fill(new Ellipse2D.Double(pt0.x - 11 * k, pt0.y - 3 * k, 24 * k, 6 * k));
                figFace = 1; drawFigure(g, pt0.x, pt0.y, 0.30 * k * POV_LAT, fe.skin, fe.shirt, fe.style, u < 1 ? 1 : 0, false, false); figFace = 0;
            }));
        }
    }

    void drawChase(Graphics2D g) {
        final int cx = W / 2;
        double bobY = Math.round(Math.sin(scroll * 0.06) * Math.min(1.4, speed * 0.17));
        AffineTransform base = g.getTransform();
        g.translate(0, bobY);

        // ---- sky
        Color top = scn == 0 ? new Color(86, 162, 236) : scn == 1 ? new Color(126, 164, 208) : new Color(122, 104, 196);
        Color hor = scn == 0 ? new Color(206, 234, 252) : scn == 1 ? new Color(226, 228, 228) : new Color(255, 196, 130);
        skyHaze = hor;
        if (skyImg == null || skyScn != scn || skyW != W) {
            skyScn = scn; skyW = W;
            skyImg = new BufferedImage(W + 20, 300, BufferedImage.TYPE_INT_RGB);
            Graphics2D sg = skyImg.createGraphics();
            sg.setPaint(new GradientPaint(0, 0, top, 0, 262, hor));
            sg.fillRect(0, 0, W + 20, 300);
            double sunX0 = W / 2 + 250, sunY0 = scn == 2 ? 222 : 70;
            sg.setPaint(new RadialGradientPaint(new Point2D.Double(sunX0 + 10, sunY0 + 14), scn == 2 ? 260f : 190f, new float[]{0f, 0.2f, 1f},
                    new Color[]{new Color(255, 252, 235, 235), new Color(255, 236, 180, 110), new Color(255, 236, 180, 0)}));
            sg.fillRect(0, 0, W + 20, 300);
            sg.dispose();
            hazeImg = new BufferedImage(W + 20, 150, BufferedImage.TYPE_INT_ARGB);
            Graphics2D hg = hazeImg.createGraphics();
            hg.setPaint(new GradientPaint(0, 0, new Color(hor.getRed(), hor.getGreen(), hor.getBlue(), 215), 0, 150, new Color(hor.getRed(), hor.getGreen(), hor.getBlue(), 0)));
            hg.fillRect(0, 0, W + 20, 150);
            hg.dispose();
        }
        g.drawImage(skyImg, -10, -14, null);
        // puffy clouds
        Random cr = new Random(11 + scn);
        for (int i = 0; i < 7; i++) {
            double cxn = ((cr.nextInt(1500) + uiClock * (3 + i % 3)) % 1500) - 250;
            double cyn = 34 + cr.nextInt(110);
            double sc = 0.8 + cr.nextDouble() * 0.9;
            Color cc = scn == 2 ? new Color(255, 206, 176) : new Color(255, 255, 255);
            Color cb = scn == 2 ? new Color(236, 150, 150) : new Color(214, 230, 246);
            for (int q = 0; q < 5; q++) {
                double qx = cxn + q * 24 * sc, qy = cyn + (q == 1 || q == 3 ? -10 : 0) * sc;
                blob(g, cb, qx, qy + 6 * sc, 24 * sc);
            }
            for (int q = 0; q < 5; q++) {
                double qx = cxn + q * 24 * sc, qy = cyn + (q == 1 || q == 3 ? -10 : 0) * sc;
                blob(g, cc, qx, qy, 22 * sc);
            }
        }
        // distant skyline: two pastel layers + a line of far trees
        double far = roadShift(JEEP_Y - 600) * 0.3 - (jx - 620) * 0.05;
        Random sr = new Random(91 + scn);
        for (int layer = 0; layer < 2; layer++) {
            Color lc = mix(layer == 0 ? new Color(150, 176, 214) : new Color(186, 206, 232), hor, scn == 2 ? 0.35 : 0.3);
            if (scn == 2) lc = mix(layer == 0 ? new Color(160, 120, 170) : new Color(200, 150, 170), hor, 0.35);
            for (int x = -80; x < W + 80; x += layer == 0 ? 46 : 36) {
                int bh = (layer == 0 ? 60 : 36) + sr.nextInt(layer == 0 ? 120 : 70);
                double bx = x + far * (layer == 0 ? 0.6 : 1.0);
                g.setColor(lc);
                g.fillRect((int) bx, POV_HY - bh, layer == 0 ? 44 : 34, bh + 3);
                g.setColor(mix(lc, Color.WHITE, 0.45));
                for (int wy = POV_HY - bh + 8; wy < POV_HY - 6; wy += 12) for (int wxx = 6; wxx < (layer == 0 ? 38 : 28); wxx += 12) g.fillRect((int) bx + wxx, wy, 5, 6);
            }
        }
        g.setColor(mix(new Color(98, 160, 96), hor, 0.35));
        for (int x = -40; x < W + 40; x += 22) blob(g, g.getColor(), x + far * 1.2 + sr.nextInt(8), POV_HY - 4, 15 + sr.nextInt(10));

        // ---- ground (smooth anti-aliased polygons that follow the curving road)
        Color grass = scn == 0 ? new Color(128, 184, 92) : scn == 1 ? new Color(150, 168, 130) : new Color(130, 120, 120);
        Color pave = new Color(232, 194, 180), paveLine = new Color(204, 162, 152), curb = new Color(248, 240, 228);
        Color asphalt = new Color(88, 90, 104);
        g.setColor(grass);
        g.fillRect(-10, POV_HY, W + 20, H - POV_HY + 20);
        final int NR = 130;
        double[] gyS = new double[NR], gcen = new double[NR], gk = new double[NR];
        int nr = 0;
        for (int sy = POV_HY + 1; sy <= H + 8 && nr < NR; sy += 4, nr++) {
            double dy = sy - POV_HY;
            double k = dy / POV_EYE;
            double zc = POV_F * POV_EYE / dy;
            double yw = JEEP_Y - POV_CAM - zc;
            gyS[nr] = sy;
            gk[nr] = k;
            gcen[nr] = pxs(620 + roadShift(yw) - jx, k);
        }
        final int nrr = nr;
        java.util.function.BiFunction<Double, Double, Path2D.Double> strip = (o0, o1) -> {
            Path2D.Double pa = new Path2D.Double();
            for (int i = 0; i < nrr; i++) { double x = gcen[i] + o0 * POV_LAT * gk[i]; if (i == 0) pa.moveTo(x, gyS[i]); else pa.lineTo(x, gyS[i]); }
            for (int i = nrr - 1; i >= 0; i--) pa.lineTo(gcen[i] + o1 * POV_LAT * gk[i], gyS[i]);
            pa.closePath();
            return pa;
        };
        Object aa0 = g.getRenderingHint(RenderingHints.KEY_ANTIALIASING);
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_OFF);
        g.setColor(pave);
        g.fill(strip.apply(-296.0, -238.0));
        g.fill(strip.apply(238.0, 296.0));
        g.setColor(curb);
        g.fill(strip.apply(-247.0, -239.0));
        g.fill(strip.apply(239.0, 247.0));
        g.setColor(asphalt);
        g.fill(strip.apply(-240.0, 240.0));
        g.setColor(lit(asphalt, 0.82));
        g.fill(strip.apply(-240.0, -226.0));
        g.fill(strip.apply(226.0, 240.0));
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, aa0);
        g.setColor(new Color(246, 246, 242));
        g.fill(strip.apply(-231.0, -227.5));
        g.fill(strip.apply(227.5, 231.0));
        g.setColor(new Color(246, 186, 50));
        g.fill(strip.apply(-6.0, -2.4));
        g.fill(strip.apply(2.4, 6.0));
        double baseG = scroll + 40;
        g.setColor(paveLine);
        g.setStroke(new BasicStroke(1.4f));
        for (long m = (long) Math.floor((baseG - 170) / 50.0); m < (baseG + 1400) / 50.0; m++) {
            double z = m * 50.0 - baseG;
            if (z < -170) continue;
            for (int sd = -1; sd <= 1; sd += 2) g.draw(new Line2D.Double(pt(sd * 247, z, 0), pt(sd * 296, z, 0)));
        }
        g.setStroke(new BasicStroke(1));
        g.setColor(new Color(244, 244, 240));
        for (long m = (long) Math.floor((baseG - 190) / 90.0); m < (baseG + 1500) / 90.0; m++) {
            double z0 = m * 90.0 - baseG, z1 = z0 + 44;
            if (z1 < -170) continue;
            for (int sd = -1; sd <= 1; sd += 2) fillP(g, new Color(244, 244, 240), pt(sd * 120 - 2.6, z0, 0), pt(sd * 120 + 2.6, z0, 0), pt(sd * 120 + 2.6, z1, 0), pt(sd * 120 - 2.6, z1, 0));
        }
        for (Inter in : inters) {
            double zlo = JEEP_Y - 40 - (in.y + 62), zhi = JEEP_Y - 40 - (in.y - 62);
            if (zhi < -170 || zlo > 1500) continue;
            double yA = pgy(pk(Math.max(zhi, -165))), yB = pgy(pk(Math.max(zlo, -165)));
            g.setColor(asphalt);
            g.fill(new Rectangle2D.Double(-10, Math.min(yA, yB), W + 20, Math.abs(yB - yA)));
            int ls = light(in);
            double zs = JEEP_Y - 40 - (in.y + 104);
            if (zs > -165) fillP(g, ls == 2 ? new Color(255, 90, 80) : ls == 1 ? new Color(255, 214, 80) : new Color(244, 244, 240),
                    pt(0, zs - 3, 0), pt(240, zs - 3, 0), pt(240, zs + 3, 0), pt(0, zs + 3, 0));
        }
        for (Crosswalk cw : cws) {
            double zc2 = JEEP_Y - 40 - cw.y;
            if (zc2 < -150 || zc2 > 1500) continue;
            for (double so = -230; so < 226; so += 32)
                fillP(g, new Color(248, 248, 244), pt(so, zc2 - 14, 0), pt(so + 18, zc2 - 14, 0), pt(so + 18, zc2 + 14, 0), pt(so, zc2 + 14, 0));
            if (cw.in == null) {
                int cl = cwLight(cw);
                double zs = JEEP_Y - 40 - (cw.y + 40);
                if (zs > -165) fillP(g, cl == 2 ? new Color(255, 90, 80) : cl == 1 ? new Color(255, 214, 80) : new Color(244, 244, 240),
                        pt(0, zs - 3, 0), pt(240, zs - 3, 0), pt(240, zs + 3, 0), pt(0, zs + 3, 0));
            }
        }
        // soft haze over the far road
        g.drawImage(hazeImg, -10, POV_HY - 24, null);

        // ---- buildings (far to near)
        double baseW = scroll + 40;
        for (int j = 9; j >= 0; j--) {
            long bidx = (long) Math.floor((baseW - 130) / 120.0) + j;
            double zN = bidx * 120.0 - baseW, zF = zN + 120;
            if (zF < -150 || zN > 1000) continue;
            for (int side = -1; side <= 1; side += 2) chaseBuilding(g, bidx, zN, zF, side);
        }

        // ---- sprites, far to near (jeep sorted in among them)
        List<Spr> spr = povSprites(g);
        for (int j = 9; j >= 0; j--) {
            long bidx = (long) Math.floor((baseW - 130) / 120.0) + j;
            double zN = bidx * 120.0 - baseW;
            if (zN + 120 < zMin() || zN > 900) continue;
            for (int side = -1; side <= 1; side += 2) chaseProps(spr, g, bidx, zN, side);
        }
        long pi = (long) Math.floor((baseW - 260) / 240.0);
        for (long q = pi; q < pi + 6; q++) {
            final double zp = q * 240.0 - baseW;
            if (zp < -200 || zp > 1100) continue;
            spr.add(new Spr(zp, () -> chasePole(g, zp)));
        }
        chaseActorSprites(spr, g);
        final double jz = -48;
        spr.add(new Spr(jz, () -> chaseJeep(g)));
        spr.sort((a, b) -> Double.compare(b.z, a.z));
        Composite oc2 = g.getComposite();
        for (Spr sp : spr) {
            float al = (float) clamp(1.15 - sp.z / 2400.0, 0.3, 1);
            g.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, al));
            sp.draw.run();
        }
        g.setComposite(oc2);
        g.setTransform(base);

        drawMsg(g, 196);
        drawAlerts(g, 236);
        drawJeepBubblesAt(g, cx, 250);
        AffineTransform at = g.getTransform();
        Point2D.Double jp = P(jx - jx, -48, 100);
        g.translate(jp.x - jx, jp.y + 40 - JEEP_Y);
        drawFts(g);
        g.setTransform(at);
        String prompt = null;
        if (nearestGas() != null) prompt = "GASOLINAHAN sa tabi mo - bagalan at pindutin ang SPACE";
        else if (nearestTerminal() != null) prompt = "TERMINAL sa tabi mo - bagalan at pindutin ang SPACE";
        else {
            Shed ns = nearestShed();
            if (ns != null) prompt = "Waiting shed sa " + (ns.left ? "kaliwa" : "kanan") + " - bagalan at pindutin ang SPACE";
        }
        if (prompt != null && state == State.PLAY) banner(g, prompt, cx, 214, new Color(30, 130, 80, 235));
    }

    /** One 120-unit block of buildings along one side of the road. */
    void chaseBuilding(Graphics2D g, long bidx, double zN, double zF, int side) {
        Random r = new Random(bidx * 7919L + (side < 0 ? 13 : 57) + scn * 101L);
        int roll = r.nextInt(10);
        int type = roll < 4 ? 0 : roll < 7 ? 1 : 2;          // 0 shophouse, 1 apartment, 2 house
        Color col = BPAL[r.nextInt(BPAL.length)];
        double setb = type == 2 ? 22 + r.nextInt(22) : r.nextInt(6);
        double xf = side * (298 + setb);
        double gap = r.nextInt(5) == 0 ? 20 : 0;
        double z0 = Math.max(zN + gap, -160), z1 = zF;
        if (z1 <= z0 + 4) return;
        double hh = type == 0 ? 96 + r.nextInt(46) : type == 1 ? 176 + r.nextInt(110) : 64 + r.nextInt(30);
        double dist = Math.max(zN, 0);
        double fog = clamp(dist / 1900.0, 0, 0.55);
        double sh = side < 0 ? 1.0 : 0.86;
        Color wall = mix(lit(col, sh), skyHaze, fog);
        Color wallDk = mix(lit(col, sh * 0.76), skyHaze, fog);
        double xb = side * (298 + setb + 120);
        // end face (towards the camera) and the facade
        if (z0 > -150) fillP(g, wallDk, pt(xf, z0, 0), pt(xb, z0, 0), pt(xb, z0, hh), pt(xf, z0, hh));
        fillP(g, wall, pt(xf, z0, 0), pt(xf, z1, 0), pt(xf, z1, hh), pt(xf, z0, hh));
        double k1 = pk(Math.max(z0, 0));
        boolean detail = k1 > 0.3;
        // roof / parapet
        if (type == 2) {
            Color rc = mix(lit(ROOFC[r.nextInt(ROOFC.length)], sh), skyHaze, fog);
            double xr = xf + side * 46;
            fillP(g, rc, pt(xf - side * 6, z0 - 3, hh - 4), pt(xf - side * 6, z1 + 3, hh - 4), pt(xr, z1 + 3, hh + 34), pt(xr, z0 - 3, hh + 34));
            g.setColor(mix(lit(rc, 0.78), skyHaze, fog));
            if (detail) for (int i = 1; i < 6; i++) {
                double zz = z0 + (z1 - z0) * i / 6;
                Point2D a = pt(xf - side * 6, zz, hh - 4), b = pt(xr, zz, hh + 34);
                g.draw(new Line2D.Double(a, b));
            }
        } else {
            Color cap = mix(lit(col, sh * 1.12), skyHaze, fog);
            fillP(g, cap, pt(xf, z0, hh), pt(xf, z1, hh), pt(xf, z1, hh + 7), pt(xf, z0, hh + 7));
            fillP(g, mix(lit(col, 1.18), skyHaze, fog), pt(xf, z0, hh + 7), pt(xf, z1, hh + 7), pt(xf + side * 120, z1, hh + 7), pt(xf + side * 120, z0, hh + 7));
            if (r.nextInt(3) == 0 && type == 1) {           // rooftop water tank
                double zt = (z0 + z1) / 2;
                double wxx = 620 + roadShift(JEEP_Y - 40 - zt) + xf + side * 40;
                box3d(g, mix(new Color(200, 210, 216), skyHaze, fog), wxx, zt - 14, zt + 14, 16, hh + 7, hh + 34, true, fog);
            }
        }
        if (!detail) return;
        Color glass = mix(new Color(140, 196, 224), skyHaze, fog), frame = mix(new Color(250, 246, 238), skyHaze, fog);
        Random wr = new Random(bidx * 131L + side * 17L + scn);
        double len = z1 - z0;
        if (type == 0) {
            // shopfront: open shutter, striped awning, signboard
            double sz0 = z0 + 10, sz1 = z1 - 10;
            fq(g, mix(new Color(58, 40, 40), skyHaze, fog), xf, sz0, sz1, 0, 46);
            for (int i = 0; i < 7; i++) {                                   // shelves of goods
                double zz = sz0 + 4 + i * (sz1 - sz0 - 8) / 7.0;
                for (int row = 0; row < 3; row++) {
                    Color gc = new Color(120 + wr.nextInt(135), 90 + wr.nextInt(150), 60 + wr.nextInt(150));
                    fq(g, mix(gc, skyHaze, fog), xf - side * 0.5, zz, zz + 8, 8 + row * 12, 16 + row * 12);
                }
            }
            Color a1 = AWN[wr.nextInt(AWN.length)];
            int stripes = 8;
            for (int i = 0; i < stripes; i++) {
                double za = z0 + len * i / stripes, zb = z0 + len * (i + 1) / stripes;
                Color sc = (i % 2 == 0) ? a1 : new Color(250, 244, 232);
                fillP(g, mix(lit(sc, sh), skyHaze, fog), pt(xf, za, 56), pt(xf, zb, 56), pt(xf - side * 34, zb, 40), pt(xf - side * 34, za, 40));
                fillP(g, mix(lit(sc, sh * 0.8), skyHaze, fog), pt(xf - side * 34, za, 40), pt(xf - side * 34, zb, 40), pt(xf - side * 34, zb, 35), pt(xf - side * 34, za, 35));
            }
            // signboard
            Color sb = new Color(250, 236, 200);
            fq(g, mix(sb, skyHaze, fog), xf, z0 + 8, z1 - 8, 60, 82);
            fq(g, mix(new Color(120, 70, 40), skyHaze, fog), xf, z0 + 8, z1 - 8, 80, 82);
            fq(g, mix(new Color(120, 70, 40), skyHaze, fog), xf, z0 + 8, z1 - 8, 60, 62);
            if (k1 > 0.45) {
                String tx = SHOPS[r.nextInt(SHOPS.length)] + (r.nextBoolean() ? " STORE" : "");
                Point2D.Double a = pt(xf, z0 + 8, 60), b = pt(xf, z1 - 8, 60), d = pt(xf, z0 + 8, 82);
                AffineTransform t0 = g.getTransform();
                double sw = 100, shh = 22;
                g.transform(new AffineTransform((b.x - a.x) / sw, (b.y - a.y) / sw, (a.x - d.x) / shh, (a.y - d.y) / shh, d.x, d.y));
                g.setFont(font(Font.BOLD, 15));
                FontMetrics fm = g.getFontMetrics();
                float scx = (float) Math.min(1.0, (sw - 6) / fm.stringWidth(tx));
                g.translate(sw / 2, shh * 0.72);
                g.scale(scx, 1);
                g.setColor(new Color(150, 40, 30));
                g.drawString(tx, -fm.stringWidth(tx) / 2f, 0);
                g.setTransform(t0);
            }
            chaseWindows(g, xf, z0, z1, 62 + 22, hh, 3, glass, frame, wr, fog, sh);
        } else if (type == 1) {
            // apartment: balconies + windows, entrance at the bottom
            fq(g, mix(lit(col, sh * 0.7), skyHaze, fog), xf, z0 + 40, z0 + 80, 0, 38);
            fq(g, mix(new Color(80, 60, 60), skyHaze, fog), xf - side * 0.5, z0 + 46, z0 + 74, 0, 30);
            chaseWindows(g, xf, z0, z1, 44, hh, 4, glass, frame, wr, fog, sh);
            for (double hb = 44; hb + 36 < hh; hb += 44) {
                if (wr.nextInt(2) == 0) continue;
                double zb0 = z0 + 10 + wr.nextInt(30), zb1 = zb0 + 56;
                fillP(g, mix(lit(col, sh * 1.1), skyHaze, fog), pt(xf, zb0, hb), pt(xf, zb1, hb), pt(xf - side * 14, zb1, hb), pt(xf - side * 14, zb0, hb));
                fq(g, mix(new Color(250, 246, 238), skyHaze, fog), xf - side * 14, zb0, zb1, hb, hb + 3);
                fq(g, mix(new Color(250, 246, 238), skyHaze, fog), xf - side * 14, zb0, zb1, hb + 14, hb + 16);
                if (wr.nextBoolean()) fq(g, mix(new Color(70, 160, 80), skyHaze, fog), xf - side * 14, zb0 + 8, zb0 + 22, hb + 3, hb + 18);
            }
        } else {
            // house: door + big windows + low pastel fence
            chaseWindows(g, xf, z0, z1, 22, hh, 2, glass, frame, wr, fog, sh);
            fq(g, mix(new Color(150, 96, 60), skyHaze, fog), xf, z0 + 14 + wr.nextInt(40), z0 + 38 + wr.nextInt(40), 0, 36);
            double fo = side * 296;
            Color fc = mix(lit(new Color(250, 240, 226), sh), skyHaze, fog);
            fq(g, fc, fo, z0, z1, 0, 24);
            fq(g, mix(lit(col, 1.1), skyHaze, fog), fo, z0, z1, 24, 28);
            g.setColor(mix(new Color(214, 196, 176), skyHaze, fog));
            for (int i = 1; i < 8; i++) { double zz = z0 + len * i / 8; g.draw(new Line2D.Double(pt(fo, zz, 0), pt(fo, zz, 24))); }
        }
    }

    /** a grid of framed windows over [hLo, hHi] on a facade. */
    void chaseWindows(Graphics2D g, double xf, double z0, double z1, double hLo, double hHi, int bays, Color glass, Color frame, Random wr, double fog, double sh) {
        double len = z1 - z0;
        int floors = (int) ((hHi - hLo) / 44);
        for (int fl = 0; fl < floors; fl++) {
            double h0 = hLo + fl * 44 + 8;
            for (int b = 0; b < bays; b++) {
                double za = z0 + len * (b + 0.2) / bays, zb = z0 + len * (b + 0.8) / bays;
                fq(g, mix(lit(frame, sh), skyHaze, fog), xf, za - 1.5, zb + 1.5, h0 - 2, h0 + 28);
                boolean on = wr.nextInt(5) == 0;
                fq(g, on ? mix(new Color(255, 230, 150), skyHaze, fog) : glass, xf, za, zb, h0, h0 + 26);
                if (wr.nextInt(3) == 0) fq(g, mix(new Color(236, 120, 110), skyHaze, fog), xf, za, za + (zb - za) * 0.35, h0, h0 + 26);   // curtain
                fq(g, mix(lit(frame, sh * 0.9), skyHaze, fog), xf, za + (zb - za) / 2 - 0.7, za + (zb - za) / 2 + 0.7, h0, h0 + 26);
                fq(g, mix(lit(frame, sh * 0.8), skyHaze, fog), xf - (xf < 0 ? -1 : 1) * 3, za - 3, zb + 3, h0 - 4, h0 - 1);
            }
        }
    }

    /** trees, parked tricycles / motorbikes and strolling people on the pavements. */
    void chaseProps(List<Spr> spr, Graphics2D g, long bidx, double zN, int side) {
        Random r = new Random(bidx * 6151L + (side < 0 ? 5 : 9) + scn * 37L);
        double pr = r.nextDouble();
        if (pr < 0.55 && scn != 1 || pr < 0.3) {
            final double zt = zN + 20 + r.nextInt(70);
            final double sz = 0.85 + r.nextDouble() * 0.5;
            final int variety = r.nextInt(3);
            if (zt > zMin()) spr.add(new Spr(zt, () -> chaseTree(g, zt, side, sz, variety)));
        } else if (pr < 0.72) {
            final double zt = zN + 30 + r.nextInt(50);
            final boolean tric = r.nextBoolean();
            final Color cc = r.nextBoolean() ? new Color(244, 196, 60) : new Color(220, 80, 70);
            if (zt > zMin()) spr.add(new Spr(zt, () -> chaseTricycle(g, zt, side, tric, cc)));
        }
        if (r.nextDouble() < 0.7) {
            final int n = 1 + r.nextInt(2);
            for (int i = 0; i < n; i++) {
                final double zb = zN + r.nextInt(110);
                final double ph = r.nextDouble() * 6.28, spd = 0.35 + r.nextDouble() * 0.3;
                final int dir = r.nextBoolean() ? 1 : -1;
                final int st = r.nextInt(8);
                final Color shirt = SHIRTS[r.nextInt(SHIRTS.length)], skin = SKINS[r.nextInt(SKINS.length)];
                final double offw = 252 + r.nextInt(30);
                final double zz = zb + Math.sin(uiClock * spd + ph) * 40;
                if (zz < zMin()) continue;
                spr.add(new Spr(zz, () -> {
                    double k = pk(zz);
                    Point2D.Double p = pt(side * offw, zz, 0);
                    g.setColor(new Color(60, 30, 40, 50));
                    g.fill(new Ellipse2D.Double(p.x - 9 * k, p.y - 2.5 * k, 20 * k, 5 * k));
                    drawFigure(g, p.x, p.y, 0.27 * k, skin, shirt, st == 0 ? ST_STUDENT : st == 1 ? ST_OFFICE : st == 2 ? ST_VENDOR : st == 3 ? ST_MARKET : 0,
                            Math.abs(Math.sin(uiClock * 6 + ph)) * 3 * k, false, false);
                }));
            }
        }
    }

    void chaseTree(Graphics2D g, double z, int side, double sz, int variety) {
        double k = pk(z);
        Point2D.Double b = pt(side * 262, z, 0);
        // shadow thrown across the pavement and road
        g.setColor(new Color(40, 50, 70, 46));
        g.fill(new Ellipse2D.Double(b.x - (side < 0 ? 10 : 90) * k * sz - 20 * k, b.y - 7 * k, 130 * k * sz, 15 * k));
        double th = 110 * sz;
        g.setColor(new Color(120, 82, 56));
        g.setStroke(new BasicStroke((float) Math.max(1, 9 * k * sz), BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        Point2D.Double t = pt(side * 262, z, th);
        g.draw(new Line2D.Double(b, t));
        g.setStroke(new BasicStroke(1));
        Color g1 = scn == 2 ? new Color(88, 140, 84) : new Color(78, 168, 80), g2 = scn == 2 ? new Color(128, 176, 100) : new Color(130, 210, 96), g3 = new Color(54, 128, 72);
        if (variety == 2) {
            // coconut palm
            g.setColor(new Color(60, 150, 70));
            for (int i = 0; i < 7; i++) {
                double a = i * Math.PI / 3.5 - 0.2;
                Point2D.Double e = new Point2D.Double(t.x + Math.cos(a) * 70 * k * sz, t.y + Math.sin(a) * 26 * k * sz + (Math.sin(a) > 0 ? 18 * k : -8 * k));
                g.setStroke(new BasicStroke((float) Math.max(2, 8 * k * sz), BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
                g.draw(new Line2D.Double(t, e));
            }
            g.setStroke(new BasicStroke(1));
            blob(g, new Color(110, 76, 50), t.x, t.y + 4 * k, 6 * k);
            return;
        }
        double R = 50 * k * sz;
        blob(g, g3, t.x, t.y - R * 0.25, R * 1.05);
        blob(g, g1, t.x - R * 0.55, t.y - R * 0.55, R * 0.85);
        blob(g, g1, t.x + R * 0.6, t.y - R * 0.45, R * 0.8);
        blob(g, g1, t.x, t.y - R * 0.95, R * 0.95);
        blob(g, g2, t.x - R * 0.25, t.y - R * 1.15, R * 0.55);
        blob(g, g2, t.x + R * 0.45, t.y - R * 0.7, R * 0.4);
    }

    void chaseTricycle(Graphics2D g, double z, int side, boolean tric, Color body) {
        double wxx = 620 + roadShift(JEEP_Y - 40 - z) + side * 262;
        double k = pk(z);
        Point2D.Double b = pt(side * 262, z, 0);
        g.setColor(new Color(40, 40, 60, 60));
        g.fill(new Ellipse2D.Double(b.x - 30 * k, b.y - 7 * k, 60 * k, 14 * k));
        if (tric) {
            box3d(g, new Color(30, 30, 36), wxx - 4, z - 22, z + 24, 11, 0, 12, false, 0);
            box3d(g, body, wxx - 4, z - 22, z + 24, 12, 8, 34, true, 0);
            box3d(g, lit(body, 1.15), wxx - 4, z - 24, z + 16, 14, 34, 42, true, 0);
            box3d(g, new Color(150, 190, 220), wxx - 4, z - 16, z + 8, 11, 20, 32, false, 0);
        } else {
            box3d(g, new Color(30, 30, 36), wxx, z - 14, z + 14, 4, 0, 14, false, 0);
            box3d(g, body, wxx, z - 14, z + 16, 6, 14, 30, true, 0);
            box3d(g, new Color(40, 40, 44), wxx, z - 6, z + 6, 7, 30, 34, true, 0);
        }
    }

    void chasePole(Graphics2D g, double z) {
        double k = pk(z);
        double H0 = 232;
        Color pc = new Color(98, 96, 108), wc = new Color(50, 46, 62, 200);
        for (int side = -1; side <= 1; side += 2) {
            double off = side * 252;
            Point2D.Double b = pt(off, z, 0), t = pt(off, z, H0);
            g.setColor(new Color(40, 50, 70, 46));
            g.fill(new Ellipse2D.Double(b.x - 6 * k, b.y - 3 * k, 14 * k, 6 * k));
            g.setColor(pc);
            g.setStroke(new BasicStroke((float) Math.max(1.5, 7 * k), BasicStroke.CAP_BUTT, BasicStroke.JOIN_ROUND));
            g.draw(new Line2D.Double(b, t));
            g.setStroke(new BasicStroke((float) Math.max(1.2, 3.5 * k), BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            g.draw(new Line2D.Double(pt(off - 26, z, H0 - 14), pt(off + 26, z, H0 - 14)));
            g.draw(new Line2D.Double(pt(off - 20, z, H0 - 38), pt(off + 20, z, H0 - 38)));
            // wires to the next pole
            g.setStroke(new BasicStroke((float) Math.max(1, 1.6 * k), BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            g.setColor(wc);
            for (int wi = 0; wi < 4; wi++) {
                double wo = off + (wi < 2 ? (wi == 0 ? -24 : 24) : (wi == 2 ? -18 : 18));
                double wh = wi < 2 ? H0 - 14 : H0 - 38;
                Path2D.Double pa = new Path2D.Double();
                for (int s = 0; s <= 8; s++) {
                    double tt = s / 8.0;
                    Point2D.Double q = pt(wo, z + 240 * tt, wh - 12 * 4 * tt * (1 - tt));
                    if (s == 0) pa.moveTo(q.x, q.y); else pa.lineTo(q.x, q.y);
                }
                g.draw(pa);
            }
        }
        // a sagging wire across the road
        Path2D.Double pa = new Path2D.Double();
        for (int s = 0; s <= 10; s++) {
            double tt = s / 10.0;
            Point2D.Double q = pt(-252 + 504 * tt, z, H0 - 14 - 20 * 4 * tt * (1 - tt));
            if (s == 0) pa.moveTo(q.x, q.y); else pa.lineTo(q.x, q.y);
        }
        g.draw(pa);
        g.setStroke(new BasicStroke(1));
    }

    /** The player's jeepney from behind: open back, benches, riders, chrome rails, shadow. */
    /** flat quad on the vertical plane z, from x0..x1 and h0..h1 (chase-camera projection) */
    void rq(Graphics2D g, Color c, double z, double x0, double x1, double h0, double h1) {
        fillP(g, c, P(x0, z, h0), P(x1, z, h0), P(x1, z, h1), P(x0, z, h1));
    }

    /** ellipse on the vertical plane z */
    void rellipse(Graphics2D g, Color c, double z, double cx, double ch, double rx, double rh) {
        Point2D[] pts = new Point2D[16];
        for (int i = 0; i < 16; i++) {
            double a = i * Math.PI / 8;
            pts[i] = P(cx + Math.cos(a) * rx, z, ch + Math.sin(a) * rh);
        }
        fillP(g, c, pts);
    }

    /** label painted on the rear face, sized to fit maxW units */
    void rtext(Graphics2D g, String t, double x, double z, double h, double hUnits, double maxW, Color c) {
        double k = pk(z);
        int sz = Math.max(5, (int) Math.round(hUnits * POV_LAT * k));
        Font f = font(Font.BOLD, sz);
        while (sz > 5 && g.getFontMetrics(f).stringWidth(t) > maxW * k) f = font(Font.BOLD, --sz);
        Point2D.Double p = P(x, z, h);
        ctext(g, t, (int) p.x, (int) p.y, f, c);
    }

    void chaseJeep(Graphics2D g) {
        Color body = JEEP_COL[jeepSel], acc = JEEP_ACC[jeepSel];
        double zr = -97, zfr = 4;
        double lean = ((kR ? 1 : 0) - (kL ? 1 : 0)) * 0.0;
        // soft ground shadow
        for (int pass = 0; pass < 3; pass++) {
            Path2D.Double sp = new Path2D.Double();
            double rx = 44 - pass * 5, rz = 66 - pass * 6;
            for (int i = 0; i < 20; i++) {
                double a = i * Math.PI / 10;
                Point2D.Double q = P(-10 + Math.cos(a) * rx, -46 + Math.sin(a) * rz, 0);
                if (i == 0) sp.moveTo(q.x, q.y); else sp.lineTo(q.x, q.y);
            }
            sp.closePath();
            g.setColor(new Color(30, 20, 40, 38));
            g.fill(sp);
        }
        Color tire = new Color(36, 34, 42);
        // wheels
        box3d(g, tire, jx - 26, zr + 12, zr + 42, 6, 0, 24, true, 0);
        box3d(g, tire, jx + 26, zr + 12, zr + 42, 6, 0, 24, true, 0);
        // underside + lower body
        double wx = jx;
        fillP(g, new Color(30, 28, 34), P(-27, zr + 2, 8), P(27, zr + 2, 8), P(27, zr + 2, 24), P(-27, zr + 2, 24));
        // side walls (the one on the camera's side shows)
        boolean seeR = wx < camJx;
        double sx = seeR ? 29 : -29;
        Color bd = lit(body, 0.8);
        fillP(g, bd, P(sx, zr, 12), P(sx, zfr, 12), P(sx, zfr, 90), P(sx, zr, 90));
        fillP(g, lit(acc, 0.85), P(sx, zr, 36), P(sx, zfr, 36), P(sx, zfr, 44), P(sx, zr, 44));
        fillP(g, new Color(130, 190, 225, 190), P(sx, zr + 8, 54), P(sx, zfr - 12, 54), P(sx, zfr - 12, 80), P(sx, zr + 8, 80));
        // interior of the open back
        fillP(g, new Color(52, 34, 38), P(-27, zr, 24), P(27, zr, 24), P(27, zr, 86), P(-27, zr, 86));
        fillP(g, new Color(46, 40, 52), P(-26, zfr - 6, 24), P(26, zfr - 6, 24), P(26, zfr - 6, 86), P(-26, zfr - 6, 86));
        fillP(g, new Color(140, 190, 220), P(-20, zfr - 7, 50), P(20, zfr - 7, 50), P(20, zfr - 7, 80), P(-20, zfr - 7, 80));
        fillP(g, new Color(122, 46, 56), P(-26, zr, 20), P(26, zr, 20), P(26, zfr - 6, 20), P(-26, zfr - 6, 20));       // maroon floor
        fillP(g, lit(body, 0.7), P(-27, zr, 24), P(-27, zfr - 6, 24), P(-27, zfr - 6, 86), P(-27, zr, 86));
        fillP(g, lit(body, 0.7), P(27, zr, 24), P(27, zfr - 6, 24), P(27, zfr - 6, 86), P(27, zr, 86));
        // benches (z grows forward) + riders, far row first
        Color bench = new Color(176, 110, 70);
        for (int row = 0; row < 4; row++) {
            int si = 3 - row;                                    // far row = slot 0 / 4
            double zc = -40 - SLOT_Y[si];
            for (int side = 0; side < 2; side++) {
                int slot = si + side * 4;
                double bx = side == 0 ? -17 : 17;
                double z0 = zc - 7, z1 = zc + 7;
                fillP(g, bench, P(bx - 9, z0, 28), P(bx + 9, z0, 28), P(bx + 9, z1, 28), P(bx - 9, z1, 28));
                fillP(g, lit(bench, 0.8), P(bx - 9, z0, 20), P(bx + 9, z0, 20), P(bx + 9, z0, 28), P(bx - 9, z0, 28));
                Rider rd = seats[slot];
                if (rd == null || rd.cargo) {
                    if (rd != null && rd.cargo) { Point2D.Double c = P(bx, zc, 38); fillP(g, new Color(190, 140, 80), P(bx - 8, zc, 28), P(bx + 8, zc, 28), P(bx + 8, zc, 46), P(bx - 8, zc, 46)); }
                    continue;
                }
                if (riderBusy(rd)) continue;
                double k = pk(zc);
                Point2D.Double hipP = P(bx, zc, 30);
                g.setColor(new Color(40, 20, 30, 40));
                g.fill(new Ellipse2D.Double(hipP.x - 11 * k, hipP.y + 2 * k, 22 * k, 6 * k));
                boolean spk = state == State.SCENE && scenePhase == 1 && !scenePeople.isEmpty() && scenePeople.get(0) == rd;
                drawBust(g, rd.skin, rd.shirt, rd.style, hipP, 0.30 * k * POV_LAT, spk);
                if (rd.wantOff || rd.st == 1) {
                    Point2D.Double bb = P(bx, zc, 84);
                    String tag = rd.wantOff ? "PARA!" : "P" + rd.fare;
                    g.setFont(font(Font.BOLD, Math.max(9, (int) (11 * k))));
                    int tw = g.getFontMetrics().stringWidth(tag) + (int) (12 * k);
                    g.setColor(rd.wantOff ? new Color(255, 190, 60) : new Color(255, 226, 110));
                    g.fill(new RoundRectangle2D.Double(bb.x - tw / 2.0, bb.y - 9 * k, tw, 16 * k, 14 * k, 14 * k));
                    g.setColor(new Color(110, 60, 10));
                    g.setStroke(new BasicStroke(1.2f));
                    g.draw(new RoundRectangle2D.Double(bb.x - tw / 2.0, bb.y - 9 * k, tw, 16 * k, 14 * k, 14 * k));
                    g.setStroke(new BasicStroke(1));
                    ctext(g, tag, (int) bb.x, (int) (bb.y + 4 * k), g.getFont(), new Color(90, 40, 0));
                }
            }
        }
        // ---- rear face: blue frame, silver upper panels, chrome grab rails (the classic Filipino jeepney from behind) ----
        Color chrome = new Color(222, 228, 238), chromeD = new Color(140, 150, 168);
        Color panelW = new Color(228, 232, 238), panelD = new Color(168, 176, 190), frame = lit(body, 0.92);
        double zp = zr - 3, kr = pk(zr);
        for (int s2 = -1; s2 <= 1; s2 += 2) {
            double xi = s2 * 21, xo = s2 * 29;
            rq(g, frame, zp, xi, xo, 28, 66);                                  // blue pillar
            rq(g, panelW, zp, xi, xo, 65, 83);                                 // silver upper panel
            rq(g, panelD, zp, s2 * 26, xo, 65, 83);                            // shaded outer edge
            rq(g, lit(body, 0.6), zp, xi, xo, 64, 65.6);                       // seam
            rq(g, new Color(255, 255, 255, 120), zp, s2 * 22, s2 * 24, 68, 81);  // soft shine
        }
        g.setStroke(new BasicStroke((float) Math.max(2, 1.4 * kr), BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        for (int s2 = -1; s2 <= 1; s2 += 2) {
            for (double rx : new double[]{22.5, 26.5}) {                        // two vertical chrome rails per side
                g.setColor(chromeD);
                g.draw(new Line2D.Double(P(s2 * rx, zp - 0.5, 28), P(s2 * rx, zp - 0.5, 68)));
                g.setColor(chrome);
                g.draw(new Line2D.Double(P(s2 * rx - 0.5, zp - 0.5, 28), P(s2 * rx - 0.5, zp - 0.5, 68)));
            }
            g.setColor(chrome);
            g.draw(new Line2D.Double(P(s2 * 22.5, zp - 0.6, 48), P(s2 * 26.5, zp - 0.6, 48)));
        }
        g.setStroke(new BasicStroke(1));
        // hanging riders on the rear step
        for (int i = NSEAT + NSTAND; i < NSLOT; i++) {
            Rider rd = seats[i];
            if (rd == null || rd.cargo) continue;
            if (riderBusy(rd)) continue;
            double bx = SLOT_X[i] * 1.3;
            double k = pk(zr - 4);
            Point2D.Double hipP = P(bx, zr - 4, 30);
            drawBust(g, rd.skin, rd.shirt, rd.style, hipP, 0.30 * k * POV_LAT, false);
        }
        // people climbing in or out through the back
        if (state == State.SCENE && sceneMode != 2) {
            int na = sceneActors.size();
            for (int i = 0; i < na; i++) {
                Actor a = sceneActors.get(i);
                if (a.r == null) continue;
                APose ap = actorPose(a, i, na);
                if (ap.kind != 2) continue;
                double k = pk(ap.z);
                drawBust(g, a.skin, a.shirt, a.style, P(ap.x, ap.z, ap.h), 0.30 * k * POV_LAT, false);
            }
        }
        // lower rear panel, text strip, plate, tail lights, bumper
        rq(g, frame, zp, -29, 29, 12, 30);
        for (int s2 = -1; s2 <= 1; s2 += 2) {                                   // white vents at both sides
            rq(g, panelW, zp - 0.3, s2 * 18, s2 * 28, 20, 27);
            rq(g, lit(body, 0.6), zp - 0.4, s2 * 21.2, s2 * 21.8, 20, 27);
            rq(g, lit(body, 0.6), zp - 0.4, s2 * 24.7, s2 * 25.3, 20, 27);
        }
        rq(g, new Color(58, 40, 14), zp - 0.5, -9.8, 9.8, 18.8, 26);            // number plate: dark rim, orange plate
        rq(g, new Color(232, 164, 58), zp - 0.6, -9, 9, 19.5, 25.3);
        rtext(g, "X-L-6", 0, zp - 0.7, 20.6, 4.4, 14, new Color(40, 26, 8));
        boolean brake = state == State.PLAY && kD;
        for (int s2 = -1; s2 <= 1; s2 += 2) {
            double lx = s2 * 25;
            Point2D.Double c = P(lx, zp - 1, 41);
            double k = pk(zr);
            g.setPaint(new RadialGradientPaint(c, (float) (22 * k), new float[]{0f, 1f}, new Color[]{new Color(255, 120, 60, brake ? 140 : 50), new Color(255, 120, 60, 0)}));
            g.fill(new Ellipse2D.Double(c.x - 22 * k, c.y - 22 * k, 44 * k, 44 * k));
            rellipse(g, new Color(122, 38, 20), zp - 1, lx, 41, 3.6, 6.2);
            rellipse(g, brake ? new Color(255, 80, 44) : new Color(238, 100, 36), zp - 1.2, lx, 41, 2.9, 5.4);
            rellipse(g, new Color(255, 196, 120), zp - 1.4, lx - 0.9, 43, 1.0, 2.4);
        }
        Color bump = new Color(244, 245, 247);
        rq(g, bump, zr - 5, -32, 32, 3, 12.5);                                  // silver bumper
        rq(g, chromeD, zr - 5, -32, 32, 11, 12.5);
        rq(g, new Color(255, 255, 255, 140), zr - 5.2, -30, 30, 9.5, 10.5);
        // roof: blue arched cap with a silver rim
        double ro = 33;
        Color roof = lit(body, 1.04);
        rq(g, lit(body, 0.96), zr - 4, -ro, ro, 84, 96);                 // flat roof rear face in the jeep's colour
        rq(g, new Color(242, 244, 248), zr - 4.2, -ro, ro, 80.5, 85);     // white rim under the roof
        if (POV_EYE > 100) fillP(g, roof, P(-ro, zr - 4, 96), P(ro, zr - 4, 96), P(ro, zfr + 6, 96), P(-ro, zfr + 6, 96));
        if (POV_EYE > 100) fillP(g, new Color(255, 255, 255, 90), P(-ro + 4, zr - 2, 96), P(-ro + 14, zr - 2, 96), P(-ro + 20, zfr, 96), P(-ro + 8, zfr, 96));
        // jeepney roof signboard glow when moving at night
        if (curCond == C_NIGHT || curCond == C_STORM) {
            Point2D.Double c = P(0, zfr + 40, 0);
            g.setPaint(new GradientPaint((float) c.x, (float) c.y, new Color(255, 240, 180, 80), (float) c.x, (float) (c.y - 150), new Color(255, 240, 180, 0)));
            g.fill(new Polygon(new int[]{(int) (c.x - 60), (int) (c.x + 60), (int) (c.x + 14), (int) (c.x - 14)}, new int[]{(int) c.y, (int) c.y, (int) (c.y - 150), (int) (c.y - 150)}, 4));
        }
    }

    void povCar(Graphics2D g, double sx, double gyS, double k, int type, int w3, Color col, boolean opp, boolean brk) {
        double s = POV_LAT * k;
        int w = (int) Math.max(2, w3 * s);
        int h = (int) Math.max(2, (type == 3 ? 110 : type == 1 ? 40 : 44) * s);
        int x = (int) (sx - w / 2.0), y = (int) (gyS - h);
        Color lamp = opp ? new Color(255, 240, 150) : brk ? new Color(255, 80, 60) : new Color(170, 30, 30);
        g.setColor(new Color(0, 0, 0, 85));
        g.fillOval(x - w / 12, (int) gyS - Math.max(2, (int) (6 * s)), w + w / 6, Math.max(3, (int) (12 * s)));
        int tw = Math.max(2, w / 6), th = Math.max(2, h / 6);
        g.setColor(new Color(15, 15, 18));
        g.fillRoundRect(x + w / 14, y + h - th, tw, th, 3, 3);
        g.fillRoundRect(x + w - w / 14 - tw, y + h - th, tw, th, 3, 3);
        switch (type) {
            case 3: {
                g.setPaint(new GradientPaint(x, 0, new Color(248, 248, 250), x + w, 0, new Color(182, 184, 192)));
                g.fillRect(x, y, w, h - th / 2);
                g.setColor(new Color(150, 152, 162));
                for (int i = 1; i < 5; i++) g.fillRect(x, y + i * h / 5, w, Math.max(1, h / 45));
                g.setColor(col);
                g.fillRect(x, y + h - h / 5, w, h / 8);
                g.setColor(new Color(40, 40, 46));
                g.fillRect(x, y + h - h / 12 - th / 2, w, Math.max(2, h / 14));
                break;
            }
            case 1: {
                g.setPaint(new GradientPaint(0, y + h / 3f, col.brighter(), 0, y + h, col.darker()));
                g.fillRoundRect(x, y + h / 3, w, 2 * h / 3 - th / 2, 6, 6);
                g.setPaint(new GradientPaint(x, 0, col.darker(), x + w, 0, col.darker().darker()));
                g.fillRect(x + w / 6, y, 2 * w / 3, h / 2);
                g.setColor(new Color(150, 190, 215, 160));
                g.fillRect(x + w / 4, y + h / 10, w / 2, h / 5);
                break;
            }
            default: {
                g.setPaint(new GradientPaint(0, y + h * 0.4f, col.brighter(), 0, y + h, col.darker()));
                g.fillRoundRect(x, y + h * 4 / 10, w, h * 6 / 10 - th / 2, 8, 8);
                g.setPaint(new GradientPaint(x, 0, col.brighter().brighter(), x + w, 0, col.darker()));
                g.fillRoundRect(x + w / 8, y, w * 3 / 4, h / 2, 8, 8);
                g.setPaint(new GradientPaint(0, y + h / 10f, new Color(176, 210, 232), 0, y + h * 0.42f, new Color(40, 64, 92)));
                g.fillRect(x + w / 6, y + h / 10, w * 2 / 3, h * 3 / 10);
                g.setColor(new Color(255, 255, 255, 90));
                g.fillPolygon(new int[]{x + w / 5, x + w / 3, x + w / 4, x + w / 6}, new int[]{y + h / 10, y + h / 10, y + h * 2 / 5, y + h * 2 / 5}, 4);
                g.setColor(new Color(35, 35, 40));
                g.fillRect(x + 2, y + h - th - Math.max(2, h / 12), w - 4, Math.max(2, h / 12));
                g.setColor(new Color(240, 240, 235));
                g.fillRect(x + w / 2 - w / 10, y + h * 6 / 10, w / 5, Math.max(2, h / 12));
                g.setColor(new Color(40, 40, 45));
                g.drawRect(x + w / 2 - w / 10, y + h * 6 / 10, w / 5, Math.max(2, h / 12));
                break;
            }
        }
        int ly = type == 3 ? y + h - h / 4 : y + h * 11 / 20, lwid = Math.max(2, w / 6), lh = Math.max(2, h / 10);
        if (brk || opp) {
            g.setColor(new Color(lamp.getRed(), lamp.getGreen(), lamp.getBlue(), 70));
            g.fillOval(x - lwid / 2, ly - lh * 2, lwid * 2, lh * 5);
            g.fillOval(x + w - lwid * 3 / 2, ly - lh * 2, lwid * 2, lh * 5);
        }
        g.setColor(lamp);
        g.fillRoundRect(x + 1, ly, lwid, lh, 3, 3);
        g.fillRoundRect(x + w - 1 - lwid, ly, lwid, lh, 3, 3);
    }

    void povShed(Graphics2D g, Shed sh, double z) {
        double k = pk(z), s = POV_LAT * k;
        double sx = pxs((sh.left ? CURB_L : CURB_R) + roadShift(sh.y) - jx, k);
        int w = (int) (100 * s), h = (int) (110 * s);
        if (w < 3) return;
        int x = (int) (sx - w / 2.0), y = (int) pgy(k);
        int pw = Math.max(2, (int) (6 * s));
        Color kc = sh.kind == 1 ? new Color(214, 64, 56) : sh.kind == 2 ? TARPS[(int) (Math.abs(sh.y) / 90) % TARPS.length] : sh.kind == 3 ? new Color(236, 206, 150) : sh.roof;
        g.setColor(new Color(kc.getRed(), kc.getGreen(), kc.getBlue(), 90));
        g.fillRect(x, y - h, w, h);
        g.setColor(new Color(70, 70, 78));
        g.fillRect(x, y - h, pw, h);
        g.fillRect(x + w - pw, y - h, pw, h);
        g.setColor(new Color(130, 90, 55));
        g.fillRect(x + w / 10, y - (int) (34 * s), w * 8 / 10, Math.max(2, (int) (8 * s)));
        int n = sh.people.size();
        for (int i = 0; i < n; i++) {
            Waiting wt = sh.people.get(i);
            drawFigure(g, x + w * (i + 1) / (n + 1.0), y - 2, 0.21 * k, wt.skin, wt.shirt, wt.style, 0, false, false);
        }
        g.setColor(sh.kind == 0 ? sh.roof : kc);
        g.fillRect(x - (int) (8 * s), y - h - (int) (14 * s), w + (int) (16 * s), Math.max(2, (int) (14 * s)));
        if (w > 50) ctext(g, SHED_NAME[sh.kind], (int) sx, y - h - (int) (3 * s), font(Font.BOLD, Math.max(8, (int) (11 * s))), Color.WHITE);
        if (n > 0 && w > 30) {
            int sum = 0;
            boolean dc = false;
            for (Waiting wt : sh.people) { sum += wt.fare; if (wt.disc != 0) dc = true; }
            String label = (n == 1 ? "Para! P" + sum : "Para! x" + n + "  P" + sum) + (dc ? "  %" : "");
            if (sh.waitReq && !sh.waitDone) label = "Sandali lang po...";
            g.setFont(font(Font.BOLD, 11));
            int bw = pfm(g).stringWidth(label) + 12;
            g.setColor(Color.WHITE);
            g.fillRoundRect((int) sx - bw / 2, y - h - (int) (46 * s), bw, 18, 10, 10);
            g.setColor(new Color(40, 40, 50));
            ds(g, label, (int) sx - bw / 2 + 6, y - h - (int) (46 * s) + 13);
        }
    }

    void povGas(Graphics2D g, Gas gs, double z) {
        double k = pk(z), s = POV_LAT * k;
        double sx = pxs((gs.left ? CURB_L : CURB_R) + roadShift(gs.y) - jx, k);
        int w = (int) (150 * s), h = (int) (120 * s);
        if (w < 4) return;
        int x = (int) (sx - w / 2.0), y = (int) pgy(k);
        g.setColor(new Color(235, 235, 225));
        g.fillRect(x + w / 8, y - h * 2 / 3, w * 3 / 4, h * 2 / 3);
        g.setColor(stopCol(gs.kind, 0));
        g.fillRect(x, y - h, w, Math.max(3, (int) (22 * s)));
        g.setColor(stopCol(gs.kind, 1));
        g.fillRect(x, y - h + Math.max(3, (int) (22 * s)), w, Math.max(2, (int) (12 * s)));
        g.setColor(new Color(70, 70, 78));
        g.fillRect(x + 2, y - h, Math.max(2, (int) (6 * s)), h);
        g.fillRect(x + w - 2 - Math.max(2, (int) (6 * s)), y - h, Math.max(2, (int) (6 * s)), h);
        for (int i = 0; i < (gs.kind == 0 ? 2 : 0); i++) {
            int pxx = x + w / 4 + i * w / 2 - (int) (8 * s);
            g.setColor(Color.WHITE);
            g.fillRect(pxx, y - (int) (50 * s), Math.max(3, (int) (16 * s)), (int) (50 * s));
            g.setColor(new Color(215, 40, 40));
            g.fillRect(pxx, y - (int) (50 * s), Math.max(3, (int) (16 * s)), Math.max(2, (int) (14 * s)));
        }
        if (w > 50) ctext(g, gs.kind == 0 ? "GAS" : gs.kind == 1 ? "VULC" : "KAIN", (int) sx, y - h + Math.max(10, (int) (17 * s)), font(Font.BOLD, Math.max(8, (int) (18 * s))), gs.kind == 2 ? new Color(30, 90, 40) : Color.WHITE);
    }

    void povSignalAt(Graphics2D g, double yb, int ls, double z) {
        double k = pk(z), s = POV_LAT * k;
        int lit = ls == 2 ? 0 : ls == 1 ? 1 : 2;
        Color[] on = {new Color(255, 50, 50), new Color(255, 215, 60), new Color(70, 235, 110)};
        Color[] off = {new Color(70, 25, 25), new Color(70, 62, 25), new Color(25, 70, 35)};
        double gyS = pgy(k);
        for (int side = -1; side <= 1; side += 2) {
            double sx = pxs(620 + roadShift(yb) + side * 265 - jx, k);
            int ph = (int) (170 * s), pw = Math.max(2, (int) (6 * s));
            g.setColor(new Color(40, 40, 46));
            g.fillRect((int) sx - pw / 2, (int) gyS - ph, pw, ph);
            int hw = Math.max(4, (int) (26 * s)), hh = Math.max(10, (int) (64 * s));
            g.setColor(new Color(25, 25, 30));
            g.fillRoundRect((int) sx - hw / 2, (int) gyS - ph - hh / 2, hw, hh, 6, 6);
            for (int i = 0; i < 3; i++) {
                g.setColor(i == lit ? on[i] : off[i]);
                int d = Math.max(2, hw * 7 / 10);
                g.fillOval((int) sx - d / 2, (int) gyS - ph - hh / 2 + 2 + i * hh / 3, d, d);
                if (i == lit) lampGlyph(g, sx, gyS - ph - hh / 2 + 2 + i * hh / 3 + d / 2.0, lit, d / 2.0);
            }
        }
    }

    void povPedSignal(Graphics2D g, Crosswalk cw, double z) {
        double k = pk(z), s = POV_LAT * k;
        double gyS = pgy(k);
        int st = pedSig(cw);
        boolean flashOn = (System.currentTimeMillis() / 250) % 2 == 0;
        for (int side = -1; side <= 1; side += 2) {
            double sx = pxs(620 + roadShift(cw.y) + side * 268 - jx, k);
            int ph = (int) (105 * s), pw = Math.max(2, (int) (5 * s));
            g.setColor(new Color(40, 40, 46));
            g.fillRect((int) sx - pw / 2, (int) gyS - ph, pw, ph);
            int hw = Math.max(5, (int) (28 * s)), hh = Math.max(6, (int) (36 * s));
            g.setColor(new Color(25, 25, 30));
            g.fillRoundRect((int) sx - hw / 2, (int) gyS - ph - hh, hw, hh, 5, 5);
            Color c = st == 2 ? new Color(80, 240, 120) : st == 0 ? new Color(255, 70, 60) : flashOn ? new Color(255, 70, 60) : new Color(60, 30, 30);
            g.setColor(c);
            int d = Math.max(3, hw * 6 / 10);
            g.fillOval((int) sx - d / 2, (int) gyS - ph - hh / 2 - d / 2, d, d);
        }
    }

    void drawGauges(Graphics2D g, int cx) {
        int gyc = H - 78;
        int sx = cx + 10;
        g.setColor(new Color(12, 12, 16));
        g.fillOval(sx - 46, gyc - 46, 92, 92);
        g.setColor(new Color(90, 90, 100));
        g.setStroke(new BasicStroke(2));
        g.drawOval(sx - 46, gyc - 46, 92, 92);
        for (int i = 0; i <= 9; i++) {
            double a = Math.toRadians(210 - i * 24);
            g.setColor(i * maxSpeed() / 9.0 > SPEED_LIMIT ? new Color(235, 70, 60) : new Color(220, 220, 230));
            g.drawLine(sx + (int) (Math.cos(a) * 36), gyc - (int) (Math.sin(a) * 36), sx + (int) (Math.cos(a) * 43), gyc - (int) (Math.sin(a) * 43));
        }
        double na = Math.toRadians(210 - 240 * (speed / maxSpeed()));
        g.setColor(new Color(255, 120, 60));
        g.setStroke(new BasicStroke(3));
        g.drawLine(sx, gyc, sx + (int) (Math.cos(na) * 33), gyc - (int) (Math.sin(na) * 33));
        g.setStroke(new BasicStroke(1));
        ctext(g, "SPEED", sx, gyc + 30, font(Font.BOLD, 9), new Color(200, 200, 210));
        int fx = cx + 100;
        g.setColor(new Color(12, 12, 16));
        g.fillOval(fx - 30, gyc - 30, 60, 60);
        g.setColor(new Color(90, 90, 100));
        g.setStroke(new BasicStroke(2));
        g.drawOval(fx - 30, gyc - 30, 60, 60);
        double fr = clamp(fuel / fuelCap, 0, 1);
        double fa = Math.toRadians(180 - 180 * fr);
        g.setColor(fr < 0.25 ? new Color(255, 80, 70) : new Color(130, 230, 140));
        g.setStroke(new BasicStroke(3));
        g.drawLine(fx, gyc + 6, fx + (int) (Math.cos(fa) * 24), gyc + 6 - (int) (Math.sin(fa) * 24));
        g.setStroke(new BasicStroke(1));
        ctext(g, "E", fx - 22, gyc + 22, font(Font.BOLD, 10), new Color(255, 120, 110));
        ctext(g, "F", fx + 22, gyc + 22, font(Font.BOLD, 10), new Color(140, 235, 150));
        if (fr < 0.25 && (System.currentTimeMillis() / 300) % 2 == 0) {
            g.setColor(new Color(255, 70, 60));
            g.fillOval(fx - 6, gyc - 22, 12, 12);
        }
        ctext(g, "GAS", fx, gyc - 4, font(Font.BOLD, 9), new Color(200, 200, 210));
    }

    void card(Graphics2D g, Rectangle r, boolean sel) {
        if (sel) { g.setColor(UI_YEL); g.fillRoundRect(r.x - 4, r.y - 4, r.width + 8, r.height + 8, 26, 26); }
        g.setColor(UI_NAVY_D);
        g.fillRoundRect(r.x + 2, r.y + 5, r.width, r.height, 22, 22);
        g.setPaint(new GradientPaint(0, r.y, UI_NAVY_L, 0, r.y + r.height, UI_NAVY));
        g.fillRoundRect(r.x, r.y, r.width, r.height, 22, 22);
        g.setColor(UI_NAVY);
        g.setStroke(new BasicStroke(3f));
        g.drawRoundRect(r.x, r.y, r.width, r.height, 22, 22);
        g.setStroke(new BasicStroke(1));
    }

    // ================================================================ ground tiles and text helpers
    /** Flat vector-style ground tile: one solid colour plus a few soft flat shapes (no photo-noise). */
    static BufferedImage tile(int n, int r, int gr, int b, int amp, int specks, long seed, boolean cracks) {
        BufferedImage im = new BufferedImage(n, n, BufferedImage.TYPE_INT_RGB);
        Random rn = new Random(seed);
        Graphics2D g = im.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setColor(new Color(cl255(r), cl255(gr), cl255(b)));
        g.fillRect(0, 0, n, n);
        int blobs = Math.max(0, specks / 14);
        for (int i = 0; i < blobs; i++) {
            int d = rn.nextBoolean() ? 9 : -9;
            g.setColor(new Color(cl255(r + d), cl255(gr + d), cl255(b + d)));
            int w = 6 + rn.nextInt(14), h = 3 + rn.nextInt(6), x = rn.nextInt(n), y = rn.nextInt(n);
            for (int ox = -n; ox <= n; ox += n) for (int oy = -n; oy <= n; oy += n) g.fillOval(x + ox, y + oy, w, h);
        }
        g.dispose();
        return im;
    }

    static int cl255(int v) { return v < 0 ? 0 : Math.min(v, 255); }

    static final BufferedImage ASPH = tile(128, 74, 78, 92, 0, 120, 11, false);
    static final BufferedImage SIDE = tile(64, 214, 204, 184, 0, 30, 12, false);
    static final BufferedImage GRASS = tile(128, 112, 190, 92, 0, 200, 13, false);
    static final BufferedImage CONC = tile(128, 176, 178, 190, 0, 60, 14, false);
    static final BufferedImage DARK = tile(128, 126, 108, 150, 0, 60, 15, false);

    static Paint texAt(BufferedImage im, int ax, int ay) {
        return new TexturePaint(im, new Rectangle(ax, ay, im.getWidth(), im.getHeight()));
    }

    static final Graphics2D SCRATCH = new BufferedImage(1, 1, BufferedImage.TYPE_INT_RGB).createGraphics();


    static PxFM pfm(Graphics2D g) { return new PxFM(g); }
    static int pxWidth(String t, double size) { return SCRATCH.getFontMetrics(font(Font.BOLD, (int) size)).stringWidth(t); }

    static int lumOf(int rgb) { return (((rgb >> 16) & 255) * 3 + ((rgb >> 8) & 255) * 6 + (rgb & 255)) / 10; }

    /** Every text draw goes through here. */
    static void ds(Graphics2D g, String s, int x, int y) { g.drawString(s, x, y); }

    /** Plain text centred on cx. */
    static void jtext(Graphics2D g, String s, int cx, int y, int size, Color c) {
        g.setFont(font(Font.BOLD, size));
        g.setColor(c);
        g.drawString(s, cx - g.getFontMetrics().stringWidth(s) / 2, y);
    }

    // ================================================================ STORY MODE: chapters
    // "Isang Araw ng Tsuper" told in six chapters. Each chapter = cutscene -> a drive with its own weather and
    // featured passenger type -> cutscene. Chapter 1 opens with the interactive morning at home.
    static final String KID = "Bea", WIFE = "Lorna", ME = "Mang Driver", BEA = "Bea", MIGO = "Migo";
    static final int NCHAP = 10;



    static Sc S(int bg, int mood, int cam, int prop, int snd, Cast a, Cast b, String... lines) { return new Sc(bg, mood, cam, prop, snd, a, b, lines); }

    // objective kinds
    static final int O_BOARD = 0, O_PAID = 1, O_MONEY = 2, O_DIST = 3, O_STOP = 4, O_TEST = 5, O_FUEL = 6, O_STYLE = 7, O_DISC = 8;


    static Obj O(String t, int type, int n) { return new Obj(t, type, n, 0); }
    static Obj O(String t, int type, int n, int a) { return new Obj(t, type, n, a); }


    static Phase P(String note, boolean noPax, boolean stall, double cap, Obj[] objs, Sc... after) { return new Phase(note, noPax, stall, cap, objs, after); }
    static Obj[] OB(Obj... o) { return o; }

    static final Cast C_BEA = new Cast(BEA, 2, new Color(235, 185, 140), Color.WHITE, new Color(70, 100, 190), 0);
    static final Cast C_MIGO = new Cast(MIGO, 2, new Color(228, 176, 132), new Color(255, 206, 70), new Color(60, 110, 170), 0);
    static final Cast C_RUDY = new Cast("Mang Rudy", 0, new Color(214, 160, 120), new Color(230, 140, 60), new Color(64, 72, 110), 0);
    static final Cast C_DADO = new Cast("Mang Dado", 0, new Color(200, 150, 110), new Color(90, 160, 100), new Color(60, 60, 80), 1);
    static final Cast C_TONYO = new Cast("Mang Tonyo", 0, new Color(190, 140, 100), new Color(70, 110, 190), new Color(50, 60, 90), 2);
    static final Cast C_NURSE = new Cast("Nurse Liza", 1, new Color(235, 185, 140), new Color(96, 204, 196), new Color(60, 120, 130), 0);
    static final Cast C_PASS = new Cast("Pasahero", 1, new Color(226, 176, 136), new Color(206, 90, 124), new Color(70, 70, 100), 0);
    static final Cast C_TINDERA = new Cast("Tindera", 1, new Color(222, 172, 130), new Color(120, 180, 226), new Color(90, 80, 100), 0);
    static final Cast C_PARM = new Cast("Parmasista", 1, new Color(232, 184, 142), new Color(250, 250, 252), new Color(80, 150, 110), 0);
    static final Cast C_CASH = new Cast("Cashier", 1, new Color(226, 178, 136), new Color(220, 60, 56), new Color(60, 50, 60), 0);

    static final Chapter[] CHAPS = {
        // ---------------------------------------------------------------- 1
        new Chapter("Unang Pamamasada", "Bahay, Terminal at Barangay", "Bumangon si Mang Driver at bumalik sa terminal.")
            .lv(0, C_CLEAR, 0, 0).goal(200, 125).art(6, 0)
            .pre(
                S(6, 0, 2, 0, 1, C_BEA, C_MIGO,
                    "", "Maaga pa. Tahimik ang bahay. Walang almusal sa mesa, nakatambak ang hugasin at labahan.",
                    "", "Nakaupo si Mang Driver sa tabi ng mesa, pagod at tulala.",
                    BEA, "Pa, aalis na po kami.",
                    ME, "Saan kayo pupunta?",
                    BEA, "Maghahanap po kami ng trabaho o tutulong sa mga gastusin.",
                    ME, "Trabaho? Bakit hindi kayo papasok sa school?",
                    BEA, "Pa... huminto muna po kami. Wala na po kasing pambayad. At matagal na rin po kayong hindi nagpapasada.",
                    MIGO, "Kami na po muna ang tutulong, Pa. Para may pambili po tayo ng bigas.",
                    "", "Natigilan si Mang Driver. Ngayon lang niya nakita kung ano ang isinakripisyo ng mga anak niya."),
                S(6, 0, 1, 0, 1, C_BEA, C_MIGO,
                    ME, "Pasensya na kayo, mga anak. Hindi ko alam kung paano ko haharapin lahat pagkatapos mawala ang mama ninyo. Pero hindi tama na kayo ang nagdadala ng problema.",
                    BEA, "...Opo, Pa.",
                    ME, "Susubukan kong bumangon ulit. Ako ang dapat mag-alaga sa inyo.",
                    "", "Hindi agad sila ngumiti. Pero hindi na rin sila umalis. Tahimik, pero totoo ang sandaling iyon."),
                S(6, 0, 1, 1, 1, null, null,
                    "", "Napatingin si Mang Driver sa litrato nila ng yumaong asawa.",
                    ME, "Sana nandito ka pa, Lorna... Gagawin ko ang lahat para sa mga anak natin."),
                S(17, 1, 4, 0, 4, null, null,
                    "", "Tumayo siya, naghilamos, at inayos ang sarili. Inihanda niya ang jeep na ilang buwan ding nakatigil.",
                    "", "Muling umandar ang makina."))
            .phases(
                P("Umalis sa bahay at pumunta sa terminal. Walang sakay muna.", true, false, 99, OB(O("Umalis sa bahay", O_DIST, 500), O("Makarating sa terminal", O_DIST, 3600)),
                    S(7, 1, 2, 0, 3, C_RUDY, C_DADO,
                        "", "Sa terminal, napansin ng mga kapwa tsuper na bumalik na si Mang Driver.",
                        "Mang Rudy", "Uy, pare! Kumusta ka na?",
                        "Mang Dado", "Buti at bumalik ka na sa pamamasada.",
                        "Mang Rudy", "Alam naming mabigat ang pinagdadaanan mo. Pero kailangan talaga nating kumayod. Dahan-dahan lang, kaya mo 'yan.",
                        ME, "Salamat, mga pare. Susubukan ko ulit.")),
                P("Simulan ang regular na ruta. Sumakay, mangolekta, at abutin ang target.", false, false, 99,
                    OB(O("Sumakay ng 3 pasahero", O_BOARD, 3), O("Mangolekta ng 3 bayad (C)", O_PAID, 3), O("Abutin ang kita: P200", O_MONEY, 200))))
            .win(
                S(11, 2, 1, 0, 4, C_CASH, null,
                    "", "Pagkatapos ng pasada, huminto si Mang Driver sa harap ng Jollibee. Matagal na mula nang huli silang kumain doon.",
                    ME, "Dalawang Chickenjoy po, tsaka spaghetti.",
                    "Cashier", "Ayos po! Enjoy po kayo, sir.",
                    "", "Binayaran niya ang pagkain at agad na umuwi."),
                S(6, 2, 2, 0, 2, C_BEA, C_MIGO,
                    BEA, "Pa! Jollibee?",
                    ME, "Oo. Hindi man palaging ganito, gusto ko lang makapagsimula tayo ulit.",
                    "", "Sabay-sabay silang kumain. Matagal nang hindi tumunog ang tawanan sa hapag na iyon.",
                    ME, "Anong mga subjects ninyo dati? May mga pangarap pa ba kayong gustong abutin?",
                    BEA, "Oo, Pa. Gusto ko pa rin pong mag-aral.",
                    ME, "Kung gano'n, gagawin natin ang paraan. Hindi ko maipapangako na magiging madali, pero hindi na kayo mag-iisa."),
                S(6, 2, 1, 8, 2, null, null,
                    "", "Isang maliit na ngiti sa mukha ni Mang Driver. Ang una sa mahabang panahon.")),

        // ---------------------------------------------------------------- 2
        new Chapter("Normal Day", "Barangay at Bayan", "Isang karaniwang araw. Bumabalik ang ritmo ng pamilya.")
            .lv(4, C_CLEAR, 1, 0).goal(240, 135).art(6, 1)
            .pre(
                S(6, 1, 1, 0, 2, C_BEA, C_MIGO,
                    "", "Maagang nagising si Mang Driver. Nagluto siya ng almusal at nilinis ang mesa. Mas maayos na ang bahay ngayon.",
                    ME, "Mag-almusal muna kayo bago umalis.",
                    BEA, "Pa, salamat po.",
                    ME, "Sige, ingat kayo. Magkita tayo mamaya."),
                S(17, 1, 3, 0, 4, null, null, "", "Isa na namang pasada. Unti-unti nang bumabalik ang dating ritmo."))
            .phases(
                P("Isang karaniwang pasada. Sumakay ng estudyante, empleyado at mamimili.", false, false, 99,
                    OB(O("Sumakay ng 2 estudyante", O_STYLE, 2, ST_STUDENT), O("Sumakay ng 1 empleyado", O_STYLE, 1, ST_OFFICE),
                       O("Sumakay ng 1 mamimili", O_STYLE, 1, ST_MARKET), O("Abutin ang kita: P240", O_MONEY, 240))))
            .win(
                S(10, 4, 1, 0, 13, C_TINDERA, null,
                    "", "Bago umuwi, dumaan si Mang Driver sa tindahan para bumili ng simpleng pangangailangan sa bahay.",
                    "Tindera", "Magandang hapon po! Bigas, itlog, at sabon po ba?",
                    ME, "Opo. Iyon lang po muna."),
                S(6, 2, 2, 0, 2, C_BEA, C_MIGO,
                    "", "Pag-uwi, nakita niyang nag-aaral na ang mga anak sa mesa.",
                    ME, "Kamusta naman ang pag-aaral ninyo?",
                    BEA, "Pa, may assignment po kami.",
                    ME, "Sige, tapusin ninyo. Kung may kailangan kayo, sabihin ninyo sa akin.",
                    "", "Habang nag-aaral ang mga bata, tahimik na inayos ni Mang Driver ang bahay. Isang simpleng gabi, pero mainit sa puso.")),

        // ---------------------------------------------------------------- 3
        new Chapter("Gastusin sa School", "Paaralan, Palengke at Bayan", "Kailangan ng kita para sa gamit at proyekto sa school.")
            .lv(8, C_CLEAR, 2, ST_STUDENT).goal(320, 145).art(10, 4).bonus()
            .pre(
                S(6, 1, 1, 0, 2, C_BEA, C_MIGO,
                    "", "Nakahanda na ang almusal. May nakasulat na listahan sa mesa.",
                    BEA, "Pa, may kailangan po kami para sa school. May project din po kami."),
                S(6, 1, 1, 2, 2, null, null,
                    "", "Notebook, ballpen, lapis, bond paper, materyales sa project, at iba pang kailangan sa school."),
                S(6, 1, 3, 0, 2, C_BEA, C_MIGO,
                    ME, "Sige, tingnan natin kung magkano ang kailangan. Magpapasada ako nang mas maaga ngayon.",
                    "", "Kinuwenta ni Mang Driver ang gastos sa isip. Hindi biro ang halaga, pero kakayanin."),
                S(17, 1, 4, 0, 4, null, null, "", "Maaga pa lang, nasa kalsada na ang jeep."))
            .phases(
                P("Mas maraming pasahero malapit sa school at palengke. Abutin ang pondo para sa gamit.", false, false, 99,
                    OB(O("Sumakay ng 3 estudyante (bonus)", O_STYLE, 3, ST_STUDENT), O("Mangolekta ng 5 bayad (C)", O_PAID, 5), O("Pondo para sa school: P320", O_MONEY, 320))))
            .win(
                S(10, 4, 1, 9, 13, C_TINDERA, null,
                    "", "Dumaan si Mang Driver sa tindahan ng gamit sa eskwela.",
                    "Tindera", "Magandang hapon po! Ano po ang hanap ninyo?",
                    ME, "Notebook, ballpen, lapis, bond paper, at pang-project po.",
                    "", "Pinili niya ang bawat gamit, isa-isa. Halos maubos ang kita, pero masaya siya."),
                S(6, 2, 2, 0, 2, C_BEA, C_MIGO,
                    "", "Iniabot niya ang mga gamit sa mga anak.",
                    BEA, "Pa, lahat po ito?",
                    ME, "Oo. Gamitin ninyo nang maayos. Gusto kong makabalik kayo sa pag-aaral.",
                    MIGO, "Salamat po, Pa! Excited na po akong mag-aral ulit!",
                    "", "Masayang inayos ng magkapatid ang kanilang mga gamit.")),

        // ---------------------------------------------------------------- 4
        new Chapter("Normal Day, Small Progress", "Downtown", "Mas maaliwalas ang bahay. Mas matatag ang loob.")
            .lv(10, C_CLEAR, 0, 0).goal(360, 150).art(17, 1).bonus()
            .pre(
                S(17, 1, 4, 0, 4, C_BEA, null,
                    "", "Mas maaliwalas ang umaga. Nililinis ni Mang Driver ang jeep habang tumutulong ang mga bata sa almusal.",
                    BEA, "Pa, ang linis na ng jeep ninyo.",
                    ME, "Mas mabuti nang alagaan natin. Ito ang tumutulong sa atin."),
                S(6, 1, 2, 0, 2, C_BEA, C_MIGO, "", "Mas maayos na ang bahay. Mas mainit ang usapan sa umaga."))
            .phases(
                P("Regular na ruta sa downtown. May mga bonus na pasahero. Mag-ingat sa trapiko!", false, false, 99,
                    OB(O("Sumakay ng 6 na pasahero", O_BOARD, 6), O("Mangolekta ng 6 na bayad (C)", O_PAID, 6), O("Abutin ang kita: P360", O_MONEY, 360))))
            .win(
                S(6, 2, 1, 0, 2, C_BEA, C_MIGO,
                    "", "Pag-uwi ni Mang Driver, abala ang mga bata sa kusina.",
                    BEA, "Pa, sabay-sabay po tayong magluto?",
                    ME, "Sige. Mas mabilis kapag sama-sama.",
                    "", "Hiniwa, hinalo, tinikman. Naghalakhakan sila nang masunog ang unang itlog.",
                    "", "Sabay-sabay silang kumain. Isang pamilyang unti-unting bumabangon.")),

        // ---------------------------------------------------------------- 5
        new Chapter("Nagkasakit ang Bunso", "Health Center at Botika", "Nagkasakit si Migo. Health center, pasada, at gamot.")
            .lv(6, C_CLEAR, 1, 0).goal(150, 175).art(8, 4).free()
            .pre(
                S(6, 1, 1, 0, 1, C_BEA, C_MIGO,
                    "", "Hindi pa bumabangon si Migo, ang bunso. Namumutla siya at mainit ang noo.",
                    BEA, "Pa, parang masama po ang pakiramdam niya.",
                    ME, "Halika, tingnan natin. Dadalhin natin siya sa health center."),
                S(17, 4, 3, 0, 4, null, null, "", "Maingat niyang isinakay si Migo sa jeep. Dahan-dahan ang takbo."))
            .phases(
                P("Dahan-dahan! May sakit si Migo. Walang sakay muna.", true, false, 5.4, OB(O("Dalhin si Migo sa health center (dahan-dahan)", O_DIST, 6000)),
                    S(8, 4, 1, 0, 6, C_NURSE, C_MIGO,
                        "", "Sa health center, sinuri ng nurse si Migo.",
                        "Nurse Liza", "Magandang umaga po. Ano po ang nararamdaman niya?",
                        ME, "Mainit po ang katawan niya at hindi makakain.",
                        "Nurse Liza", "May lagnat po siya at kailangang magpahinga. Resetahan ko siya ng gamot. P50 po ang konsulta.",
                        "", "Binayaran ni Mang Driver ang konsulta: P50 mula sa kanilang ipon."),
                    S(8, 4, 1, 5, 6, null, null,
                        "", "Reseta: gamot sa lagnat, maraming tubig, at pahinga.",
                        ME, "Magpahinga ka muna. Ako na ang bahala.")),
                P("Maikling pasada lang. Kumita para sa gamot.", false, false, 99,
                    OB(O("Sumakay ng 3 pasahero", O_BOARD, 3), O("Mangolekta ng 3 bayad (C)", O_PAID, 3), O("Kumita para sa gamot: P150", O_MONEY, 150))),
                P("Pumunta sa botika at bilhin ang gamot.", true, false, 99, OB(O("Pumunta sa botika", O_DIST, 2500)),
                    S(14, 4, 1, 5, 13, C_PARM, null,
                        "Parmasista", "Heto po ang gamot. Painumin po tuwing walong oras.",
                        ME, "Salamat po.",
                        "", "Nabili ni Mang Driver ang gamot. P80 ang nabawas sa ipon.")))
            .win(
                S(6, 2, 1, 0, 1, C_BEA, C_MIGO,
                    "", "Pag-uwi, inihanda ni Mang Driver ang tubig at gamot. Sinilip niya si Migo.",
                    ME, "Salamat sa pagtulong mo.",
                    BEA, "Okay lang po, Pa. Magpahinga muna siya.",
                    "", "Umupo si Mang Driver sa tabi ng bunso at tahimik na binantayan ito hanggang makatulog. Isang tahimik na gabi.")),

        // ---------------------------------------------------------------- 6
        new Chapter("Nasira ang Makina", "Daan, Talyer at Bahay", "Nasira ang makina. Kailangan ng mekaniko at ipon.")
            .lv(10, C_CLEAR, 2, 0).goal(70, 185).art(16, 4).free()
            .pre(
                S(17, 4, 4, 0, 4, null, null,
                    "", "Isa na namang araw ng pasada. Pero may bumabagabag kay Mang Driver. Ilang araw nang may kakaibang tunog ang makina.",
                    ME, "Kaya pa naman siguro ito..."))
            .phases(
                P("Maayos pa ang makina. Mamasada muna.", false, false, 99,
                    OB(O("Sumakay ng 2 pasahero", O_BOARD, 2), O("Mangolekta ng 2 bayad (C)", O_PAID, 2), O("Kumita: P70", O_MONEY, 70)),
                    S(16, 4, 4, 11, 10, null, null,
                        "", "Tik... tik... tik-tik-tik. Biglang kumalabog ang makina. Umilaw ang babala sa dashboard.",
                        ME, "Naku... huwag ngayon."),
                    S(16, 4, 1, 0, 10, C_PASS, null,
                        "Pasahero", "Driver, ano pong nangyari?",
                        ME, "Pasensya na po, may problema yata sa makina.")),
                P("Walang lakas ang makina! Pindutin ang preno (pababang arrow) at itabi ang jeep.", false, true, 99, OB(O("Itigil nang ligtas ang jeep", O_STOP, 1)),
                    S(16, 4, 1, 0, 4, C_PASS, null,
                        "", "Bumaba ang mga pasahero. Tinulungan sila ni Mang Driver na makasakay sa ibang jeep.",
                        "Pasahero", "Salamat po, kuya. Ingat po kayo.",
                        ME, "Pasensya na po talaga.",
                        "", "Tinawagan niya si Mang Tonyo, ang mekaniko, at hinatak ang jeep sa talyer."),
                    S(9, 4, 1, 0, 7, C_TONYO, null,
                        "Mang Tonyo", "May problema sa makina. Kailangan natin itong ayusin bago ulit gamitin.",
                        ME, "Magkano po kaya?"),
                    S(9, 4, 1, 3, 7, null, null,
                        "", "Piyesa at labor: P180. Babayaran gamit ang ipon.",
                        ME, "Sige po. Magbabayad na ako.",
                        "", "Naghintay si Mang Driver habang inaayos ang makina."),
                    S(9, 4, 2, 0, 7, C_TONYO, null,
                        "Mang Tonyo", "Okay na. Subukan mo muna bago mo ibiyahe ulit.")),
                P("Naayos na! Subukan ang jeep at umuwi.", true, false, 99, OB(O("Subukan ang jeep: takbo nang 12 segundo", O_TEST, 12), O("Umuwi sa bahay", O_DIST, 3000))))
            .win(
                S(6, 2, 1, 0, 1, C_BEA, C_MIGO,
                    ME, "Medyo malaki ang nagastos natin. Kailangan nating magtabi para sa maintenance.",
                    BEA, "Pa, tutulungan din po namin kayo.",
                    ME, "Ang importante, mag-aaral kayo. Ako ang bahala sa trabaho."),
                S(6, 2, 1, 10, 1, null, null,
                    "", "Isinulat ni Mang Driver ang simpleng badyet: may nakalaang ipon para sa maintenance bawat linggo.",
                    "", "Tahimik ang gabi. Pero mas handa na siya sa susunod.")),

        // ---------------------------------------------------------------- 7
        new Chapter("Normal Day, Kabutihan sa Kapwa", "Terminal at Barangay", "Isang araw ng kabutihan sa mga pasahero.")
            .lv(12, C_CLEAR, 0, 0).goal(380, 150).art(7, 1)
            .pre(
                S(6, 1, 2, 0, 1, C_BEA, C_MIGO,
                    "", "Maaga ulit bumangon si Mang Driver. Nilinis niya ang jeep at nagpaalam sa mga anak.",
                    BEA, "Ingat po kayo, Pa!"),
                S(17, 1, 3, 0, 4, null, null, "", "Papunta na siya sa terminal. Pamilyar at masigla ang paligid."))
            .phases(
                P("Pumunta sa terminal. Walang sakay muna.", true, false, 99, OB(O("Makarating sa terminal", O_DIST, 3000)),
                    S(7, 1, 2, 0, 3, C_RUDY, null,
                        ME, "Magandang araw. Tara, pasada na.",
                        "Mang Rudy", "Magandang araw din, pare! Ingat sa daan.")),
                P("Tulungan ang mga pasahero. May tindero, estudyante, at senior citizen.", false, false, 99,
                    OB(O("Sumakay ang tindero/tindera (may dala)", O_STYLE, 1, ST_VENDOR), O("Sumakay ang estudyante", O_STYLE, 1, ST_STUDENT),
                       O("Sumakay ang senior citizen", O_DISC, 1, 2), O("Mangolekta ng 4 na bayad (C)", O_PAID, 4), O("Abutin ang kita: P380", O_MONEY, 380))))
            .win(
                S(6, 2, 2, 0, 2, C_BEA, C_MIGO,
                    "", "Pag-uwi, tinutulungan na siya ng mga anak sa paghahanda ng hapunan.",
                    ME, "Marami akong nakasakay ngayon. Nakakatuwang makatulong kahit sa simpleng paraan.",
                    BEA, "Proud po kami sa inyo, Pa.",
                    "", "Sama-sama silang naghapunan. Maingay, magulo, at masaya.")),

        // ---------------------------------------------------------------- 8
        new Chapter("Pangarap ng mga Anak", "Paaralan, Opisina at Palengke", "Ang pangarap ng mga anak at ang ipon para sa enrollment.")
            .lv(18, C_CLEAR, 1, 0).goal(440, 165).art(6, 2).bonus()
            .pre(
                S(6, 2, 1, 0, 2, C_BEA, C_MIGO,
                    "", "Hapunan. Mainit ang ilaw at mainit ang usapan.",
                    BEA, "Pa, kapag nakabalik na po ako sa school, gusto ko pong maging teacher.",
                    MIGO, "Gusto ko rin po magkaroon ng magandang trabaho.",
                    ME, "Ang importante, huwag kayong susuko sa pangarap ninyo. Gagawin ko ang kaya ko para makapag-aral kayo."),
                S(6, 2, 1, 8, 2, null, null,
                    "", "Nangilid ang luha ni Mang Driver pero nanatili siyang kalmado. May dahilan na ulit siyang bumangon bukas."),
                S(17, 1, 3, 0, 1, null, null, "", "Kinabukasan. Panibagong pasada para sa enrollment."))
            .phases(
                P("Mag-ipon para sa enrollment. Dumaan sa school, opisina at palengke.", false, false, 99,
                    OB(O("Sumakay ng 6 na pasahero", O_BOARD, 6), O("Sumakay ng 2 estudyante", O_STYLE, 2, ST_STUDENT),
                       O("Mangolekta ng 6 na bayad (C)", O_PAID, 6), O("Pondo para sa enrollment: P440", O_MONEY, 440))))
            .win(
                S(6, 2, 1, 4, 2, C_BEA, C_MIGO,
                    "", "Inilabas ni Mang Driver ang naipon niya at ipinakita sa mga anak.",
                    ME, "Unti-unti na tayong nakakapag-ipon para sa enrollment.",
                    BEA, "Pa, makakapag-aral na po ulit kami?",
                    ME, "Oo. Basta tuloy-tuloy lang. Sama-sama nating gagawin ang paraan."),
                S(6, 2, 3, 9, 2, null, null, "", "Nakapatong sa mesa ang mga gamit sa eskwela. Handa na para sa muling pagbabalik.")),

        // ---------------------------------------------------------------- 9
        new Chapter("Rally Against Jeepney Phaseout", "Terminal at Rally Route", "Mapayapang rally ng mga tsuper. Walang pasahero.")
            .lv(14, C_CLEAR, 2, 0).goal(0, 150).art(12, 4).free()
            .pre(
                S(7, 4, 1, 7, 9, null, null,
                    "", "Maagang umaga sa terminal. Nakabukas ang radyo. Usap-usapan ng mga tsuper ang jeepney phaseout."),
                S(7, 4, 5, 0, 3, C_RUDY, C_DADO,
                    "Mang Rudy", "Pare, may rally mamaya. Marami raw tayong sasama.",
                    "Mang Dado", "Ang hirap isipin kung paano tayo magtatrabaho kapag hindi natin kayang sumunod sa mga gastos.",
                    ME, "Trabaho natin ito. Ito ang bumubuhay sa pamilya natin.",
                    "Mang Rudy", "Kaya makikiisa tayo. Para maipahayag natin ang concerns natin.",
                    "", "Nagpasya si Mang Driver na sumama sa mapayapang rally."))
            .phases(
                P("Walang pasahero ngayon. Umalis sa terminal at sundan ang ruta.", true, false, 99, OB(O("Umalis sa terminal", O_DIST, 3500)),
                    S(12, 4, 3, 0, 8, C_RUDY, null, "", "Dumarami ang mga jeep sa kalsada. May mga banner, may mga pamilya, may mga estudyante.")),
                P("Sumabay sa convoy ng mga jeep. Iwasan ang banggaan!", true, false, 99, OB(O("Sundan ang convoy sa rally route", O_DIST, 9000)),
                    S(12, 4, 2, 0, 8, C_RUDY, C_DADO, "Mang Rudy", "Hayan na ang gathering area!")),
                P("Malapit na ang gathering location.", true, false, 99, OB(O("Makarating sa gathering location", O_DIST, 3500)),
                    S(12, 4, 5, 0, 8, C_RUDY, C_DADO,
                        "", "Mapayapang nagtipon ang mga tsuper. Walang gulo, tahimik na paghingi ng linaw para sa kanilang hanapbuhay.")))
            .win(
                S(6, 2, 1, 0, 1, C_BEA, C_MIGO,
                    ME, "Maraming bagay ang hindi natin sigurado sa mga susunod na araw.",
                    BEA, "Pa, basta magkasama po tayo, kakayanin natin.",
                    ME, "Oo. Kailangan lang nating patuloy na gumawa ng paraan.",
                    "", "Magkakatabing umupo ang pamilya. Hindi pa tapos ang problema, pero hindi na sila nag-iisa.")),

        // ---------------------------------------------------------------- 10
        new Chapter("Back to Normal, Taas Presyo ng Gas", "Gasolinahan at Buong Ruta", "Mahal ang gas. Ang huling pasada at ang bagong simula.")
            .lv(26, C_CLEAR, 0, 0).goal(560, 190).art(13, 1).fuel(0.25)
            .pre(
                S(13, 1, 1, 6, 11, null, null,
                    "", "Maagang umaga sa gasolinahan. Tumaas na naman ang presyo ng gasolina.",
                    ME, "Ang taas na naman ng presyo."),
                S(13, 1, 3, 0, 11, null, null,
                    "", "Kinuwenta ni Mang Driver ang gastos. Malaki ang kakainin nito sa kikitain, pero kailangan pa ring bumiyahe."))
            .phases(
                P("Mababa na ang gas! Hanapin ang gasolinahan sa kanan at pindutin ang SPACE.", true, false, 99, OB(O("Magpagas sa gasolinahan", O_FUEL, 1)),
                    S(7, 1, 2, 0, 3, C_RUDY, C_DADO,
                        "Mang Rudy", "Ang hirap na talaga. Halos gasolina pa lang, malaking gastos na.",
                        "Mang Dado", "Kailangan na nating mag-ingat sa gastos at ruta.",
                        ME, "Kailangan nating dumiskarte. Basta tuloy lang.")),
                P("Huling pasada! Bantayan ang gas at ang kita.", false, false, 99,
                    OB(O("Sumakay ng 6 na pasahero", O_BOARD, 6), O("Mangolekta ng 6 na bayad (C)", O_PAID, 6), O("Pangwakas na kita at ipon: P560", O_MONEY, 560))),
                P("Tapos na ang pasada. Umuwi na.", true, false, 99, OB(O("Umuwi sa bahay", O_DIST, 2500))))
            .win(
                S(15, 2, 2, 0, 12, null, null,
                    "", "Gabi na nang makauwi si Mang Driver. Nakaparada ang jeep sa tapat ng bahay. Mas malinis ang paligid, mas maliwanag ang mga bintana."),
                S(6, 2, 1, 0, 2, C_BEA, C_MIGO,
                    BEA, "Pa, may kailangan po kaming ihanda para bukas.",
                    ME, "Sige, ihanda natin.",
                    "", "Nakahanda na ang mga uniporme, bag, at notebook. Sabay-sabay silang naghanda ng hapunan habang pinag-uusapan ang mga pangarap: ang pagiging teacher, ang magandang trabaho, ang bukas."),
                S(6, 2, 1, 1, 1, null, null,
                    "", "Pagkatapos kumain, tumingin si Mang Driver sa litrato ng yumaong asawa.",
                    ME, "Salamat. Hindi naging madali, pero kinakaya namin."),
                S(6, 2, 3, 0, 2, C_BEA, C_MIGO, "", "Lumingon siya sa mga anak. Nagtatawanan sila sa hapag."),
                S(15, 3, 3, 0, 12, null, null,
                    "", "Naghihintay ang jeep sa labas ng bahay. Tahimik ang kapitbahayan sa gabi. Sa loob, tuloy ang tawanan.")),
    };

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

    // ---------------------------------------------------------------- cinematic player
    Runnable stChainEnd;
    int stProp, stMood, stCam, stSnd;
    double stAmbT;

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

    // ---------------------------------------------------------------- campaign run state (objectives)
    int cPhase, runBoarded, runPaid, refuels;
    double cPhaseScroll, cTestT, rallyT;
    boolean cStall, cAdv;
    final boolean[] cLatch = new boolean[10];
    final int[] runStyle = new int[10], runDisc = new int[5];
    final boolean[] runSaid = new boolean[12];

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
    int prevView = -1;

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

    static final String[] SAY_BOARD = {"", "", "", "Kuya, sa school po!", "Sa may office po, kuya.", "Driver, sa palengke po!", "Kuya, saan po ang hintuan sa plaza?", "Driver, dahan-dahan lang po. Marami akong dala."};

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

    Rectangle chapRect(int i) { double[] p = MAP_PTS[CH_IDX[i]]; return new Rectangle(MAP_X + (int) p[0] - 27, MAP_Y + (int) p[1] - 27, 54, 54); }
    Rectangle chapContinueBtn() { return new Rectangle(W / 2 - 190, 654, 380, 48); }

    final BufferedImage[] chapThumb = new BufferedImage[NCHAP];

    BufferedImage chapThumb(int i) {
        if (chapThumb[i] == null) {
            BufferedImage im = new BufferedImage(120, 66, BufferedImage.TYPE_INT_RGB);
            Graphics2D g = im.createGraphics();
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g.scale(120.0 / W, 66.0 / 520.0);
            g.setClip(0, 0, W, 520);
            cineBackdrop(g, CHAPS[i].thumb, CHAPS[i].mood, 0);
            g.dispose();
            chapThumb[i] = im;
        }
        return chapThumb[i];
    }

    // ================================================================ chapter map: a winding road with one stop per chapter
    static final int MAP_X = 30, MAP_Y = 236, MAP_W = 940, MAP_H = 322;
    /** road control points in map coordinates (the road runs through every one of them) */
    static final double[][] MAP_PTS = {
        {30, 300}, {70, 262}, {240, 218}, {410, 268}, {580, 222}, {750, 262}, {884, 236}, {908, 166}, {860, 112},
        {770, 96}, {600, 130}, {430, 84}, {260, 124}, {110, 84}, {30, 58}};
    static final int[] CH_IDX = {1, 2, 3, 4, 5, 9, 10, 11, 12, 13};      // which control point is chapter 1..10
    BufferedImage cmArt;
    double[][] cmPoly;
    double[] cmLen;
    int[] cmNode;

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

    static void mapBush(Graphics2D g, double x, double y, double s, Color c) {
        g.setColor(new Color(0, 40, 0, 50)); g.fill(new Ellipse2D.Double(x - 24 * s, y - 4 * s, 48 * s, 11 * s));
        double[][] b = {{-12, -9, 11}, {12, -10, 12}, {0, -18, 14}};
        Color dk = new Color(Math.max(0, c.getRed() - 44), Math.max(0, c.getGreen() - 48), Math.max(0, c.getBlue() - 44));
        for (double[] k : b) { g.setColor(dk); g.fill(new Ellipse2D.Double(x + (k[0] - k[2]) * s, y + (k[1] - k[2] + 2.5) * s, 2 * k[2] * s, 2 * k[2] * s)); }
        for (double[] k : b) { g.setColor(c); g.fill(new Ellipse2D.Double(x + (k[0] - k[2]) * s, y + (k[1] - k[2]) * s, 2 * k[2] * s, 2 * k[2] * s)); }
        g.setColor(new Color(255, 255, 255, 70)); g.fill(new Ellipse2D.Double(x - 9 * s, y - 29 * s, 13 * s, 6 * s));
    }

    static void mapPalm(Graphics2D g, double x, double y, double s) {
        g.setColor(new Color(0, 40, 0, 50)); g.fill(new Ellipse2D.Double(x - 16 * s, y - 3 * s, 34 * s, 8 * s));
        java.awt.geom.Path2D.Double t = new java.awt.geom.Path2D.Double();
        t.moveTo(x, y); t.quadTo(x + 9 * s, y - 26 * s, x + 3 * s, y - 54 * s);
        g.setStroke(new BasicStroke((float) (6 * s), BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g.setColor(new Color(150, 98, 54)); g.draw(t);
        AffineTransform o = g.getTransform();
        for (int k = 0; k < 7; k++) {
            g.setTransform(o); g.translate(x + 3 * s, y - 54 * s); g.rotate(Math.toRadians(-172 + k * 55));
            g.setColor(k % 2 == 0 ? new Color(50, 156, 58) : new Color(80, 188, 66));
            g.fill(new Ellipse2D.Double(0, -4.2 * s, 31 * s, 8.4 * s));
        }
        g.setTransform(o);
        g.setColor(new Color(110, 70, 40)); g.fill(new Ellipse2D.Double(x + 1 * s, y - 52 * s, 6 * s, 6 * s)); g.fill(new Ellipse2D.Double(x + 6 * s, y - 50 * s, 5 * s, 5 * s));
    }

    static void mapHouse(Graphics2D g, double x, double y, double s, Color wall, Color roof) {
        g.setColor(new Color(0, 40, 0, 55)); g.fill(new Ellipse2D.Double(x - 26 * s, y - 4 * s, 56 * s, 11 * s));
        g.setStroke(new BasicStroke(2f)); 
        g.setColor(wall); g.fill(new Rectangle2D.Double(x - 20 * s, y - 28 * s, 40 * s, 28 * s));
        g.setColor(new Color(60, 40, 60)); g.draw(new Rectangle2D.Double(x - 20 * s, y - 28 * s, 40 * s, 28 * s));
        Path2D.Double r = new Path2D.Double(); r.moveTo(x - 26 * s, y - 28 * s); r.lineTo(x + 26 * s, y - 28 * s); r.lineTo(x + 17 * s, y - 45 * s); r.lineTo(x - 17 * s, y - 45 * s); r.closePath();
        g.setColor(roof); g.fill(r); g.setColor(new Color(60, 40, 60)); g.draw(r);
        g.setColor(new Color(120, 76, 50)); g.fill(new Rectangle2D.Double(x - 4 * s, y - 17 * s, 9 * s, 17 * s));
        g.setColor(new Color(160, 214, 244)); g.fill(new Rectangle2D.Double(x - 16 * s, y - 23 * s, 9 * s, 9 * s)); g.fill(new Rectangle2D.Double(x + 8 * s, y - 23 * s, 9 * s, 9 * s));
    }

    static void mapRock(Graphics2D g, double x, double y, double s) {
        g.setColor(new Color(0, 40, 0, 50)); g.fill(new Ellipse2D.Double(x - 20 * s, y - 3 * s, 42 * s, 9 * s));
        g.setColor(new Color(196, 108, 40)); g.fill(new Ellipse2D.Double(x - 18 * s, y - 20 * s, 36 * s, 24 * s));
        g.setColor(new Color(240, 150, 60)); g.fill(new Ellipse2D.Double(x - 16 * s, y - 24 * s, 30 * s, 20 * s));
        g.setColor(new Color(255, 214, 140, 120)); g.fill(new Ellipse2D.Double(x - 11 * s, y - 21 * s, 12 * s, 6 * s));
    }

    static void mapFlowers(Graphics2D g, double x, double y, double s) {
        Color[] cs = {new Color(255, 245, 200), new Color(255, 214, 70), new Color(255, 160, 190)};
        for (int k = 0; k < 5; k++) { g.setColor(cs[k % 3]); g.fill(new Ellipse2D.Double(x + Math.cos(k * 2.1) * 9 * s - 2.5, y + Math.sin(k * 2.1) * 4 * s - 2.5, 5, 5)); }
    }

    void mapJeep(Graphics2D g, double x, double y, double ang) {
        AffineTransform o = g.getTransform();
        boolean flip = Math.cos(ang) < 0;
        g.translate(x, y + Math.sin(uiClock * 6) * 1.2);
        g.rotate(flip ? ang - Math.PI : ang);
        if (flip) g.scale(-1, 1);
        g.setColor(new Color(0, 0, 0, 70)); g.fill(new Ellipse2D.Double(-24, 6, 48, 9));
        g.setColor(UI_NAVY); g.fill(new RoundRectangle2D.Double(-22, -15, 44, 22, 9, 9));
        g.setColor(new Color(255, 200, 44)); g.fill(new RoundRectangle2D.Double(-20.5, -13.5, 41, 19, 8, 8));
        g.setColor(new Color(214, 62, 48)); g.fill(new Rectangle2D.Double(-20, -1.5, 40, 4));
        g.setColor(new Color(252, 246, 222)); g.fill(new RoundRectangle2D.Double(-15, -20, 29, 9, 5, 5));
        g.setColor(UI_NAVY); g.setStroke(new BasicStroke(1.6f)); g.draw(new RoundRectangle2D.Double(-15, -20, 29, 9, 5, 5));
        g.setColor(new Color(150, 212, 244));
        for (int k = 0; k < 3; k++) g.fill(new Rectangle2D.Double(-15 + k * 9.5, -11.5, 8, 6.5));
        g.setColor(new Color(255, 244, 170)); g.fill(new Ellipse2D.Double(18, -3, 4.5, 4.5));
        for (int w = -1; w <= 1; w += 2) {
            g.setColor(UI_NAVY); g.fill(new Ellipse2D.Double(w * 12.5 - 5.5, 2, 11, 11));
            g.setColor(new Color(170, 176, 200)); g.fill(new Ellipse2D.Double(w * 12.5 - 2.2, 5.3, 4.4, 4.4));
        }
        g.setTransform(o);
    }

    void chapNode(Graphics2D g, int i) {
        double[] p = MAP_PTS[CH_IDX[i]];
        boolean open = chapUnlocked(i), dn = chapDone[i], cur = open && !dn, sel = i == chapSel;
        double bob = sel ? -Math.abs(Math.sin(uiClock * 5.5)) * 5 : 0;
        double pulse = cur ? 1 + 0.07 * Math.sin(uiClock * 4.2) : 1;
        double r = (cur ? 25 : 20) * pulse, x = p[0], y = p[1] + bob;
        g.setColor(new Color(0, 0, 0, 80)); g.fill(new Ellipse2D.Double(x - r, p[1] + r * 0.45, 2 * r, r * 0.8));
        if (cur) for (int k = 3; k >= 1; k--) { double rr = r + k * 6; g.setColor(new Color(255, 90, 160, 34)); g.fill(new Ellipse2D.Double(x - rr, y - rr, 2 * rr, 2 * rr)); }
        if (sel) { g.setColor(new Color(255, 250, 225, 235)); g.fill(new Ellipse2D.Double(x - r - 8, y - r - 8, 2 * r + 16, 2 * r + 16)); g.setColor(UI_YEL); g.setStroke(new BasicStroke(3f)); g.draw(new Ellipse2D.Double(x - r - 8, y - r - 8, 2 * r + 16, 2 * r + 16)); }
        g.setColor(UI_NAVY); g.fill(new Ellipse2D.Double(x - r - 3, y - r - 3, 2 * r + 6, 2 * r + 6));
        g.setColor(dn ? new Color(255, 238, 168) : cur ? Color.WHITE : new Color(214, 206, 240));
        g.fill(new Ellipse2D.Double(x - r, y - r, 2 * r, 2 * r));
        Color fill = dn ? new Color(255, 196, 50) : cur ? new Color(236, 64, 140) : new Color(118, 98, 170);
        g.setColor(fill); g.fill(new Ellipse2D.Double(x - r + 4, y - r + 4, 2 * r - 8, 2 * r - 8));
        g.setColor(new Color(255, 255, 255, 80)); g.fill(new Ellipse2D.Double(x - r * 0.55, y - r * 0.78, r * 0.9, r * 0.5));
        int fs = cur ? 21 : 17;
        ctext(g, String.valueOf(i + 1), (int) Math.round(x), (int) Math.round(y + fs * 0.36), font(Font.BOLD, fs), dn ? new Color(84, 40, 18) : Color.WHITE);
        if (dn) {                                                                    // green tick badge
            double bx = x + r * 0.78, by = y - r * 0.78;
            g.setColor(UI_NAVY); g.fill(new Ellipse2D.Double(bx - 9, by - 9, 18, 18));
            g.setColor(new Color(90, 214, 120)); g.fill(new Ellipse2D.Double(bx - 7, by - 7, 14, 14));
            g.setColor(new Color(20, 70, 36)); g.setStroke(new BasicStroke(2.2f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            g.draw(new Line2D.Double(bx - 3.5, by, bx - 1, by + 2.8)); g.draw(new Line2D.Double(bx - 1, by + 2.8, bx + 3.6, by - 2.8));
        } else if (!open) {                                                          // padlock badge
            double bx = x + r * 0.78, by = y - r * 0.78;
            g.setColor(UI_NAVY); g.fill(new Ellipse2D.Double(bx - 9, by - 9, 18, 18));
            g.setColor(new Color(236, 196, 90)); g.fill(new RoundRectangle2D.Double(bx - 4.5, by - 1, 9, 7, 2, 2));
            g.setStroke(new BasicStroke(1.8f)); g.draw(new Arc2D.Double(bx - 3, by - 6, 6, 8, 0, 180, Arc2D.OPEN));
        }
        g.setStroke(new BasicStroke(1));
    }

    void drawChapSel(Graphics2D g) {
        Color gold = new Color(255, 225, 100);
        sunset.drawBackdrop(g);
        drawLogo(g, 40, 100, 48);
        walletPill(g);
        modePill(g, "ANG KWENTO NI MANG DRIVER", 150);
        int done = chapsDone();
        chip(g, W / 2 - 130, 202, 260, 26, "Natapos: " + done + " / " + NCHAP + " kabanata", done == NCHAP ? new Color(130, 240, 160) : new Color(255, 215, 70), 14);
        if (cmArt == null) buildChapMap();

        // ---- the board
        g.setColor(UI_NAVY_D); g.fillRoundRect(MAP_X + 2, MAP_Y + 7, MAP_W, MAP_H, 34, 34);
        g.drawImage(cmArt, MAP_X, MAP_Y, null);
        g.setColor(UI_NAVY); g.setStroke(new BasicStroke(5f)); g.drawRoundRect(MAP_X, MAP_Y, MAP_W, MAP_H, 34, 34);
        g.setColor(UI_YEL); g.setStroke(new BasicStroke(2f)); g.drawRoundRect(MAP_X + 4, MAP_Y + 4, MAP_W - 8, MAP_H - 8, 30, 30);
        g.setStroke(new BasicStroke(1));
        Graphics2D gm = (Graphics2D) g.create();
        gm.translate(MAP_X, MAP_Y);
        gm.clip(new RoundRectangle2D.Double(0, 0, MAP_W, MAP_H, 34, 34));
        int cur = done == NCHAP ? NCHAP - 1 : chapFurthest();
        if (done > 0) {                                                              // glowing trail along the part already driven
            Path2D.Double tp = new Path2D.Double();
            tp.moveTo(cmPoly[0][0], cmPoly[0][1]);
            for (int j = 1; j <= cmNode[cur]; j++) tp.lineTo(cmPoly[j][0], cmPoly[j][1]);
            gm.setStroke(new BasicStroke(4.6f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND, 10f, new float[]{0.1f, 11f}, (float) (11 - (uiClock * 14) % 11)));
            gm.setColor(new Color(255, 120, 190)); gm.draw(tp);
        }
        // chequered flag at the end of the road
        double[] fe = MAP_PTS[CH_IDX[NCHAP - 1]];
        gm.setColor(UI_NAVY); gm.setStroke(new BasicStroke(3f)); gm.draw(new Line2D.Double(fe[0] - 34, fe[1] + 4, fe[0] - 34, fe[1] - 42));
        for (int a = 0; a < 3; a++) for (int b2 = 0; b2 < 2; b2++) { gm.setColor((a + b2) % 2 == 0 ? Color.WHITE : UI_NAVY); gm.fill(new Rectangle2D.Double(fe[0] - 32 + a * 8, fe[1] - 42 + b2 * 8, 8, 8)); }
        gm.setColor(UI_NAVY); gm.setStroke(new BasicStroke(1.5f)); gm.draw(new Rectangle2D.Double(fe[0] - 32, fe[1] - 42, 24, 16));
        for (int i = NCHAP - 1; i >= 0; i--) if (i != chapSel) chapNode(gm, i);
        chapNode(gm, chapSel);
        // the jeepney waits on the road just before the chapter you are on
        double want = cmLen[cmNode[cur]] - 52;
        if (want < 14) want = cmLen[cmNode[cur]] + 52;
        int ji = 1;
        while (ji < cmLen.length - 2 && cmLen[ji] < want) ji++;
        double ang = Math.atan2(cmPoly[ji + 1][1] - cmPoly[ji - 1][1], cmPoly[ji + 1][0] - cmPoly[ji - 1][0]);
        if (want > cmLen[cmNode[cur]]) ang += Math.PI;                               // heading back toward the first stop
        mapJeep(gm, cmPoly[ji][0], cmPoly[ji][1] - 2, ang);
        gm.dispose();

        // ---- the chapter you are pointing at
        int i = chapSel;
        Chapter c = CHAPS[i];
        boolean open = chapUnlocked(i);
        int px = MAP_X, py = 566, pw = MAP_W, ph = 66;
        gpanel(g, px, py, pw, ph, 20, new Color(60, 24, 110, 225), new Color(40, 10, 90, 225), new Color(255, 190, 80, 140));
        Shape oc = g.getClip();
        g.clip(new RoundRectangle2D.Double(px + 8, py + 6, 108, 54, 12, 12));
        g.drawImage(chapThumb(i), px + 8, py + 6, 108, 54, null);
        if (!open) { g.setColor(new Color(20, 10, 50, 170)); g.fillRect(px + 8, py + 6, 108, 54); }
        g.setClip(oc);
        g.setColor(chapDone[i] ? new Color(255, 205, 70) : open ? new Color(236, 64, 140) : new Color(100, 88, 140));
        g.fillOval(px + 2, py + 2, 26, 26);
        ctext(g, String.valueOf(i + 1), px + 15, py + 21, font(Font.BOLD, 14), chapDone[i] ? new Color(70, 30, 20) : Color.WHITE);
        Color tc = open ? gold : new Color(190, 180, 220);
        text(g, c.title, px + 128, py + 24, font(Font.BOLD, fitSize(c.title, 18, 540)), tc);
        List<String> bl = wrap(c.blurb, pfmFor(g, 12), 560);
        for (int k = 0; k < bl.size() && k < 2; k++) text(g, bl.get(k), px + 128, py + 42 + k * 15, font(Font.PLAIN, 12), open ? new Color(255, 240, 210) : new Color(165, 156, 195));
        String st = !open ? "LOCKED" : chapDone[i] ? "DONE  P" + chapBest[i] : i == chapFurthest() ? "CONTINUE" : "NEW";
        chip(g, px + pw - 128, py + 12, 112, 22, st, !open ? new Color(170, 160, 200) : chapDone[i] ? new Color(130, 240, 160) : new Color(255, 215, 70), 12);
        if (open) ctext(g, "ENTER  /  click  =  play", px + pw - 72, py + 54, font(Font.PLAIN, 11), new Color(210, 215, 240));

        Rectangle cb = chapContinueBtn();
        int cf = chapFurthest();
        boolean allDone = done == NCHAP;
        gbutton(g, cb, allDone ? "ULITIN ANG KWENTO  >  KABANATA 1" : done == 0 ? "SIMULAN ANG KWENTO  >" : "CONTINUE STORY  >  KABANATA " + (cf + 1), true, UI_RED, 17);
        hintBar(g, new String[][]{{"ENTER", "play"}, {"C", "continue"}, {"ESC", "back"}}, 850, 678);
        smallButton(g, backBtn(), "< BACK (ESC)");
    }

    static int fitSize(String s, int size, int maxW) { while (size > 11 && pxWidth(s, size) > maxW) size--; return size; }

    PxFM pfmFor(Graphics2D g, int size) { g.setFont(font(Font.PLAIN, size)); return pfm(g); }

    void stCast(Graphics2D g, Cast c, double x, double fy, double sc, double face) {
        stPerson(g, x, fy, sc, c.kind, c.skin, c.shirt, c.pants, c.hair, stTalker(c.name), false, face, 0);
    }

    // ================================================================ STORY INTRO: "Isang Araw ng Tsuper"
    // Title -> STORY (wake up, greet daughter, greet wife, drive off) -> HUB (the real game)
    static final int KID_X = 640, WIFE_X = 850, ST_FEET = 470;
    int stScene, stSel, stTalkTo;
    double stT, stChars, stHeart, stWalk, stX = 130, stFace = 1, stDriveT, stTarget = -1, stAlarmT, stWakeT;
    String stWho = "", stLine = "", stPrompt = "";
    String[] stOpts = new String[0];
    boolean stAlarmOff, stKidDone, stWifeDone, stReady, stDriving;
    final List<String[]> stQ = new ArrayList<>();
    Runnable stAfter, stDone;   // stAfter: end of one dialogue; stDone: end of the whole cutscene
    int stBg;
    Cast stG1, stG2;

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

    Rectangle stSkipBtn() { return new Rectangle(W - 134, 16, 118, 34); }
    Rectangle stOptRect(int i) { return new Rectangle(150, 548 + i * 54, 700, 46); }
    Rectangle stAlarmRect() { return new Rectangle(730, 300, 90, 90); }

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

    // ---------------------------------------------------------------- story drawing (VECTOR STYLE)
    // Clean flat shapes, no outlines, soft gradient shading, gentle drop shadows, simple geometric forms.
    static final Color INK = new Color(40, 44, 66);
    static final Color CREAM = new Color(250, 247, 238);

    static Color stMix(Color a, Color b, double t) {
        t = clamp(t, 0, 1);
        return new Color((int) lerp(a.getRed(), b.getRed(), t), (int) lerp(a.getGreen(), b.getGreen(), t), (int) lerp(a.getBlue(), b.getBlue(), t));
    }

    /** vector fill: flat colour + very soft top-light gradient, never an outline */
    void skw(Graphics2D g, Shape s, Color fill, float w) {
        if (fill.getAlpha() == 0) return;
        vf(g, s, fill);
    }

    void sk(Graphics2D g, Shape s, Color fill) { skw(g, s, fill, 0); }
    void skr(Graphics2D g, double x, double y, double w, double h, double a, Color c) { sk(g, new RoundRectangle2D.Double(x, y, w, h, a, a), c); }
    void sko(Graphics2D g, double x, double y, double w, double h, Color c) { sk(g, new Ellipse2D.Double(x, y, w, h), c); }
    void skp(Graphics2D g, int[] xs, int[] ys, Color c) { sk(g, new Polygon(xs, ys, xs.length), c); }

    /** soft-shadowed vector panel (dialogue boxes, labels) */
    void vPanel(Graphics2D g, double x, double y, double w, double h, double arc, Color c) {
        for (int i = 3; i >= 1; i--) {
            g.setColor(new Color(20, 24, 50, 14));
            g.fill(new RoundRectangle2D.Double(x - i + 2, y - i + 7, w + 2 * i, h + 2 * i, arc + i * 2, arc + i * 2));
        }
        sk(g, new RoundRectangle2D.Double(x, y, w, h, arc, arc), c);
    }

    /** round-capped limb / stem, single flat colour */
    void skl(Graphics2D g, double x1, double y1, double x2, double y2, float w, Color c) {
        g.setColor(c);
        g.setStroke(new BasicStroke(w, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g.draw(new Line2D.Double(x1, y1, x2, y2));
        g.setStroke(new BasicStroke(1));
    }

    /** vector caption: crisp text with a soft drop shadow (no outline) */
    void stText(Graphics2D g, String s, int cx, int y, int size, Color c) {
        Font f = font(Font.BOLD, size);
        ctext(g, s, cx + 2, y + 3, f, new Color(20, 24, 50, 120));
        ctext(g, s, cx, y, f, c);
    }

    void stHeartShape(Graphics2D g, double x, double y, double s, Color c) {
        Area a = new Area(new Ellipse2D.Double(x - s, y - s, s * 1.15, s * 1.15));
        a.add(new Area(new Ellipse2D.Double(x - s * 0.15, y - s, s * 1.15, s * 1.15)));
        a.add(new Area(new Polygon(new int[]{(int) (x - s * 0.95), (int) (x + s * 0.95), (int) x},
                new int[]{(int) (y - s * 0.3), (int) (y - s * 0.3), (int) (y + s * 1.1)}, 3)));
        sk(g, a, c);
    }

    void drawStory(Graphics2D g) {
        switch (stScene) {
            case 0: drawStoryCard(g); break;
            case 1: drawStoryBedroom(g); break;
            case 2: drawStoryHome(g); break;
            case 10: drawCine(g); break;
            case 20: drawCampEnd(g); return;
            default: drawStoryStreet(g); break;
        }
        drawStoryUI(g);
    }

    void drawStoryCard(Graphics2D g) {
        g.setPaint(new GradientPaint(0, 0, new Color(255, 196, 92), 0, H, new Color(244, 120, 84)));
        g.fillRect(0, 0, W, H);
        // big soft geometric circles
        g.setColor(new Color(255, 255, 255, 38));
        g.fill(new Ellipse2D.Double(-180, 380, 560, 560));
        g.setColor(new Color(255, 255, 255, 28));
        g.fill(new Ellipse2D.Double(640, -200, 560, 560));
        g.setColor(new Color(120, 40, 70, 40));
        g.fill(new Ellipse2D.Double(520, 420, 700, 700));
        double pop = 0.85 + 0.15 * ease(stT / 0.6);
        AffineTransform at = g.getTransform();
        g.translate(W / 2.0, 235);
        g.scale(pop, pop);
        // clock: soft shadow, rim, face, ticks, hands
        g.setColor(new Color(60, 20, 50, 60));
        g.fill(new Ellipse2D.Double(-96, -86, 200, 200));
        sko(g, -100, -100, 200, 200, new Color(60, 70, 120));
        sko(g, -86, -86, 172, 172, new Color(252, 250, 244));
        g.setColor(new Color(60, 70, 120));
        for (int i = 0; i < 12; i++) {
            double a = i * Math.PI / 6;
            g.setStroke(new BasicStroke(i % 3 == 0 ? 6 : 3, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            g.draw(new Line2D.Double(Math.sin(a) * 66, -Math.cos(a) * 66, Math.sin(a) * 76, -Math.cos(a) * 76));
        }
        g.setStroke(new BasicStroke(8, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g.draw(new Line2D.Double(0, 0, 0, -58));            // minute hand at 12
        g.draw(new Line2D.Double(0, 0, 38 * Math.sin(Math.PI * 5 / 6), -38 * Math.cos(Math.PI * 5 / 6)));   // hour hand at 5
        g.setStroke(new BasicStroke(1));
        sko(g, -9, -9, 18, 18, new Color(244, 120, 84));
        g.setTransform(at);
        stText(g, "5:00 NG UMAGA", W / 2, 440, 66, Color.WHITE);
        stText(g, "Isang karaniwang araw ng isang tsuper", W / 2, 494, 26, CREAM);
        double a = clamp(Math.min(stT / 0.6, (3.4 - stT) / 0.5), 0, 1);
        g.setColor(new Color(30, 20, 40, (int) (255 * (1 - a))));
        g.fillRect(0, 0, W, H);
    }

    /** story people: same editorial vector figure as the passengers. kind: 0 = father (driver), 1 = mother, 2 = daughter. hair: 0 hair, 1 bald, 2 cap. */
    void stBody(Graphics2D g, int kind, Color skin, Color shirt, Color pants, int hair, boolean talk, boolean wave, double walk) {
        double sw = Math.sin(walk);
        figLod = false;
        if (kind == 0) {
            vecFigure(g, false, skin, new Color(36, 32, 40), hair, shirt, pants, 0, 0, new Color(54, 56, 76), 0, sw, talk, wave, false, false);
        } else if (kind == 1) {
            vecFigure(g, true, skin, new Color(84, 50, 44), 3, shirt, shirt, 0, 2, new Color(70, 48, 56), 0, sw, talk, wave, false, false);
        } else {
            vecFigure(g, true, skin, new Color(36, 32, 40), 5, Color.WHITE, pants, 0, 2, Color.WHITE, 0, sw, talk, wave, false, false);
        }
    }

    void stPerson(Graphics2D g, double x, double fy, double sc, int kind, Color skin, Color shirt, Color pants,
                  int hair, boolean talk, boolean wave, double face, double walk) {
        AffineTransform at = g.getTransform();
        g.translate(x, fy);
        g.setColor(new Color(20, 24, 50, 46));
        g.fillOval((int) (-50 * sc), (int) (-8 * sc), (int) (100 * sc), (int) (16 * sc));
        g.scale(sc * (face < 0 ? -1 : 1), sc);
        stBody(g, kind, skin, shirt, pants, hair, talk, wave, walk);
        g.setTransform(at);
    }

    boolean stTalker(String name) { return !stLine.isEmpty() && stChars < stLine.length() && stWho.equals(name); }

    void stDriver(Graphics2D g, double x, double fy, double sc, Color shirt, Color pants, boolean talk, double face, double walk) {
        stPerson(g, x, fy, sc, 0, DRV_SKIN[drvSel], shirt, pants, DRV_STYLE[drvSel], talk, false, face, walk);
    }

    void drawStoryBedroom(Graphics2D g) {
        double dawn = stAlarmOff ? ease(stWakeT / 2.2) : 0;
        g.setColor(stMix(new Color(92, 104, 186), new Color(255, 218, 150), dawn));
        g.fillRect(0, 0, W, 420);
        g.setColor(stMix(new Color(150, 110, 140), new Color(238, 172, 112), dawn));
        g.fillRect(0, 420, W, H - 420);
        g.setColor(stMix(new Color(112, 84, 120), new Color(214, 150, 96), dawn));
        g.fillRect(0, 417, W, 9);
        // window: flat sky, big sun / moon
        Color sky = stMix(new Color(34, 44, 110), new Color(255, 205, 125), dawn);
        g.setColor(sky);
        g.fillRoundRect(600, 80, 180, 170, 18, 18);
        Shape old = g.getClip();
        g.setClip(new RoundRectangle2D.Double(603, 83, 174, 164, 14, 14));
        if (dawn < 0.5) sko(g, 640, 112, 40, 40, new Color(250, 246, 215));
        sko(g, 665, lerp(270, 150, dawn), 76, 76, new Color(255, 236, 140));
        g.setClip(old);
        g.setColor(new Color(250, 244, 232));
        g.setStroke(new BasicStroke(8, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g.drawRoundRect(600, 80, 180, 170, 18, 18);
        g.drawLine(690, 80, 690, 250);
        g.setStroke(new BasicStroke(1));
        skr(g, 566, 66, 40, 200, 14, new Color(230, 80, 96));
        skr(g, 774, 66, 40, 200, 14, new Color(230, 80, 96));
        // family photo
        skr(g, 250, 112, 120, 88, 10, new Color(160, 100, 60));
        skr(g, 264, 126, 92, 60, 6, CREAM);
        skw(g, new Ellipse2D.Double(274, 140, 22, 22), new Color(110, 90, 100), 3);
        skw(g, new Ellipse2D.Double(308, 134, 24, 24), new Color(110, 90, 100), 3);
        skw(g, new Ellipse2D.Double(336, 152, 16, 16), new Color(110, 90, 100), 3);
        // bed
        skr(g, 26, 296, 28, 150, 12, new Color(160, 100, 60));
        skr(g, 26, 396, 512, 46, 12, new Color(160, 100, 60));
        skr(g, 52, 354, 470, 46, 22, Color.WHITE);
        sko(g, 64, 326, 104, 48, Color.WHITE);
        if (!stAlarmOff) {
            sko(g, 96, 312, 58, 58, DRV_SKIN[drvSel]);
            if (DRV_STYLE[drvSel] == 0) sk(g, new Arc2D.Double(93, 308, 64, 44, 0, 180, Arc2D.CHORD), new Color(44, 34, 38));
            else if (DRV_STYLE[drvSel] == 2) sk(g, new Arc2D.Double(91, 304, 68, 48, 0, 180, Arc2D.CHORD), new Color(40, 90, 200));
            g.setColor(INK);
            g.setStroke(new BasicStroke(4, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            g.drawLine(106, 344, 116, 344);
            g.drawLine(132, 344, 142, 344);
            g.setStroke(new BasicStroke(1));
            skr(g, 150, 336, 372, 74, 40, new Color(80, 140, 230));
            for (int i = 0; i < 3; i++) {
                double u = (stT * 0.7 + i * 0.33) % 1.0;
                if (u < 0.92) stText(g, "Z", 176 + i * 30 + (int) (u * 16), 296 - (int) (u * 70) - i * 14, 24 + i * 10, Color.WHITE);
            }
        } else {
            skr(g, 330, 366, 192, 44, 28, new Color(80, 140, 230));
        }
        // nightstand + alarm clock
        skr(g, 700, 392, 150, 90, 12, new Color(180, 118, 70));
        sko(g, 766, 430, 18, 18, new Color(255, 214, 80));
        double shake = stAlarmOff ? 0 : Math.sin(stT * 70) * 3;
        double ax = 775 + shake, ay = 350;
        if (!stAlarmOff) {
            float pl = (float) (0.5 + 0.5 * Math.sin(uiClock * 6));
            int ga = 60 + (int) (90 * pl);
            g.setPaint(new RadialGradientPaint(new Point2D.Double(ax, ay), 90f, new float[]{0f, 1f},
                    new Color[]{new Color(255, 236, 130, ga), new Color(255, 236, 130, 0)}));
            g.fill(new Ellipse2D.Double(ax - 90, ay - 90, 180, 180));
        }
        sko(g, ax - 44, ay - 46, 30, 26, new Color(230, 60, 70));
        sko(g, ax + 14, ay - 46, 30, 26, new Color(230, 60, 70));
        sko(g, ax - 42, ay - 36, 84, 80, new Color(230, 60, 70));
        sko(g, ax - 28, ay - 22, 56, 52, Color.WHITE);
        g.setColor(INK);
        g.setStroke(new BasicStroke(5, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g.drawLine((int) ax, (int) ay + 4, (int) ax, (int) ay - 14);
        g.drawLine((int) ax, (int) ay + 4, (int) ax + 12, (int) ay + 4);
        if (!stAlarmOff) {
            for (int i = 1; i <= 2; i++) {
                g.drawArc((int) ax - 62 - i * 10, (int) ay - 26 - i * 4, 30 + i * 8, 56 + i * 8, 120, 120);
                g.drawArc((int) ax + 30 + i * 2, (int) ay - 26 - i * 4, 30 + i * 8, 56 + i * 8, -60, 120);
            }
        }
        g.setStroke(new BasicStroke(1));
        if (!stAlarmOff) {
            float pl = (float) (0.5 + 0.5 * Math.sin(uiClock * 5));
            stText(g, "[SPACE] o i-click ang alarm", 775, 520 - (int) (pl * 6), 20, new Color(255, 236, 120));
        } else {
            stDriver(g, 600, ST_FEET, 1.15, new Color(120, 170, 235), new Color(70, 80, 130), stTalker(ME), -1, 0);
        }
    }

    void drawStoryHome(Graphics2D g) {
        g.setColor(new Color(255, 226, 160));
        g.fillRect(0, 0, W, 420);
        g.setColor(new Color(224, 172, 122));
        g.fillRect(0, 420, W, H - 420);
        g.setColor(new Color(204, 150, 104));
        g.fillRect(0, 417, W, 9);
        // window
        skr(g, 330, 90, 150, 160, 14, new Color(255, 214, 140));
        sko(g, 378, 160, 56, 56, new Color(255, 240, 160));
        g.setColor(new Color(250, 244, 232));
        g.setStroke(new BasicStroke(8, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g.drawLine(405, 90, 405, 250);
        g.drawLine(330, 170, 480, 170);
        g.drawRoundRect(330, 90, 150, 160, 14, 14);
        g.setStroke(new BasicStroke(1));
        // door + clock
        skr(g, 20, 140, 100, 284, 12, new Color(170, 104, 62));
        sko(g, 94, 286, 16, 16, new Color(255, 214, 80));
        sko(g, 560, 100, 84, 84, Color.WHITE);
        g.setColor(INK);
        g.setStroke(new BasicStroke(6, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g.drawLine(602, 142, 602, 116);
        g.drawLine(602, 142, 618, 152);
        g.setStroke(new BasicStroke(1));
        // counter + pot (behind mother)
        skr(g, 770, 350, 214, 124, 10, new Color(190, 196, 215));
        skr(g, 762, 336, 230, 22, 8, new Color(120, 126, 150));
        skr(g, 892, 296, 48, 42, 12, new Color(240, 140, 70));
        for (int i = 0; i < 3; i++) {
            double u = (uiClock * 0.6 + i * 0.33) % 1.0;
            g.setColor(new Color(255, 255, 255, (int) (220 * (1 - u))));
            g.fillOval(904 + i * 8, 284 - (int) (u * 60), 18, 18);
        }
        // people
        stPerson(g, KID_X, ST_FEET - 18, 0.88, 2, new Color(235, 185, 140), new Color(255, 255, 255), new Color(70, 100, 190),
                0, stTalker(KID), false, -1, 0);
        // table in front of daughter
        skr(g, 526, 398, 228, 22, 10, new Color(180, 118, 70));
        skr(g, 540, 414, 200, 60, 10, new Color(230, 70, 80));
        skw(g, new Ellipse2D.Double(598, 382, 60, 18), Color.WHITE, 4);
        skw(g, new Ellipse2D.Double(610, 370, 22, 18), new Color(235, 170, 90), 4);
        skw(g, new Ellipse2D.Double(632, 372, 22, 18), new Color(235, 170, 90), 4);
        skw(g, new RoundRectangle2D.Double(690, 366, 20, 26, 6, 6), new Color(150, 100, 70), 4);
        stPerson(g, WIFE_X, ST_FEET, 1.1, 1, new Color(235, 185, 140), new Color(245, 130, 170), new Color(0, 0, 0),
                0, stTalker(WIFE), false, -1, 0);
        stDriver(g, stX, ST_FEET + 4, 1.15, new Color(250, 250, 255), new Color(70, 80, 140), stTalker(ME), stFace, stWalk);
        if (stHeart > 0) {
            for (int i = 0; i < 4; i++) {
                double u = clamp(1 - stHeart / 2.2 + i * 0.12, 0, 1);
                if (u < 0.96) stHeartShape(g, KID_X - 40 + i * 28, 236 - u * 100, 14 * (1 - u * 0.4), new Color(250, 80, 110));
            }
        }
        boolean idle = stLine.isEmpty() && stOpts.length == 0;
        if (idle) {
            float pl = (float) (0.5 + 0.5 * Math.sin(uiClock * 5));
            if (!stKidDone && Math.abs(stX - KID_X) < 150)
                stText(g, "[SPACE] Bumati si " + KID, KID_X, 226 - (int) (pl * 6), 20, new Color(255, 236, 120));
            if (!stWifeDone && Math.abs(stX - WIFE_X) < 150)
                stText(g, "[SPACE] Bumati si " + WIFE, WIFE_X, 190 - (int) (pl * 6), 20, new Color(255, 236, 120));
        }
        vPanel(g, 20, 20, 292, 108, 22, CREAM);
        text(g, "MGA GAWAIN", 38, 52, font(Font.BOLD, 19), new Color(210, 90, 40));
        text(g, (stKidDone ? "[x] " : "[ ] ") + "Bumati kay " + KID + " (anak)", 38, 82, font(Font.BOLD, 17), INK);
        text(g, (stWifeDone ? "[x] " : "[ ] ") + "Bumati kay " + WIFE + " (asawa)", 38, 108, font(Font.BOLD, 17), INK);
        if (idle && !(stKidDone && stWifeDone))
            stText(g, "Maglakad: LEFT / RIGHT o A / D, o i-click ang sahig", W / 2, 706, 17, Color.WHITE);
    }

    /** flat vector jeepney, facing right */
    void stJeep(Graphics2D g, double cx, double gy, double t, boolean moving) {
        Color body = JEEP_COL[jeepSel], acc = JEEP_ACC[jeepSel];
        double bob = moving ? Math.sin(t * 18) * 2.5 : 0;
        AffineTransform at = g.getTransform();
        g.translate(cx, gy + bob);
        g.setColor(new Color(0, 0, 0, 60));
        g.fillOval(-210, -12, 420, 26);
        skr(g, 110, -118, 104, 78, 30, body);
        skr(g, -196, -160, 330, 112, 36, body);
        skr(g, -204, -92, 414, 40, 16, acc);
        skr(g, -176, -190, 306, 34, 18, acc);
        for (int i = 0; i < 4; i++) skr(g, -160 + i * 72, -150, 58, 56, 14, new Color(170, 224, 250));
        // driver in the front window
        sko(g, 62, -146, 46, 46, DRV_SKIN[drvSel]);
        if (DRV_STYLE[drvSel] == 0) sk(g, new Arc2D.Double(59, -150, 52, 36, 0, 180, Arc2D.CHORD), new Color(44, 34, 38));
        else if (DRV_STYLE[drvSel] == 2) sk(g, new Arc2D.Double(57, -154, 56, 40, 0, 180, Arc2D.CHORD), new Color(40, 90, 200));
        g.setColor(INK);
        g.fillOval(90, -128, 8, 11);
        skr(g, 20, -226, 118, 30, 10, Color.WHITE);
        ctext(g, "PARA PO!", 79, -204, font(Font.BOLD, 17), INK);
        sko(g, 196, -88, 22, 22, new Color(255, 232, 100));
        skr(g, 192, -56, 30, 14, 6, new Color(210, 210, 220));
        for (int i = 0; i < 2; i++) {
            double wx = i == 0 ? -140 : 80;
            sko(g, wx, -76, 84, 84, new Color(60, 56, 72));
            sko(g, wx + 24, -52, 36, 36, new Color(215, 215, 225));
        }
        g.setTransform(at);
    }

    void drawStoryStreet(Graphics2D g) {
        double dt = stDriving ? stDriveT : 0;
        double scrollX = dt * 170;
        g.setColor(new Color(255, 196, 126));
        g.fillRect(0, 0, W, 530);
        sko(g, 380, 240, 240, 240, new Color(255, 238, 140));
        Path2D hills = new Path2D.Double();
        hills.moveTo(-10, 540);
        hills.lineTo(-10, 430);
        hills.curveTo(150, 340, 260, 350, 400, 430);
        hills.curveTo(540, 500, 700, 340, 850, 400);
        hills.curveTo(920, 425, 960, 420, 1010, 405);
        hills.lineTo(1010, 540);
        hills.closePath();
        sk(g, hills, new Color(150, 110, 200));
        // houses + palms scroll left while driving
        double span = 190 * 7;
        for (int i = 0; i < 7; i++) {
            double hx = ((i * 190 - scrollX) % span + span) % span - 150;
            if (i % 3 == 1) {
                skl(g, hx + 60, 530, hx + 70, 440, 12, new Color(150, 100, 60));
                sko(g, hx + 20, 396, 72, 52, new Color(70, 190, 110));
                sko(g, hx + 56, 384, 66, 50, new Color(70, 190, 110));
            } else {
                skr(g, hx, 462, 112, 70, 8, new Color(255, 196, 130));
                skp(g, new int[]{(int) hx - 10, (int) hx + 122, (int) hx + 56}, new int[]{466, 466, 410}, new Color(230, 90, 80));
                skr(g, hx + 42, 488, 28, 44, 6, new Color(170, 104, 62));
            }
        }
        // sidewalk + road
        skr(g, -10, 520, W + 20, 32, 4, new Color(200, 200, 215));
        skr(g, -10, 552, W + 20, 190, 4, new Color(92, 94, 124));
        double doff = (scrollX * 1.6) % 160;
        for (double x = -160 + doff; x < W; x += 160) skr(g, x, 650, 84, 16, 8, new Color(255, 214, 60));
        // family waves goodbye
        double fx = -scrollX;
        boolean wave = !stDriving || dt < 1.5;
        stPerson(g, 130 + fx, 548, 0.95, 1, new Color(235, 185, 140), new Color(245, 130, 170), new Color(0, 0, 0),
                0, stTalker(WIFE), wave, 1, 0);
        stPerson(g, 235 + fx, 548, 0.72, 2, new Color(235, 185, 140), new Color(255, 255, 255), new Color(70, 100, 190),
                0, stTalker(KID), wave, 1, 0);
        double jx2 = stDriving ? lerp(640, 1400, ease(dt / 3.6)) : 640;
        stJeep(g, jx2, 660, uiClock, stDriving);
        if (stReady) {
            float pl = (float) (0.5 + 0.5 * Math.sin(uiClock * 5));
            vPanel(g, W / 2 - 290, 258 - (int) (pl * 6), 580, 54, 27, new Color(40, 44, 66, 225));
            ctext(g, "[SPACE] o i-click para paandarin ang jeep", W / 2, 294 - (int) (pl * 6), font(Font.BOLD, 24), new Color(255, 226, 110));
        }
        if (stDriving) {
            double a = clamp(dt / 0.7, 0, 1);
            int sz = (int) (30 + 22 * ease(a));
            stText(g, "SIMULA NA ANG PAMAMASADA!", W / 2, 160, sz, new Color(255, 236, 120));
            if (a > 0.9) stText(g, "Kumita ng sapat para sa pamilya!", W / 2, 214, 24, Color.WHITE);
        }
    }

    List<String> stWrap(Graphics2D g, String s, Font f, int maxW) {
        g.setFont(f);
        PxFM fm = pfm(g);
        List<String> out = new ArrayList<>();
        String cur = "";
        for (String w : s.split(" ")) {
            String t = cur.isEmpty() ? w : cur + " " + w;
            if (fm.stringWidth(t) > maxW && !cur.isEmpty()) { out.add(cur); cur = w; } else cur = t;
        }
        if (!cur.isEmpty()) out.add(cur);
        return out;
    }

    void drawStoryUI(Graphics2D g) {
        Rectangle sb = stSkipBtn();
        vPanel(g, sb.x, sb.y, sb.width, sb.height, 16, CREAM);
        ctext(g, "SKIP >>", sb.x + sb.width / 2, sb.y + 23, font(Font.BOLD, 16), INK);
        if (stOpts.length > 0) {
            vPanel(g, 110, 498, 780, 214, 30, CREAM);
            ctext(g, stPrompt, W / 2, 532, font(Font.BOLD, 20), new Color(210, 90, 40));
            for (int i = 0; i < stOpts.length; i++) {
                Rectangle r = stOptRect(i);
                boolean sel = i == stSel;
                vPanel(g, r.x, r.y, r.width, r.height, 20, sel ? new Color(255, 200, 70) : Color.WHITE);
                text(g, (i + 1) + ".  " + stOpts[i], r.x + 22, r.y + 31, font(Font.BOLD, 20), INK);
            }
        } else if (!stLine.isEmpty()) {
            vPanel(g, 80, 540, 840, 150, 30, CREAM);
            boolean narr = stWho.isEmpty();
            if (!narr) {
                vPanel(g, 100, 514, 40 + pxWidth(stWho.toUpperCase(), 18), 40, 18, new Color(255, 200, 70));
                text(g, stWho.toUpperCase(), 120, 541, font(Font.BOLD, 18), INK);
            }
            Font f = font(narr ? Font.ITALIC | Font.BOLD : Font.BOLD, 22);
            String shown = stLine.substring(0, Math.min(stLine.length(), (int) stChars));
            List<String> ls = stWrap(g, shown, f, 780);
            for (int i = 0; i < ls.size() && i < 3; i++)
                text(g, ls.get(i), 106, 592 + i * 30, f, narr ? new Color(150, 70, 30) : INK);
            if (stChars >= stLine.length())
                text(g, "SPACE / click  >", 760, 678, font(Font.BOLD, 14), new Color(52, 32, 44, (int) (140 + 100 * Math.sin(uiClock * 5))));
        }
    }

    // ================================================================ CINEMATIC RENDERING
    // Every shot = backdrop + (optional) cast + (optional) close-up prop, filmed with a slow camera move, vignette and letterbox.
    // bg: 6 home, 7 terminal, 8 health center, 9 repair shop, 10 store, 11 fast food, 12 rally, 13 gas station, 14 pharmacy,
    //     15 house at evening with the jeep, 16 roadside breakdown, 17 jeepney low angle.   mood: 0 dim dawn, 1 morning, 2 evening, 3 night, 4 midday.
    void drawCine(Graphics2D g) {
        double t = stT;
        AffineTransform base = g.getTransform();
        double s = 1, dx = 0, dy = 0;
        switch (stCam) {
            case 1: s = 1.0 + Math.min(0.14, t * 0.012); break;                    // slow push-in
            case 2: s = 1.12; dx = -Math.min(t * 7, 60); break;                    // pan right
            case 3: s = 1.14 - Math.min(0.14, t * 0.012); break;                   // pull back
            case 4: s = 1.16; dy = -26 + Math.min(t * 3, 20); break;               // low angle, rising
            case 5: s = 1.12; dx = -60 + Math.min(t * 7, 60); break;               // pan left
            default: break;
        }
        g.translate(W / 2.0, 300);
        g.scale(s, s);
        g.translate(-W / 2.0 + dx, -300 + dy);
        cineBackdrop(g, stBg, stMood, t);
        if (stProp == 0) {
            boolean people = !(stBg == 17 || stBg == 15) && !(stBg == 16 && stG1 == null) && !(stG1 == null && stG2 == null && (stBg == 13 || stBg == 12 || stBg == 7 && false));
            boolean drvOnly = stG1 == null && stG2 == null;
            double fy = stBg == 16 || stBg == 7 || stBg == 12 || stBg == 13 || stBg == 11 || stBg == 8 ? 540 : 528;
            if (people || (drvOnly && (stBg == 6 || stBg == 9 || stBg == 10 || stBg == 14))) {
                stDriver(g, stG1 == null ? 500 : 280, fy, 1.05, new Color(120, 170, 235), new Color(70, 80, 130), stTalker(ME), 1, 0);
            }
            if (stG1 != null) stCast(g, stG1, stG2 == null ? 700 : 660, fy, stG1.kind == 2 ? 0.8 : 1.05, -1);
            if (stG2 != null) stCast(g, stG2, 810, fy, stG2.kind == 2 ? 0.82 : 1.05, -1);
        }
        g.setTransform(base);
        // vignette + soft light
        g.setPaint(new RadialGradientPaint(new Point2D.Double(W / 2.0, 330), 640f, new float[]{0.55f, 1f}, new Color[]{new Color(0, 0, 0, 0), new Color(10, 6, 30, stMood == 3 ? 150 : 95)}));
        g.fillRect(0, 0, W, H);
        if (stProp != 0) drawProp(g, stProp, t);
        g.setColor(new Color(0, 0, 0, 230));
        g.fillRect(0, 0, W, 14);
        g.fillRect(0, H - 14, W, 14);
        Chapter ch = CHAPS[chap];
        String lab = "KABANATA " + (chap + 1) + "  -  " + ch.title;
        vPanel(g, 20, 24, 36 + pxWidth(lab, 16), 38, 18, CREAM);
        text(g, lab, 38, 49, font(Font.BOLD, 16), new Color(210, 90, 40));
        double fade = clamp(t / 0.5, 0, 1);
        if (fade < 1) { g.setColor(new Color(0, 0, 0, (int) (200 * (1 - fade)))); g.fillRect(0, 0, W, H); }
    }

    void cSky(Graphics2D g, int mood, int y1) {
        Color[][] c = {{new Color(255, 190, 130), new Color(255, 232, 190)}, {new Color(150, 200, 245), new Color(232, 242, 252)},
                {new Color(120, 96, 176), new Color(255, 196, 140)}, {new Color(24, 28, 76), new Color(84, 70, 130)}, {new Color(110, 184, 250), new Color(214, 238, 255)}};
        g.setPaint(new GradientPaint(0, 0, c[mood][0], 0, y1, c[mood][1]));
        g.fillRect(-20, -20, W + 40, y1 + 20);
        if (mood == 3) {
            for (int i = 0; i < 40; i++) sko(g, (i * 97) % W, 20 + (i * 53) % (y1 - 60), 2 + i % 3, 2 + i % 3, new Color(255, 255, 230, 200));
            sko(g, 800, 70, 64, 64, new Color(250, 246, 215));
        } else if (mood == 2) {
            sko(g, 690, y1 - 150, 120, 120, new Color(255, 232, 160, 235));
        } else {
            sko(g, 120, 70, 100, 100, new Color(255, 242, 170, 220));
            sko(g, 560, 60, 180, 50, new Color(255, 255, 255, 200));
            sko(g, 620, 40, 120, 50, new Color(255, 255, 255, 200));
        }
    }

    static Color cm(int mood, Color... c) { return c[Math.min(mood, c.length - 1)]; }

    void cFloor(Graphics2D g, int y, Color a, Color b) {
        g.setPaint(new GradientPaint(0, y, a, 0, H, b));
        g.fillRect(-20, y, W + 40, H - y + 20);
        g.setColor(new Color(0, 0, 0, 34));
        for (int i = 0; i < 9; i++) g.fillRect(-20, y + 18 + i * 28, W + 40, 2);
    }

    /** side-view jeepney for the backdrops */
    void cJeep(Graphics2D g, double x, double gy, double w, Color body, boolean hoodUp) {
        double h = w * 0.42;
        skr(g, x, gy - h - w * 0.09, w, h, w * 0.05, body);
        skr(g, x + w * 0.02, gy - h - w * 0.11, w * 0.74, h * 0.18, w * 0.03, lit(body, 1.25));
        skr(g, x + w * 0.76, gy - h * 0.66 - w * 0.09, w * 0.24, h * 0.66, w * 0.04, shade(body, 0.92));
        if (hoodUp) skp(g, new int[]{(int) (x + w * 0.76), (int) (x + w * 0.99), (int) (x + w * 0.9), (int) (x + w * 0.74)}, new int[]{(int) (gy - h * 0.66 - w * 0.09), (int) (gy - h * 1.05 - w * 0.09), (int) (gy - h * 1.2 - w * 0.09), (int) (gy - h * 0.72 - w * 0.09)}, shade(body, 0.8));
        for (int i = 0; i < 5; i++) skr(g, x + w * 0.05 + i * w * 0.14, gy - h * 0.92 - w * 0.09, w * 0.11, h * 0.34, w * 0.012, new Color(170, 224, 250));
        skr(g, x, gy - h * 0.34 - w * 0.09, w, h * 0.1, 2, new Color(226, 60, 60));
        skr(g, x, gy - h * 0.2 - w * 0.09, w, h * 0.06, 2, new Color(250, 240, 120));
        skr(g, x + w * 0.76, gy - h * 0.58 - w * 0.09, w * 0.1, h * 0.2, w * 0.01, new Color(170, 224, 250));
        sko(g, x + w * 0.96, gy - h * 0.32 - w * 0.09, w * 0.035, w * 0.035, new Color(255, 244, 190));
        for (double wx : new double[]{x + w * 0.2, x + w * 0.8}) {
            sko(g, wx - w * 0.08, gy - w * 0.17, w * 0.16, w * 0.16, new Color(34, 34, 44));
            sko(g, wx - w * 0.04, gy - w * 0.13, w * 0.08, w * 0.08, new Color(190, 190, 200));
        }
    }

    void cineBackdrop(Graphics2D g, int bg, int mood, double t) {
        switch (bg) {
            case 6: cHome(g, mood, t); break;
            case 7: cTerminal(g, mood); break;
            case 8: cHealth(g, mood); break;
            case 9: cShop(g, mood, t); break;
            case 10: cStore(g, mood); break;
            case 11: cFood(g, mood); break;
            case 12: cRally(g, mood, t); break;
            case 13: cGas(g, mood); break;
            case 14: cPharm(g, mood); break;
            case 15: cHouseNight(g, mood, t); break;
            case 16: cRoadside(g, mood, t); break;
            default: cJeepClose(g, mood); break;
        }
        if (mood == 0) { g.setColor(new Color(40, 30, 60, 46)); g.fillRect(0, 0, W, H); }
        else if (mood == 2) { g.setColor(new Color(255, 140, 50, 30)); g.fillRect(0, 0, W, H); }
        else if (mood == 3) { g.setColor(new Color(10, 12, 60, 95)); g.fillRect(0, 0, W, H); }
    }

    void cHome(Graphics2D g, int mood, double t) {
        Color wall = cm(mood, new Color(206, 186, 160), new Color(255, 228, 184), new Color(244, 188, 130), new Color(110, 98, 130));
        g.setPaint(new GradientPaint(0, 0, lit(wall, 1.06), 0, 470, shade(wall, 0.9)));
        g.fillRect(-20, -20, W + 40, 500);
        g.setColor(new Color(255, 255, 255, 18));
        for (int x = 0; x < W; x += 56) g.fillRect(x, 0, 24, 470);
        cFloor(g, 470, cm(mood, new Color(150, 112, 80), new Color(196, 146, 100), new Color(176, 116, 76), new Color(74, 58, 78)), new Color(96, 66, 46));
        g.setColor(new Color(60, 40, 30));
        g.fillRect(-20, 462, W + 40, 10);
        // window
        Shape oc = g.getClip();
        g.clip(new RoundRectangle2D.Double(110, 90, 200, 210, 14, 14));
        cSky(g, mood == 2 ? 2 : mood == 3 ? 3 : mood == 0 ? 0 : 1, 300);
        g.setClip(oc);
        g.setColor(new Color(120, 84, 56));
        g.setStroke(new BasicStroke(8));
        g.drawRoundRect(110, 90, 200, 210, 14, 14);
        g.drawLine(210, 90, 210, 300);
        g.drawLine(110, 195, 310, 195);
        g.setStroke(new BasicStroke(1));
        skp(g, new int[]{98, 138, 130, 98}, new int[]{80, 80, 320, 330}, mood == 0 ? new Color(150, 120, 120) : new Color(240, 150, 150));
        skp(g, new int[]{322, 282, 290, 322}, new int[]{80, 80, 320, 330}, mood == 0 ? new Color(150, 120, 120) : new Color(240, 150, 150));
        if (mood <= 1) {
            g.setPaint(new GradientPaint(210, 150, new Color(255, 244, 200, mood == 1 ? 120 : 70), 380, 470, new Color(255, 244, 200, 0)));
            g.fillPolygon(new int[]{110, 310, 640, 380}, new int[]{150, 150, 480, 480}, 4);
        }
        // wall clock + photo
        sko(g, 540, 100, 64, 64, new Color(60, 50, 60));
        sko(g, 546, 106, 52, 52, new Color(252, 250, 244));
        g.setColor(new Color(60, 50, 60));
        g.setStroke(new BasicStroke(3, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g.draw(new Line2D.Double(572, 132, 572, 112));
        g.draw(new Line2D.Double(572, 132, 586, 138));
        g.setStroke(new BasicStroke(1));
        double tilt = mood == 0 ? -0.05 : 0;
        AffineTransform at = g.getTransform();
        g.rotate(tilt, 430, 190);
        skr(g, 392, 140, 82, 100, 6, new Color(130, 88, 56));
        skr(g, 400, 148, 66, 84, 3, new Color(250, 236, 214));
        sko(g, 410, 164, 20, 22, new Color(214, 160, 120));
        skr(g, 406, 184, 28, 30, 10, new Color(90, 110, 170));
        sko(g, 436, 164, 20, 22, new Color(230, 180, 140));
        skr(g, 432, 184, 28, 30, 10, new Color(245, 130, 170));
        g.setTransform(at);
        // kitchen counter + stove
        skr(g, 700, 290, 330, 190, 6, cm(mood, new Color(150, 120, 100), new Color(214, 170, 130), new Color(200, 140, 100), new Color(90, 76, 100)));
        skr(g, 690, 280, 340, 22, 6, new Color(236, 230, 220));
        skr(g, 740, 250, 70, 30, 6, new Color(180, 190, 200));
        sko(g, 790, 246, 20, 12, new Color(120, 130, 140));
        skr(g, 860, 252, 90, 28, 4, new Color(90, 94, 110));
        sko(g, 868, 240, 74, 20, new Color(160, 164, 176));
        if (mood >= 1) {
            for (int i = 0; i < 4; i++) {
                double sy = 236 - ((t * 24 + i * 22) % 90), a = 120 - (int) ((t * 24 + i * 22) % 90);
                sko(g, 890 + Math.sin(t * 2 + i) * 8, sy, 22, 18, new Color(255, 255, 255, (int) Math.max(0, a)));
            }
        }
        skr(g, 720, 340, 140, 120, 6, shade(cm(mood, new Color(150, 120, 100), new Color(214, 170, 130), new Color(200, 140, 100), new Color(90, 76, 100)), 0.9));
        skr(g, 880, 340, 140, 120, 6, shade(cm(mood, new Color(150, 120, 100), new Color(214, 170, 130), new Color(200, 140, 100), new Color(90, 76, 100)), 0.9));
        // table
        skr(g, 330, 418, 360, 22, 8, new Color(168, 112, 72));
        skr(g, 350, 440, 16, 70, 4, new Color(128, 84, 54));
        skr(g, 654, 440, 16, 70, 4, new Color(128, 84, 54));
        skr(g, 300, 470, 40, 56, 8, new Color(190, 130, 80));
        skr(g, 680, 470, 40, 56, 8, new Color(190, 130, 80));
        if (mood == 0) {                                                  // neglected: dirty dishes, scattered clothes
            for (int i = 0; i < 3; i++) sko(g, 360 + i * 76, 404, 52, 16, new Color(232, 226, 214));
            skr(g, 380, 394, 18, 14, 4, new Color(120, 110, 100));
            skr(g, 560, 396, 22, 18, 4, new Color(180, 90, 70));
            sko(g, 40, 476, 120, 44, new Color(120, 150, 190));
            sko(g, 80, 466, 90, 40, new Color(196, 110, 110));
            sko(g, 130, 484, 80, 36, new Color(210, 200, 120));
            skr(g, 730, 262, 60, 26, 4, new Color(200, 196, 190));
        } else {
            for (int i = 0; i < 3; i++) { sko(g, 366 + i * 76, 404, 52, 16, new Color(252, 250, 246)); sko(g, 380 + i * 76, 400, 24, 8, new Color(250, 200, 110)); }
            if (mood >= 2) { skr(g, 496, 390, 40, 24, 8, new Color(200, 90, 60)); sko(g, 504, 382, 24, 14, new Color(250, 200, 70)); }
            skr(g, 600, 388, 14, 28, 4, new Color(230, 240, 250));
            skr(g, 40, 450, 90, 50, 8, new Color(190, 150, 100));
            skr(g, 50, 440, 70, 20, 6, new Color(240, 240, 250));
        }
        // shelf with books
        skr(g, 860, 120, 150, 10, 3, new Color(128, 84, 54));
        Color[] bk = {new Color(220, 80, 80), new Color(80, 150, 220), new Color(250, 200, 70), new Color(110, 190, 120)};
        if (mood >= 1) for (int i = 0; i < 6; i++) skr(g, 870 + i * 22, 80 + (i % 2) * 6, 16, 40 - (i % 2) * 6, 2, bk[i % 4]);
    }

    void cTerminal(Graphics2D g, int mood) {
        cSky(g, mood, 360);
        Path2D hills = new Path2D.Double();
        hills.moveTo(-10, 400); hills.curveTo(160, 300, 300, 310, 440, 380); hills.curveTo(600, 450, 760, 300, 1010, 370); hills.lineTo(1010, 420); hills.lineTo(-10, 420); hills.closePath();
        sk(g, hills, cm(mood, new Color(150, 110, 200), new Color(120, 170, 140), new Color(150, 90, 130), new Color(40, 44, 96), new Color(110, 170, 130)));
        skr(g, 360, 210, 280, 220, 8, new Color(236, 226, 206));
        skr(g, 350, 190, 300, 36, 8, new Color(206, 70, 60));
        ctext(g, "TERMINAL", 500, 216, font(Font.BOLD, 26), Color.WHITE);
        for (int i = 0; i < 3; i++) skr(g, 390 + i * 78, 270, 56, 60, 6, new Color(170, 224, 250));
        skr(g, 470, 350, 60, 80, 6, new Color(150, 96, 60));
        cFloor(g, 440, new Color(110, 112, 130), new Color(70, 70, 90));
        skr(g, -20, 432, W + 40, 16, 3, new Color(206, 206, 220));
        Color[] jc = {new Color(250, 200, 50), new Color(70, 170, 220), new Color(230, 90, 90), new Color(110, 200, 120)};
        cJeep(g, -60, 520, 330, jc[0], false);
        cJeep(g, 740, 520, 330, jc[1], false);
        cJeep(g, 170, 430, 230, jc[2], false);
        cJeep(g, 620, 430, 230, jc[3], false);
        g.setColor(new Color(255, 214, 60));
        for (int x = 0; x < W; x += 140) g.fillRect(x, 600, 80, 10);
    }

    void cHealth(Graphics2D g, int mood) {
        cSky(g, mood, 400);
        skr(g, 190, 170, 620, 300, 12, new Color(246, 246, 240));
        skr(g, 170, 150, 660, 30, 8, new Color(90, 190, 170));
        sko(g, 440, 60, 120, 120, new Color(255, 255, 255));
        skr(g, 478, 72, 44, 96, 8, new Color(230, 60, 70));
        skr(g, 452, 98, 96, 44, 8, new Color(230, 60, 70));
        ctext(g, "BARANGAY HEALTH CENTER", 500, 204, font(Font.BOLD, 22), new Color(40, 110, 100));
        for (int i = 0; i < 2; i++) { skr(g, 230 + i * 440, 250, 100, 110, 8, new Color(170, 224, 250)); skr(g, 230 + i * 440, 300, 100, 6, 2, new Color(255, 255, 255, 150)); }
        skr(g, 450, 280, 100, 190, 8, new Color(120, 200, 190));
        skr(g, 462, 292, 34, 150, 4, new Color(200, 240, 240));
        skr(g, 504, 292, 34, 150, 4, new Color(200, 240, 240));
        cFloor(g, 470, new Color(206, 206, 214), new Color(150, 150, 170));
        skr(g, 60, 440, 130, 14, 4, new Color(150, 100, 64));
        skr(g, 70, 454, 8, 30, 2, new Color(100, 70, 50));
        skr(g, 172, 454, 8, 30, 2, new Color(100, 70, 50));
        sko(g, 840, 400, 90, 80, new Color(90, 170, 100));
        skr(g, 870, 470, 30, 40, 4, new Color(170, 100, 70));
    }

    void cShop(Graphics2D g, int mood, double t) {
        g.setPaint(new GradientPaint(0, 0, new Color(86, 80, 96), 0, 480, new Color(60, 56, 70)));
        g.fillRect(-20, -20, W + 40, 520);
        cFloor(g, 470, new Color(116, 114, 124), new Color(70, 68, 80));
        skr(g, 30, 60, 220, 50, 6, new Color(250, 200, 60));
        ctext(g, "TALYER", 140, 98, font(Font.BOLD, 30), new Color(60, 40, 20));
        skr(g, 40, 140, 300, 190, 6, new Color(70, 66, 80));
        for (int i = 0; i < 8; i++) { g.setColor(new Color(200, 200, 215)); g.setStroke(new BasicStroke(4, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND)); g.draw(new Line2D.Double(70 + i * 34, 160, 70 + i * 34, 200 + (i % 3) * 26)); }
        g.setStroke(new BasicStroke(1));
        for (int i = 0; i < 4; i++) sko(g, 62 + i * 62, 250, 36, 36, new Color(190, 190, 205));
        skr(g, 800, 120, 190, 12, 3, new Color(150, 100, 64));
        for (int i = 0; i < 5; i++) skr(g, 812 + i * 34, 84, 26, 36, 4, new Color(220, 70 + i * 24, 60));
        skr(g, 860, 340, 80, 130, 8, new Color(60, 90, 160));
        skr(g, 940, 380, 60, 90, 8, new Color(210, 80, 60));
        cJeep(g, 250, 500, 560, new Color(250, 200, 50), true);
        double fl = 0.5 + 0.5 * Math.sin(t * 3);
        sko(g, 490, 20, 70, 70, new Color(255, 230, 150, 70 + (int) (30 * fl)));
        skr(g, 520, 0, 4, 54, 1, new Color(40, 40, 40));
        sko(g, 508, 50, 28, 28, new Color(255, 240, 180));
    }

    void cStore(Graphics2D g, int mood) {
        g.setPaint(new GradientPaint(0, 0, new Color(252, 230, 200), 0, 480, new Color(236, 196, 160)));
        g.fillRect(-20, -20, W + 40, 500);
        cFloor(g, 470, new Color(206, 170, 130), new Color(150, 110, 80));
        skr(g, 330, 40, 340, 56, 12, new Color(70, 130, 210));
        ctext(g, "GAMIT SA ESKWELA", 500, 78, font(Font.BOLD, 26), Color.WHITE);
        Color[] c = {new Color(230, 80, 80), new Color(80, 150, 220), new Color(250, 200, 70), new Color(110, 190, 120), new Color(190, 110, 210)};
        for (int r = 0; r < 3; r++) {
            skr(g, 40, 130 + r * 100, 400, 10, 3, new Color(150, 100, 64));
            skr(g, 560, 130 + r * 100, 400, 10, 3, new Color(150, 100, 64));
            for (int i = 0; i < 10; i++) {
                skr(g, 50 + i * 38, 90 + r * 100, 28, 40, 3, c[(i + r) % 5]);
                skr(g, 570 + i * 38, 92 + r * 100, 28, 38, 3, c[(i + r * 2 + 1) % 5]);
            }
        }
        skr(g, 380, 400, 240, 90, 8, new Color(170, 112, 70));
        skr(g, 430, 376, 70, 30, 4, new Color(110, 120, 140));
    }

    void cFood(Graphics2D g, int mood) {
        cSky(g, 2, 400);
        skr(g, 160, 170, 680, 300, 10, new Color(210, 44, 44));
        skp(g, new int[]{140, 860, 820, 180}, new int[]{170, 170, 120, 120}, new Color(250, 200, 50));
        skr(g, 330, 56, 340, 90, 40, Color.WHITE);
        ctext(g, "Jollibee", 500, 118, font(Font.BOLD, 52), new Color(220, 40, 40));
        skr(g, 200, 250, 240, 150, 8, new Color(255, 236, 180));
        skr(g, 560, 250, 240, 150, 8, new Color(255, 236, 180));
        skr(g, 440, 290, 120, 180, 8, new Color(250, 240, 200));
        skr(g, 232, 270, 176, 40, 6, new Color(250, 250, 250, 220));
        cFloor(g, 470, new Color(130, 126, 150), new Color(80, 76, 104));
        sko(g, 40, 400, 80, 90, new Color(80, 150, 90));
    }

    void cRally(Graphics2D g, int mood, double t) {
        cSky(g, mood, 380);
        for (int i = 0; i < 6; i++) skr(g, 20 + i * 170, 240 + (i % 2) * 30, 120, 190, 6, cm(i % 3, new Color(236, 210, 170), new Color(200, 190, 210), new Color(220, 190, 160)));
        cFloor(g, 440, new Color(112, 114, 130), new Color(70, 70, 90));
        g.setColor(new Color(60, 50, 40));
        g.setStroke(new BasicStroke(3));
        g.drawLine(0, 120, W, 150);
        g.setStroke(new BasicStroke(1));
        Color[] fl = {new Color(226, 70, 70), new Color(250, 200, 60), new Color(70, 170, 220), new Color(110, 190, 90)};
        for (int i = 0; i < 16; i++) { int fx = i * 64, fy = 120 + (int) (i * 64 * 30.0 / W); skp(g, new int[]{fx, fx + 40, fx + 20}, new int[]{fy, fy + 6, fy + 36}, fl[i % 4]); }
        cJeep(g, -40, 470, 300, new Color(250, 200, 50), false);
        cJeep(g, 740, 470, 300, new Color(70, 170, 220), false);
        skr(g, 220, 300, 270, 56, 6, new Color(250, 250, 244));
        ctext(g, "HANAPBUHAY NAMIN ITO", 355, 337, font(Font.BOLD, 20), new Color(40, 50, 100));
        skr(g, 520, 320, 250, 52, 6, new Color(250, 214, 80));
        ctext(g, "PARA SA TSUPER", 645, 354, font(Font.BOLD, 20), new Color(120, 40, 30));
        for (int i = 0; i < 26; i++) {                         // crowd, bobbing gently
            double bx = 20 + i * 38 + (i % 3) * 6, by = 560 + (i % 4) * 18 + Math.sin(t * 2 + i) * 3;
            sko(g, bx, by - 56, 22, 22, new Color(214 - i % 3 * 20, 160 - i % 4 * 10, 120));
            skr(g, bx - 6, by - 36, 34, 64, 12, fl[i % 4]);
        }
    }

    void cGas(Graphics2D g, int mood) {
        cSky(g, mood, 400);
        skr(g, 40, 80, 780, 34, 6, new Color(236, 236, 240));
        skr(g, 40, 112, 780, 12, 3, new Color(220, 50, 50));
        skr(g, 120, 124, 24, 340, 3, new Color(200, 200, 210));
        skr(g, 700, 124, 24, 340, 3, new Color(200, 200, 210));
        cFloor(g, 460, new Color(120, 122, 140), new Color(76, 76, 96));
        for (int i = 0; i < 2; i++) {
            double px = 300 + i * 250;
            skr(g, px, 270, 90, 190, 8, new Color(220, 50, 50));
            skr(g, px + 12, 286, 66, 50, 6, new Color(40, 60, 50));
            ctext(g, i == 0 ? "72.90" : "64.40", (int) px + 45, (int) px - (int) px + 322, font(Font.BOLD, 16), new Color(120, 255, 150));
            skr(g, px + 90, 320, 12, 90, 4, new Color(40, 40, 50));
        }
        skr(g, 850, 150, 130, 220, 8, new Color(28, 28, 36));
        ctext(g, "GASOLINA", 915, 190, font(Font.BOLD, 16), new Color(255, 220, 90));
        ctext(g, "P72.90", 915, 232, font(Font.BOLD, 28), new Color(255, 90, 80));
        ctext(g, "DIESEL", 915, 280, font(Font.BOLD, 14), new Color(255, 220, 90));
        ctext(g, "P64.40", 915, 316, font(Font.BOLD, 24), new Color(255, 90, 80));
        skr(g, 905, 370, 20, 100, 3, new Color(180, 180, 190));
    }

    void cPharm(Graphics2D g, int mood) {
        g.setPaint(new GradientPaint(0, 0, new Color(236, 248, 244), 0, 480, new Color(206, 232, 226)));
        g.fillRect(-20, -20, W + 40, 500);
        cFloor(g, 470, new Color(226, 232, 230), new Color(170, 180, 180));
        sko(g, 420, 20, 70, 70, Color.WHITE);
        skr(g, 446, 28, 18, 54, 3, new Color(60, 170, 110));
        skr(g, 428, 46, 54, 18, 3, new Color(60, 170, 110));
        ctext(g, "BOTIKA", 580, 70, font(Font.BOLD, 34), new Color(40, 130, 90));
        Color[] c = {new Color(230, 90, 80), new Color(250, 200, 70), new Color(90, 170, 230), new Color(130, 200, 130)};
        for (int r = 0; r < 3; r++) {
            skr(g, 60, 150 + r * 90, 880, 8, 3, new Color(170, 170, 180));
            for (int i = 0; i < 18; i++) skr(g, 74 + i * 48, 112 + r * 90, 26, 40, 5, c[(i + r) % 4]);
        }
        skr(g, 340, 420, 330, 100, 8, new Color(210, 190, 160));
    }

    void cHouseNight(Graphics2D g, int mood, double t) {
        cSky(g, mood, 420);
        for (int i = 0; i < 5; i++) {
            skr(g, 20 + i * 210, 330 + (i % 2) * 20, 130, 100, 6, mood == 3 ? new Color(60, 56, 100) : new Color(210, 150, 120));
            skp(g, new int[]{10 + i * 210, 160 + i * 210, 85 + i * 210}, new int[]{338 + (i % 2) * 20, 338 + (i % 2) * 20, 290 + (i % 2) * 20}, mood == 3 ? new Color(40, 36, 80) : new Color(190, 80, 70));
            skr(g, 50 + i * 210, 366, 22, 26, 3, new Color(255, 226, 120));
        }
        skr(g, 360, 210, 300, 250, 8, mood == 3 ? new Color(120, 90, 90) : new Color(236, 190, 140));
        skp(g, new int[]{340, 680, 510}, new int[]{218, 218, 130}, mood == 3 ? new Color(70, 40, 60) : new Color(200, 80, 70));
        skr(g, 400, 270, 70, 70, 6, new Color(255, 226, 120));
        skr(g, 560, 270, 70, 70, 6, new Color(255, 226, 120));
        skr(g, 485, 340, 60, 120, 6, new Color(130, 84, 54));
        sk(g, new Polygon(new int[]{360, 20, 20, 360}, new int[]{300, 480, 560, 560}, 4), new Color(255, 226, 120, 30));
        cFloor(g, 460, new Color(104, 100, 124), new Color(60, 58, 84));
        cJeep(g, 20, 560, 320, new Color(250, 200, 50), false);
        skp(g, new int[]{330, 460, 460, 330}, new int[]{500, 470, 560, 560}, new Color(255, 240, 180, mood == 3 ? 90 : 30));
        sko(g, 870, 250, 100, 140, new Color(70, 140, 80));
        skr(g, 912, 380, 16, 90, 3, new Color(110, 78, 56));
        skr(g, 760, 300, 8, 170, 3, new Color(90, 90, 100));
        sko(g, 742, 286, 44, 28, new Color(255, 236, 160, mood == 3 ? 255 : 120));
    }

    void cRoadside(Graphics2D g, int mood, double t) {
        cSky(g, 4, 330);
        sk(g, new Polygon(new int[]{-10, 1010, 1010, -10}, new int[]{330, 330, 400, 400}, 4), new Color(110, 170, 120));
        for (int i = 0; i < 7; i++) { sko(g, i * 150, 270, 100, 100, new Color(80, 150, 90)); skr(g, i * 150 + 44, 350, 12, 50, 3, new Color(110, 78, 56)); }
        cFloor(g, 400, new Color(110, 112, 128), new Color(70, 70, 90));
        g.setColor(new Color(255, 214, 60));
        for (int x = -40; x < W; x += 160) g.fillRect(x, 560, 90, 10);
        cJeep(g, 150, 540, 600, new Color(250, 200, 50), true);
        for (int i = 0; i < 6; i++) {
            double ph = (t * 0.5 + i * 0.17) % 1;
            sko(g, 640 + i * 12 + Math.sin(t + i) * 14, 300 - ph * 160, 40 + ph * 60, 40 + ph * 60, new Color(210, 210, 216, (int) (170 * (1 - ph))));
        }
        for (int i = 0; i < 3; i++) skp(g, new int[]{820 + i * 50, 840 + i * 50, 830 + i * 50}, new int[]{570, 570, 530}, new Color(250, 120, 40));
    }

    void cJeepClose(Graphics2D g, int mood) {
        cSky(g, mood, 440);
        skr(g, -20, 380, W + 40, 120, 4, new Color(110, 170, 120));
        cFloor(g, 470, new Color(120, 120, 136), new Color(72, 72, 92));
        cJeep(g, 90, 640, 820, new Color(250, 200, 50), false);
    }

    // ---------------------------------------------------------------- close-up props (insert shots)
    void drawProp(Graphics2D g, int prop, double t) {
        g.setColor(new Color(10, 6, 24, 150));
        g.fillRect(0, 0, W, H);
        double k = 0.9 + 0.1 * ease(Math.min(1, t / 0.9)) + Math.min(0.06, t * 0.006);
        AffineTransform at = g.getTransform();
        g.translate(W / 2.0, 268);
        g.scale(k, k);
        g.rotate(prop == 2 || prop == 10 ? -0.03 : 0);
        g.setColor(new Color(0, 0, 0, 80));
        g.fill(new RoundRectangle2D.Double(-246, -176, 500, 350, 30, 30));
        switch (prop) {
            case 1: {                                                          // framed photo of Mang Driver and Lorna
                skr(g, -230, -170, 460, 340, 18, new Color(120, 80, 50));
                skr(g, -208, -148, 416, 296, 8, new Color(252, 240, 220));
                sko(g, -140, -70, 90, 100, new Color(214, 160, 120));
                skr(g, -170, 20, 150, 120, 46, new Color(90, 110, 170));
                sko(g, 40, -76, 90, 104, new Color(230, 180, 140));
                sko(g, 28, -96, 112, 70, new Color(60, 40, 40));
                skr(g, 10, 20, 150, 120, 46, new Color(245, 130, 170));
                g.setColor(new Color(60, 40, 40)); g.fillOval(-120, -50, 8, 10); g.fillOval(-84, -50, 8, 10); g.fillOval(58, -50, 8, 10); g.fillOval(96, -50, 8, 10);
                g.setColor(new Color(150, 60, 60)); g.setStroke(new BasicStroke(3)); g.drawArc(-112, -22, 26, 14, 200, 140); g.drawArc(66, -22, 26, 14, 200, 140); g.setStroke(new BasicStroke(1));
                break;
            }
            case 2: case 9: {                                                  // handwritten list / school supplies
                skr(g, -200, -170, 400, 340, 10, new Color(252, 248, 232));
                g.setColor(new Color(150, 190, 230, 150));
                for (int i = 0; i < 9; i++) g.fillRect(-200, -120 + i * 32, 400, 2);
                if (prop == 2) {
                    String[] it = {"LISTAHAN - SCHOOL", "Notebook", "Ballpen", "Lapis", "Bond paper", "Materyales sa project"};
                    for (int i = 0; i < it.length; i++) text(g, (i == 0 ? "" : "- ") + it[i], -170, -92 + i * 32, font(i == 0 ? Font.BOLD : Font.ITALIC, i == 0 ? 24 : 22), new Color(40, 60, 130));
                } else {
                    Color[] c = {new Color(230, 80, 80), new Color(80, 150, 220), new Color(250, 200, 70), new Color(110, 190, 120)};
                    for (int i = 0; i < 4; i++) { skr(g, -170 + i * 62, -80, 52, 80, 4, c[i]); skr(g, -162 + i * 62, -62, 36, 10, 2, new Color(255, 255, 255, 190)); }
                    for (int i = 0; i < 5; i++) { skr(g, -150 + i * 54, 30, 10, 110, 4, i % 2 == 0 ? new Color(250, 200, 70) : new Color(70, 110, 200)); skp(g, new int[]{-150 + i * 54, -140 + i * 54, -145 + i * 54}, new int[]{140, 140, 156}, new Color(60, 50, 50)); }
                    ctext(g, "GAMIT SA ESKWELA", 0, -122, font(Font.BOLD, 24), new Color(40, 60, 130));
                }
                break;
            }
            case 3: {                                                          // repair receipt
                skr(g, -150, -170, 300, 340, 6, new Color(250, 250, 246));
                ctext(g, "TALYER NI MANG TONYO", 0, -130, font(Font.BOLD, 16), new Color(50, 50, 60));
                String[][] rows = {{"Piyesa ng makina", "P120"}, {"Labor", "P60"}, {"", ""}, {"KABUUAN", "P180"}};
                for (int i = 0; i < rows.length; i++) {
                    text(g, rows[i][0], -120, -70 + i * 40, font(i == 3 ? Font.BOLD : Font.PLAIN, 18), new Color(50, 50, 60));
                    g.setFont(font(i == 3 ? Font.BOLD : Font.PLAIN, 18));
                    text(g, rows[i][1], 120 - pfm(g).stringWidth(rows[i][1]), -70 + i * 40, font(i == 3 ? Font.BOLD : Font.PLAIN, 18), new Color(50, 50, 60));
                }
                g.setColor(new Color(60, 60, 70)); for (int i = 0; i < 12; i++) g.fillRect(-120 + i * 21, 110, 10 + (i * 7) % 9, 26);
                break;
            }
            case 4: {                                                          // savings
                skr(g, -200, -150, 400, 300, 24, new Color(236, 196, 140));
                for (int i = 0; i < 4; i++) { skr(g, -170 + i * 30, -90 + i * 12, 190, 80, 6, i % 2 == 0 ? new Color(120, 190, 120) : new Color(150, 120, 210)); }
                sko(g, 60, 20, 90, 90, new Color(250, 214, 80)); sko(g, 100, 60, 90, 90, new Color(230, 190, 60)); sko(g, 20, 70, 90, 90, new Color(240, 200, 70));
                ctext(g, "IPON PARA SA ENROLLMENT", 0, -118, font(Font.BOLD, 20), new Color(100, 60, 30));
                break;
            }
            case 5: {                                                          // medicine + prescription
                skr(g, -210, -150, 420, 300, 16, new Color(240, 248, 246));
                skr(g, -170, -60, 90, 160, 14, new Color(240, 160, 60));
                skr(g, -158, -88, 66, 34, 8, new Color(250, 250, 250));
                skr(g, -158, -20, 66, 60, 6, new Color(255, 255, 255));
                text(g, "SYRUP", -156, 16, font(Font.BOLD, 13), new Color(200, 80, 40));
                skr(g, -40, -120, 220, 220, 8, new Color(252, 250, 236));
                text(g, "RESETA", -20, -88, font(Font.BOLD, 22), new Color(40, 110, 100));
                text(g, "Gamot sa lagnat", -20, -52, font(Font.ITALIC, 18), new Color(60, 60, 90));
                text(g, "Maraming tubig", -20, -22, font(Font.ITALIC, 18), new Color(60, 60, 90));
                text(g, "Pahinga", -20, 8, font(Font.ITALIC, 18), new Color(60, 60, 90));
                for (int i = 0; i < 4; i++) sko(g, 10 + i * 36, 50, 28, 18, new Color(250, 250, 250));
                break;
            }
            case 6: {                                                          // gas price board
                skr(g, -230, -160, 460, 320, 18, new Color(28, 28, 34));
                ctext(g, "PRESYO NG GASOLINA", 0, -108, font(Font.BOLD, 22), new Color(255, 220, 90));
                ctext(g, "P72.90", -90, 0, font(Font.BOLD, 70), new Color(255, 90, 80));
                ctext(g, "bawat litro", -90, 36, font(Font.PLAIN, 18), new Color(220, 220, 230));
                ctext(g, "dati: P64.40", 130, -4, font(Font.BOLD, 22), new Color(160, 160, 170));
                ctext(g, "TUMAAS!", 130, 50, font(Font.BOLD, 32), new Color(255, 160, 60));
                break;
            }
            case 7: {                                                          // radio
                skr(g, -200, -90, 400, 220, 26, new Color(120, 78, 56));
                skr(g, -176, -66, 230, 150, 14, new Color(240, 200, 120));
                for (int i = 0; i < 14; i++) skr(g, -160 + i * 15, -50, 6, 118, 2, new Color(200, 150, 70));
                sko(g, 90, -40, 70, 70, new Color(60, 50, 50)); sko(g, 100, 50, 50, 50, new Color(60, 50, 50));
                g.setColor(new Color(60, 50, 50)); g.setStroke(new BasicStroke(5)); g.drawLine(-120, -92, -170, -166); g.setStroke(new BasicStroke(1));
                ctext(g, "BALITA SA RADYO: PUV modernization,", 0, 168, font(Font.BOLD, 17), new Color(255, 236, 200));
                ctext(g, "usapin ng mga tsuper", 0, 190, font(Font.BOLD, 17), new Color(255, 236, 200));
                break;
            }
            case 8: {                                                          // close-up of Mang Driver
                Shape oc = g.getClip();
                g.clip(new RoundRectangle2D.Double(-240, -170, 480, 340, 28, 28));
                g.setPaint(new GradientPaint(0, -170, new Color(250, 214, 160), 0, 170, new Color(230, 150, 100)));
                g.fillRect(-250, -180, 500, 360);
                AffineTransform a2 = g.getTransform();
                g.translate(0, 300);
                g.scale(2.6, 2.6);
                stBody(g, 0, DRV_SKIN[drvSel], new Color(250, 250, 255), new Color(70, 80, 140), DRV_STYLE[drvSel], false, false, 0);
                g.setTransform(a2);
                g.setClip(oc);
                break;
            }
            default: {                                                         // handwritten budget note
                skr(g, -200, -170, 400, 340, 10, new Color(252, 248, 232));
                g.setColor(new Color(150, 190, 230, 150));
                for (int i = 0; i < 9; i++) g.fillRect(-200, -120 + i * 32, 400, 2);
                String[] it = {"BUDGET / LINGGO", "Pagkain  P__", "School  P__", "Maintenance ng jeep  P__", "Ipon  P__"};
                for (int i = 0; i < it.length; i++) text(g, it[i], -170, -92 + i * 36, font(i == 0 ? Font.BOLD : Font.ITALIC, i == 0 ? 24 : 21), new Color(40, 60, 130));
                break;
            }
        }
        g.setTransform(at);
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

    // ---------------------------------------------------------------- campaign complete card
    void drawCampEnd(Graphics2D g) {
        g.setPaint(new GradientPaint(0, 0, new Color(18, 16, 56), 0, H, new Color(92, 54, 120)));
        g.fillRect(0, 0, W, H);
        for (int i = 0; i < 50; i++) sko(g, (i * 97) % W, (i * 53) % 400, 2 + i % 3, 2 + i % 3, new Color(255, 255, 230, 120 + (int) (80 * Math.sin(uiClock * 2 + i))));
        double a = clamp(stT / 1.5, 0, 1);
        int al = (int) (255 * a);
        g.setColor(new Color(255, 214, 90, al));
        ctext(g, "TAPOS NA ANG KWENTO NI MANG DRIVER", W / 2, 150, font(Font.BOLD, 30), new Color(255, 214, 90, al));
        Font f = font(Font.ITALIC | Font.BOLD, 24);
        String msg = "Ang buhay ay hindi laging madali. Pero sa bawat pasada, bawat sakripisyo, at bawat araw na pinipili nating bumangon, may pag-asa sa panibagong simula.";
        g.setFont(f);
        List<String> ls = wrap(msg, pfm(g), 760);
        for (int i = 0; i < ls.size(); i++) ctext(g, ls.get(i), W / 2, 250 + i * 40, f, new Color(255, 244, 226, (int) (255 * clamp((stT - 1.2 - i * 0.4) / 0.8, 0, 1))));
        double b = clamp((stT - 4) / 1, 0, 1);
        int ba = (int) (255 * b);
        chip(g, W / 2 - 150, 430, 300, 28, "Natapos: " + chapsDone() + " / " + NCHAP + " kabanata", new Color(130, 240, 160, ba), 15);
        for (int i = 0; i < 3; i++) {
            Rectangle r = campEndBtn(i);
            gpanel(g, r.x, r.y, r.width, r.height, 22, i == stSel ? new Color(240, 180, 40, ba) : new Color(60, 24, 110, ba), i == stSel ? new Color(200, 120, 20, ba) : new Color(40, 10, 90, ba), new Color(255, 205, 80, ba));
            ctext(g, new String[]{"ULITIN ANG KWENTO", "PUMILI NG KABANATA", "MAIN MENU"}[i], r.x + r.width / 2, r.y + 32, font(Font.BOLD, 18), i == stSel ? new Color(60, 24, 20, ba) : new Color(255, 240, 210, ba));
        }
    }

    Rectangle campEndBtn(int i) { return new Rectangle(W / 2 - 190, 490 + i * 62, 380, 50); }

    void campEndAct(int i) {
        if (i == 0) { chapSel = 0; beginChapter(0); }
        else if (i == 1) { chapSel = 0; goState(State.CHAPSEL); }
        else goState(State.HUB);
    }

    // ================================================================ small helpers
    static double clamp(double v, double lo, double hi) { return Math.max(lo, Math.min(hi, v)); }
    static final Map<Integer, Font> FONTS = new HashMap<>();

    static Font font(int style, int size) {
        Integer key = style * 1000 + size;
        Font f = FONTS.get(key);
        if (f == null) { f = new Font("SansSerif", style, size); FONTS.put(key, f); }
        return f;
    }

    static void text(Graphics2D g, String s, int x, int y, Font f, Color c) {
        g.setFont(f);
        g.setColor(c);
        ds(g, s, x, y);
    }

    static void ctext(Graphics2D g, String s, int cx, int y, Font f, Color c) {
        g.setFont(f);
        g.setColor(c);
        ds(g, s, cx - pfm(g).stringWidth(s) / 2, y);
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

    // ================================================================ main
    static void setFullscreen(boolean on) {
        JFrame f = FRAME;
        if (f == null) return;
        GraphicsDevice gd = GraphicsEnvironment.getLocalGraphicsEnvironment().getDefaultScreenDevice();
        if (gd.getFullScreenWindow() != null) gd.setFullScreenWindow(null);
        // screen the window is currently on (falls back to the default screen)
        GraphicsConfiguration gc = f.isDisplayable() && f.getGraphicsConfiguration() != null
                ? f.getGraphicsConfiguration() : gd.getDefaultConfiguration();
        Rectangle b = gc.getBounds();
        f.dispose();
        f.setUndecorated(on);
        if (on) {
            // borderless window that covers the WHOLE monitor (taskbar included)
            f.setResizable(false);
            f.setExtendedState(JFrame.NORMAL);
            f.setBounds(b);
            f.setAlwaysOnTop(true);
            f.setVisible(true);
            f.setBounds(b);
            f.toFront();
        } else {
            f.setAlwaysOnTop(false);
            f.setResizable(true);
            f.pack();
            f.setLocationRelativeTo(null);
            f.setVisible(true);
        }
        FULL = on;
        f.revalidate();
        f.repaint();
        SwingUtilities.invokeLater(() -> {
            f.getContentPane().requestFocusInWindow();
            f.getContentPane().repaint();
        });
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

    // ================================================================ sunset title screen + main menu

    // ================================================================ embedded title/menu background (the supplied HD jeepney street art)

    /** the passenger sprite atlases (PNG, base64) - see PAX_ID for the order */
}
