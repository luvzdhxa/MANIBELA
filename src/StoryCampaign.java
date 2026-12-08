import java.awt.*;
import java.awt.event.*;
import java.awt.geom.*;
import java.awt.image.BufferedImage;
import java.util.ArrayList;
import java.util.List;

abstract class StoryCampaign extends Accounts {

    // ---- forward declarations: called from this layer (or lower), implemented in a layer further up the chain
    abstract void startMode(Mode m, int lvl);   // -> RunFlow
    abstract void finishRun(boolean win);   // -> RunFlow
    abstract void floatText(double x, double y, String s, Color c);   // -> Encounters
    abstract void walletPill(Graphics2D g);   // -> UiTheme
    abstract void chip(Graphics2D g, int x, int y, int w, int h, String label, Color c, int size);   // -> UiTheme
    abstract void setView(int v);   // -> PovView
    abstract void drawCine(Graphics2D g);   // -> StoryRender
    abstract void cineBackdrop(Graphics2D g, int bg, int mood, double t);   // -> StoryRender
    abstract void cineAmbient(double dt);   // -> StoryRender
    abstract void drawCampEnd(Graphics2D g);   // -> StoryRender
    abstract Rectangle campEndBtn(int i);   // -> StoryRender
    abstract void campEndAct(int i);   // -> StoryRender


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

    PxFM pfmFor(Graphics2D g, int size) { g.setFont(font(Font.PLAIN, size)); return pfm(g); }

    void stCast(Graphics2D g, Cast c, double x, double fy, double sc, double face) {
        stPerson(g, x, fy, sc, c.kind, c.skin, c.shirt, c.pants, c.hair, stTalker(c.name), false, face, 0);
    }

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
}
