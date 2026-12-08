import java.awt.*;
import java.awt.geom.*;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;

abstract class PovView extends ChaseCam {


    Rectangle payDelRect() { return new Rectangle(PAYBOX_X - 2, PAYBOX_Y + PAYBOX_H + 8, 200, 76); }
    Rectangle payOkRect() { return new Rectangle(PAYBOX_X + 212, PAYBOX_Y + PAYBOX_H + 8, 202, 76); }
    Rectangle paySlotRect(int i) { return new Rectangle(732 + (i % 3) * 76, 560 + (i / 3) * 70, 70, 64); }

    /** mouse: the six money slots add their value to the change, DEL / OK as on the box */
    void payClick(Point p) {
        if (payPhase == 2) { endPay(); return; }
        if (payPhase != 1) return;
        if (payDelRect().contains(p)) { padPress("DEL"); return; }
        if (payOkRect().contains(p)) { padPress("OK"); return; }
        for (int i = 0; i < COIN_D.length; i++) {
            if (!paySlotRect(i).contains(p)) continue;
            int cur = payInput.length() == 0 ? 0 : Integer.parseInt(payInput.toString());
            if (cur + COIN_D[i] > 999) return;
            payInput.setLength(0);
            payInput.append(cur + COIN_D[i]);
            tone(700 + i * 90, 900 + i * 90, 0.05, 0.14, 0);
            return;
        }
    }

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

    boolean chase() { return pov && !cockpit; }
    double zMin() { return chase() ? -170 : 4; }

    void setView(int v) {
        camView = Math.floorMod(v, 3);
        pov = camView != 2;
        cockpit = camView == 1;
    }

    void cycleView() { setView((camView + 1) % 3); }

    /** Pick the camera rig for this frame. The chase camera floats behind the jeep, trails it sideways and eases between presets. */
    void setCam() {
        if (chase()) {
            double dt = clamp(uiClock - camT, 0, 0.1);
            camT = uiClock;
            camJx += (jx - camJx) * (1 - Math.exp(-dt * 5.5));
            double[] tg = RIGS[0];
            if (state == State.SCENE && sceneMode != 2) tg = SCENE_RIG;          // passenger interaction / boarding: ease in a little
            double k = 1 - Math.exp(-dt * 4.0);
            for (int i = 0; i < 4; i++) rig[i] += (tg[i] - rig[i]) * k;
            POV_HY = (int) Math.round(rig[0]); POV_EYE = rig[1]; POV_CAM = rig[2]; POV_F = rig[3];
            POV_DRV = clamp(jx - camJx, -90, 90);
        } else {
            POV_HY = 262; POV_F = 560; POV_EYE = 58; POV_CAM = 14; POV_DRV = 12;
        }
    }

    /** z = distance ahead of the jeep reference line (JEEP_Y - 40); camera sits at the driver's seat. */
    double pk(double z) { return POV_F / Math.max(z + (40 - POV_CAM), 20); }
    double pgy(double k) { return POV_HY + POV_EYE * k; }
    double pxs(double rel, double k) { return HUD_W + (W - HUD_W) / 2.0 + (rel + POV_DRV) * k; }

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
}
