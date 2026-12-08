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
 * DATA / STATE  - constants, enums, difficulty curve, story chapters, data classes and every game variable.
 * Change numbers (speeds, prices, colours lists, chapters) here.
 */
abstract class JeepneyData extends JPanel implements ActionListener, KeyListener, MouseListener, MouseMotionListener {
    // ---- hooks: implemented in a later file of the chain (JeepneyRush extends ... ), declared here so this layer can call them
    abstract Point2D.Double P(double relX, double z, double h);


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

    // ------------------------------------------------------------ game objects
    static class Waiting { int fare, style, wantKind = -1, disc, regular; boolean cheat; Color shirt, skin; String dest; }
    static class Shed { boolean left, hidden, waitReq, waitDone; double y, blockUntil; int kind; Color roof; Waiting waiter; List<Waiting> people = new ArrayList<>(); }
    static class Exiter { double x0, s0, t; Color shirt, skin; int style; boolean warned; }
    static class Ped { double x, off, v; int dir, style; Color shirt, skin; }
    static class Inter { double y, t, lastStop, xT; }
    static class Crosswalk { double y, prevBot, prevStop, t, spawnT; boolean cited; Inter in; List<Ped> peds = new ArrayList<>(); }
    static class XCar { Inter in; double x, v, off; int dir; Color c; }
    static class Gas { double y; boolean left; int kind; }   // kind: 0 = gas station, 1 = vulcanizing shop, 2 = karinderya
    static class Police { double x, y, t, stopT; int st, fine; String reason; }
    static class Spr { double z; Runnable draw; Spr(double z, Runnable d) { this.z = z; this.draw = d; } }
    static class Car { double x, y, v, vt, tx, lcT; int w, h, type, variant; Color c; boolean opp, brake, funeral; }
    static class Rider {
        int fare, style, st, wantKind = -1, latePen = 10, disc, regular;   // wantKind: shed type a tourist wants to get off at
        boolean cheat, wantOff, auto, cargo;                  // cargo: the 2nd seat taken up by a vendor's goods
        Color shirt, skin; String dest; Rider owner;
        double t, readyAt, total, offT, offLimit = 14;
        int req;                                              // passenger request (RQ_*)
        double reqT, reqD, reqGood, reqBad;
        boolean reqDone, reqFail;
    }
    static class FT { String s; double x, y, life; Color c; }
    static class Flyer { double x, y, vx, rot, life; Color shirt, skin; }

    // ------------------------------------------------------------ state
    State state = State.TITLE;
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
    // chase-camera boarding: the passengers walk up to the jeep, ask to ride (accept / decline), climb in and sit down
    static class Actor { Waiting w; Rider r; Color skin, shirt; int style, slot = -1; }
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
    javax.swing.Timer timer;

    // ================================================================ main loop
    volatile boolean tickPending;
    Thread loopThread;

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

    // ================================================================ discount fares
    // Students, senior citizens and PWD pay 20% less. The fare on the card is the regular one: work out the discount.
    static final String[] DISC_SHORT = {"", "ST", "SC", "PWD"};

    // ================================================================ route progress (minimap)
    static final double KM_PX = 9000;                  // how many pixels of road make one kilometre
    static final String[] LANDMARK = {"Hall", "Palengke", "Eskwela", "Simbahan", "Plaza", "TERMINAL"};
    int lap, termLap = -1;
    double lastPos;

    // ================================================================ road events
    // BAHA (flood): slow down or the engine dies.     ROADWORKS: one lane is closed, change lane.
    // AMBULANSYA: it comes up behind you, give way.   LIBING: a slow funeral convoy, do not honk.
    static final int EV_FLOOD = 0, EV_WORKS = 1, EV_AMBU = 2, EV_FUNERAL = 3;
    static final Color FUNERAL_COL = new Color(24, 24, 30);

    static class Ev {
        int type, lane;
        double y, x, t, half = 130;
        boolean failed, paid, inside;
        double[] cx, cy;          // roadworks cones (offset from the lane centre / from the work zone)
        boolean[] gone;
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

    static class Hazard {
        int type, dir, variant;
        double x, y, w, h, v, t, bx;
        boolean hit, gone, scared, counted;
        double[] ox, oy;                       // chickens: offset of every bird from the flock centre
    }

    final List<Hazard> hazards = new ArrayList<>();
    final boolean[] hzHinted = new boolean[NHZ];
    double hazT, hzGap;
    int hzType;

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

    // ================================================================ lifetime stats (driver licence)
    double lifeDist, lifeSecs;
    int lifePax, lifeEarned, lifeRuns, lifeWins, lifeTickets, lifeFines, lifeCrashes, lifeReqOk, lifeReqFail, lifeHazHit, lifeDodged, lifeAnimals;
    int licNo;
    long licSince;

    // ================================================================ licence demerits + traffic school
    // Tickets and reckless driving add demerit points. At 12 the licence is suspended: the run ends and the next
    // run is TRAFFIC SCHOOL (the short beginner route, any citation fails it). A clean win removes 2 points.
    static final int DEMERIT_MAX = 12;
    int demerits, runDemerits, lifeDemerits, lifeSuspensions, pendingEnd;      // pendingEnd: 1 = just suspended, 2 = failed school
    boolean licSuspended, school, schoolPassed, schoolFailed;
    String runNote = "", resultTitle = "";

    static int ticketPts(int fine) { return fine <= 60 ? 1 : fine <= 120 ? 2 : 3; }

    // ================================================================ vehicle trouble: flat tyre + overheating
    double flatT, heat, overheatT;
    boolean heatWarned;

    /** small status chips on the right of the HUD; returns the y where the next panel can start */
    // ================================================================ new hazards: drawing
    static boolean isCrosser(int t) { return t == HZ_DOG || t == HZ_CHICKS || t == HZ_CARABAO; }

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
    static String sg(int v) { return (v >= 0 ? "+" : "") + v; }

    // ---------------------------------------------------------------- roadside shop scene (vulcanizing / karinderya)
    static final String[] SHOP_TITLE = {"", "VULCANIZING NI MANG TONYO", "KARINDERYA NI ATE LUZ"};
    static final String[][] SHOP_NAME = {{}, {"Patch ang gulong", "Palamigin ang makina", "Tune-up + palit-langis"}, {"Kape + pandesal", "Lugaw na may itlog", "Silog meal (turo-turo)"}};
    static final String[][] SHOP_DESC = {{}, {"Ayusin ang flat tyre", "Tubig at pahinga para sa makina", "Mas bihira ang sira sa loob ng 90 segundo"}, {"+15 energy", "+30 energy", "+65 energy"}};
    static final int[][] SHOP_BASE = {{}, {40, 30, 80}, {20, 35, 70}};
    static final int[] MEAL_GAIN = {15, 30, 65};

    // ---------------------------------------------------------------- HOME (after the shift)
    static class Dil {
        String q, a, b;
        int costA, costB, beaA, misA, beaB, misB, debtA, debtB;
        boolean needDebt;
        Dil(String q, String a, int costA, int beaA, int misA, int debtA, String b, int costB, int beaB, int misB, int debtB, boolean needDebt) {
            this.q = q; this.a = a; this.costA = costA; this.beaA = beaA; this.misA = misA; this.debtA = debtA;
            this.b = b; this.costB = costB; this.beaB = beaB; this.misB = misB; this.debtB = debtB; this.needDebt = needDebt;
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
    boolean colorBlind, shakeOn = true;
    State settingsFrom = State.MAINMENU;
    int setSel;
    static final int NSET = 7;
    static final String[] SET_LABEL = {"MUSIC VOLUME", "SOUND EFFECTS VOLUME", "RADIO BROADCASTS", "COLORBLIND TRAFFIC LIGHTS", "SCREEN SHAKE", "MUTE ALL SOUND", "FULL SCREEN"};
    static final String[] SET_DESC = {"Background music", "Engine, horns, coins, voices and ambience",
            "Traffic news, weather and DJ banter between stops  (R in game)", "Adds shapes to the lamps:  X = stop,  ! = slow,  tick = go",
            "Camera shake on crashes and potholes", "Silences everything  (M in game)", "Fill the whole screen instead of a window  (F11 anywhere)"};

    // ================================================================ terminal + barker (dispatcher)
    static class Term {
        double y;
        boolean used;
        final int[] pj = new int[4];     // colours of the jeepneys parked in the bays
    }

    final List<Waiting> tQueue = new ArrayList<>();
    Term curTerm;
    int tAhead, tBoarded;
    double tClock, tBoardT, tArriveT, tAheadT, tLineT, tWait;
    boolean tHang, tFull;
    String tLine = "";
    static final String[] BARKER = {"Bayan, bayan, bayan! Isa pa!", "Dalawa pa! Dalawa pa po!", "Usog lang po sa dulo, may upuan pa!",
            "Palengke, plaza, bayan! Sakay na!", "Tuloy-tuloy po, wag mahiya!"};

    // ---------------------------------------------------------------- passenger variety
    // ESTUDYANTE  cheaper fare (-P10), always arrives in a group
    // EMPLEYADO   pays +P10 but is in a hurry: tip for a quick drop-off, -P20 if you pass their stop
    // MAMIMILI    the baseline passenger
    // TURISTA     wants a specific kind of stop; the right one pays a P20 tip
    // TINDERO     goods take 2 seats (+P10 cargo fee)
    final boolean[] hinted = new boolean[8];
    double wrongT;

    static String pickOf(Random r, String... a) { return a[r.nextInt(a.length)]; }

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
    int accTab;

    // ================================================================ driver licence (lifetime stats)
    static final String[] RANK_NAME = {"Rookie Driver", "Barangay Driver", "Veteran Driver", "King of the Road", "Legend of the Road"};
    static final int[] RANK_PTS = {0, 60, 200, 500, 1000};
    static final String[] STAMP_NAME = {"First Trip", "100 Passengers", "50 Kilometers", "Reliable", "Pothole Dodger", "Clean Record"};
    static final String[] STAMP_DESC = {"Finish 1 run", "Carry 100 riders", "Drive 50 km", "Fulfil 10 requests", "Avoid 25 hazards", "5 runs, no citations"};


    static final Color[] TARPS = {new Color(220, 70, 60), new Color(244, 196, 60), new Color(60, 170, 170), new Color(238, 140, 60),
            new Color(70, 120, 200), new Color(100, 170, 90), new Color(226, 100, 140)};
    static final String[] STORE_SIGNS = {"SARI-SARI STORE", "TINDAHAN", "CARINDERIA", "PANADERIA", "LOMIHAN", "HALO-HALO", "PALUTO"};
    int ambScn = -9;


    // ---------------------------------------------------------------- Filipino everyday characters
    static final int ST_STUDENT = 3, ST_OFFICE = 4, ST_MARKET = 5, ST_TOURIST = 6, ST_VENDOR = 7;
    static final String[] ARCH_NAME = {"", "", "Pulis", "Estudyante", "Empleyado", "Mamimili", "Turista", "Tindero"};
    static final String[] SHED_NAME = {"WAITING SHED", "SARI-SARI STORE", "PALENGKE", "SULOK / BAHAY"};

    static int pickArch(Random r) {
        int v = r.nextInt(100);
        return v < 28 ? ST_STUDENT : v < 52 ? ST_OFFICE : v < 72 ? ST_MARKET : v < 84 ? ST_TOURIST : ST_VENDOR;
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

    // ---------------------------------------------------------------- first-person scene drawing
    static double lerp(double a, double b, double t) { return a + (b - a) * t; }
    static double ease(double p) { p = clamp(p, 0, 1); return p * p * (3 - 2 * p); }

    /** Front-facing person for the first-person scene. */
    static final Color[] PANTS = {new Color(48, 60, 100), new Color(74, 74, 82), new Color(104, 86, 64), new Color(40, 40, 48)};



    /** Detailed, shaded person (close-ups); distant people fall back to the light version. */
    // ---------------------------------------------------------------- editorial vector people
    // Tall adult proportions (about 7.5 heads), tapered limbs, shaded side, thin tinted outline.
    // Print style (halftone dots + slippers) is used for the street vendors and market people.
    boolean figLod;
    static final Color[] HAIRS = {new Color(34, 28, 32), new Color(34, 28, 32), new Color(72, 46, 36), new Color(108, 70, 44)};

    // ================================================================ passenger sprites (hand-built art, atlases live in PaxData)
    // Each atlas is 12 frames x 4 layer rows (static, skin, shirt, hair). Skin / shirt / hair rows are grey and get tinted per passenger.
    static final String[] PAX_ID = {"estudyante_girl", "estudyante_boy", "empleyado_man", "empleyado_woman", "mamimili_woman", "mamimili_uncle", "mamimili_elder", "turista_man", "turista_woman", "tindero"};
    static final int PAX_NF = 12, PX_IDLE0 = 0, PX_IDLE1 = 1, PX_WALK = 2, PX_WALKF = 6, PX_SIT = 10, PX_SITNL = 11;
    static final double PAX_RES = 1.8;                                   // atlas pixels per drawing unit
    static final int PAX_FW = 216, PAX_FH = 324, PAX_FOOT_X = 108, PAX_FOOT_Y = 302;
    static final boolean[] PAX_TINT_SHIRT = {false, false, true, true, true, true, true, true, true, true};
    static final int[] PAX_DEF_SHIRT = {16316666, 16316666, 7247565, 12870276, 9866314, 9847392, 15504986, 3975344, 16761926, 4621000};
    static final boolean[] PAX_GRAY_HAIR = {false, false, false, false, false, true, true, false, false, false};
    final boolean[] paxTried = new boolean[PAX_ID.length];

    // ================================================================ NPC illustration (cached sprites)
    // Every character is painted once into a small sprite (soft gradients, clean outline, simple face) and then re-used,
    // so even a crowded street costs a handful of drawImage calls instead of hundreds of shape fills.
    static final int NPC_W = 150, NPC_H = 250, NPC_OX = 75, NPC_OY = 238;
    final Map<Long, BufferedImage> npcCache = new HashMap<>();

    // ================================================================ soft passenger dialogue card
    static final String[] NAMES_F = {"Liza", "Joy", "Aling Nena", "Bea", "Ate Cathy", "Lola Remy", "Angel", "Maricel", "Nanay Fe", "Trixie"};
    static final String[] NAMES_M = {"Marco", "Ramon", "Mang Totoy", "Carlo", "Kuya Ben", "JM", "Rico", "Lolo Islaw", "Paolo", "Tatay Dodong"};

    // ---------------------------------------------------------------- Manibela UI theme (palette sampled from the supplied design)
    static final Color UI_NAVY = new Color(0x253859), UI_NAVY_D = new Color(0x1B2942), UI_NAVY_L = new Color(0x34507F),
            UI_CREAM = new Color(0xFFFCF1), UI_SKY = new Color(0xDDEBF8), UI_YEL = new Color(0xF3C430),
            UI_RED = new Color(0xC63E28), UI_RED_D = new Color(0x7A2B1D), UI_BLUE = new Color(0x2A70B6), UI_PILL = new Color(0x2A3E5F);
    static String uiFamily;
    static final Map<Integer, Font> UIF = new HashMap<>();

    static final Map<String, Shape> UI_SHAPES = new HashMap<>();

    final Map<Long, BufferedImage> panelCache = new HashMap<>();

    static final String[][] MODE_INFO = {
            {"STORY", "Ang buhay ni Mang Driver:", "10 chapters of one journey,", "from home to a new start."},
            {"ENDLESS", "Last as long as you can.", "Traffic gets heavier", "the farther you go"},
            {"RUSH HOUR", "Heavy traffic + surge", "fares x1.5. Beat the", "clock: earn P700!"}};

    // ---------------------------------------------------------------- payment view: seen through the driver's eyes
    // The fare box floats right in front of the driver, the money lies on the dash tray to his right,
    // and the passenger only shows up as an arm reaching in from the right / a hanging speech sign.
    static final int PAYBOX_X = 292, PAYBOX_Y = 86, PAYBOX_W = 412, PAYBOX_H = 330;
    static final double PAY_HSX = W + 70, PAY_HSY = 330, PAY_HEX = 905, PAY_HEY = 478;

    // ---------------------------------------------------------------- first-person driving view
    // true pinhole camera at the driver's eyes: horizon POV_HY, focal length POV_F, eye height POV_EYE (world px)
    // (instance fields: the same pinhole drives the cockpit view and the 2.5D chase camera behind the jeep)
    int POV_HY = 262;
    double POV_F = 560, POV_EYE = 58, POV_LAT = 1.0, POV_CAM = 14, POV_DRV = 12;
    boolean cockpit;                 // pov && cockpit = driver's seat, pov && !cockpit = chase camera, !pov = original top-down
    double camJx = 620, camT;

    // Only three driving views: semi top-back chase, driver's-seat first person, and top-down.
    // 0 = rear chase, 1 = inside jeep (driver POV), 2 = top-down.
    int camView = 0;
    //                                  HY   EYE  CAM    F
    static final double[][] RIGS = {{226, 118, -232, 560}, {238, 92, -168, 600}, {206, 200, -372, 520}, {252, 74, -128, 640}};
    final double[] rig = {226, 118, -232, 560};
    static final double[] SCENE_RIG = {214, 168, -310, 540};

    // ================================================================ 2.5D chase camera
    // Soft, warm, cartoon Filipino neighbourhood. Everything is projected through the same pinhole as the cockpit view,
    // so the game logic (lanes, z-distances, collisions) is untouched - only the way it is drawn changes.
    static final Color[] BPAL = {new Color(246, 200, 120), new Color(238, 146, 124), new Color(158, 208, 192), new Color(244, 228, 196),
            new Color(164, 196, 232), new Color(236, 178, 196), new Color(206, 156, 114), new Color(196, 178, 226), new Color(250, 222, 140)};
    static final Color[] AWN = {new Color(226, 70, 62), new Color(60, 128, 200), new Color(60, 160, 100), new Color(240, 160, 50)};
    static final Color[] ROOFC = {new Color(196, 96, 70), new Color(70, 140, 150), new Color(120, 130, 90), new Color(150, 80, 80)};
    int skyScn = -9, skyW;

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

    static final Graphics2D SCRATCH = new BufferedImage(1, 1, BufferedImage.TYPE_INT_RGB).createGraphics();

    // ================================================================ STORY MODE: chapters
    // "Isang Araw ng Tsuper" told in six chapters. Each chapter = cutscene -> a drive with its own weather and
    // featured passenger type -> cutscene. Chapter 1 opens with the interactive morning at home.
    static final String KID = "Bea", WIFE = "Lorna", ME = "Mang Driver", BEA = "Bea", MIGO = "Migo";
    static final int NCHAP = 10;

    static class Cast {
        final String name;
        final int kind, hair;          // kind: 0 man, 1 woman, 2 child
        final Color skin, shirt, pants;
        Cast(String name, int kind, Color skin, Color shirt, Color pants, int hair) {
            this.name = name; this.kind = kind; this.skin = skin; this.shirt = shirt; this.pants = pants; this.hair = hair;
        }
    }

    /** one cinematic shot: backdrop, light mood, camera move, close-up prop, ambience, up to two speakers and their lines */
    static class Sc {
        final int bg, mood, cam, prop, snd;
        final Cast a, b;
        final String[] lines;
        Sc(int bg, int mood, int cam, int prop, int snd, Cast a, Cast b, String[] lines) {
            this.bg = bg; this.mood = mood; this.cam = cam; this.prop = prop; this.snd = snd; this.a = a; this.b = b; this.lines = lines;
        }
    }

    static Sc S(int bg, int mood, int cam, int prop, int snd, Cast a, Cast b, String... lines) { return new Sc(bg, mood, cam, prop, snd, a, b, lines); }

    // objective kinds
    static final int O_BOARD = 0, O_PAID = 1, O_MONEY = 2, O_DIST = 3, O_STOP = 4, O_TEST = 5, O_FUEL = 6, O_STYLE = 7, O_DISC = 8;

    static class Obj {
        final String txt; final int type, n, a;
        Obj(String txt, int type, int n, int a) { this.txt = txt; this.type = type; this.n = n; this.a = a; }
    }

    static Obj O(String t, int type, int n) { return new Obj(t, type, n, 0); }
    static Obj O(String t, int type, int n, int a) { return new Obj(t, type, n, a); }

    /** A stage of a chapter. It ends when every objective is done; then the cinematic in `after` plays and the next stage starts. */
    static class Phase {
        final String note; final boolean noPax, stall; final double cap; final Obj[] objs; final Sc[] after;
        Phase(String note, boolean noPax, boolean stall, double cap, Obj[] objs, Sc[] after) {
            this.note = note; this.noPax = noPax; this.stall = stall; this.cap = cap; this.objs = objs; this.after = after;
        }
    }

    static Phase P(String note, boolean noPax, boolean stall, double cap, Obj[] objs, Sc... after) { return new Phase(note, noPax, stall, cap, objs, after); }
    static Obj[] OB(Obj... o) { return o; }
    static class Chapter {
        final String title, place, blurb;
        int lvl, cond, scn, feat, target, time, thumb, mood;
        boolean noBills, bonus;
        double fuel0 = 1;
        Sc[] pre = new Sc[0], win = new Sc[0];
        Phase[] ph = new Phase[0];
        Chapter(String title, String place, String blurb) { this.title = title; this.place = place; this.blurb = blurb; }
        Chapter lv(int lvl, int cond, int scn, int feat) { this.lvl = lvl; this.cond = cond; this.scn = scn; this.feat = feat; return this; }
        Chapter goal(int target, int time) { this.target = target; this.time = time; return this; }
        Chapter art(int bg, int mood) { this.thumb = bg; this.mood = mood; return this; }
        Chapter pre(Sc... s) { this.pre = s; return this; }
        Chapter win(Sc... s) { this.win = s; return this; }
        Chapter phases(Phase... p) { this.ph = p; return this; }
        Chapter free() { this.noBills = true; return this; }
        Chapter bonus() { this.bonus = true; return this; }
        Chapter fuel(double f) { this.fuel0 = f; return this; }
    }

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

    // ---------------------------------------------------------------- cinematic player
    Runnable stChainEnd;
    int stProp, stMood, stCam, stSnd;
    double stAmbT;

    // ---------------------------------------------------------------- campaign run state (objectives)
    int cPhase, runBoarded, runPaid, refuels;
    double cPhaseScroll, cTestT, rallyT;
    boolean cStall, cAdv;
    final boolean[] cLatch = new boolean[10];
    final int[] runStyle = new int[10], runDisc = new int[5];
    final boolean[] runSaid = new boolean[12];
    int prevView = -1;

    static final String[] SAY_BOARD = {"", "", "", "Kuya, sa school po!", "Sa may office po, kuya.", "Driver, sa palengke po!", "Kuya, saan po ang hintuan sa plaza?", "Driver, dahan-dahan lang po. Marami akong dala."};

    // ================================================================ chapter map: a winding road with one stop per chapter
    static final int MAP_X = 30, MAP_Y = 236, MAP_W = 940, MAP_H = 322;
    /** road control points in map coordinates (the road runs through every one of them) */
    static final double[][] MAP_PTS = {
        {30, 300}, {70, 262}, {240, 218}, {410, 268}, {580, 222}, {750, 262}, {884, 236}, {908, 166}, {860, 112},
        {770, 96}, {600, 130}, {430, 84}, {260, 124}, {110, 84}, {30, 58}};
    static final int[] CH_IDX = {1, 2, 3, 4, 5, 9, 10, 11, 12, 13};
    double[][] cmPoly;
    double[] cmLen;
    int[] cmNode;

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

    // ---------------------------------------------------------------- story drawing (VECTOR STYLE)
    // Clean flat shapes, no outlines, soft gradient shading, gentle drop shadows, simple geometric forms.
    static final Color INK = new Color(40, 44, 66);
    static final Color CREAM = new Color(250, 247, 238);

    // ================================================================ small helpers
    static double clamp(double v, double lo, double hi) { return Math.max(lo, Math.min(hi, v)); }
    static final Map<Integer, Font> FONTS = new HashMap<>();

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
}
