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
 * Title screen + main menu scenery (ported from TelltaleMenu and recoloured as a bright
 * orange / yellow / purple sunset). Everything is drawn with Java2D in the game's own
 * 1000x720 logical space, so it uses the game's scaling, fades and input handling.
 */
final class TitleMenu {
    static final String[] MAIN_ITEMS = {"PLAY", "GARAGE", "JEEP & DRIVER", "LICENSE", "ACCOUNT", "SETTINGS", "EXIT GAME"};
    String[] items = MAIN_ITEMS;
    // scenery is painted in a 1200x675 "art space", then scaled to cover the 1000x720 screen
    static final double ART_W = 1200, ART_H = 675, ART_S = 720 / 675.0;
    static final double MENU_X = 62;                 // left edge of the menu words

    final String gameName, tagline;
    int selected = 0;
    String player, note;                              // logged-in player's name / one-off message for the welcome toast
    double clock, menuTime, brushY, brushW, smallLogoW;
    final Font menuFont, menuFontSel, smallFont, toastFont, subFont;
    final double[][] dust = new double[50][6];
    static String[] fontNames;

    TitleMenu(String gameName, String tagline) {
        this.gameName = gameName;
        this.tagline = tagline;
        menuFont = JeepneyRush.uiFont(34);
        menuFontSel = menuFont;
        smallFont = pick(Font.BOLD, 16, "Verdana", "SansSerif");
        toastFont = pick(Font.BOLD, 16, "Verdana", "SansSerif");
        subFont = tracked(pick(Font.BOLD, 24, "Arial Black", "Verdana", "SansSerif"), 0.22f);
        brushY = rowCenter(0);
        brushW = textWidth(items[0], menuFontSel) + 60;
        Random r = new Random(5);
        for (double[] d : dust) {
            d[0] = r.nextDouble() * JeepneyRush.W; d[1] = r.nextDouble() * JeepneyRush.H;
            d[2] = 6 + r.nextDouble() * 14; d[3] = -4 - r.nextDouble() * 8;
            d[4] = 1.5 + r.nextDouble() * 2.6; d[5] = r.nextDouble() * 6.28;
        }
    }

    static double rowCenter(int i) { return 238 + i * 53; }

    // ---------- state / input helpers ----------
    void onShowMenu() {
        menuTime = 0;
        brushY = rowCenter(selected);
        brushW = textWidth(items[selected], menuFontSel) + 60;
    }

    void move(int d) { selected = (selected + d + items.length) % items.length; }

    /** Menu row under a point in game coordinates, or -1. */
    int hit(Point p) {
        if (p.x < 20 || p.x > 620) return -1;
        for (int i = 0; i < items.length; i++)
            if (Math.abs(p.y - rowCenter(i)) < 26) return i;
        return -1;
    }

    void tick(double dt, boolean onMenu) {
        clock += dt;
        if (onMenu) menuTime += dt;
        double ty = rowCenter(selected);
        double tw = textWidth(items[selected], menuFontSel) + 60;
        double k = 1 - Math.pow(0.0005, dt);
        brushY += (ty - brushY) * k;
        brushW += (tw - brushW) * k;
        for (double[] d : dust) {
            d[0] += d[2] * dt; d[1] += d[3] * dt;
            if (d[0] > JeepneyRush.W + 10) d[0] = -10;
            if (d[1] < -10) d[1] = JeepneyRush.H + 10;
        }
    }

    BufferedImage cover, scaled;
    int scaledW, scaledH;

    private BufferedImage loadSource() {
        for (String n : new String[]{"manibela_bg.png", "manibela_bg.jpg", "title_bg.png", "background.png"}) {
            java.io.File f = new java.io.File(n);
            if (f.isFile()) try { BufferedImage im = javax.imageio.ImageIO.read(f); if (im != null) return im; } catch (Exception ignored) { }
        }
        try {
            byte[] b = java.util.Base64.getDecoder().decode(MbgData.all());
            return javax.imageio.ImageIO.read(new java.io.ByteArrayInputStream(b));
        } catch (Exception e) { return null; }
    }

    /** the supplied street artwork, scaled to cover the whole canvas */
    void paintCover(Graphics2D g) {
        if (cover == null) {
            BufferedImage src = loadSource();
            BufferedImage out;
            if (src == null) {
                out = new BufferedImage(JeepneyRush.W, JeepneyRush.H, BufferedImage.TYPE_INT_RGB);
                Graphics2D o = out.createGraphics();
                o.setPaint(new GradientPaint(0, 0, new Color(0x7EC8F2), 0, JeepneyRush.H, JeepneyRush.UI_SKY));
                o.fillRect(0, 0, JeepneyRush.W, JeepneyRush.H);
                o.dispose();
            } else {   // centre-crop to the canvas aspect at the image's native resolution (HD)
                int sw = src.getWidth(), sh = src.getHeight();
                int cw = Math.min(sw, (int) Math.round(sh * (double) JeepneyRush.W / JeepneyRush.H)), ch = Math.min(sh, (int) Math.round(sw * (double) JeepneyRush.H / JeepneyRush.W));
                out = new BufferedImage(cw, ch, BufferedImage.TYPE_INT_RGB);
                Graphics2D o = out.createGraphics();
                o.drawImage(src, -(sw - cw) / 2, -(sh - ch) / 2, null);
                o.dispose();
            }
            cover = out;
        }
        AffineTransform t = g.getTransform();
        int tw = Math.max(1, (int) Math.round(JeepneyRush.W * Math.abs(t.getScaleX()))), th = Math.max(1, (int) Math.round(JeepneyRush.H * Math.abs(t.getScaleY())));
        if (scaled == null || scaledW != tw || scaledH != th) {
            BufferedImage o2 = new BufferedImage(tw, th, BufferedImage.TYPE_INT_RGB);
            Graphics2D og = o2.createGraphics();
            og.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BICUBIC);
            og.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY);
            og.drawImage(cover, 0, 0, tw, th, null);
            og.dispose();
            scaled = o2; scaledW = tw; scaledH = th;
        }
        g.drawImage(scaled, 0, 0, JeepneyRush.W, JeepneyRush.H, null);
    }

    private void backdrop(Graphics2D g) { paintCover(g); }

    /** Title screen: HD background, the game title + subtitle and the "press enter" trigger. Fully static (no animation). */
    void drawTitle(Graphics2D g, double a, boolean prompt) {
        backdrop(g);
        Color edge = new Color(0x7A2B1D);
        int ts = 100;
        while (ts > 40 && JeepneyRush.uiW("MANIBELA", JeepneyRush.uiFont(ts)) > 600) ts--;
        Font tf = JeepneyRush.uiFont(ts);
        double tx = (JeepneyRush.W - JeepneyRush.uiW("MANIBELA", tf)) / 2.0;
        JeepneyRush.uiOutline(g, "MANIBELA", tx + 3, 201, tf, new Color(0x4B1A12), new Color(0x4B1A12), ts * 0.16f);
        JeepneyRush.uiOutline(g, "MANIBELA", tx, 196, tf, new Color(0xC13E2A), edge, ts * 0.13f);
        String sub = tagline.toUpperCase();
        int ss = 34;
        while (ss > 14 && JeepneyRush.uiW(sub, JeepneyRush.uiFont(ss)) > 420) ss--;
        Font sf = JeepneyRush.uiFont(ss);
        JeepneyRush.uiOutline(g, sub, (JeepneyRush.W - JeepneyRush.uiW(sub, sf)) / 2.0, 258, sf, JeepneyRush.UI_YEL, edge, ss * 0.2f);
        Font f = JeepneyRush.uiFont(22);
        JeepneyRush.uiText(g, "PRESS ENTER TO START", JeepneyRush.W / 2.0, 692, f, new Color(0x1F2A9A));
    }

    /** Backdrop for the menu / hub / login screens. */
    void drawBackdrop(Graphics2D g) {
        backdrop(g);
    }

    void drawMenu(Graphics2D g) {
        backdrop(g);
        JeepneyRush.drawLogo(g, 48, 112, 64);
        // red selector button (slides between rows)
        double bh = 52;
        RoundRectangle2D btn = new RoundRectangle2D.Double(MENU_X - 30, brushY - bh / 2, brushW, bh, 20, 20);
        g.setColor(JeepneyRush.UI_NAVY);
        g.fill(new RoundRectangle2D.Double(MENU_X - 30, brushY - bh / 2 + 5, brushW, bh, 20, 20));
        g.setColor(JeepneyRush.UI_RED);
        g.fill(btn);
        g.setColor(JeepneyRush.UI_NAVY);
        g.setStroke(new BasicStroke(3.5f));
        g.draw(btn);
        g.setStroke(new BasicStroke(1));
        for (int i = 0; i < items.length; i++) {
            double base = rowCenter(i) + 12;
            JeepneyRush.uiOutline(g, items[i], MENU_X, base, menuFont, JeepneyRush.UI_YEL, JeepneyRush.UI_RED_D, 7f);
        }
    }

    private static void hills(Graphics2D g, double base, double amp, double f, double ph, Color c) {
        Path2D p = new Path2D.Double();
        p.moveTo(-10, base + 40);
        for (double x = -10; x <= ART_W + 10; x += 8) {
            double y = base - amp * (0.5 + 0.30 * Math.sin(x * f + ph) + 0.20 * Math.sin(x * f * 2.7 + ph * 1.9));
            p.lineTo(x, y);
        }
        p.lineTo(ART_W + 10, base + 40);
        p.closePath();
        g.setColor(c);
        g.fill(p);
    }

    private static void palm(Graphics2D g, double x, double baseY, double h, double lean, Color c) {
        double cx = x + lean, cy = baseY - h;
        double w = h * 0.03 + 3;
        Path2D trunk = new Path2D.Double();
        trunk.moveTo(x - w, baseY);
        trunk.quadTo(x + lean * 0.1 - w * 0.6, baseY - h * 0.5, cx - w * 0.4, cy);
        trunk.lineTo(cx + w * 0.4, cy);
        trunk.quadTo(x + lean * 0.1 + w * 0.6, baseY - h * 0.5, x + w, baseY);
        trunk.closePath();
        g.setColor(c);
        g.fill(trunk);
        int n = 10;
        for (int i = 0; i < n; i++) {
            double a = Math.toRadians(-178 + i * (176.0 / (n - 1)));
            double len = h * 0.36 * (0.8 + 0.2 * Math.sin(i * 1.7));
            double tx = cx + Math.cos(a) * len;
            double ty = cy + Math.sin(a) * len * 0.5 + len * 0.38;
            double mx = cx + Math.cos(a) * len * 0.55;
            double my = cy + Math.sin(a) * len * 0.85;
            Path2D leaf = new Path2D.Double();
            leaf.moveTo(cx, cy);
            leaf.quadTo(mx, my - len * 0.12, tx, ty);
            leaf.quadTo(mx, my + len * 0.10, cx, cy);
            g.fill(leaf);
        }
        g.fill(new Ellipse2D.Double(cx - w * 1.3, cy - w * 0.6, w * 2.6, w * 2.6)); // coconuts
    }

    // ================= font helpers =================
    private static Font pick(int style, int size, String... families) {
        if (fontNames == null) fontNames = GraphicsEnvironment.getLocalGraphicsEnvironment().getAvailableFontFamilyNames();
        for (String want : families)
            for (String h : fontNames)
                if (h.equalsIgnoreCase(want)) return new Font(h, style, size);
        return new Font(Font.SANS_SERIF, style, size);
    }

    private static Font tracked(Font f, float tracking) {
        Map<TextAttribute, Object> m = new HashMap<>();
        m.put(TextAttribute.TRACKING, tracking);
        return f.deriveFont(m);
    }

    private static double textWidth(String s, Font f) {
        return new java.awt.font.TextLayout(s, f,
                new java.awt.font.FontRenderContext(null, true, true)).getAdvance();
    }
}
