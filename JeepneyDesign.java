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
 * DESIGN / STYLE  - everything that is drawn: UI theme, HUD, menus, jeep, people, road, scenes, story art.
 * Edit visuals here.
 */
abstract class JeepneyDesign extends JeepneyAudio {
    // ---- hooks: implemented in a later file of the chain (JeepneyRush extends ... ), declared here so this layer can call them
    abstract double maxSpeed();
    abstract int bestFor();
    abstract int target();
    abstract double roadShift(double y);
    abstract int light(Inter in);
    abstract int cwLight(Crosswalk cw);
    abstract int pedSig(Crosswalk cw);
    abstract void hit(double ox, String text);
    abstract boolean hasExpenses();
    abstract int expensesTotal();
    abstract String discSay();
    abstract int jeepLane();
    abstract Ev ambulance();
    abstract double lifeKm();
    abstract double gasPrice();
    abstract int famMood();
    abstract double startEnergy();
    abstract int shopCost(int kind, int i);
    abstract boolean shopUseful(int kind, int i);
    abstract boolean achOn(int i);
    abstract int achCount();
    abstract int achGoal(int i);
    abstract int achCur(int i);
    abstract boolean setOn(int i);
    abstract Term nearestTerminal();
    abstract int trayTotal();
    abstract Shed nearestShed();
    abstract Gas nearestGas();
    abstract double preDur();
    abstract double postDur();
    abstract boolean accOwned(int c, int i);
    abstract int rankPts();
    abstract int rankIdx();
    abstract boolean stampOn(int i);
    abstract int paxChar(int st, Color skin, Color shirt);
    abstract String passName(Rider r);
    abstract String modeTitle();
    abstract String upEffect(int i);
    abstract boolean chase();
    abstract double zMin();
    abstract void setCam();
    abstract boolean chapUnlocked(int i);
    abstract int chapFurthest();
    abstract int chapsDone();
    abstract void buildChapMap();
    abstract boolean stTalker(String name);

    final SunsetMenu sunset = new SunsetMenu("Manibela", "Sakay na, kabayan!");

    Rectangle optRect(int i, int n) {
        int ph = 230 + n * 48 + 24;
        int py = (H - ph) / 2;
        return new Rectangle(W / 2 - 200, py + 230 + i * 48, 400, 40);
    }

    void drawTransition(Graphics2D g) {
        if (transPhase == 0) return;
        double a = transPhase == 1 ? transT / TR : 1 - transT / TR;
        a = clamp(a, 0, 1);
        g.setColor(new Color(0, 0, 0, (int) (255 * a)));
        g.fillRect(0, 0, W, H);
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

    static Color demeritColor(int d) {
        return d >= 10 ? new Color(235, 70, 60) : d >= 7 ? new Color(245, 160, 50) : d >= 4 ? new Color(245, 215, 70) : new Color(110, 220, 130);
    }

    void chip(Graphics2D g, int x, int y, int w, String label, double frac, Color c) {
        panel(g, x, y, w, 24);
        text(g, label, x + 8, y + 16, font(Font.BOLD, 11), Color.WHITE);
        if (frac >= 0) bar(g, x + w - 62, y + 9, 54, 6, frac, c);
    }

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

    static Color stopCol(int kind, int which) {
        Color[][] c = {{new Color(215, 40, 40), new Color(250, 200, 40)}, {new Color(40, 110, 200), new Color(255, 150, 40)}, {new Color(60, 160, 80), new Color(250, 250, 250)}};
        return c[kind][which];
    }

    Rectangle shopRow(int i) { return new Rectangle(W / 2 - 270, H / 2 - 210 + 96 + i * 72, 540, 64); }
    Rectangle shopLeave() { return new Rectangle(W / 2 + 60, H / 2 - 210 + 360, 210, 44); }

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

    String curUser;                  // storage key (lower-case username) of the player who is logged in, null = nobody
    String curName = "";

    Rectangle setRow(int i) { return new Rectangle(90, 112 + i * 66, 820, 58); }
    Rectangle setMinus(int i) { return new Rectangle(560, 112 + i * 66 + 7, 50, 44); }
    Rectangle setPlus(int i) { return new Rectangle(850, 112 + i * 66 + 7, 50, 44); }
    Rectangle setToggle(int i) { return new Rectangle(560, 112 + i * 66 + 7, 340, 44); }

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

    Rectangle termGoBtn() { return new Rectangle((W - 680) / 2 + 40, 96 + 462, 300, 54); }

    Rectangle termHangBtn() { return new Rectangle((W - 680) / 2 + 360, 96 + 462, 280, 54); }

    Rectangle coinRect(int i) { return paySlotRect(i); }
    Rectangle coinUndoRect() { return payDelRect(); }
    Rectangle coinOkRect() { return payOkRect(); }

    Rectangle accRect(int c, int i) { return new Rectangle(214 + i * 152, 262 + c * 68, 144, 58); }

    Rectangle tabBtn() { return new Rectangle(W - 230, 640, 190, 46); }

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
    final BufferedImage[] paxAtlas = new BufferedImage[PAX_ID.length];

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
    }   // hand: off-screen start / the tray

    Rectangle payDelRect() { return new Rectangle(PAYBOX_X - 2, PAYBOX_Y + PAYBOX_H + 8, 200, 76); }
    Rectangle payOkRect() { return new Rectangle(PAYBOX_X + 212, PAYBOX_Y + PAYBOX_H + 8, 202, 76); }
    Rectangle paySlotRect(int i) { return new Rectangle(732 + (i % 3) * 76, 560 + (i / 3) * 70, 70, 64); }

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

    static class MSpr { final double t; final Runnable r; MSpr(double t, Runnable r) { this.t = t; this.r = r; } }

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
    Color skyHaze = new Color(200, 230, 250);
    BufferedImage skyImg, hazeImg;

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
    static class APose { double x, z, h; int kind; boolean walking; int face; }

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

    static Paint texAt(BufferedImage im, int ax, int ay) {
        return new TexturePaint(im, new Rectangle(ax, ay, im.getWidth(), im.getHeight()));
    }

    /** Small FontMetrics wrapper used for text layout. */
    static class PxFM {
        final FontMetrics fm;
        PxFM(Graphics2D g) { fm = g.getFontMetrics(); }
        int stringWidth(String t) { return fm.stringWidth(t); }
        int getHeight() { return fm.getHeight(); }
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
    }      // which control point is chapter 1..10
    BufferedImage cmArt;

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

    Rectangle stSkipBtn() { return new Rectangle(W - 134, 16, 118, 34); }
    Rectangle stOptRect(int i) { return new Rectangle(150, 548 + i * 54, 700, 46); }
    Rectangle stAlarmRect() { return new Rectangle(730, 300, 90, 90); }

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

    // ================================================================ sunset title screen + main menu
    /**
     * Title screen + main menu scenery (ported from TelltaleMenu and recoloured as a bright
     * orange / yellow / purple sunset). Everything is drawn with Java2D in the game's own
     * 1000x720 logical space, so it uses the game's scaling, fades and input handling.
     */
    static final class SunsetMenu {
        static final String[] MAIN_ITEMS = {"PLAY", "GARAGE", "JEEP & DRIVER", "LICENSE", "ACCOUNT", "SETTINGS", "EXIT GAME"};
        String[] items = MAIN_ITEMS;
        // scenery is painted in a 1200x675 "art space", then scaled to cover the 1000x720 screen
        static final double ART_W = 1200, ART_H = 675, ART_S = 720 / 675.0;
        static final double MENU_X = 62;                 // left edge of the menu words

        final String gameName, tagline;
        int selected = 0;
        String player, note;                              // logged-in player's name / one-off message for the welcome toast
        double clock, menuTime, brushY, brushW, smallLogoW;
        final Font menuFont, menuFontSel, smallFont, toastFont, subFont;
        final double[][] dust = new double[50][6];
        static String[] fontNames;

        SunsetMenu(String gameName, String tagline) {
            this.gameName = gameName;
            this.tagline = tagline;
            menuFont = uiFont(34);
            menuFontSel = menuFont;
            smallFont = pick(Font.BOLD, 16, "Verdana", "SansSerif");
            toastFont = pick(Font.BOLD, 16, "Verdana", "SansSerif");
            subFont = tracked(pick(Font.BOLD, 24, "Arial Black", "Verdana", "SansSerif"), 0.22f);
            brushY = rowCenter(0);
            brushW = textWidth(items[0], menuFontSel) + 60;
            Random r = new Random(5);
            for (double[] d : dust) {
                d[0] = r.nextDouble() * W; d[1] = r.nextDouble() * H;
                d[2] = 6 + r.nextDouble() * 14; d[3] = -4 - r.nextDouble() * 8;
                d[4] = 1.5 + r.nextDouble() * 2.6; d[5] = r.nextDouble() * 6.28;
            }
        }

        static double rowCenter(int i) { return 238 + i * 53; }

        // ---------- state / input helpers ----------
        void onShowMenu() {
            menuTime = 0;
            brushY = rowCenter(selected);
            brushW = textWidth(items[selected], menuFontSel) + 60;
        }

        void move(int d) { selected = (selected + d + items.length) % items.length; }

        /** Menu row under a point in game coordinates, or -1. */
        int hit(Point p) {
            if (p.x < 20 || p.x > 620) return -1;
            for (int i = 0; i < items.length; i++)
                if (Math.abs(p.y - rowCenter(i)) < 26) return i;
            return -1;
        }

        void tick(double dt, boolean onMenu) {
            clock += dt;
            if (onMenu) menuTime += dt;
            double ty = rowCenter(selected);
            double tw = textWidth(items[selected], menuFontSel) + 60;
            double k = 1 - Math.pow(0.0005, dt);
            brushY += (ty - brushY) * k;
            brushW += (tw - brushW) * k;
            for (double[] d : dust) {
                d[0] += d[2] * dt; d[1] += d[3] * dt;
                if (d[0] > W + 10) d[0] = -10;
                if (d[1] < -10) d[1] = H + 10;
            }
        }

        BufferedImage cover, scaled;
        int scaledW, scaledH;

        private BufferedImage loadSource() {
            for (String n : new String[]{"manibela_bg.png", "manibela_bg.jpg", "title_bg.png", "background.png"}) {
                java.io.File f = new java.io.File(n);
                if (f.isFile()) try { BufferedImage im = javax.imageio.ImageIO.read(f); if (im != null) return im; } catch (Exception ignored) { }
            }
            try {
                byte[] b = java.util.Base64.getDecoder().decode(MbgData.all());
                return javax.imageio.ImageIO.read(new java.io.ByteArrayInputStream(b));
            } catch (Exception e) { return null; }
        }

        /** the supplied street artwork, scaled to cover the whole canvas */
        void paintCover(Graphics2D g) {
            if (cover == null) {
                BufferedImage src = loadSource();
                BufferedImage out;
                if (src == null) {
                    out = new BufferedImage(W, H, BufferedImage.TYPE_INT_RGB);
                    Graphics2D o = out.createGraphics();
                    o.setPaint(new GradientPaint(0, 0, new Color(0x7EC8F2), 0, H, UI_SKY));
                    o.fillRect(0, 0, W, H);
                    o.dispose();
                } else {   // centre-crop to the canvas aspect at the image's native resolution (HD)
                    int sw = src.getWidth(), sh = src.getHeight();
                    int cw = Math.min(sw, (int) Math.round(sh * (double) W / H)), ch = Math.min(sh, (int) Math.round(sw * (double) H / W));
                    out = new BufferedImage(cw, ch, BufferedImage.TYPE_INT_RGB);
                    Graphics2D o = out.createGraphics();
                    o.drawImage(src, -(sw - cw) / 2, -(sh - ch) / 2, null);
                    o.dispose();
                }
                cover = out;
            }
            AffineTransform t = g.getTransform();
            int tw = Math.max(1, (int) Math.round(W * Math.abs(t.getScaleX()))), th = Math.max(1, (int) Math.round(H * Math.abs(t.getScaleY())));
            if (scaled == null || scaledW != tw || scaledH != th) {
                BufferedImage o2 = new BufferedImage(tw, th, BufferedImage.TYPE_INT_RGB);
                Graphics2D og = o2.createGraphics();
                og.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BICUBIC);
                og.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY);
                og.drawImage(cover, 0, 0, tw, th, null);
                og.dispose();
                scaled = o2; scaledW = tw; scaledH = th;
            }
            g.drawImage(scaled, 0, 0, W, H, null);
        }

        private void backdrop(Graphics2D g) { paintCover(g); }

        /** Title screen: HD background, the game title + subtitle and the "press enter" trigger. Fully static (no animation). */
        void drawTitle(Graphics2D g, double a, boolean prompt) {
            backdrop(g);
            Color edge = new Color(0x7A2B1D);
            int ts = 100;
            while (ts > 40 && uiW("MANIBELA", uiFont(ts)) > 600) ts--;
            Font tf = uiFont(ts);
            double tx = (W - uiW("MANIBELA", tf)) / 2.0;
            uiOutline(g, "MANIBELA", tx + 3, 201, tf, new Color(0x4B1A12), new Color(0x4B1A12), ts * 0.16f);
            uiOutline(g, "MANIBELA", tx, 196, tf, new Color(0xC13E2A), edge, ts * 0.13f);
            String sub = tagline.toUpperCase();
            int ss = 34;
            while (ss > 14 && uiW(sub, uiFont(ss)) > 420) ss--;
            Font sf = uiFont(ss);
            uiOutline(g, sub, (W - uiW(sub, sf)) / 2.0, 258, sf, UI_YEL, edge, ss * 0.2f);
            Font f = uiFont(22);
            uiText(g, "PRESS ENTER TO START", W / 2.0, 692, f, new Color(0x1F2A9A));
        }

        /** Backdrop for the menu / hub / login screens. */
        void drawBackdrop(Graphics2D g) {
            backdrop(g);
        }

        void drawMenu(Graphics2D g) {
            backdrop(g);
            drawLogo(g, 48, 112, 64);
            // red selector button (slides between rows)
            double bh = 52;
            RoundRectangle2D btn = new RoundRectangle2D.Double(MENU_X - 30, brushY - bh / 2, brushW, bh, 20, 20);
            g.setColor(UI_NAVY);
            g.fill(new RoundRectangle2D.Double(MENU_X - 30, brushY - bh / 2 + 5, brushW, bh, 20, 20));
            g.setColor(UI_RED);
            g.fill(btn);
            g.setColor(UI_NAVY);
            g.setStroke(new BasicStroke(3.5f));
            g.draw(btn);
            g.setStroke(new BasicStroke(1));
            for (int i = 0; i < items.length; i++) {
                double base = rowCenter(i) + 12;
                uiOutline(g, items[i], MENU_X, base, menuFont, UI_YEL, UI_RED_D, 7f);
            }
        }

        private static void hills(Graphics2D g, double base, double amp, double f, double ph, Color c) {
            Path2D p = new Path2D.Double();
            p.moveTo(-10, base + 40);
            for (double x = -10; x <= ART_W + 10; x += 8) {
                double y = base - amp * (0.5 + 0.30 * Math.sin(x * f + ph) + 0.20 * Math.sin(x * f * 2.7 + ph * 1.9));
                p.lineTo(x, y);
            }
            p.lineTo(ART_W + 10, base + 40);
            p.closePath();
            g.setColor(c);
            g.fill(p);
        }

        private static void palm(Graphics2D g, double x, double baseY, double h, double lean, Color c) {
            double cx = x + lean, cy = baseY - h;
            double w = h * 0.03 + 3;
            Path2D trunk = new Path2D.Double();
            trunk.moveTo(x - w, baseY);
            trunk.quadTo(x + lean * 0.1 - w * 0.6, baseY - h * 0.5, cx - w * 0.4, cy);
            trunk.lineTo(cx + w * 0.4, cy);
            trunk.quadTo(x + lean * 0.1 + w * 0.6, baseY - h * 0.5, x + w, baseY);
            trunk.closePath();
            g.setColor(c);
            g.fill(trunk);
            int n = 10;
            for (int i = 0; i < n; i++) {
                double a = Math.toRadians(-178 + i * (176.0 / (n - 1)));
                double len = h * 0.36 * (0.8 + 0.2 * Math.sin(i * 1.7));
                double tx = cx + Math.cos(a) * len;
                double ty = cy + Math.sin(a) * len * 0.5 + len * 0.38;
                double mx = cx + Math.cos(a) * len * 0.55;
                double my = cy + Math.sin(a) * len * 0.85;
                Path2D leaf = new Path2D.Double();
                leaf.moveTo(cx, cy);
                leaf.quadTo(mx, my - len * 0.12, tx, ty);
                leaf.quadTo(mx, my + len * 0.10, cx, cy);
                g.fill(leaf);
            }
            g.fill(new Ellipse2D.Double(cx - w * 1.3, cy - w * 0.6, w * 2.6, w * 2.6)); // coconuts
        }

        // ================= font helpers =================
        private static Font pick(int style, int size, String... families) {
            if (fontNames == null) fontNames = GraphicsEnvironment.getLocalGraphicsEnvironment().getAvailableFontFamilyNames();
            for (String want : families)
                for (String h : fontNames)
                    if (h.equalsIgnoreCase(want)) return new Font(h, style, size);
            return new Font(Font.SANS_SERIF, style, size);
        }

        private static Font tracked(Font f, float tracking) {
            Map<TextAttribute, Object> m = new HashMap<>();
            m.put(TextAttribute.TRACKING, tracking);
            return f.deriveFont(m);
        }

        private static double textWidth(String s, Font f) {
            return new java.awt.font.TextLayout(s, f,
                    new java.awt.font.FontRenderContext(null, true, true)).getAdvance();
        }
    }
}
