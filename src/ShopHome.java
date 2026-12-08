import java.awt.*;
import java.awt.event.*;
import java.awt.geom.*;
import java.util.ArrayList;
import java.util.List;

abstract class ShopHome extends Characters {

    // ---- forward declarations: called from this layer (or lower), implemented in a layer further up the chain
    abstract void save();   // -> RunFlow
    abstract int target();   // -> RunFlow
    abstract void go(Runnable r);   // -> RunFlow
    abstract boolean nearFeature(double y, double clr);   // -> RunFlow
    abstract boolean hasExpenses();   // -> TrafficEvents
    abstract double lifeKm();   // -> RequestsRadio
    abstract void say(String s);   // -> Encounters
    abstract String modeTitle();   // -> UiTheme
    abstract void gpanel(Graphics2D g, int x, int y, int w, int h, int arc, Color top, Color bot, Color border);   // -> UiTheme
    abstract void gbutton(Graphics2D g, Rectangle r, String label, boolean sel, Color base, int size);   // -> UiTheme
    abstract Rectangle backBtn();   // -> UiTheme
    abstract void smallButton(Graphics2D g, Rectangle r, String label);   // -> UiTheme
    abstract void drawJeepSide(Graphics2D g, double cx, double gy, double sc, int jc, int dr, double t, double spin);   // -> UiTheme
    abstract void sfx(int id);   // -> Audio


    int famMood() { return (moodBea + moodMisis) / 2; }
    double startEnergy() { return Math.min(100, 55 + 0.45 * famMood()); }
    double energyMul() { return energy < 12 ? 0.7 : energy < 30 ? 0.85 : 1.0; }
    double breakFactor() { return Math.max(0.2, 1 - 0.2 * up[3]) * (tuneT > 0 ? 0.5 : 1.0); }
    boolean breakEnabled() { return mode == Mode.RUSH || mode == Mode.ENDLESS || (mode == Mode.STORY && chap >= 2); }
    void moment(int score, String text) { if (score > momScore) { momScore = score; momText = text; } }
    void clampMoods() { moodBea = Math.max(0, Math.min(100, moodBea)); moodMisis = Math.max(0, Math.min(100, moodMisis)); }

    /** a random breakdown while driving: a flat tyre or an overheating engine */
    void randomBreakdown() {
        breakT = (75 + rnd.nextDouble() * 60) / breakFactor();
        if (flatT > 0 || overheatT > 0) return;
        if (rnd.nextBoolean()) {
            flatT = 12;
            say("FLAT TYRE! Pumutok ang gulong - humanap ng vulcanizing shop.");
            shake = Math.max(shake, 8);
            sfx(2);
        } else {
            heat = Math.max(heat, 94);
            say("Umuusok ang makina! Bagalan mo, o humanap ng mekaniko.");
            sfx(5);
        }
        wantKind = 1;
        shopT = Math.min(shopT, 3.0);
    }

    boolean spawnStop(double y, int kind) {
        for (Gas gs : gases) if (gs.y < H + 100) return false;
        if (nearFeature(y, 90)) return false;
        Gas gs = new Gas();
        gs.left = false;
        gs.y = y;
        gs.kind = kind;
        gases.add(gs);
        return true;
    }

    int shopCost(int kind, int i) {
        double sc = mode == Mode.SCHOOL ? 1.0 : 1.15;
        return round5(SHOP_BASE[kind][i] * sc);
    }

    boolean shopUseful(int kind, int i) {
        if (kind == 1) return i == 0 ? flatT > 0 : i == 1 ? (heat > 40 || overheatT > 0) : true;
        return energy < 98;
    }

    void startShop(Gas gs) {
        fuelGas = gs;
        shopMsg = gs.kind == 1 ? "Ano po ang ipapagawa, boss?" : "Kain muna tayo, boss! Anong order mo?";
        go(() -> { state = State.FUEL; kL = kR = kU = kD = false; });
    }

    void shopBuy(int i) {
        if (fuelGas == null || fuelGas.kind == 0 || i < 0 || i > 2) return;
        int kd = fuelGas.kind, cost = shopCost(kd, i);
        if (!shopUseful(kd, i)) {
            shopMsg = kd == 1 ? (i == 0 ? "Wala namang butas ang gulong, boss!" : "Malamig pa naman ang makina, boss!") : "Busog ka pa, boss!";
            sfx(2);
            return;
        }
        if (money < cost) { shopMsg = "Kulang ang pera mo, boss. P" + cost + " ang bayad."; sfx(2); return; }
        money -= cost;
        if (kd == 1) {
            if (i == 0) { flatT = 0; shopMsg = "Ayos na ang gulong! -P" + cost; }
            else if (i == 1) { overheatT = 0; heat = 15; shopMsg = "Malamig na ang makina! -P" + cost; }
            else { tuneT = 90; flatT = 0; overheatT = 0; heat = Math.min(heat, 25); breakT = Math.max(breakT, 60); shopMsg = "Tune-up tapos na! Mas matibay ang jeep ng 90 segundo. -P" + cost; }
            moment(i < 2 ? 12 : 7, "Naayos ang jeep sa vulcanizing ni Mang Tonyo");
        } else {
            energy = Math.min(100, energy + MEAL_GAIN[i]);
            shopMsg = "Ang sarap! +" + MEAL_GAIN[i] + " energy. -P" + cost;
            moment(9, "Kumain sa karinderya ni Ate Luz");
        }
        sfx(0);
    }

    void endShop() {
        go(() -> { state = State.PLAY; stallT = 0; say("Salamat po! Balik kayo ulit."); });
    }

    Rectangle shopRow(int i) { return new Rectangle(W / 2 - 270, H / 2 - 210 + 96 + i * 72, 540, 64); }
    Rectangle shopLeave() { return new Rectangle(W / 2 + 60, H / 2 - 210 + 360, 210, 44); }

    void shopClick(Point p) {
        for (int i = 0; i < 3; i++) if (shopRow(i).contains(p)) { shopBuy(i); return; }
        if (shopLeave().contains(p)) endShop();
    }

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

    void homeOpen() {
        int base = hasExpenses() ? Math.max(200, Math.min(target(), 1500)) : 400;
        groceryCost = round5(Math.max(40, Math.min(150, base * 0.10)));
        schoolInst = round5(Math.max(50, Math.min(120, base * 0.12)));
        homeGroc = false;
        homeChoice = -1;
        homeMsg = "Welcome home, Tay!";
        List<Integer> ok = new ArrayList<>();
        for (int i = 0; i < DILS.length; i++) if (i != homeLastDil && (!DILS[i].needDebt || debt > 0)) ok.add(i);
        homeDil = ok.get(rnd.nextInt(ok.size()));
        resView = 1;
        sfx(1);
    }

    void homeBuyGroc() {
        if (homeGroc) return;
        if (wallet < groceryCost) { homeMsg = "Kulang ang pera para sa grocery."; sfx(2); return; }
        wallet -= groceryCost;
        homeGroc = true;
        moodMisis += 12;
        clampMoods();
        homeMsg = "Masayang nag-grocery si Misis!  Misis +12";
        sfx(0);
    }

    void homeSchool() {
        if (wallet < schoolInst) { homeMsg = "Kulang ang pera para sa school fee."; sfx(2); return; }
        wallet -= schoolInst;
        schoolFund += schoolInst;
        moodBea += 4;
        if (schoolFund >= SCHOOL_GOAL) {
            schoolFund -= SCHOOL_GOAL;
            feesPaid++;
            schoolDue = 5;
            moodBea += 15;
            homeMsg = "BAYAD NA ANG SCHOOL FEE ni Bea! Proud na proud siya sa iyo.  Bea +19";
            sfx(8);
        } else {
            homeMsg = "Naipon para sa school fee: P" + schoolFund + " / P" + SCHOOL_GOAL + "  Bea +4";
            sfx(0);
        }
        clampMoods();
    }

    void homeChoose(int j) {
        if (homeChoice >= 0 || homeDil < 0) return;
        Dil d = DILS[homeDil];
        int cost = j == 0 ? d.costA : d.costB;
        if (wallet < cost) { homeMsg = "Kulang ang pera mo para diyan."; sfx(2); return; }
        wallet -= cost;
        int db = j == 0 ? d.beaA : d.beaB, dm = j == 0 ? d.misA : d.misB;
        moodBea += db;
        moodMisis += dm;
        debt = Math.max(0, debt + (j == 0 ? d.debtA : d.debtB));
        clampMoods();
        homeChoice = j;
        homeLastDil = homeDil;
        homeMsg = (db != 0 ? "Bea " + sg(db) + "   " : "") + (dm != 0 ? "Misis " + sg(dm) : "") + (db == 0 && dm == 0 ? "Walang nagbago sa mood ng pamilya." : "");
        sfx(cost > 0 ? 0 : 1);
    }

    /** the day is over: unmet needs lower the family's mood; skipping the trip home hurts more */
    void homeSettle(boolean visited) {
        if (visited) {
            if (!homeGroc) moodMisis -= 8;
            if (homeChoice < 0) { moodBea -= 3; moodMisis -= 3; }
            moodBea -= 3;
            moodMisis -= 3;
        } else {
            moodBea -= 8;
            moodMisis -= 8;
        }
        schoolDue--;
        if (schoolDue <= 0) {
            if (schoolFund < SCHOOL_GOAL) moodBea -= 20;
            schoolDue = 5;
        }
        clampMoods();
        homeDays++;
        homePending = false;
        save();
    }

    void homeLeave() {
        homeSettle(true);
        resView = 0;
        sfx(1);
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

    void savePhoto(boolean fullScreen) {
        try {
            java.io.File dir = new java.io.File(System.getProperty("user.home"), "JeepneyRush_Photos");
            dir.mkdirs();
            String name = (fullScreen ? "screenshot_" : "biyahe_") + new java.text.SimpleDateFormat("yyyyMMdd_HHmmss").format(new java.util.Date()) + ".png";
            java.awt.image.BufferedImage im;
            if (fullScreen) {
                im = new java.awt.image.BufferedImage(Math.max(1, getWidth()), Math.max(1, getHeight()), java.awt.image.BufferedImage.TYPE_INT_RGB);
                Graphics2D gg = im.createGraphics();
                paint(gg);
                gg.dispose();
            } else {
                im = new java.awt.image.BufferedImage(800, 540, java.awt.image.BufferedImage.TYPE_INT_ARGB);
                Graphics2D gg = im.createGraphics();
                drawTripCard(gg, 800, 540);
                gg.dispose();
            }
            javax.imageio.ImageIO.write(im, "png", new java.io.File(dir, name));
            photoMsg = "Na-save: JeepneyRush_Photos/" + name;
            cardMsg = "Na-save sa  " + dir.getAbsolutePath();
            sfx(8);
        } catch (Exception ex) {
            photoMsg = "Hindi ma-save ang litrato.";
            cardMsg = photoMsg;
        }
        photoMsgT0 = uiClock;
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

    // ---------------------------------------------------------------- input for the home screen and the trip card
    void resViewKey(KeyEvent e) {
        int k = e.getKeyCode();
        if (resView == 1) {
            if (k == KeyEvent.VK_1) homeBuyGroc();
            else if (k == KeyEvent.VK_2) homeSchool();
            else if (k == KeyEvent.VK_3) homeChoose(0);
            else if (k == KeyEvent.VK_4) homeChoose(1);
            else if (k == KeyEvent.VK_ENTER || k == KeyEvent.VK_SPACE || k == KeyEvent.VK_ESCAPE) homeLeave();
        } else if (resView == 2) {
            if (k == KeyEvent.VK_P || k == KeyEvent.VK_S) savePhoto(false);
            else if (k == KeyEvent.VK_ESCAPE || k == KeyEvent.VK_ENTER || k == KeyEvent.VK_SPACE) { resView = 0; sfx(1); }
        }
    }

    void resViewClick(Point p) {
        if (resView == 1) {
            if (homeRow(0).contains(p)) homeBuyGroc();
            else if (homeRow(1).contains(p)) homeSchool();
            else if (homeOpt(0).contains(p)) homeChoose(0);
            else if (homeOpt(1).contains(p)) homeChoose(1);
            else if (homeLeaveBtn().contains(p)) homeLeave();
        } else if (resView == 2) {
            if (cardSaveBtn().contains(p)) savePhoto(false);
            else if (cardBackBtn().contains(p)) { resView = 0; sfx(1); }
        }
    }

    boolean achOn(int i) { return (achMask & (1L << i)) != 0; }

    int achCount() {
        int c = 0;
        for (int i = 0; i < ACH_N; i++) if (achOn(i)) c++;
        return c;
    }

    int achGoal(int i) { return i == 16 ? Math.max(1, NCHAP) : ACH_GOAL[i]; }

    int achCur(int i) {
        int v;
        switch (i) {
            case 0: v = lifeRuns; break;
            case 1: case 2: v = lifePax; break;
            case 5: v = winStreak; break;
            case 6: v = lifeChangeOk; break;
            case 7: case 8: v = lifeChainOk; break;
            case 10: v = lifeDodged; break;
            case 11: v = (int) lifeKm(); break;
            case 15: v = lifeWins; break;
            case 16: v = 0; for (boolean b : chapDone) if (b) v++; break;
            case 17: v = lifeEarned; break;
            default: v = achOn(i) ? 1 : 0; break;
        }
        return achOn(i) ? achGoal(i) : Math.min(v, achGoal(i));
    }

    void achUnlock(int i) {
        if (achOn(i)) return;
        achMask |= 1L << i;
        achQueue.add(i);
        sfx(8);
        save();
    }

    /** unlocks every counter-based badge whose goal has been reached */
    void checkAch() {
        for (int i = 0; i < ACH_N; i++) if (!ACH_EVT[i] && !achOn(i) && achCur(i) >= achGoal(i)) achUnlock(i);
    }

    /** a passenger just boarded: Siksikan! (10 riders at once) */
    void achBoard() {
        int c = 0;
        for (Rider q : seats) if (q != null && !q.cargo) c++;
        if (c >= 8) moment(10 + c, "Siksikan! " + c + " pasahero sa iisang jeep");
        if (c >= 10) achUnlock(12);
        checkAch();
    }

    /** the run just ended (money is still this run's takings) */
    void achRunEnd(boolean win) {
        if (win) {
            int pax = lifePax - runPax0;
            if (lifeCrashes == runCrash0 && pax >= 3) achUnlock(3);                                   // Zero Crash Run
            if (runDemerits == 0 && lifeTickets == runTix0 && pax >= 5) achUnlock(4);                 // Walang Ticket
            if (money >= 400) achUnlock(9);                                                           // Boundary Boss
            if (curCond == C_STORM || lastCond == C_STORM) achUnlock(13);                             // Bagyo Survivor
            if (curCond == C_NIGHT || lastCond == C_NIGHT) achUnlock(14);                             // Gabi Driver
        }
        checkAch();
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

    Rectangle acBadgeBtn() { return new Rectangle(146, 496, 190, 46); }
}
