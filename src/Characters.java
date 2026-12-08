import java.awt.*;
import java.awt.geom.*;
import java.awt.image.BufferedImage;
import java.util.List;
import java.util.Random;

abstract class Characters extends GameBase {

    // ---- forward declarations: called from this layer (or lower), implemented in a layer further up the chain
    abstract double preDur();   // -> Encounters
    abstract double postDur();   // -> Encounters
    abstract Color lightColor(int style, int idx, double t);   // -> Encounters
    abstract void drawOrnament(Graphics2D g, int kind, double x, double y, double s);   // -> Encounters
    abstract void drawAmbient(Graphics2D g);   // -> InputWorld
    abstract String passName(Rider r);   // -> UiTheme
    abstract void drawTalk(Graphics2D g, boolean pas, String name, String full, int typed, boolean typing, Rider rd, boolean shedLeft);   // -> UiTheme
    abstract void drawCockpit(Graphics2D g, double t, double steerAng);   // -> UiTheme
    abstract Color shade(Color c, double f);   // -> PovView
    abstract Color lit(Color c, double f);   // -> ChaseCam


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
}
