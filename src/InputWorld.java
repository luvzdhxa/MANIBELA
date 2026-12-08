import java.awt.*;
import java.awt.event.*;
import java.awt.geom.*;
import java.awt.image.BufferedImage;
import java.util.Random;

abstract class InputWorld extends UiTheme {

    // ---- forward declarations: called from this layer (or lower), implemented in a layer further up the chain
    abstract void payClick(Point p);   // -> PovView
    abstract void drawPay(Graphics2D g);   // -> PovView
    abstract void drawFuelPanel(Graphics2D g);   // -> PovView
    abstract void cycleView();   // -> PovView
    abstract void drawPov(Graphics2D g);   // -> PovView
    abstract void drawExiters(Graphics2D g);   // -> PovView
    abstract void drawSceneCine(Graphics2D g);   // -> ChaseCam


    // ================================================================ input
    void menuKeys(int k, boolean enter) {
        int n = resOpts.length;
        if (n == 0) return;
        if (k == KeyEvent.VK_UP || k == KeyEvent.VK_W) resSel = (resSel + n - 1) % n;
        if (k == KeyEvent.VK_DOWN || k == KeyEvent.VK_S) resSel = (resSel + 1) % n;
        if (enter) resAction(resOpts[Math.min(resSel, n - 1)]);
    }

    Point logical(Point p) {
        return new Point((int) ((p.x - viewX) / viewSX), (int) ((p.y - viewY) / viewSY));
    }

    @Override
    public void keyPressed(KeyEvent e) {
        int k = e.getKeyCode();
        if (k == KeyEvent.VK_F11) { setFullscreen(!FULL); return; }
        if (k == KeyEvent.VK_F10) { STRETCH = !STRETCH; repaint(); return; }
        if (k == KeyEvent.VK_F12) { savePhoto(true); return; }                         // photo mode: save a screenshot
        if (transPhase != 0) return;
        if ((state == State.WIN || state == State.LOSE) && resView != 0) { resViewKey(e); return; }
        if (state == State.LOGIN || state == State.PROFILE) { acKey(e); return; }   // account screens read their own keys (typing 'M' must not mute)
        if (k == KeyEvent.VK_M) { toggleMute(); return; }
        if (k == KeyEvent.VK_ESCAPE) { escape(); return; }
        boolean enter = k == KeyEvent.VK_ENTER || k == KeyEvent.VK_SPACE;
        switch (state) {
            case STORY:
                storyKey(k, enter);
                return;
            case TITLE:
                if (enter) acAfterTitle();
                return;
            case MAINMENU:
                if (k == KeyEvent.VK_UP || k == KeyEvent.VK_W) { sunset.move(-1); sfx(1); }
                else if (k == KeyEvent.VK_DOWN || k == KeyEvent.VK_S) { sunset.move(1); sfx(1); }
                else if (enter) activateMain(sunset.selected);
                return;
            case HUB:
                if (k == KeyEvent.VK_LEFT || k == KeyEvent.VK_A || k == KeyEvent.VK_UP || k == KeyEvent.VK_W) { hubSel = (hubSel + 2) % 3; sfx(1); }
                else if (k == KeyEvent.VK_RIGHT || k == KeyEvent.VK_D || k == KeyEvent.VK_DOWN || k == KeyEvent.VK_S) { hubSel = (hubSel + 1) % 3; sfx(1); }
                else if (enter) activateHub(hubSel);
                return;
            case CHAPSEL:
                if (k == KeyEvent.VK_UP || k == KeyEvent.VK_W || k == KeyEvent.VK_LEFT || k == KeyEvent.VK_A) { chapSel = (chapSel + NCHAP - 1) % NCHAP; sfx(1); }
                else if (k == KeyEvent.VK_DOWN || k == KeyEvent.VK_S || k == KeyEvent.VK_RIGHT || k == KeyEvent.VK_D) { chapSel = (chapSel + 1) % NCHAP; sfx(1); }
                else if (enter) activateChapter(chapSel);
                return;
            case MENU:
                if (k == KeyEvent.VK_LEFT || k == KeyEvent.VK_A) cycleJeep(-1);
                if (k == KeyEvent.VK_RIGHT || k == KeyEvent.VK_D) cycleJeep(1);
                if (k == KeyEvent.VK_UP || k == KeyEvent.VK_W) { drvSel = (drvSel + 3) % 4; save(); }
                if (k == KeyEvent.VK_DOWN || k == KeyEvent.VK_S) { drvSel = (drvSel + 1) % 4; save(); }
                if (enter) handleEnter();
                return;
            case SETTINGS: settingsKey(k); return;
            case GARAGE:
                if (k == KeyEvent.VK_TAB || k == KeyEvent.VK_T) { accTab = 1 - accTab; sfx(1); }
                else if (accTab == 0 && k >= KeyEvent.VK_1 && k <= KeyEvent.VK_4) buyUpgrade(k - KeyEvent.VK_1);
                return;
            case PAY: {
                char ch = e.getKeyChar();
                int digit = Character.isDigit(ch) ? Character.digit(ch, 10) : -1;
                if (digit < 0 && k >= KeyEvent.VK_NUMPAD0 && k <= KeyEvent.VK_NUMPAD9)
                    digit = k - KeyEvent.VK_NUMPAD0;
                if (payIsChain) {
                    if (digit >= 1 && digit <= 6) coinPick(digit - 1);
                    else if (k == KeyEvent.VK_BACK_SPACE) coinUndo();
                    else if (k == KeyEvent.VK_ENTER) padPress("OK");
                    return;
                }
                if (k == KeyEvent.VK_BACK_SPACE || k == KeyEvent.VK_DELETE) padPress("DEL");
                else if (k == KeyEvent.VK_ENTER) padPress("OK");
                else if (digit >= 0 && digit <= 9) padPress(Integer.toString(digit));
                return;
            }
            case FUEL:
                if (fuelGas != null && fuelGas.kind != 0) {
                    if (k >= KeyEvent.VK_1 && k <= KeyEvent.VK_3) shopBuy(k - KeyEvent.VK_1);
                    else if (k == KeyEvent.VK_ENTER || k == KeyEvent.VK_ESCAPE) endShop();
                    return;
                }
                if (enter) endFuel();
                return;
            case TERMINAL:
                if (k == KeyEvent.VK_ENTER) endTerminal();
                else if (k == KeyEvent.VK_SPACE || k == KeyEvent.VK_H) toggleHang();
                return;
            case WIN: case LOSE:
                menuKeys(k, enter);
                return;
            case INTRO: case SCENE:
                if (state == State.SCENE && sceneMode == 0 && scenePhase == 1 && sceneDecision == 0) {
                    if (k == KeyEvent.VK_Y) { answerAsk(0); return; }
                    if (k == KeyEvent.VK_N || k == KeyEvent.VK_ESCAPE) { answerAsk(1); return; }
                    if (k == KeyEvent.VK_UP || k == KeyEvent.VK_W) { askSel = 0; return; }
                    if (k == KeyEvent.VK_DOWN || k == KeyEvent.VK_S) { askSel = 1; return; }
                }
                if (enter) handleEnter();
                return;
            case PLAY:
                if (paused) {
                    if (k == KeyEvent.VK_P) togglePause(); else menuKeys(k, enter);
                    return;
                }
                break;
            default:
                return;
        }
        switch (k) {
            case KeyEvent.VK_LEFT: case KeyEvent.VK_A: kL = true; break;
            case KeyEvent.VK_RIGHT: case KeyEvent.VK_D: kR = true; break;
            case KeyEvent.VK_UP: case KeyEvent.VK_W: kU = true; break;
            case KeyEvent.VK_DOWN: case KeyEvent.VK_S: kD = true; break;
            case KeyEvent.VK_SPACE: pickup(); break;
            case KeyEvent.VK_C: collect(); break;
            case KeyEvent.VK_X: kick(); break;
            case KeyEvent.VK_V: cycleView(); break;
            case KeyEvent.VK_P: togglePause(); break;
            case KeyEvent.VK_B: honk(); break;
            case KeyEvent.VK_R: radioOn = !radioOn; if (!radioOn) radioShow = 0; say("Radio " + (radioOn ? "ON" : "OFF")); save(); break;
            default: break;
        }
    }

    @Override
    public void keyReleased(KeyEvent e) {
        switch (e.getKeyCode()) {
            case KeyEvent.VK_LEFT: case KeyEvent.VK_A: kL = false; break;
            case KeyEvent.VK_RIGHT: case KeyEvent.VK_D: kR = false; break;
            case KeyEvent.VK_UP: case KeyEvent.VK_W: kU = false; break;
            case KeyEvent.VK_DOWN: case KeyEvent.VK_S: kD = false; break;
            default: break;
        }
    }

    @Override public void keyTyped(KeyEvent e) { acTyped(e.getKeyChar()); }

    @Override
    public void mousePressed(MouseEvent e) {
        requestFocusInWindow();
        if (transPhase != 0) return;
        Point p = logical(e.getPoint());
        switch (state) {
            case STORY:
                storyClick(p);
                return;
            case TITLE:
                acAfterTitle();
                return;
            case LOGIN: case PROFILE:
                acClick(p);
                return;
            case MAINMENU: {
                int i = sunset.hit(p);
                if (i >= 0) { sunset.selected = i; activateMain(i); }
                return;
            }
            case HUB:
                for (int i = 0; i < 3; i++) if (hubRect(i).contains(p)) { hubSel = i; activateHub(i); return; }
                if (backBtn().contains(p)) goState(State.MAINMENU);
                return;
            case CHAPSEL:
                for (int i = 0; i < NCHAP; i++) if (chapRect(i).contains(p)) { chapSel = i; activateChapter(i); return; }
                if (backBtn().contains(p)) goState(State.HUB);
                return;
            case MENU:
                for (int i = 0; i < owned.length; i++) if (designRect(i, 190, 170).contains(p)) designClick(i, false);
                for (int i = 0; i < 4; i++) if (driverCard(i).contains(p)) { drvSel = i; save(); }
                if (startBtn().contains(p)) handleEnter();
                if (backBtn().contains(p)) goState(home());
                return;
            case GARAGE:
                if (tabBtn().contains(p)) { accTab = 1 - accTab; sfx(1); return; }
                if (accTab == 1) {
                    for (int c = 0; c < NACC; c++) for (int i = 0; i < ACC_NAME[c].length; i++) if (accRect(c, i).contains(p)) accClick(c, i);
                } else {
                    for (int i = 0; i < 4; i++) if (upBtn(i).contains(p)) buyUpgrade(i);
                    for (int i = 0; i < owned.length; i++) if (designRect(i, 415, 200).contains(p)) designClick(i, true);
                }
                if (backBtn().contains(p)) goState(home());
                return;
            case LICENSE:
                if (backBtn().contains(p)) goState(home());
                return;
            case SETTINGS:
                settingsClick(p);
                return;
            case PAY:
                if (payIsChain) { chainClick(p); return; }
                payClick(p);
                return;
            case FUEL:
                if (fuelGas != null && fuelGas.kind != 0) { shopClick(p); return; }
                endFuel();
                return;
            case TERMINAL:
                if (termGoBtn().contains(p)) endTerminal();
                else if (termHangBtn().contains(p)) toggleHang();
                return;
            case INTRO: case SCENE:
                if (state == State.SCENE && sceneMode == 0 && scenePhase == 1 && sceneDecision == 0) {
                    if (askAccept.contains(p)) answerAsk(0);
                    else if (askDecline.contains(p)) answerAsk(1);
                    return;
                }
                handleEnter();
                return;
            case WIN: case LOSE:
                if (resView != 0) { resViewClick(p); return; }
                for (int i = 0; i < resOpts.length; i++) if (optRect(i, resOpts.length).contains(p)) { resSel = i; resAction(resOpts[i]); return; }
                return;
            case PLAY:
                if (paused) {
                    for (int i = 0; i < resOpts.length; i++) if (optRect(i, resOpts.length).contains(p)) { resSel = i; resAction(resOpts[i]); return; }
                }
                break;
            default:
                break;
        }

    }

    @Override
    public void mouseReleased(MouseEvent e) { /* No on-screen HUD buttons remain. */ }

    @Override
    public void mouseMoved(MouseEvent e) {
        if (transPhase != 0) return;
        Point p = logical(e.getPoint());
        if (state == State.LOGIN || state == State.PROFILE) {
            acMouse = p;
        } else if (state == State.STORY) {
            storyHover(p);
        } else if (state == State.MAINMENU) {
            int i = sunset.hit(p);
            if (i >= 0 && i != sunset.selected) { sunset.selected = i; sfx(1); }
        } else if (state == State.HUB) {
            for (int i = 0; i < 3; i++) if (hubRect(i).contains(p) && hubSel != i) { hubSel = i; sfx(1); }
        } else if (state == State.CHAPSEL) {
            for (int i = 0; i < NCHAP; i++) if (chapRect(i).contains(p) && chapSel != i) { chapSel = i; sfx(1); }
        } else if (state == State.WIN || state == State.LOSE || (state == State.PLAY && paused)) {
            for (int i = 0; i < resOpts.length; i++) if (optRect(i, resOpts.length).contains(p)) resSel = i;
        }
    }

    @Override public void mouseDragged(MouseEvent e) { }
    @Override public void mouseClicked(MouseEvent e) { }
    @Override public void mouseEntered(MouseEvent e) { }
    @Override public void mouseExited(MouseEvent e) { }

    // ================================================================ painting
    @Override
    protected void paintComponent(Graphics gg) {
        super.paintComponent(gg);
        Graphics2D g = (Graphics2D) gg;
        g.setColor(Color.BLACK);
        g.fillRect(0, 0, getWidth(), getHeight());
        if (STRETCH) {
            viewSX = getWidth() / (double) W;
            viewSY = getHeight() / (double) H;
            viewX = 0;
            viewY = 0;
        } else {
            viewSX = viewSY = Math.min(getWidth() / (double) W, getHeight() / (double) H);
            viewX = (getWidth() - W * viewSX) / 2;
            viewY = (getHeight() - H * viewSY) / 2;
        }
        viewScale = viewSX;
        g.translate(viewX, viewY);
        g.scale(viewSX, viewSY);
        g.clipRect(0, 0, W, H);
        g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        paintState(g);
        drawAchToast(g);
        drawPhotoMsg(g);
        drawTransition(g);
    }

    void paintState(Graphics2D g) {
        switch (state) {
            case TITLE: drawTitle(g); return;
            case MAINMENU: sunset.drawMenu(g); musicPill(g); acDrawChip(g); return;
            case LOGIN: drawLogin(g); return;
            case PROFILE: drawProfile(g); return;
            case STORY: drawStory(g); return;
            case HUB: drawHub(g); return;
            case CHAPSEL: drawChapSel(g); return;
            case MENU: drawMenu(g); return;
            case GARAGE: drawGarage(g); return;
            case LICENSE: drawLicense(g); return;
            case SETTINGS: drawSettings(g); return;
            default: break;
        }
        Shape old = g.getClip();
        g.setClip(HUD_W, 0, W - HUD_W, H);
        if (state == State.SCENE) {
            if (sceneMode == 2) drawScene(g); else drawSceneCine(g);
        } else if (state == State.PAY) {
            drawPay(g);
        } else {
            int sx = 0, sy = 0;
            if (shakeOn && shake > 0 && state == State.PLAY) {
                sx = (int) ((rnd.nextDouble() - 0.5) * shake);
                sy = (int) ((rnd.nextDouble() - 0.5) * shake);
            }
            g.translate(sx, sy);
            if (pov) {
                drawPov(g);
            } else {
                g.translate(-WORLD_DX, 0);
                drawWorld(g);
                g.translate(WORLD_DX, 0);
                drawMsg(g, 66);
                drawAlerts(g, 108);
            }
            g.translate(-sx, -sy);
            drawAmbient(g);
            drawWeather(g);
            if (state == State.FUEL) drawFuelPanel(g);
            if (state == State.TERMINAL) drawTerminalPanel(g);
        }
        g.setClip(old);
        drawHud(g);
        if (state != State.SCENE && state != State.PAY && state != State.FUEL && state != State.TERMINAL) drawOverlay(g);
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
}
