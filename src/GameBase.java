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

abstract class GameBase extends JPanel implements ActionListener, KeyListener, MouseListener, MouseMotionListener {


    // ------------------------------------------------------------ layout
    static final int W = 1000, H = 720, HUD_W = 0, WORLD_DX = 120, STAGE_X = 120;
    static final int ROAD_L = 380, ROAD_R = 860, LANE_W = 120;
    static final int CURB_L = 355, CURB_R = 885;
    static final int JEEP_Y = H - 160;
    static final int[] LANE_X = {440, 560, 680, 800};
    static final double MAX_SPEED = 9.0, PICKUP_SPEED = 5.5;
    static final float SR = 22050f;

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
    final SunsetMenu sunset = new SunsetMenu("Manibela", "Sakay na, kabayan!");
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

    // ================================================================ vehicle trouble: flat tyre + overheating
    double flatT, heat, overheatT;
    boolean heatWarned;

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

    // ---------------------------------------------------------------- roadside shop scene (vulcanizing / karinderya)
    static final String[] SHOP_TITLE = {"", "VULCANIZING NI MANG TONYO", "KARINDERYA NI ATE LUZ"};
    static final String[][] SHOP_NAME = {{}, {"Patch ang gulong", "Palamigin ang makina", "Tune-up + palit-langis"}, {"Kape + pandesal", "Lugaw na may itlog", "Silog meal (turo-turo)"}};
    static final String[][] SHOP_DESC = {{}, {"Ayusin ang flat tyre", "Tubig at pahinga para sa makina", "Mas bihira ang sira sa loob ng 90 segundo"}, {"+15 energy", "+30 energy", "+65 energy"}};
    static final int[][] SHOP_BASE = {{}, {40, 30, 80}, {20, 35, 70}};
    static final int[] MEAL_GAIN = {15, 30, 65};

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
    boolean acBadges;                                // PROFILE screen: showing the badge wall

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

    // ================================================================ driver licence (lifetime stats)
    static final String[] RANK_NAME = {"Rookie Driver", "Barangay Driver", "Veteran Driver", "King of the Road", "Legend of the Road"};
    static final int[] RANK_PTS = {0, 60, 200, 500, 1000};
    static final String[] STAMP_NAME = {"First Trip", "100 Passengers", "50 Kilometers", "Reliable", "Pothole Dodger", "Clean Record"};
    static final String[] STAMP_DESC = {"Finish 1 run", "Carry 100 riders", "Drive 50 km", "Fulfil 10 requests", "Avoid 25 hazards", "5 runs, no citations"};


    static final Color[] TARPS = {new Color(220, 70, 60), new Color(244, 196, 60), new Color(60, 170, 170), new Color(238, 140, 60),
            new Color(70, 120, 200), new Color(100, 170, 90), new Color(226, 100, 140)};
    static final String[] STORE_SIGNS = {"SARI-SARI STORE", "TINDAHAN", "CARINDERIA", "PANADERIA", "LOMIHAN", "HALO-HALO", "PALUTO"};

    /** Time-of-day tint plus a soft vignette. */
    BufferedImage ambImg;
    int ambScn = -9;


    // ---------------------------------------------------------------- Filipino everyday characters
    static final int ST_STUDENT = 3, ST_OFFICE = 4, ST_MARKET = 5, ST_TOURIST = 6, ST_VENDOR = 7;
    static final String[] ARCH_NAME = {"", "", "Pulis", "Estudyante", "Empleyado", "Mamimili", "Turista", "Tindero"};
    static final String[] SHED_NAME = {"WAITING SHED", "SARI-SARI STORE", "PALENGKE", "SULOK / BAHAY"};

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
    final BufferedImage[] paxAtlas = new BufferedImage[PAX_ID.length];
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
    static final double PAY_HSX = W + 70, PAY_HSY = 330, PAY_HEX = 905, PAY_HEY = 478;   // hand: off-screen start / the tray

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
    static final double[] SCENE_RIG = {214, 168, -310, 540};   // zoomed-out shot: the whole jeep, the stop and the passengers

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

    // objective kinds
    static final int O_BOARD = 0, O_PAID = 1, O_MONEY = 2, O_DIST = 3, O_STOP = 4, O_TEST = 5, O_FUEL = 6, O_STYLE = 7, O_DISC = 8;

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

    final BufferedImage[] chapThumb = new BufferedImage[NCHAP];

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
    static final Map<Integer, Font> FONTS = new HashMap<>();
    static final double[] F_A = {800, 1150, 2800}, F_O = {500, 900, 2800}, F_I = {300, 2300, 3000}, F_R = {450, 1300, 2400}, F_B = {300, 800, 2400};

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

    static int round5(double v) { return Math.max(5, (int) (Math.round(v / 5.0) * 5)); }

    static int ticketPts(int fine) { return fine <= 60 ? 1 : fine <= 120 ? 2 : 3; }

    static Color demeritColor(int d) {
        return d >= 10 ? new Color(235, 70, 60) : d >= 7 ? new Color(245, 160, 50) : d >= 4 ? new Color(245, 215, 70) : new Color(110, 220, 130);
    }

    /** small status chips on the right of the HUD; returns the y where the next panel can start */
    // ================================================================ new hazards: drawing
    static boolean isCrosser(int t) { return t == HZ_DOG || t == HZ_CHICKS || t == HZ_CARABAO; }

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
    static String sg(int v) { return (v >= 0 ? "+" : "") + v; }

    static Color stopCol(int kind, int which) {
        Color[][] c = {{new Color(215, 40, 40), new Color(250, 200, 40)}, {new Color(40, 110, 200), new Color(255, 150, 40)}, {new Color(60, 160, 80), new Color(250, 250, 250)}};
        return c[kind][which];
    }

    // ---------------------------------------------------------------- storage helpers
    static java.util.prefs.Preferences prefsRoot() { return java.util.prefs.Preferences.userNodeForPackage(JeepneyRush.class); }
    static java.util.prefs.Preferences acRoot() { return prefsRoot().node("accounts"); }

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

    static String pickOf(Random r, String... a) { return a[r.nextInt(a.length)]; }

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


    // ---------------------------------------------------------------- shared UI helpers
    static Color tint(Color c, double f) {
        return new Color(Math.min(255, (int) (c.getRed() * f)), Math.min(255, (int) (c.getGreen() * f)), Math.min(255, (int) (c.getBlue() * f)), c.getAlpha());
    }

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

    static Color condColor(int c) {
        switch (c) {
            case C_RAIN: return new Color(120, 190, 255);
            case C_FOG: return new Color(205, 210, 220);
            case C_NIGHT: return new Color(170, 150, 255);
            case C_STORM: return new Color(255, 215, 90);
            default: return new Color(150, 235, 160);
        }
    }

    static Color billColor(int d) {
        return d == 20 ? new Color(240, 150, 96) : d == 50 ? new Color(232, 104, 100) : d == 100 ? new Color(150, 112, 200)
                : d == 200 ? new Color(140, 202, 112) : d == 500 ? new Color(250, 196, 70) : new Color(112, 152, 214);
    }

    static Color mix(Color a, Color b, double t) {
        t = t < 0 ? 0 : Math.min(t, 1);
        return new Color((int) (a.getRed() + (b.getRed() - a.getRed()) * t), (int) (a.getGreen() + (b.getGreen() - a.getGreen()) * t),
                (int) (a.getBlue() + (b.getBlue() - a.getBlue()) * t));
    }

    /** which way a walker faces on screen: sideways if the move is mostly across, otherwise toward/away (0) */
    static int faceOf(double dx, double dz) { return Math.abs(dx) > 0.8 * Math.abs(dz) ? (dx > 0 ? 1 : -1) : 0; }   // kind 0 = hidden, 1 = on the ground, 2 = climbing in/out (bust), 3 = seated

    static double ease3(double t) { t = Math.max(0, Math.min(1, t)); return t * t * (3 - 2 * t); }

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

    static Paint texAt(BufferedImage im, int ax, int ay) {
        return new TexturePaint(im, new Rectangle(ax, ay, im.getWidth(), im.getHeight()));
    }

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

    static Sc S(int bg, int mood, int cam, int prop, int snd, Cast a, Cast b, String... lines) { return new Sc(bg, mood, cam, prop, snd, a, b, lines); }

    static Obj O(String t, int type, int n) { return new Obj(t, type, n, 0); }
    static Obj O(String t, int type, int n, int a) { return new Obj(t, type, n, a); }

    static Phase P(String note, boolean noPax, boolean stall, double cap, Obj[] objs, Sc... after) { return new Phase(note, noPax, stall, cap, objs, after); }
    static Obj[] OB(Obj... o) { return o; }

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

    static int fitSize(String s, int size, int maxW) { while (size > 11 && pxWidth(s, size) > maxW) size--; return size; }

    static Color stMix(Color a, Color b, double t) {
        t = clamp(t, 0, 1);
        return new Color((int) lerp(a.getRed(), b.getRed(), t), (int) lerp(a.getGreen(), b.getGreen(), t), (int) lerp(a.getBlue(), b.getBlue(), t));
    }

    static Color cm(int mood, Color... c) { return c[Math.min(mood, c.length - 1)]; }

    // ================================================================ small helpers
    static double clamp(double v, double lo, double hi) { return Math.max(lo, Math.min(hi, v)); }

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
