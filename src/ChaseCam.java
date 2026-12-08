import java.awt.*;
import java.awt.geom.*;
import java.awt.image.BufferedImage;
import java.util.List;
import java.util.Random;

abstract class ChaseCam extends InputWorld {

    // ---- forward declarations: called from this layer (or lower), implemented in a layer further up the chain
    abstract double zMin();   // -> PovView
    abstract void setCam();   // -> PovView
    abstract List<Spr> povSprites(Graphics2D g);   // -> PovView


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
}
