import com.sun.source.tree.*;
import com.sun.source.util.*;
import javax.lang.model.element.*;
import javax.tools.*;
import java.io.File;
import java.nio.file.*;
import java.util.*;
import java.util.regex.*;

/**
 * Pure-move splitter for a god class.
 *   usage: java Splitter.java <JeepneyRush.java> <outDir> <plan.txt>
 * plan.txt:  "<startLine> <SliceName>" per line (instance methods whose first line >= startLine and < next start go to that slice),
 *            then optional "order: A,B,C" to force chain order (bottom -> top) else optimised.
 * Member text is copied byte-for-byte; the only edits are:
 *   - nested classes become top-level (leading 'static' removed, references to outer statics qualified with the outer name)
 *   - abstract forward declarations are added where a lower layer calls a method that lives in a higher layer
 */
public class Splitter {
    static String src; static CompilationUnitTree cu; static Trees trees; static SourcePositions sp; static LineMap lm;
    static final String OUTER = "JeepneyRush";
    static String BASE = "GameBase";

    record Chunk(Tree tree, int spanStart, int start, int end, int spanEnd) {}
    static class Member {
        List<Tree> trees = new ArrayList<>(); int spanStart, start, end; String kind; String name; String slice; int line; boolean isStatic;
        String text() { return src.substring(spanStart, end); }
    }

    static long lineOf(int pos) { return lm.getLineNumber(pos); }

    public static void main(String[] a) throws Exception {
        Path in = Path.of(a[0]); Path out = Path.of(a[1]);
        src = Files.readString(in);
        List<int[]> plan = new ArrayList<>(); List<String> names = new ArrayList<>(); List<String> forced = null;
        for (String l : Files.readAllLines(Path.of(a[2]))) {
            l = l.trim(); if (l.isEmpty() || l.startsWith("#")) continue;
            if (l.startsWith("order:")) { forced = Arrays.asList(l.substring(6).trim().split("\\s*,\\s*")); continue; }
            String[] p = l.split("\\s+"); plan.add(new int[]{Integer.parseInt(p[0])}); names.add(p[1]);
        }
        JavaCompiler jc = ToolProvider.getSystemJavaCompiler();
        StandardJavaFileManager fm = jc.getStandardFileManager(null, null, null);
        JavacTask task = (JavacTask) jc.getTask(null, fm, d -> {}, List.of("-proc:none", "-encoding", "UTF-8"), null, fm.getJavaFileObjectsFromFiles(List.of(in.toFile())));
        cu = task.parse().iterator().next(); task.analyze(); trees = Trees.instance(task); sp = trees.getSourcePositions(); lm = cu.getLineMap();

        ClassTree top = (ClassTree) cu.getTypeDecls().get(0);
        int classStart = (int) sp.getStartPosition(cu, top);
        int bodyOpen = src.indexOf('{', classStart);
        String classHeader = src.substring(classStart, bodyOpen);
        int classEnd = (int) sp.getEndPosition(cu, top) - 1;            // position of closing brace

        // ---- build members with spans
        List<Member> ms = new ArrayList<>();
        for (Tree t : top.getMembers()) {
            int s = (int) sp.getStartPosition(cu, t), e = (int) sp.getEndPosition(cu, t);
            if (s < 0 || e < 0) continue;                                // synthetic
            if (!ms.isEmpty() && s < ms.get(ms.size() - 1).end) { Member m = ms.get(ms.size() - 1); m.trees.add(t); m.end = Math.max(m.end, e); continue; }  // 'int a, b;'
            Member m = new Member(); m.trees.add(t); m.start = s; m.end = e; ms.add(m);
        }
        // extend end over same-line trailing comment
        for (Member m : ms) m.end = extendTrailing(m.end);
        int prev = bodyOpen + 1;
        for (Member m : ms) { m.spanStart = prev; prev = m.end; }
        String tail = src.substring(prev, classEnd);                      // text after last member (usually blank)

        for (Member m : ms) {
            Tree t = m.trees.get(0); m.line = (int) lineOf(m.start);
            if (t instanceof ClassTree c) { m.kind = "class"; m.name = c.getSimpleName().toString(); }
            else if (t instanceof MethodTree mt) {
                m.kind = mt.getName().contentEquals("<init>") ? "ctor" : "method"; m.name = mt.getName().toString();
                m.isStatic = mt.getModifiers().getFlags().contains(Modifier.STATIC);
            } else if (t instanceof VariableTree v) { m.kind = "field"; m.name = v.getName().toString(); m.isStatic = v.getModifiers().getFlags().contains(Modifier.STATIC); }
            else if (t instanceof BlockTree) { m.kind = "init"; m.name = "<init-block>"; }
            else throw new IllegalStateException("unexpected member " + t.getKind());
        }

        // ---- slice assignment
        Map<String, List<Member>> bySlice = new LinkedHashMap<>(); for (String n : names) bySlice.put(n, new ArrayList<>());
        List<Member> base = new ArrayList<>(), statics = new ArrayList<>(), fin = new ArrayList<>(), nested = new ArrayList<>();
        for (Member m : ms) {
            switch (m.kind) {
                case "class" -> nested.add(m);
                case "field", "init" -> base.add(m);
                case "ctor" -> fin.add(m);
                case "method" -> {
                    if (m.isStatic && m.name.equals("main")) fin.add(m);
                    else if (m.isStatic) statics.add(m);
                    else {
                        int idx = 0; for (int i = 0; i < plan.size(); i++) if (m.line >= plan.get(i)[0]) idx = i;
                        m.slice = names.get(idx); bySlice.get(m.slice).add(m);
                    }
                }
            }
        }

        // ---- dependency edges: caller slice -> callee instance method (declared in another slice)
        Map<Element, Member> methodMember = new HashMap<>();
        for (Member m : ms) if (m.kind.equals("method")) { Element e = trees.getElement(trees.getPath(cu, m.trees.get(0))); methodMember.put(e, m); }
        Map<String, Map<Element, Boolean>> needs = new LinkedHashMap<>();       // callerSliceOrBase -> callee set
        for (Member m : ms) {
            String callerSlice = switch (m.kind) { case "field", "init" -> BASE; case "method" -> m.isStatic ? null : m.slice; default -> null; };
            if (callerSlice == null) continue;
            for (Tree t : m.trees) new TreePathScanner<Void, Void>() {
                void ref() {
                    Element e = trees.getElement(getCurrentPath());
                    if (e == null || e.getKind() != ElementKind.METHOD) return;
                    Member cm = methodMember.get(e); if (cm == null || cm.isStatic) return;
                    if (cm.slice.equals(callerSlice)) return;
                    needs.computeIfAbsent(callerSlice, k -> new LinkedHashMap<>()).put(e, true);
                }
                @Override public Void visitIdentifier(IdentifierTree id, Void v) { ref(); return null; }
                @Override public Void visitMemberSelect(MemberSelectTree ms2, Void v) { ref(); return super.visitMemberSelect(ms2, v); }
                @Override public Void visitMemberReference(MemberReferenceTree mr, Void v) { ref(); return super.visitMemberReference(mr, v); }
            }.scan(trees.getPath(cu, t), null);
        }

        // ---- chain order (bottom -> top)
        List<String> order = new ArrayList<>(names);
        if (forced != null) order = new ArrayList<>(forced); else order = optimise(names, needs, methodMember);
        System.err.println("chain order: " + order + "  forward declarations: " + countFwd(order, needs, methodMember));

        // ---- forward declarations: declared in the lowest layer that calls the method (BASE counts lowest)
        Map<String, List<Element>> fwd = new LinkedHashMap<>();
        Map<Element, String> declaredIn = new HashMap<>();
        for (var e : needs.entrySet()) {
            String caller = e.getKey(); int ci = caller.equals(BASE) ? -1 : order.indexOf(caller);
            for (Element callee : e.getValue().keySet()) {
                Member cm = methodMember.get(callee); int li = order.indexOf(cm.slice);
                if (ci >= li) continue;                                  // callee is in a lower layer or the same: visible by inheritance
                String cur = declaredIn.get(callee);
                int curI = cur == null ? Integer.MAX_VALUE : (cur.equals(BASE) ? -1 : order.indexOf(cur));
                if (ci < curI) declaredIn.put(callee, caller);
            }
        }
        for (var e : declaredIn.entrySet()) fwd.computeIfAbsent(e.getValue(), k -> new ArrayList<>()).add(e.getKey());

        // ---- emit
        String imports = src.substring(0, classStart);
        Files.createDirectories(out);
        List<String> fileNames = new ArrayList<>();
        // chain: BASE -> order[0] -> ... -> order[n-1] -> JeepneyRush
        String superOf = BASE;
        emitBase(out, imports, base, statics, fwd.getOrDefault(BASE, List.of()), methodMember, classHeader);
        for (String s : order) {
            StringBuilder sb = new StringBuilder(imports);
            sb.append("abstract class ").append(s).append(" extends ").append(superOf).append(" {\n");
            emitFwd(sb, fwd.getOrDefault(s, List.of()), methodMember, order);
            for (Member m : bySlice.get(s)) sb.append(m.text());
            sb.append("\n}\n");
            Files.writeString(out.resolve(s + ".java"), sb.toString());
            superOf = s;
        }
        {
            StringBuilder sb = new StringBuilder(imports);
            sb.append("public class ").append(OUTER).append(" extends ").append(superOf).append(" {\n");
            for (Member m : fin) sb.append(m.text());
            sb.append(tail).append("}\n");
            Files.writeString(out.resolve(OUTER + ".java"), sb.toString());
        }
        // nested classes -> top level files
        for (Member m : nested) emitNested(out, imports, m);
    }

    static int extendTrailing(int end) {
        int i = end;
        while (i < src.length() && (src.charAt(i) == ' ' || src.charAt(i) == '\t')) i++;
        if (src.startsWith("//", i)) { int e = src.indexOf('\n', i); return e < 0 ? src.length() : e; }
        if (src.startsWith("/*", i)) { int e = src.indexOf("*/", i); if (e > 0 && src.indexOf('\n', i) > e) { int j = e + 2; while (j < src.length() && (src.charAt(j) == ' ' || src.charAt(j) == '\t')) j++; if (j >= src.length() || src.charAt(j) == '\n') return j; } }
        return end;
    }

    // ------------------------------------------------------------------ order optimisation
    static int countFwd(List<String> order, Map<String, Map<Element, Boolean>> needs, Map<Element, Member> mm) {
        Set<Element> up = new HashSet<>();
        for (var e : needs.entrySet()) {
            int ci = e.getKey().equals(BASE) ? -1 : order.indexOf(e.getKey());
            for (Element c : e.getValue().keySet()) if (ci < order.indexOf(mm.get(c).slice)) up.add(c);
        }
        return up.size();
    }
    static List<String> optimise(List<String> names, Map<String, Map<Element, Boolean>> needs, Map<Element, Member> mm) {
        List<String> best = new ArrayList<>(names); int bc = countFwd(best, needs, mm);
        Random r = new Random(7);
        for (int iter = 0; iter < 20000; iter++) {
            List<String> cand = new ArrayList<>(best);
            int i = r.nextInt(cand.size()), j = r.nextInt(cand.size()); String x = cand.remove(i); cand.add(j, x);
            int c = countFwd(cand, needs, mm);
            if (c <= bc) { if (c < bc) System.err.println("  improved to " + c); best = cand; bc = c; }
        }
        return best;
    }

    // ------------------------------------------------------------------ emitters
    static String signatureOf(Element callee, Map<Element, Member> mm) {
        Member m = mm.get(callee); MethodTree mt = (MethodTree) m.trees.get(0);
        int s = (int) sp.getStartPosition(cu, mt), b = (int) sp.getStartPosition(cu, mt.getBody());
        String sig = src.substring(s, b).trim();
        sig = sig.replaceAll("(?s)^(@\\w+(\\([^)]*\\))?\\s*)+", "");          // drop annotations
        sig = sig.replaceAll("\\b(final|synchronized|strictfp)\\s+", "");
        return "abstract " + sig + ";";
    }
    static void emitFwd(StringBuilder sb, List<Element> list, Map<Element, Member> mm, List<String> order) {
        if (list.isEmpty()) return;
        list.sort(Comparator.comparingInt(e -> mm.get(e).line));
        sb.append("\n    // ---- forward declarations: called from this layer (or lower), implemented in a layer further up the chain\n");
        for (Element e : list) sb.append("    ").append(signatureOf(e, mm).replaceAll("\\s*\\n\\s*", " ")).append("   // -> ").append(mm.get(e).slice).append("\n");
    }
    static void emitBase(Path out, String imports, List<Member> base, List<Member> statics, List<Element> fwd, Map<Element, Member> mm, String classHeader) throws Exception {
        StringBuilder sb = new StringBuilder(imports);
        String hdr = classHeader.replaceFirst("^public\\s+class\\s+" + OUTER, "abstract class " + BASE);
        sb.append(hdr).append("{\n");
        for (Member m : base) sb.append(m.text());
        emitFwd(sb, fwd, mm, List.of());
        for (Member m : statics) sb.append(m.text());
        sb.append("\n}\n");
        Files.writeString(out.resolve(BASE + ".java"), sb.toString());
    }

    static void emitNested(Path out, String imports, Member m) throws Exception {
        ClassTree ct = (ClassTree) m.trees.get(0);
        // qualify references to outer-class statics inside the nested class
        List<int[]> ins = new ArrayList<>();
        new TreePathScanner<Void, Void>() {
            void chk(Tree t) {
                Element e = trees.getElement(getCurrentPath());
                if (e == null) return;
                if (e.getKind() != ElementKind.FIELD && e.getKind() != ElementKind.METHOD) return;
                Element enc = e.getEnclosingElement();
                if (enc == null || !enc.getSimpleName().contentEquals(OUTER) || enc.getKind() != ElementKind.CLASS) return;
                if (!(t instanceof IdentifierTree)) return;
                ins.add(new int[]{(int) sp.getStartPosition(cu, t)});
            }
            @Override public Void visitIdentifier(IdentifierTree id, Void v) { chk(id); return null; }
        }.scan(trees.getPath(cu, ct), null);
        StringBuilder text = new StringBuilder(m.text());
        // positions relative to span start; apply from the end
        ins.sort((x, y) -> y[0] - x[0]);
        for (int[] p : ins) text.insert(p[0] - m.spanStart, OUTER + ".");
        // drop 'static' from the class header (first occurrence before the class keyword)
        String t = text.toString();
        Matcher mt = Pattern.compile("(?m)^(\\s*)static\\s+((?:final\\s+|abstract\\s+)*(?:class|interface)\\b)").matcher(t);
        if (mt.find()) t = t.substring(0, mt.start()) + mt.group(1) + mt.group(2) + t.substring(mt.end());
        // de-indent one level (4 spaces) so the file reads naturally
        StringBuilder sb = new StringBuilder(imports);
        String body = t.replaceAll("(?m)^    ", "");
        sb.append(body.stripLeading().isEmpty() ? "" : "").append(body.startsWith("\n") ? body.substring(1) : body).append("\n");
        Files.writeString(out.resolve(m.name + ".java"), sb.toString());
    }
}
