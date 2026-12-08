

class Hazard {
    int type, dir, variant;
    double x, y, w, h, v, t, bx;
    boolean hit, gone, scared, counted;
    double[] ox, oy;                       // chickens: offset of every bird from the flock centre
}
