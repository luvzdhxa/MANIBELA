

class Ev {
    int type, lane;
    double y, x, t, half = 130;
    boolean failed, paid, inside;
    double[] cx, cy;          // roadworks cones (offset from the lane centre / from the work zone)
    boolean[] gone;
}
