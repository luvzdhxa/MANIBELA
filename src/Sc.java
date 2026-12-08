

/** one cinematic shot: backdrop, light mood, camera move, close-up prop, ambience, up to two speakers and their lines */
class Sc {
    final int bg, mood, cam, prop, snd;
    final Cast a, b;
    final String[] lines;
    Sc(int bg, int mood, int cam, int prop, int snd, Cast a, Cast b, String[] lines) {
        this.bg = bg; this.mood = mood; this.cam = cam; this.prop = prop; this.snd = snd; this.a = a; this.b = b; this.lines = lines;
    }
}
