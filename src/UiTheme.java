import java.awt.*;
import java.awt.geom.*;
import java.awt.image.BufferedImage;
import java.util.List;
import java.util.Random;

abstract class UiTheme extends StoryRender {

    // ---- forward declarations: called from this layer (or lower), implemented in a layer further up the chain
    abstract void drawLedger(Graphics2D g);   // -> InputWorld
    abstract void drawMirror(Graphics2D g, int x, int y, int w, int h);   // -> PovView
    abstract void drawGauges(Graphics2D g, int cx);   // -> ChaseCam


    /** a stable first name for a passenger (cosmetic only - it never touches the passenger logic). */
    String passName(Rider r) {
        if (r == null) return "Pasahero";
        int h = ((r.shirt.getRGB() * 31) ^ r.skin.getRGB()) & 0x7fffffff;
        return femOf(r.shirt, r.skin) ? NAMES_F[h % NAMES_F.length] : NAMES_M[h % NAMES_M.length];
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

    // ---------------------------------------------------------------- HUD (overlay on the full-screen game)
    String modeTitle() {
        switch (mode) {
            case ENDLESS: return "ENDLESS MODE";
            case RUSH: return "RUSH HOUR";
            case STORY: return "KABANATA " + (chap + 1);
            default: return school ? "TRAFFIC SCHOOL" : "BARANGAY ROAD";
        }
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

    String upEffect(int i) {
        if (up[i] >= 3) return "MAXED OUT";
        switch (i) {
            case 0: return String.format("Top speed %.1f -> %.1f", maxSpeed(), MAX_SPEED + 0.8 * (up[0] + 1));
            case 1: return String.format("Braking %.2f -> %.2f", brakeF(), 0.22 + 0.08 * (up[1] + 1));
            case 2: return "Tank " + (int) tankCap() + " -> " + (int) (60 + 15 * (up[2] + 1)) + " L";
            default: return String.format("Crash penalty %.1fs -> %.1fs", bumpTime(), 3.0 * (1 - 0.25 * (up[3] + 1)));
        }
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
    }
}
