import java.awt.*;

class Rider {
    int fare, style, st, wantKind = -1, latePen = 10, disc, regular;   // wantKind: shed type a tourist wants to get off at
    boolean cheat, wantOff, auto, cargo;                  // cargo: the 2nd seat taken up by a vendor's goods
    Color shirt, skin; String dest; Rider owner;
    double t, readyAt, total, offT, offLimit = 14;
    int req;                                              // passenger request (RQ_*)
    double reqT, reqD, reqGood, reqBad;
    boolean reqDone, reqFail;
}
