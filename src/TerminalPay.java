import java.awt.*;
import java.util.ArrayList;
import java.util.List;

abstract class TerminalPay extends RequestsRadio {

    // ---- forward declarations: called from this layer (or lower), implemented in a layer further up the chain
    abstract double bumpTime();   // -> RunFlow
    abstract String evidence(String reason);   // -> RunFlow
    abstract int pickArchHere();   // -> Encounters
    abstract int seatsNeeded(int style);   // -> Encounters
    abstract int findSlot(int n);   // -> Encounters
    abstract void line(String who, String text);   // -> Encounters
    abstract void beginScene(int mode, List<Rider> people, Shed sh);   // -> Encounters
    abstract Rectangle payDelRect();   // -> PovView
    abstract Rectangle payOkRect();   // -> PovView
    abstract Rectangle paySlotRect(int i);   // -> PovView
    abstract void tone(double f0, double f1, double dur, double vol, int wave);   // -> Audio


    boolean spawnTerminal(double y) {
        if (nearFeature(y, 180)) return false;
        Term tm = new Term();
        tm.y = y;
        for (int i = 0; i < 4; i++) tm.pj[i] = rnd.nextInt(JEEP_COL.length - 1);
        terms.add(tm);
        say("TERMINAL sa kanan! Pumasok at hintayin ang barker para mapuno ang jeep.");
        return true;
    }

    void updateTerminals(double dt, double f) {
        for (Term tm : terms) tm.y += speed * f;
        terms.removeIf(tm -> tm.y > H + 220);
        termT -= dt;
        if (termT <= 0) {
            if (terms.isEmpty() && spawnTerminal(-230)) termT = 50 + rnd.nextDouble() * 30;
            else termT = 1.5;
        }
    }

    Term nearestTerminal() {
        Term best = null;
        double bd = 1e9;
        for (Term tm : terms) {
            double cx = CURB_R + roadShift(tm.y);
            double dx = Math.abs(cx - jx), dy = Math.abs(tm.y - JEEP_Y);
            if (dx < 140 && dy < 110 && dy < bd) { best = tm; bd = dy; }
        }
        return best;
    }

    void startTerminal(Term tm) {
        curTerm = tm;
        tQueue.clear();
        int n = 3 + rnd.nextInt(3);
        for (int i = 0; i < n; i++) tQueue.add(newWaiting(pickArchHere(), -1, null));
        tAhead = 1 + rnd.nextInt(2);
        tAheadT = 2.4;
        tBoardT = 0.5;
        tArriveT = 1.0;
        tClock = 0;
        tWait = 0;
        tBoarded = 0;
        tHang = false;
        tFull = false;
        tLine = "Pila muna po! May " + tAhead + " pang jeep na nauuna sa inyo.";
        tLineT = 2.4;
        go(() -> { state = State.TERMINAL; kL = kR = kU = kD = false; sfx(1); });
    }

    void updateTerminal(double dt) {
        tClock += dt;
        tWait += dt;
        timeLeft -= dt;                                  // waiting for passengers costs time!
        if (timeLeft <= 0) { timeLeft = 0; endTerminal(); return; }
        tLineT -= dt;
        tArriveT -= dt;
        if (tArriveT <= 0) {
            tArriveT = 1.0 + rnd.nextDouble() * 1.4;
            if (tQueue.size() < 6) tQueue.add(newWaiting(pickArchHere(), -1, null));
        }
        if (tAhead > 0) {                                // other jeepneys load first
            tAheadT -= dt;
            if (tAheadT <= 0) {
                tAhead--;
                tAheadT = 2.4;
                tLine = tAhead > 0 ? "Isa pa bago kayo, kabayan. Hintay lang po!" : "Kayo na po, kabayan! Sakay na! Bayan, bayan!";
                tLineT = 2.4;
                sfx(9);
            }
            return;
        }
        tBoardT -= dt;
        if (tBoardT > 0) return;
        tBoardT = 0.75 + rnd.nextDouble() * 0.45;
        for (int i = 0; i < tQueue.size(); i++) {
            Rider r = boardOne(tQueue.get(i), tHang);
            if (r == null) continue;
            tQueue.remove(i);
            tBoarded++;
            tFull = false;
            sfx(1);
            tLine = reqActive(r) ? "\"" + reqLine(r) + "\"" : BARKER[rnd.nextInt(BARKER.length)];
            tLineT = reqActive(r) ? 2.6 : 1.6;
            return;
        }
        if (!tQueue.isEmpty()) {                         // somebody is waiting but nobody fits
            tFull = true;
            if (tLineT <= 0) {
                tLine = (tHang || findExtraSlot() < 0) ? "Puno na po! Alis na, driver!" : "Puno na ang upuan! Pasabitin ba ang iba? (SPACE)";
                tLineT = 2.4;
            }
        } else if (tLineT <= 0) {
            tLine = BARKER[rnd.nextInt(BARKER.length)];
            tLineT = 2.0;
        }
    }

    void toggleHang() {
        tHang = !tHang;
        tFull = false;
        tLine = tHang ? "Sige, sabit na po sa likod! Kapit mabuti!" : "Sige, uupo na lang po ang sasakay.";
        tLineT = 2.2;
        sfx(1);
    }

    void endTerminal() {
        if (curTerm != null) curTerm.used = true;
        int seated = 0;
        for (int i = 0; i < NSEAT; i++) if (seats[i] != null) seated++;
        final int fee = tBoarded > 0 ? 10 : 0;
        final int bonus = seated >= NSEAT ? 30 : 0;
        money = Math.max(0, money - fee) + bonus;
        scoreFares += bonus;
        final String m = tBoarded == 0 ? "Umalis ka sa terminal nang walang nasakay."
                : "Alis na! " + tBoarded + " ang nasakay" + (bonus > 0 ? " - FULL! +P30" : "") + (fee > 0 ? " (-P10 kay barker)" : "")
                + (hangCount() > 0 ? ". Ingat, may nakasabit!" : "");
        hangPrompt = null;
        go(() -> {
            state = State.PLAY;
            say(m);
            if (bonus > 0) floatText(jx, JEEP_Y - 70, "FULL! +P30", new Color(255, 215, 60));
        });
    }

    Rectangle termGoBtn() { return new Rectangle((W - 680) / 2 + 40, 96 + 462, 300, 54); }

    Rectangle termHangBtn() { return new Rectangle((W - 680) / 2 + 360, 96 + 462, 280, 54); }

    // ================================================================ standing + hanging passengers
    // Slots 0-7 are the benches, 8-9 are standing in the aisle (tayo) and 10-11 hang on the rear step (sabit).
    // Extra riders pay +P5, but the jeep gets slower, hangers can fall off and traffic police fine overloaded jeeps.
    int freeSeatCount() {
        int n = 0;
        for (int i = 0; i < NSEAT; i++) if (seats[i] == null) n++;
        return n;
    }

    int findExtraSlot() {
        for (int i = NSEAT; i < NSLOT; i++) if (seats[i] == null) return i;
        return -1;
    }

    int extraCount() {
        int n = 0;
        for (int i = NSEAT; i < NSLOT; i++) if (seats[i] != null) n++;
        return n;
    }

    int hangCount() {
        int n = 0;
        for (int i = NSEAT + NSTAND; i < NSLOT; i++) if (seats[i] != null) n++;
        return n;
    }

    /** Seat (or, if allowed, stand/hang) one waiting person. Returns the new rider, or null when there is no room. */
    Rider boardOne(Waiting w, boolean allowExtra) {
        int need = seatsNeeded(w.style);
        int slot = findSlot(need);
        boolean extra = false;
        if (slot < 0 && allowExtra && need == 1) {
            slot = findExtraSlot();
            extra = slot >= 0;
        }
        if (slot < 0) return null;
        Rider r = new Rider();
        int reg = w.regular + (extra ? 5 : 0);
        r.regular = reg;
        r.disc = w.disc;
        r.fare = w.disc != 0 ? reg * 4 / 5 : reg;
        r.cheat = w.cheat;
        r.auto = !w.cheat && rnd.nextDouble() < 0.4;
        r.shirt = w.shirt;
        r.skin = w.skin;
        r.style = w.style;
        r.dest = w.dest;
        r.wantKind = w.wantKind;
        r.readyAt = 1.2 + rnd.nextDouble() * 1.5;
        r.total = r.readyAt + 5 + rnd.nextDouble() * 5;
        if (r.style == ST_OFFICE) { r.total = r.readyAt + 3 + rnd.nextDouble() * 3; r.offLimit = 8; r.latePen = 20; }
        if (r.style == ST_TOURIST) { r.total = r.readyAt + 8 + rnd.nextDouble() * 4; r.offLimit = 22; }
        seats[slot] = r;
        lifePax++;
        achBoard();
        storyBoard(r);
        assignRequest(r);
        if (need == 2) {
            Rider c = new Rider();
            c.cargo = true; c.owner = r; c.st = 2; c.style = ST_VENDOR; c.shirt = r.shirt; c.skin = r.skin; c.total = 1e9;
            seats[slot + 1] = c;
        }
        return r;
    }

    void fall(int i, String why) {
        Rider r = seats[i];
        if (r == null) return;
        seats[i] = null;
        Flyer fl = new Flyer();
        fl.x = jx + SLOT_X[i];
        fl.y = JEEP_Y + 64;
        fl.vx = rnd.nextBoolean() ? -2.5 : 2.5;
        fl.life = 1.6;
        fl.shirt = r.shirt;
        fl.skin = r.skin;
        flyers.add(fl);
        money = Math.max(0, money - 40);
        timeLeft -= 3;
        shake = Math.max(shake, 10);
        floatText(jx, JEEP_Y + 80, "NAHULOG! -P40", new Color(255, 90, 90));
        say(why + " -P40 pang-ospital, -3s");
        sfx(3);
    }

    void dropHangers(double p, String why) {
        for (int i = NSEAT + NSTAND; i < NSLOT; i++) {
            if (seats[i] != null && rnd.nextDouble() < p) fall(i, why);
        }
    }

    void updateExtras(double dt, double f) {
        // standing riders take a bench as soon as one frees up; hanging ones move inside a little later
        for (int i = NSEAT; i < NSLOT; i++) {
            Rider r = seats[i];
            if (r == null || r.cargo) continue;
            boolean stand = i < NSEAT + NSTAND;
            if (r.t < (stand ? 0.8 : 3.0)) continue;
            int s = findSlot(1);
            if (s >= 0) {
                seats[s] = r;
                seats[i] = null;
                floatText(jx, JEEP_Y + 10, stand ? "Umupo na!" : "Pumasok na sa loob!", new Color(150, 235, 170));
            }
        }
        int hang = hangCount();
        if (hang > 0) {
            double steer = (kR ? 1 : 0) - (kL ? 1 : 0);
            double p = 0;
            if (kD && speed > 5.5) p += 0.28;                       // slamming the brakes
            if (steer != 0 && speed > 8.0) p += 0.12;               // swerving fast
            if (curCond == C_RAIN || curCond == C_STORM) p *= 1.5;
            if (p > 0) {
                for (int i = NSEAT + NSTAND; i < NSLOT; i++) {
                    if (seats[i] != null && rnd.nextDouble() < p * dt) fall(i, "Nahulog ang nakasabit sa biglang galaw!");
                }
            }
            // traffic enforcers spot overloaded jeepneys
            if (pol == null && polCool <= 0 && rnd.nextDouble() < dt * 0.012 * hang * (1 + level * 0.01)) {
                violation("Overloading - may nakasabit sa likod!", 100);
            }
        }
    }

    // ---------------------------------------------------------------- police + traffic violations
    void violation(String why, int fine) {
        if (school && pendingEnd == 0) { pendingEnd = 2; say("Citation! Traffic school failed."); }
        if (pol != null) {
            if (pol.st < 2) { pol.fine += fine / 2; say(why + " Dagdag multa!"); }
            return;
        }
        if (polCool > 0) { say(why + " (buti na lang walang pulis)"); return; }
        pol = new Police();
        pol.x = jx;
        pol.y = H + 170;
        pol.st = 0;
        pol.reason = why;
        pol.fine = fine;
        sirenT = 0;
        say(why + " Hinahabol ka ng pulis!");
        sfx(5);
    }

    void updatePolice(double dt, double f) {
        polCool -= dt;
        if (pol == null) return;
        Police p = pol;
        if (p.st == 3) return;
        if (p.st < 2) {
            sirenT -= dt;
            if (sirenT <= 0) {
                sirenT = 0.7;
                sirenFlip = !sirenFlip;
                if (sirenFlip) tone(900, 700, 0.3, 0.16, 1); else tone(700, 900, 0.3, 0.16, 1);
            }
        }
        if (p.st == 0) {
            p.y -= (2.8 + Math.min(1.5, level * 0.03)) * f;
            p.x += clamp(jx - p.x, -3.5 * f, 3.5 * f);
            if (p.y <= JEEP_Y + 110) { p.st = 1; p.t = 0; p.stopT = 0; say("PULIS! HUMINTO! Bagalan hanggang tumigil!"); }
        } else if (p.st == 1) {
            p.y += (JEEP_Y + 110 - p.y) * 0.2 * f;
            p.x += clamp(jx - p.x, -3.5 * f, 3.5 * f);
            p.t += dt;
            if (speed <= 0.3) p.stopT += dt; else p.stopT = Math.max(0, p.stopT - dt);
            if (p.stopT >= 1.2) {
                startTicket(p, false);
            } else if (p.t > 11) {
                timeLeft -= bumpTime() + 2;
                shake = 16;
                sfx(2);
                startTicket(p, true);
            }
        } else if (p.st == 2) {
            p.y -= 9 * f;
            if (p.y < -260) pol = null;
        }
    }

    void startTicket(Police p, boolean rammed) {
        int fine = rammed ? p.fine * 2 : p.fine;
        ticketFine = fine;
        p.st = 3;
        sceneLines = new ArrayList<>();
        line("P", "Magandang araw po, sir. Pakipakita po ng lisensya at rehistro.");
        line("D", "Eto po, sir. Ano po ba ang nagawa ko?");
        line("P", rammed ? "Sir, hindi po kayo huminto agad nang pinahinto namin kayo. Doble po ang multa." : "Nilabag po ninyo ang batas-trapiko: " + p.reason);
        String ev = evidence(p.reason);
        if (!ev.isEmpty()) line("P", ev);
        line("P", "P" + fine + " po ang multa. Sa susunod, mag-ingat po tayo.");
        if (!school) line("P", "May " + ticketPts(fine) + " demerit point po ito sa lisensya ninyo (" + Math.min(DEMERIT_MAX, demerits + ticketPts(fine)) + "/" + DEMERIT_MAX + ").");
        line("D", "Opo, sir. Pasensya na po, hindi na po mauulit.");
        Rider cop = new Rider();
        cop.skin = SKINS[2];
        cop.shirt = new Color(40, 70, 160);
        cop.style = 2;
        Shed hid = new Shed();
        hid.hidden = true;
        hid.roof = Color.GRAY;
        go(() -> beginScene(2, java.util.Collections.singletonList(cop), hid));
    }

    // ---------------------------------------------------------------- fuel station scene
    void startFuel(Gas gs) {
        if (heat > 40 || overheatT > 0) { overheatT = 0; heat = 20; say("Binuhusan ng tubig ang makina - lumamig na! (Sa vulcanizing ang flat tyre.)"); }
        fuelGas = gs;
        fuelCost = 0;
        pumpDone = false;
        fuelClick = 0;
        go(() -> { state = State.FUEL; kL = kR = kU = kD = false; });
    }

    void updateFuel(double dt) {
        if (fuelGas != null && fuelGas.kind != 0) return;                 // shops have no pump
        if (pumpDone) return;
        double add = Math.min(16 * dt, fuelCap - fuel);
        double cost = add * gasPrice();
        if (cost > money) {
            add = money / gasPrice();
            cost = money;
            pumpDone = true;
        }
        fuel += add;
        money -= cost;
        fuelCost += cost;
        fuelClick -= dt;
        if (fuelClick <= 0 && add > 0) { fuelClick = 0.22; tone(300, 340, 0.05, 0.12, 1); }
        if (fuel >= fuelCap - 0.01) { fuel = fuelCap; pumpDone = true; }
        if (pumpDone) sfx(8);
    }

    void endFuel() {
        if (fuelCost > 0) refuels++;
        String m = fuelCost > 0 ? "Nagpagas ka! -P" + (int) Math.round(fuelCost) : "Hindi ka nagpagas.";
        go(() -> {
            state = State.PLAY;
            lowWarned = fuel < fuelCap * 0.25;
            stallT = 0;
            say(m);
        });
    }

    // ---------------------------------------------------------------- fare + change scene
    void startPay(Rider r) {
        payRider = r;
        for (int pz : new int[]{16 | 32, 16 | 32 | 4}) npcSprite(r.skin, r.shirt, r.style, pz, false);   // pre-build so the pay screen never hitches
        payFare = r.fare;
        int[] dens = {20, 50, 100, 200, 500};
        List<Integer> opts = new ArrayList<>();
        for (int d : dens) if (d >= payFare && (level >= 8 || d <= 100) && (level >= 20 || d <= 200)) opts.add(d);
        int bill;
        if (opts.contains(payFare) && rnd.nextDouble() < 0.15) {
            bill = payFare;
        } else {
            List<Integer> o2 = new ArrayList<>(opts);
            o2.remove(Integer.valueOf(payFare));
            bill = o2.isEmpty() ? payFare : o2.get(rnd.nextInt(o2.size()));
        }
        payBill = bill;
        payChange = bill - payFare;
        payInput.setLength(0);
        payPhase = 0;
        payT = 0;
        payResT = 0;
        payOk = false;
        payMsg = "";
        payChain.clear();
        payIsChain = false;
        payHandSeen = 0;
        java.util.Arrays.fill(trayCnt, 0);
        trayOrder.clear();
        int ps = -1;
        for (int i = 0; i < seats.length; i++) if (seats[i] == r) ps = i;
        if (ps >= 0 && rnd.nextDouble() < 0.55) {            // "Pakibayad po!" - the fare comes through the riders sitting nearer the driver
            List<Integer> cand = new ArrayList<>();
            for (int j = 0; j < seats.length; j++) if (j != ps && seats[j] != null && !seats[j].cargo && SLOT_Y[j] < SLOT_Y[ps]) cand.add(j);
            cand.sort((a, b) -> SLOT_Y[b] - SLOT_Y[a]);
            for (int j = 0; j < cand.size() && payChain.size() < 3; j++) payChain.add(seats[cand.get(j)]);
            payIsChain = !payChain.isEmpty();
        }
        payPassDur = payIsChain ? 1.0 + 0.7 * payChain.size() : 1.6;

        // Exact fare: accept it immediately. There is no change to calculate,
        // so keep the player in the driving view instead of opening the PAY screen.
        if (payChange == 0) {
            payRider.st = 2;
            runPaid++;
            if (payRider.disc != 0) discGiven += payRider.regular - payRider.fare;
            scoreFares += payFare;
            money += payFare;
            if (mode == Mode.ENDLESS) timeLeft = Math.min(120, timeLeft + 4);
            lifeChangeOk++;
            rnPayOk++;
            payOk = true;
            payMsg = "Sakto! Walang sukli. +P" + payFare;
            floatText(jx, JEEP_Y - 40, "SAKTO! +P" + payFare, new Color(110, 235, 150));
            sfx(0);
            checkAch();
            payRider = null;
            return;
        }

        go(() -> { state = State.PAY; kL = kR = kU = kD = false; requestFocusInWindow(); sfx(10); });
    }

    void updatePay(double dt) {
        payT += dt;
        if (payPhase == 0 && payT > payPassDur) payPhase = 1;
        if (payIsChain && (payPhase == 0 || payPhase == 2)) {             // a little tick every time the money changes hands
            int nn = payChain.size();
            double pr = payPhase == 0 ? clamp((payT - 0.25) / Math.max(0.2, payPassDur - 0.25), 0, 1) : clamp(payResT / (0.55 + 0.45 * nn), 0, 1);
            int hop = (int) (pr * (nn + 1));
            if (hop > payHandSeen && pr < 1) { payHandSeen = hop; tone(520 + 70 * hop, 560 + 70 * hop, 0.05, 0.13, 0); }
        }
        if (payPhase == 2) {
            payResT += dt;
            if (payResT > 3.4) endPay();
        }
    }

    void padPress(String k) {
        if (payIsChain) {                                                  // coin purse instead of the keypad
            if (payPhase == 2) endPay();
            else if (payPhase == 1 && k.equals("OK")) submitPay();
            else if (payPhase == 1 && k.equals("DEL")) coinUndo();
            return;
        }
        if (payPhase == 2) { endPay(); return; }
        if (payPhase != 1) return;
        if (k.equals("DEL")) {
            if (payInput.length() > 0) payInput.setLength(payInput.length() - 1);
        } else if (k.equals("OK")) {
            submitPay();
        } else if (payInput.length() < 4) {
            payInput.append(k);
            tone(600, 600, 0.04, 0.12, 0);
        }
    }


    // ---------------------------------------------------------------- "Pakibayad po" chain
    int trayTotal() {
        int t = 0;
        for (int i = 0; i < COIN_D.length; i++) t += COIN_D[i] * trayCnt[i];
        return t;
    }

    void coinPick(int i) {
        if (payPhase != 1 || i < 0 || i >= COIN_D.length || trayTotal() + COIN_D[i] > 999) return;
        trayCnt[i]++;
        trayOrder.add(i);
        tone(700 + i * 90, 900 + i * 90, 0.05, 0.14, 0);
    }

    void coinUndo() {
        if (payPhase != 1 || trayOrder.isEmpty()) return;
        int i = trayOrder.remove(trayOrder.size() - 1);
        trayCnt[i]--;
        tone(420, 300, 0.05, 0.12, 0);
    }

    Rectangle coinRect(int i) { return paySlotRect(i); }
    Rectangle coinUndoRect() { return payDelRect(); }
    Rectangle coinOkRect() { return payOkRect(); }

    void chainClick(Point p) {
        if (payPhase == 2) { endPay(); return; }
        if (payPhase != 1) return;
        for (int i = 0; i < COIN_D.length; i++) if (coinRect(i).contains(p)) { coinPick(i); return; }
        if (coinUndoRect().contains(p)) coinUndo();
        else if (coinOkRect().contains(p)) submitPay();
    }

    void submitPay() {
        if (!payIsChain && payInput.length() == 0) return;
        int given = payIsChain ? trayTotal() : Integer.parseInt(payInput.toString());
        payRider.st = 2;
        runPaid++;
        if (payRider.disc != 0) discGiven += payRider.regular - payRider.fare;
        scoreFares += payFare;
        if (given == payChange) {
            if (mode == Mode.ENDLESS) timeLeft = Math.min(120, timeLeft + 4);
            money += payFare;
            payOk = true;
            lifeChangeOk++;
            rnPayOk++;
            if (payIsChain) {
                lifeChainOk++;
                rnChain++;
                moment(14 + payChain.size() * 3, "Tamang sukli sa Pakibayad po - " + (payChain.size() + 1) + " kamay ang dinaanan!");
            }
            payMsg = payChange == 0 ? "Sakto! Walang sukli. +P" + payFare : "Tama ang sukli! +P" + payFare;
            sfx(0);
        } else if (given > payChange) {
            int diff = given - payChange;
            money = Math.max(0, money + payFare - diff);
            payMsg = "Sobra ang sukli mo! Tama: P" + payChange + "  (-P" + diff + ")";
            sfx(5);
        } else {
            money = Math.max(0, money + payFare - 10);
            payMsg = "Kulang ang sukli! Tama: P" + payChange + "  (-P10)";
            sfx(5);
        }
        payPhase = 2;
        payResT = 0;
        payHandSeen = 0;
        checkAch();
    }

    void endPay() {
        go(() -> state = State.PLAY);
    }
}
