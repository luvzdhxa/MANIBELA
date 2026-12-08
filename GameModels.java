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

/** small data holders used by the game (passengers, road objects, story chapters, etc.) */
// ------------------------------------------------------------ game objects
class Waiting { int fare, style, wantKind = -1, disc, regular; boolean cheat; Color shirt, skin; String dest; }

class Shed { boolean left, hidden, waitReq, waitDone; double y, blockUntil; int kind; Color roof; Waiting waiter; List<Waiting> people = new ArrayList<>(); }

class Exiter { double x0, s0, t; Color shirt, skin; int style; boolean warned; }

class Ped { double x, off, v; int dir, style; Color shirt, skin; }

class Inter { double y, t, lastStop, xT; }

class Crosswalk { double y, prevBot, prevStop, t, spawnT; boolean cited; Inter in; List<Ped> peds = new ArrayList<>(); }

class XCar { Inter in; double x, v, off; int dir; Color c; }

class Gas { double y; boolean left; int kind; }   // kind: 0 = gas station, 1 = vulcanizing shop, 2 = karinderya

class Police { double x, y, t, stopT; int st, fine; String reason; }

class Spr { double z; Runnable draw; Spr(double z, Runnable d) { this.z = z; this.draw = d; } }

class Car { double x, y, v, vt, tx, lcT; int w, h, type, variant; Color c; boolean opp, brake, funeral; }

class Rider {
    int fare, style, st, wantKind = -1, latePen = 10, disc, regular;   // wantKind: shed type a tourist wants to get off at
    boolean cheat, wantOff, auto, cargo;                  // cargo: the 2nd seat taken up by a vendor's goods
    Color shirt, skin; String dest; Rider owner;
    double t, readyAt, total, offT, offLimit = 14;
    int req;                                              // passenger request (RQ_*)
    double reqT, reqD, reqGood, reqBad;
    boolean reqDone, reqFail;
}

class FT { String s; double x, y, life; Color c; }

class Flyer { double x, y, vx, rot, life; Color shirt, skin; }

// chase-camera boarding: the passengers walk up to the jeep, ask to ride (accept / decline), climb in and sit down
class Actor { Waiting w; Rider r; Color skin, shirt; int style, slot = -1; }

class Ev {
    int type, lane;
    double y, x, t, half = 130;
    boolean failed, paid, inside;
    double[] cx, cy;          // roadworks cones (offset from the lane centre / from the work zone)
    boolean[] gone;
}

class Hazard {
    int type, dir, variant;
    double x, y, w, h, v, t, bx;
    boolean hit, gone, scared, counted;
    double[] ox, oy;                       // chickens: offset of every bird from the flock centre
}

// ---------------------------------------------------------------- HOME (after the shift)
class Dil {
    String q, a, b;
    int costA, costB, beaA, misA, beaB, misB, debtA, debtB;
    boolean needDebt;
    Dil(String q, String a, int costA, int beaA, int misA, int debtA, String b, int costB, int beaB, int misB, int debtB, boolean needDebt) {
        this.q = q; this.a = a; this.costA = costA; this.beaA = beaA; this.misA = misA; this.debtA = debtA;
        this.b = b; this.costB = costB; this.beaB = beaB; this.misB = misB; this.debtB = debtB; this.needDebt = needDebt;
    }
}

/** One text box of the login / register / edit forms. kind: 0 = username, 1 = password, 2 = display name. */
final class AcField {
    final String label;
    final int kind, max;
    final StringBuilder v = new StringBuilder();
    AcField(String label, int kind, int max) { this.label = label; this.kind = kind; this.max = max; }
}

class Term {
    double y;
    boolean used;
    final int[] pj = new int[4];     // colours of the jeepneys parked in the bays
}

class MSpr { final double t; final Runnable r; MSpr(double t, Runnable r) { this.t = t; this.r = r; } }

class APose { double x, z, h; int kind; boolean walking; int face; }

/** Small FontMetrics wrapper used for text layout. */
class PxFM {
    final FontMetrics fm;
    PxFM(Graphics2D g) { fm = g.getFontMetrics(); }
    int stringWidth(String t) { return fm.stringWidth(t); }
    int getHeight() { return fm.getHeight(); }
}

class Cast {
    final String name;
    final int kind, hair;          // kind: 0 man, 1 woman, 2 child
    final Color skin, shirt, pants;
    Cast(String name, int kind, Color skin, Color shirt, Color pants, int hair) {
        this.name = name; this.kind = kind; this.skin = skin; this.shirt = shirt; this.pants = pants; this.hair = hair;
    }
}

/** one cinematic shot: backdrop, light mood, camera move, close-up prop, ambience, up to two speakers and their lines */
class Sc {
    final int bg, mood, cam, prop, snd;
    final Cast a, b;
    final String[] lines;
    Sc(int bg, int mood, int cam, int prop, int snd, Cast a, Cast b, String[] lines) {
        this.bg = bg; this.mood = mood; this.cam = cam; this.prop = prop; this.snd = snd; this.a = a; this.b = b; this.lines = lines;
    }
}

class Obj {
    final String txt; final int type, n, a;
    Obj(String txt, int type, int n, int a) { this.txt = txt; this.type = type; this.n = n; this.a = a; }
}

/** A stage of a chapter. It ends when every objective is done; then the cinematic in `after` plays and the next stage starts. */
class Phase {
    final String note; final boolean noPax, stall; final double cap; final Obj[] objs; final Sc[] after;
    Phase(String note, boolean noPax, boolean stall, double cap, Obj[] objs, Sc[] after) {
        this.note = note; this.noPax = noPax; this.stall = stall; this.cap = cap; this.objs = objs; this.after = after;
    }
}

class Chapter {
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

// ---- tiny formant voice synth for the "Para po!" and "Bayad po!" calls
class Seg {
    char kind; double[] f; double dur, amp, p0, p1;
    Seg(char kind, double[] f, double dur, double amp, double p0, double p1) { this.kind = kind; this.f = f; this.dur = dur; this.amp = amp; this.p0 = p0; this.p1 = p1; }
}
