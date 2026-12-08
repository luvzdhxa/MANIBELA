# Build / run
    cd src && javac -encoding UTF-8 -d ../out *.java && java -cp ../out JeepneyRush
(`java JeepneyRush.java` single-file launch no longer works on JDK 21; it needs all the files.)

# Layout
- JeepneyRush.java   constructor + main (the entry point, unchanged name)
- GameBase.java      all fields, constants, static helpers (shared state)
- 15 layer files     RunFlow, TrafficEvents, ... Audio: the instance methods, grouped by the original section banners.
                     They form an inheritance chain GameBase -> ... -> JeepneyRush. Method bodies are byte-identical to the original.
                     Each layer starts with "forward declarations": abstract signatures for methods it calls that live further up the chain.
- 33 small files     former nested classes (Waiting, Shed, Chapter, SunsetMenu, ...), now top-level.
- MbgData.java, PaxData.java   the embedded image data (2.9 MB of the old file).
- tools/             the splitter, verifier and dead-code analyzer used (JDK 21, needs jdk.compiler).
