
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
