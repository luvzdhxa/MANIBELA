import java.awt.*;


class Cast {
    final String name;
    final int kind, hair;          // kind: 0 man, 1 woman, 2 child
    final Color skin, shirt, pants;
    Cast(String name, int kind, Color skin, Color shirt, Color pants, int hair) {
        this.name = name; this.kind = kind; this.skin = skin; this.shirt = shirt; this.pants = pants; this.hair = hair;
    }
}
