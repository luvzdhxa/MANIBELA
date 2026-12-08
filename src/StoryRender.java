import javax.sound.sampled.*;
import java.awt.*;
import java.awt.geom.*;
import java.util.List;
import java.util.Random;

abstract class StoryRender extends RunFlow {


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
}
