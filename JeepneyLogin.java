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
 * LOGIN  - accounts: register, login, profile, password, saved data and the login/profile screens.
 */
abstract class JeepneyLogin extends JeepneyDesign {
    // ---- hooks: implemented in a later file of the chain (JeepneyRush extends ... ), declared here so this layer can call them
    abstract void loadSave();
    abstract void save();
    abstract void go(Runnable r);
    abstract void goState(State st);
    abstract void toggleMute();

    boolean acBadges;

    Rectangle acBadgeBtn() { return new Rectangle(146, 496, 190, 46); }

    // ================================================================ PLAYER ACCOUNTS  (Create / Read / Update / Delete + Login / Logout)
    //
    //  * Every player account is stored on this computer with java.util.prefs (no files or database needed):
    //        <package node> / accounts / <username> : user, name, salt, hash, created, prev, last, logins, id
    //        <package node> / accounts / <username> / game : all of that player's progress (money, story chapters, upgrades ...)
    //  * Passwords are never stored in plain text - only a salted SHA-256 hash.
    //  * Each account has its OWN save data, so two players on one computer do not share progress.

    /** One text box of the login / register / edit forms. kind: 0 = username, 1 = password, 2 = display name. */
    static final class AcField {
        final String label;
        final int kind, max;
        final StringBuilder v = new StringBuilder();
        AcField(String label, int kind, int max) { this.label = label; this.kind = kind; this.max = max; }
    }

    static final int AC_X = 250, AC_W = 500, AC_Y = 165, AC_STEP = 66, AC_FH = 42;             // display name of the logged-in player
    final List<AcField> acFlds = new ArrayList<>();
    int acFocus;                     // which text box has the cursor
    int acAuth;                      // LOGIN screen:   0 = LOG IN, 1 = REGISTER
    int acProf;                      // PROFILE screen: 0 = view, 1 = edit name, 2 = change password, 3 = delete account
    boolean acShow;                  // show passwords as text
    String acMsg = "";
    boolean acOk;
    double acMsgUntil;
    Point acMouse;
    String[][] acRows = new String[0][];

    // ---------------------------------------------------------------- storage helpers
    static java.util.prefs.Preferences prefsRoot() { return java.util.prefs.Preferences.userNodeForPackage(JeepneyRush.class); }
    static java.util.prefs.Preferences acRoot() { return prefsRoot().node("accounts"); }

    boolean acExists(String key) {
        try { return acRoot().nodeExists(key); } catch (Exception e) { return false; }
    }

    /** Where the current player's progress lives (before anybody logs in this is the old, shared save). */
    java.util.prefs.Preferences gameNode() {
        if (curUser == null) return prefsRoot();
        return acRoot().node(curUser).node("game");
    }

    static String hex(byte[] b) {
        StringBuilder s = new StringBuilder();
        for (byte x : b) s.append(String.format("%02x", x));
        return s.toString();
    }

    static String acSalt() {
        byte[] b = new byte[12];
        new java.security.SecureRandom().nextBytes(b);
        return hex(b);
    }

    static String acHash(String salt, String pw) {
        try {
            return hex(java.security.MessageDigest.getInstance("SHA-256").digest((salt + ":" + pw).getBytes(java.nio.charset.StandardCharsets.UTF_8)));
        } catch (Exception e) { return pw; }
    }

    static String acDate(long t) { return new java.text.SimpleDateFormat("MMM d, yyyy  h:mm a").format(new java.util.Date(t)); }

    static String acCheckUser(String u) {
        if (u.length() < 3) return "Username must be at least 3 characters.";
        for (char c : u.toCharArray()) if (!((c < 128 && Character.isLetterOrDigit(c)) || c == '_')) return "Username: letters, numbers and _ only.";
        return null;
    }

    static String acCheckPass(String p) {
        if (p.length() < 4) return "Password must be at least 4 characters.";
        if (p.indexOf(' ') >= 0) return "Password cannot contain spaces.";
        return null;
    }

    // ---------------------------------------------------------------- CREATE
    /** Registers a new account and logs it in. Returns an error message, or null on success. */
    String acRegister(String user, String name, String pw, String pw2) {
        String e = acCheckUser(user);
        if (e != null) return e;
        e = acCheckPass(pw);
        if (e != null) return e;
        if (!pw.equals(pw2)) return "Passwords do not match.";
        String key = user.toLowerCase();
        if (acExists(key)) return "That username is already taken.";
        if (name.isEmpty()) name = user;
        boolean moved = false;
        try {
            java.util.prefs.Preferences root = acRoot();
            boolean first = root.childrenNames().length == 0;
            int id = root.getInt("nextId", 1);
            root.putInt("nextId", id + 1);
            java.util.prefs.Preferences a = root.node(key);
            String salt = acSalt();
            a.put("user", user);
            a.put("name", name);
            a.put("salt", salt);
            a.put("hash", acHash(salt, pw));
            a.putLong("created", System.currentTimeMillis());
            a.putLong("prev", 0);
            a.putLong("last", 0);
            a.putInt("logins", 0);
            a.putInt("id", id);
            if (first) moved = acClaimLegacy(a.node("game"));   // the very first account inherits the old single-player save
            a.flush();
            root.flush();
        } catch (Exception ex) {
            return "Could not create the account.";
        }
        acEnter(key, name, moved ? "Account created - your old progress was moved here!" : "Account created! Welcome, " + name + "!");
        return null;
    }

    /** Copies the pre-accounts save data (stored directly on the package node) into the first account, once. */
    boolean acClaimLegacy(java.util.prefs.Preferences dest) {
        try {
            java.util.prefs.Preferences root = prefsRoot();
            if (root.getBoolean("legacyClaimed", false)) return false;
            boolean any = false;
            for (String k : root.keys()) {
                if (k.equals("legacyClaimed") || k.equals("lastUser")) continue;
                String v = root.get(k, null);
                if (v != null) { dest.put(k, v); any = true; }
            }
            root.putBoolean("legacyClaimed", true);
            root.flush();
            return any;
        } catch (Exception ex) { return false; }
    }

    // ---------------------------------------------------------------- LOGIN
    String acLogin(String user, String pw) {
        if (user.isEmpty() || pw.isEmpty()) return "Enter your username and password.";
        if (acCheckUser(user) != null) return "Invalid username or password.";
        String key = user.toLowerCase();
        if (!acExists(key)) return "Invalid username or password.";
        try {
            java.util.prefs.Preferences a = acRoot().node(key);
            if (!acHash(a.get("salt", ""), pw).equals(a.get("hash", ""))) return "Invalid username or password.";
            acEnter(key, a.get("name", a.get("user", user)), null);
            return null;
        } catch (Exception ex) { return "Could not read the account."; }
    }

    /** Makes an account the active one: loads ITS progress and goes to the main menu. */
    void acEnter(String key, String name, String note) {
        curUser = key;
        curName = name;
        try {
            java.util.prefs.Preferences a = acRoot().node(key);
            a.putLong("prev", a.getLong("last", 0));
            a.putLong("last", System.currentTimeMillis());
            a.putInt("logins", a.getInt("logins", 0) + 1);
            prefsRoot().put("lastUser", a.get("user", key));
            a.flush();
            prefsRoot().flush();
        } catch (Exception ignored) { }
        loadSave();
        save();
        sunset.player = name;
        sunset.note = note;
        go(() -> { state = State.MAINMENU; sunset.selected = 0; sunset.onShowMenu(); acFlds.clear(); });
    }

    // ---------------------------------------------------------------- LOGOUT
    void acLogout() {
        save();
        curUser = null;
        curName = "";
        sunset.player = null;
        sunset.note = null;
        acOpenLogin("You have been logged out.", true);
    }

    // ---------------------------------------------------------------- READ
    void acRefresh() {
        String user = curUser;
        long created = 0, prev = 0;
        int logins = 0, id = 0;
        try {
            java.util.prefs.Preferences a = acRoot().node(curUser);
            user = a.get("user", curUser);
            created = a.getLong("created", 0);
            prev = a.getLong("prev", 0);
            logins = a.getInt("logins", 0);
            id = a.getInt("id", 0);
        } catch (Exception ignored) { }
        int ch = 0;
        for (boolean b : chapDone) if (b) ch++;
        acRows = new String[][]{
                {"ACCOUNT ID", String.format("#%04d", id)},
                {"USERNAME", user},
                {"DISPLAY NAME", curName},
                {"MEMBER SINCE", created == 0 ? "-" : acDate(created)},
                {"LAST LOGIN", prev == 0 ? "First time here!" : acDate(prev)},
                {"TIMES LOGGED IN", "" + logins},
                {"MONEY", "P" + wallet},
                {"STORY CHAPTERS", ch + " / " + NCHAP},
                {"RUNS  (WON)", lifeRuns + "  (" + lifeWins + ")"}};
    }

    // ---------------------------------------------------------------- UPDATE
    String acRename(String name) {
        name = name.trim();
        if (name.isEmpty()) return "Display name can't be empty.";
        try {
            java.util.prefs.Preferences a = acRoot().node(curUser);
            a.put("name", name);
            a.flush();
        } catch (Exception ex) { return "Could not save the change."; }
        curName = name;
        sunset.player = name;
        return null;
    }

    String acChangePw(String cur, String np, String np2) {
        try {
            java.util.prefs.Preferences a = acRoot().node(curUser);
            if (!acHash(a.get("salt", ""), cur).equals(a.get("hash", ""))) return "Current password is incorrect.";
            String e = acCheckPass(np);
            if (e != null) return e;
            if (!np.equals(np2)) return "New passwords do not match.";
            if (np.equals(cur)) return "New password must be different.";
            String salt = acSalt();
            a.put("salt", salt);
            a.put("hash", acHash(salt, np));
            a.flush();
            return null;
        } catch (Exception ex) { return "Could not save the change."; }
    }

    // ---------------------------------------------------------------- DELETE
    String acDelete(String pw) {
        try {
            java.util.prefs.Preferences a = acRoot().node(curUser);
            if (!acHash(a.get("salt", ""), pw).equals(a.get("hash", ""))) return "Incorrect password.";
            a.removeNode();
            acRoot().flush();
            java.util.prefs.Preferences root = prefsRoot();
            if (curUser.equalsIgnoreCase(root.get("lastUser", ""))) root.remove("lastUser");
            root.flush();
        } catch (Exception ex) { return "Could not delete the account."; }
        curUser = null;
        curName = "";
        sunset.player = null;
        sunset.note = null;
        return null;
    }

    // ---------------------------------------------------------------- screens: open / forms
    void acAfterTitle() {
        if (curUser == null) acOpenLogin("", true); else goState(State.MAINMENU);
    }

    void acOpenLogin(String msg, boolean ok) {
        go(() -> {
            state = State.LOGIN;
            acAuth = 0;
            acLoginForm();
            acMsg = msg;
            acOk = ok;
            acMsgUntil = uiClock + 5;
        });
    }

    void acLoginForm() {
        acFlds.clear();
        acFocus = 0;
        acShow = false;
        acMsg = "";
        acFlds.add(new AcField("USERNAME", 0, 16));
        if (acAuth == 1) acFlds.add(new AcField("DISPLAY NAME  (optional)", 2, 16));
        acFlds.add(new AcField("PASSWORD", 1, 24));
        if (acAuth == 1) acFlds.add(new AcField("CONFIRM PASSWORD", 1, 24));
        if (acAuth == 0) {
            String last = prefsRoot().get("lastUser", "");
            if (!last.isEmpty()) { acFlds.get(0).v.append(last); acFocus = 1; }
        }
    }

    void acOpenProfileScreen() {
        go(() -> { state = State.PROFILE; acOpenProfile(0); });
    }

    void acOpenProfile(int mode) {
        acProf = mode;
        acBadges = false;
        acFlds.clear();
        acFocus = 0;
        acShow = false;
        acMsg = "";
        if (mode == 0) acRefresh();
        else if (mode == 1) { AcField f = new AcField("DISPLAY NAME", 2, 16); f.v.append(curName); acFlds.add(f); }
        else if (mode == 2) {
            acFlds.add(new AcField("CURRENT PASSWORD", 1, 24));
            acFlds.add(new AcField("NEW PASSWORD", 1, 24));
            acFlds.add(new AcField("CONFIRM NEW PASSWORD", 1, 24));
        } else acFlds.add(new AcField("TYPE YOUR PASSWORD TO CONFIRM", 1, 24));
    }

    void acFail(String m) {
        acMsg = m;
        acOk = false;
        acMsgUntil = uiClock + 5;
        sfx(5);
    }

    void acGood(String m) {
        acMsg = m;
        acOk = true;
        acMsgUntil = uiClock + 5;
        sfx(8);
    }

    String acVal(int i) { return acFlds.get(i).v.toString(); }

    void acSubmit() {
        if (acFlds.isEmpty() || transPhase != 0) return;
        String err;
        if (state == State.LOGIN) {
            if (acAuth == 0) err = acLogin(acVal(0).trim(), acVal(1));
            else err = acRegister(acVal(0).trim(), acVal(1).trim(), acVal(2), acVal(3));
            if (err != null) acFail(err);
            else sfx(acAuth == 1 ? 6 : 8);
            return;
        }
        switch (acProf) {
            case 1:
                err = acRename(acVal(0));
                if (err != null) { acFail(err); return; }
                acOpenProfile(0);
                acGood("Display name updated!");
                break;
            case 2:
                err = acChangePw(acVal(0), acVal(1), acVal(2));
                if (err != null) { acFail(err); return; }
                acOpenProfile(0);
                acGood("Password changed!");
                break;
            case 3:
                err = acDelete(acVal(0));
                if (err != null) { acFail(err); return; }
                sfx(7);
                acOpenLogin("Your account was deleted.", true);
                break;
            default: break;
        }
    }

    // ---------------------------------------------------------------- keyboard / mouse
    void acKey(KeyEvent e) {
        int k = e.getKeyCode();
        if (state == State.PROFILE && acBadges) {                         // badge wall: any of these closes it
            if (k == KeyEvent.VK_ESCAPE || k == KeyEvent.VK_B || k == KeyEvent.VK_ENTER) { acBadges = false; sfx(1); }
            return;
        }
        boolean form = state == State.LOGIN || acProf != 0;
        if (k == KeyEvent.VK_ESCAPE) {
            if (state == State.LOGIN) goState(State.TITLE);
            else if (acProf != 0) { acOpenProfile(0); sfx(1); }
            else goState(State.MAINMENU);
            return;
        }
        if (!form) {                                         // profile page: shortcut keys
            switch (k) {
                case KeyEvent.VK_B: sfx(1); acBadges = true; break;
                case KeyEvent.VK_E: sfx(1); acOpenProfile(1); break;
                case KeyEvent.VK_P: sfx(1); acOpenProfile(2); break;
                case KeyEvent.VK_L: acLogout(); break;
                case KeyEvent.VK_D: case KeyEvent.VK_DELETE: sfx(1); acOpenProfile(3); break;
                case KeyEvent.VK_M: toggleMute(); break;
                default: break;
            }
            return;
        }
        if (state == State.LOGIN && (k == KeyEvent.VK_F1 || k == KeyEvent.VK_F2)) {
            int m = k == KeyEvent.VK_F1 ? 0 : 1;
            if (acAuth != m) { acAuth = m; acLoginForm(); sfx(1); }
            return;
        }
        if (acFlds.isEmpty()) return;
        int n = acFlds.size();
        if (e.isControlDown() && k == KeyEvent.VK_V) {       // paste
            try {
                String s = (String) Toolkit.getDefaultToolkit().getSystemClipboard().getData(java.awt.datatransfer.DataFlavor.stringFlavor);
                for (char c : s.toCharArray()) acType(c);
            } catch (Exception ignored) { }
            return;
        }
        if (k == KeyEvent.VK_TAB) { acFocus = (acFocus + (e.isShiftDown() ? n - 1 : 1)) % n; sfx(1); }
        else if (k == KeyEvent.VK_DOWN) { acFocus = (acFocus + 1) % n; sfx(1); }
        else if (k == KeyEvent.VK_UP) { acFocus = (acFocus + n - 1) % n; sfx(1); }
        else if (k == KeyEvent.VK_BACK_SPACE) {
            StringBuilder v = acFlds.get(acFocus).v;
            if (v.length() > 0) v.setLength(v.length() - 1);
        } else if (k == KeyEvent.VK_ENTER) {
            if (acFocus < n - 1) { acFocus++; sfx(1); } else acSubmit();
        }
    }

    void acTyped(char c) {
        if (transPhase != 0) return;
        if (!(state == State.LOGIN || (state == State.PROFILE && acProf != 0))) return;
        acType(c);
    }

    void acType(char c) {
        if (acFlds.isEmpty() || c < 32 || c == 127) return;
        AcField f = acFlds.get(acFocus);
        if (f.v.length() >= f.max) return;
        if (f.kind == 0 && !((c < 128 && Character.isLetterOrDigit(c)) || c == '_')) return;
        if (f.kind == 1 && c == ' ') return;
        f.v.append(c);
    }

    void acClick(Point p) {
        acMouse = p;
        if (state == State.PROFILE && acProf == 0 && acBadges) {
            if (backBtn().contains(p)) { acBadges = false; sfx(1); }
            return;
        }
        if (state == State.PROFILE && acProf == 0) {
            if (backBtn().contains(p)) { goState(State.MAINMENU); return; }
            if (acBadgeBtn().contains(p)) { sfx(1); acBadges = true; return; }
            for (int i = 0; i < 4; i++) {
                if (!acProfBtn(i).contains(p)) continue;
                sfx(1);
                switch (i) {
                    case 0: acOpenProfile(1); break;
                    case 1: acOpenProfile(2); break;
                    case 2: acLogout(); break;
                    default: acOpenProfile(3); break;
                }
                return;
            }
            return;
        }
        boolean login = state == State.LOGIN;
        if (login) {
            for (int i = 0; i < 2; i++) {
                if (!acTab(i).contains(p)) continue;
                if (acAuth != i) { acAuth = i; acLoginForm(); sfx(1); }
                return;
            }
        }
        for (int i = 0; i < acFlds.size(); i++) {
            if (acFlds.get(i).kind == 1 && acEye(i).contains(p)) { acShow = !acShow; sfx(1); return; }
            if (acFieldRect(i).contains(p)) { acFocus = i; sfx(1); return; }
        }
        if (acPrimary().contains(p)) { acSubmit(); return; }
        if (!login && (acCancel().contains(p) || backBtn().contains(p))) { acOpenProfile(0); sfx(1); }
    }

    // ---------------------------------------------------------------- layout
    Rectangle acTab(int i) { return new Rectangle(AC_X + 40 + i * 210, AC_Y + 18, 200, 40); }
    int acFy() { return AC_Y + (state == State.LOGIN ? 92 : acProf == 3 ? 138 : 112); }
    Rectangle acFieldRect(int i) { return new Rectangle(AC_X + 40, acFy() + i * AC_STEP, AC_W - 80, AC_FH); }
    Rectangle acEye(int i) { Rectangle r = acFieldRect(i); return new Rectangle(r.x + r.width - 70, r.y - 24, 70, 20); }
    int acBy() { return acFy() + acFlds.size() * AC_STEP + 4; }
    Rectangle acPrimary() { return new Rectangle(AC_X + 40, acBy(), state == State.LOGIN ? AC_W - 80 : 240, 50); }
    Rectangle acCancel() { return new Rectangle(AC_X + AC_W - 40 - 160, acBy(), 160, 50); }
    int acPanelH() { return acBy() + 50 + 52 - AC_Y; }
    Rectangle acProfBtn(int i) { return new Rectangle(146 + i * 181, 158 + 474 - 74, 165, 46); }

    boolean acHover(Rectangle r) { return acMouse != null && r.contains(acMouse); }

    // ---------------------------------------------------------------- drawing
    void drawLogin(Graphics2D g) {
        sunset.drawBackdrop(g);
        drawAcForm(g);
        musicPill(g);
        hintBar(g, new String[][]{{"TAB", "next box"}, {"ENTER", "continue"}, {"F1", "Log In"}, {"F2", "Register"}, {"ESC", "back"}}, W / 2, 686);
    }

    void drawProfile(Graphics2D g) {
        sunset.drawBackdrop(g);
        if (acBadges && acProf == 0) { drawBadges(g); return; }
        if (acProf != 0) {
            drawAcForm(g);
            smallButton(g, backBtn(), "< CANCEL (ESC)");
            return;
        }
        int x = 110, y = 158, w = 780, h = 474;
        gpanel(g, x, y, w, h, 28, new Color(86, 34, 140, 238), new Color(52, 18, 100, 238), new Color(255, 190, 80));
        ctext(g, "MY ACCOUNT", W / 2, y + 46, font(Font.BOLD, 32), new Color(255, 215, 70));
        // avatar card
        int ax = x + 36, ay = y + 74;
        Shape oc = g.getClip();
        g.clip(new RoundRectangle2D.Double(ax, ay, 190, 190, 22, 22));
        g.setPaint(new GradientPaint(0, ay, new Color(255, 214, 120), 0, ay + 190, new Color(255, 150, 90)));
        g.fillRect(ax, ay, 190, 190);
        drawAvatar(g, ax + 95, ay + 88, 50, drvSel);
        g.setClip(oc);
        g.setColor(new Color(255, 235, 170));
        g.setStroke(new BasicStroke(3));
        g.drawRoundRect(ax, ay, 190, 190, 22, 22);
        g.setStroke(new BasicStroke(1));
        ctext(g, curName, ax + 95, ay + 224, font(Font.BOLD, 20), Color.WHITE);
        ctext(g, "@" + (acRows.length > 1 ? acRows[1][1] : curUser), ax + 95, ay + 246, font(Font.PLAIN, 14), new Color(255, 226, 150));
        // information rows (READ)
        int rx = x + 270, ry = y + 92;
        for (int i = 0; i < acRows.length; i++) {
            int yy = ry + i * 30;
            if (i % 2 == 0) { g.setColor(new Color(255, 255, 255, 18)); g.fillRoundRect(rx - 12, yy - 20, w - 270 - 24, 28, 12, 12); }
            text(g, acRows[i][0], rx, yy, font(Font.BOLD, 13), new Color(255, 215, 110));
            text(g, acRows[i][1], rx + 190, yy, font(Font.BOLD, 17), Color.WHITE);
        }
        gbutton(g, acProfBtn(0), "EDIT NAME", acHover(acProfBtn(0)), new Color(230, 130, 40), 15);
        gbutton(g, acProfBtn(1), "CHANGE PASSWORD", acHover(acProfBtn(1)), new Color(120, 90, 210), 14);
        gbutton(g, acProfBtn(2), "LOG OUT", acHover(acProfBtn(2)), new Color(50, 160, 110), 15);
        gbutton(g, acProfBtn(3), "DELETE ACCOUNT", acHover(acProfBtn(3)), new Color(200, 60, 60), 14);
        gbutton(g, acBadgeBtn(), "BADGES  " + achCount() + "/" + ACH_N, acHover(acBadgeBtn()), new Color(220, 150, 30), 16);
        ctext(g, "B badges    E edit name    P password    L log out    D delete    ESC back", W / 2, y + h - 10, font(Font.PLAIN, 12), new Color(255, 235, 184));
        if (uiClock < acMsgUntil && !acMsg.isEmpty()) ctext(g, acMsg, W / 2, y + h + 28, font(Font.BOLD, 16), acOk ? new Color(170, 255, 190) : new Color(255, 180, 160));
        smallButton(g, backBtn(), "< BACK (ESC)");
    }

    /** The shared form panel: LOGIN / REGISTER tabs, or the edit-name / change-password / delete-account dialogs. */
    void drawAcForm(Graphics2D g) {
        boolean login = state == State.LOGIN;
        int h = acPanelH();
        uiCard(g, AC_X, AC_Y, AC_W, h, 24);
        if (login) {
            for (int i = 0; i < 2; i++) {
                Rectangle r = acTab(i);
                boolean on = i == acAuth;
                gbutton(g, r, i == 0 ? "LOG IN" : "REGISTER", on || acHover(r), on ? new Color(240, 140, 40) : new Color(110, 80, 160), 16);
            }
        } else {
            String[] ttl = {"", "EDIT NAME", "CHANGE PASSWORD", "DELETE ACCOUNT"};
            ctext(g, ttl[acProf], AC_X + AC_W / 2, AC_Y + 46, font(Font.BOLD, 28), acProf == 3 ? UI_RED : UI_NAVY);
            if (acProf == 1) ctext(g, "This is the name shown on the menu and your profile.", AC_X + AC_W / 2, AC_Y + 76, font(Font.PLAIN, 14), new Color(0x4A5A78));
            if (acProf == 2) ctext(g, "Use at least 4 characters, no spaces.", AC_X + AC_W / 2, AC_Y + 76, font(Font.PLAIN, 14), new Color(0x4A5A78));
            if (acProf == 3) {
                ctext(g, "This permanently erases your account and ALL your progress:", AC_X + AC_W / 2, AC_Y + 80, font(Font.BOLD, 14), UI_RED_D);
                ctext(g, "money, story progress, upgrades, jeepneys and your license.", AC_X + AC_W / 2, AC_Y + 100, font(Font.BOLD, 14), UI_RED_D);
            }
        }
        for (int i = 0; i < acFlds.size(); i++) {
            AcField f = acFlds.get(i);
            Rectangle r = acFieldRect(i);
            boolean foc = i == acFocus;
            text(g, f.label, r.x + 4, r.y - 8, uiFont(11), UI_NAVY);
            if (f.kind == 1) {
                Rectangle eye = acEye(i);
                ctext(g, acShow ? "HIDE" : "SHOW", eye.x + eye.width - 18, r.y - 8, uiFont(11), acHover(eye) ? UI_NAVY : UI_RED);
            }
            g.setColor(Color.WHITE);
            g.fillRoundRect(r.x, r.y, r.width, r.height, 14, 14);
            g.setColor(foc ? UI_BLUE : UI_NAVY);
            g.setStroke(new BasicStroke(foc ? 3f : 2f));
            g.drawRoundRect(r.x, r.y, r.width, r.height, 14, 14);
            g.setStroke(new BasicStroke(1));
            String s = f.v.toString();
            if (f.kind == 1 && !acShow) {
                StringBuilder dots = new StringBuilder();
                for (int k = 0; k < s.length(); k++) dots.append('\u2022');
                s = dots.toString();
            }
            Font ft = font(Font.PLAIN, 20);
            g.setFont(ft);
            g.setColor(UI_NAVY);
            g.drawString(s, r.x + 14, r.y + 28);
            if (foc && ((int) (uiClock * 2)) % 2 == 0) {
                int tw = g.getFontMetrics(ft).stringWidth(s);
                g.setColor(UI_RED);
                g.fillRect(r.x + 16 + tw, r.y + 9, 2, 24);
            }
        }
        String pl = login ? (acAuth == 0 ? "LOG IN" : "CREATE ACCOUNT") : acProf == 1 ? "SAVE NAME" : acProf == 2 ? "CHANGE PASSWORD" : "DELETE FOREVER";
        Color pc = !login && acProf == 3 ? new Color(205, 60, 60) : new Color(50, 170, 100);
        gbutton(g, acPrimary(), pl, acHover(acPrimary()), pc, 18);
        if (!login) gbutton(g, acCancel(), "CANCEL", acHover(acCancel()), new Color(130, 90, 120), 16);
        if (uiClock < acMsgUntil && !acMsg.isEmpty()) ctext(g, acMsg, AC_X + AC_W / 2, AC_Y + h - 20, font(Font.BOLD, 15), acOk ? new Color(0x1F7A3A) : UI_RED);
    }

    /** Small "who is playing" badge, top-right of the main menu. */
    void acDrawChip(Graphics2D g) {
        if (curUser == null) return;
        Font f = font(Font.BOLD, 15);
        g.setFont(f);
        int tw = g.getFontMetrics().stringWidth(curName);
        int w = tw + 62, x = W - w - 12, y = 44, h = 36;
        g.setColor(UI_NAVY_D);
        g.fillRoundRect(x + 2, y + 4, w, h, h, h);
        g.setColor(new Color(0x283851));
        g.fillRoundRect(x, y, w, h, h, h);
        g.setColor(UI_CREAM);
        g.setStroke(new BasicStroke(2f));
        g.drawRoundRect(x, y, w, h, h, h);
        g.setStroke(new BasicStroke(1));
        g.setColor(UI_YEL);
        g.fillOval(x + 8, y + 7, 22, 22);
        g.setColor(UI_NAVY);
        g.fillOval(x + 15, y + 11, 8, 8);
        g.fillArc(x + 12, y + 20, 14, 12, 0, 180);
        text(g, curName, x + 40, y + 24, f, UI_CREAM);
    }
}
