import java.awt.*;


/** Small FontMetrics wrapper used for text layout. */
class PxFM {
    final FontMetrics fm;
    PxFM(Graphics2D g) { fm = g.getFontMetrics(); }
    int stringWidth(String t) { return fm.stringWidth(t); }
    int getHeight() { return fm.getHeight(); }
}
