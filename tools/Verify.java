import com.sun.source.tree.*;
import com.sun.source.util.*;
import javax.tools.*;
import java.io.File;
import java.nio.file.*;
import java.util.*;
import java.util.stream.*;

/** java Verify.java <original.java> <splitDir> : every member of the original must exist, unchanged, exactly once in the split. */
public class Verify {
    static String norm(String s, boolean nested) {
        if (nested) s = s.replace("JeepneyRush.", "");
        return Arrays.stream(s.split("\n")).map(String::trim).filter(l -> !l.isEmpty()).collect(Collectors.joining("\n"))
                .replaceFirst("^static\\s+", "").replaceFirst("^((?:final\\s+)?)static\\s+", "$1");
    }

    static Map<String, Integer> chunks(List<File> files, boolean original, Map<String, String> sample) throws Exception {
        JavaCompiler jc = ToolProvider.getSystemJavaCompiler();
        StandardJavaFileManager fm = jc.getStandardFileManager(null, null, null);
        JavacTask task = (JavacTask) jc.getTask(null, fm, d -> {}, List.of("-proc:none", "-encoding", "UTF-8"), null, fm.getJavaFileObjectsFromFiles(files));
        Trees trees = Trees.instance(task); SourcePositions sp = trees.getSourcePositions();
        Map<String, Integer> out = new TreeMap<>();
        for (CompilationUnitTree cu : task.parse()) {
            String src = cu.getSourceFile().getCharContent(true).toString();
            for (Tree td : cu.getTypeDecls()) {
                ClassTree top = (ClassTree) td;
                String topName = top.getSimpleName().toString();
                boolean extractedNested = !original && !isLayer(topName);
                if (extractedNested) { add(out, sample, norm(src.substring((int) sp.getStartPosition(cu, top), (int) sp.getEndPosition(cu, top)), true) .replaceFirst("^(final )?class", "class"), topName); continue; }
                for (Tree m : top.getMembers()) {
                    int s = (int) sp.getStartPosition(cu, m), e = (int) sp.getEndPosition(cu, m);
                    if (s < 0 || e < 0) continue;
                    String t = src.substring(s, e);
                    if (m instanceof MethodTree mt && mt.getBody() == null && t.startsWith("abstract ")) continue;     // forward declaration
                    if (m instanceof ClassTree ct) { add(out, sample, norm(t, true).replaceFirst("^(final )?class", "class"), "nested " + ct.getSimpleName()); continue; }
                    add(out, sample, norm(t, false), top.getSimpleName() + "." + (m instanceof MethodTree mt2 ? mt2.getName() : m instanceof VariableTree v ? v.getName() : "?"));
                }
            }
        }
        return out;
    }
    static boolean isLayer(String n) { return LAYERS.contains(n); }
    static Set<String> LAYERS = new HashSet<>();
    static void add(Map<String, Integer> m, Map<String, String> sample, String text, String label) { m.merge(text, 1, Integer::sum); sample.putIfAbsent(text, label); }

    public static void main(String[] a) throws Exception {
        LAYERS.addAll(Arrays.asList(a[2].split(",")));
        Map<String, String> sa = new HashMap<>(), sb = new HashMap<>();
        Map<String, Integer> o = chunks(List.of(new File(a[0])), true, sa);
        List<File> fs; try (var st = Files.list(Path.of(a[1]))) { fs = st.filter(p -> p.toString().endsWith(".java")).map(Path::toFile).toList(); }
        Map<String, Integer> s = chunks(fs, false, sb);
        int missing = 0, extra = 0;
        for (var e : o.entrySet()) { int c = s.getOrDefault(e.getKey(), 0); if (c != e.getValue()) { missing++; System.out.println("MISMATCH orig=" + e.getValue() + " split=" + c + " : " + sa.get(e.getKey())); } }
        for (var e : s.entrySet()) if (!o.containsKey(e.getKey())) { extra++; System.out.println("ONLY IN SPLIT: " + sb.get(e.getKey())); }
        int on = o.values().stream().mapToInt(i -> i).sum(), sn = s.values().stream().mapToInt(i -> i).sum();
        System.out.println("original members: " + on + "  split members (excl. forward decls): " + sn + "  mismatches: " + missing + "  extras: " + extra);
    }
}
