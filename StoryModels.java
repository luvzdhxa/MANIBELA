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

/** story-mode data holders: cast, scenes, objectives, phases and chapters */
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
