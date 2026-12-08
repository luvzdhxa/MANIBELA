import com.sun.source.tree.*;
import com.sun.source.util.*;
import com.sun.tools.javac.tree.JCTree;
import javax.lang.model.element.*;
import javax.lang.model.type.*;
import javax.tools.*;
import java.io.File;
import java.util.*;

/**
 * Dead-branch finder. Beyond javac's own flow analysis it tracks the *set of values* a field,
 * parameter or method result can ever take and flags conditions that are decided by that set.
 *
 * java --add-exports jdk.compiler/com.sun.tools.javac.tree=ALL-UNNAMED --add-exports jdk.compiler/com.sun.tools.javac.code=ALL-UNNAMED Dead.java files...
 */
public class Dead {
    static Trees trees; static CompilationUnitTree cu; static LineMap lm; static SourcePositions sp;
    static final Object UNKNOWN = new Object();

    static long line(Tree t) { return lm.getLineNumber(sp.getStartPosition(cu, t)); }
    static String loc(Tree t) { return cu.getSourceFile().getName().replaceAll(".*/", "") + ":" + line(t); }
    static Set<String> findings = new TreeSet<>();
    static void report(String cat, Tree t, String msg) { findings.add(cat + "\t" + loc(t) + "\t" + msg); }

    // value sets: null = unknown
    static Map<Element, Set<Object>> vals = new HashMap<>();          // fields, params
    static Set<Element> unknownEl = new HashSet<>();
    static Map<Element, Integer> writes = new HashMap<>(), reads = new HashMap<>();
    static Map<Element, String> declLoc = new HashMap<>();
    static Map<Element, Set<Object>> retVals = new HashMap<>();       // methods: set of constant returns
    static Set<Element> retUnknown = new HashSet<>();
    static Map<Element, MethodTree> mtrees = new LinkedHashMap<>();
    static Map<Element, Set<Element>> calls = new HashMap<>();
    static Set<Element> methodRefd = new HashSet<>();
    static Map<Element, Integer> callCount = new HashMap<>();
    // param flow: param -> list of arg exprs (with their unit) ; resolved by fixpoint
    record ArgSite(Object slot, ExpressionTree arg, CompilationUnitTree unit) {}
    record Ret(Element m) {}
    static List<ArgSite> argSites = new ArrayList<>();      // all constraints: slot ⊇ valuesOf(expr)
    static Map<Element, MethodTree> paramOwner = new HashMap<>();

    public static void main(String[] a) throws Exception {
        JavaCompiler jc = ToolProvider.getSystemJavaCompiler();
        StandardJavaFileManager fm = jc.getStandardFileManager(null, null, null);
        List<File> files = new ArrayList<>(); for (String s : a) files.add(new File(s));
        JavacTask task = (JavacTask) jc.getTask(null, fm, d -> {}, List.of("-proc:none", "-encoding", "UTF-8"), null, fm.getJavaFileObjectsFromFiles(files));
        List<CompilationUnitTree> us = new ArrayList<>(); task.parse().forEach(us::add);
        task.analyze(); trees = Trees.instance(task); sp = trees.getSourcePositions();

        for (var u : us) { cu = u; lm = u.getLineMap(); new Collect().scan(u, null); }
        solveParams();
        for (var u : us) { cu = u; lm = u.getLineMap(); new Detect().scan(u, null); }
        enumsNeverSet(us);
        writeOnly(us);
        reach(us);
        findings.forEach(System.out::println);
    }

    // ---------------------------------------------------------------- value helpers
    static ExpressionTree strip(ExpressionTree e) { while (e instanceof ParenthesizedTree p) e = p.getExpression(); return e; }

    static Object constOf(ExpressionTree e) {
        var ty = ((JCTree) e).type; if (ty == null) return null;
        Object c = ty.constValue(); if (c == null) return null;
        if (ty.getKind() == TypeKind.BOOLEAN) return ((Integer) c) != 0;
        if (c instanceof Number n) return n.doubleValue();
        if (c instanceof Character ch) return (double) ch;
        if (ty.getKind() == TypeKind.CHAR && c instanceof Integer i) return (double) i;
        return c; // String
    }
    static Object enumOf(Element el) {
        if (el != null && el.getKind() == ElementKind.ENUM_CONSTANT) return el.getEnclosingElement().getSimpleName() + "." + el.getSimpleName();
        return null;
    }
    static Element el(Tree t) { var p = trees.getPath(cu, t); return p == null ? null : trees.getElement(p); }

    static boolean trackable(Element e) {
        if (e == null) return false;
        if (e.getKind() != ElementKind.FIELD && e.getKind() != ElementKind.PARAMETER) return false;
        var k = e.asType().getKind();
        if (k.isPrimitive()) return true;
        if (k == TypeKind.DECLARED) {
            if (e.asType().toString().equals("java.lang.String")) return true;
            return ((DeclaredType) e.asType()).asElement().getKind() == ElementKind.ENUM;
        }
        return false;
    }

    /** Set of possible values of an expression; null if unknown. */
    static Set<Object> valuesOf(ExpressionTree e) {
        e = strip(e);
        Object c = constOf(e);
        if (c != null) return Set.of(c);
        if (e.getKind() == Tree.Kind.NULL_LITERAL) return Set.of("null");
        Element x = el(e);
        Object en = enumOf(x); if (en != null) return Set.of(en);
        if (x != null && trackable(x)) { if (unknownEl.contains(x)) return null; Set<Object> s = vals.get(x); return s == null ? null : s; }
        if (e instanceof MethodInvocationTree mi) {
            Element m = el(mi.getMethodSelect());
            if (m != null && mtrees.containsKey(m) && !retUnknown.contains(m) && retVals.containsKey(m) && !methodRefd.contains(m)
                    && !isOverridable(m)) return retVals.get(m);
        }
        if (e instanceof UnaryTree ut && ut.getKind() == Tree.Kind.LOGICAL_COMPLEMENT) {
            Set<Object> s = valuesOf(ut.getExpression()); if (s == null) return null;
            Set<Object> r = new HashSet<>(); for (Object o : s) if (o instanceof Boolean b) r.add(!b); else return null; return r;
        }
        return null;
    }
    static boolean isOverridable(Element m) { return m.getModifiers().contains(Modifier.ABSTRACT); }

    // ---------------------------------------------------------------- pass 1
    static class Collect extends TreePathScanner<Void, Void> {
        Element curM; Map<Element,Integer> returnsSeen = new HashMap<>(); Deque<Boolean> lambdaDepth = new ArrayDeque<>();

        void note(Element e, ExpressionTree rhs) {
            if (!trackable(e)) return;
            writes.merge(e, 1, Integer::sum);
            if (e.getKind() == ElementKind.PARAMETER) { unknownEl.add(e); return; }   // reassigned parameter: value no longer tied to call sites
            if (rhs == null) { unknownEl.add(e); return; }
            vals.computeIfAbsent(e, k -> new HashSet<>());
            argSites.add(new ArgSite(e, rhs, cu));
        }
        @Override public Void visitClass(ClassTree ct, Void v) {
            for (Tree m : ct.getMembers()) if (m instanceof VariableTree vt) {
                Element e = trees.getElement(new TreePath(getCurrentPath(), vt));
                if (trackable(e)) {
                    declLoc.put(e, loc(vt));
                    if (vt.getInitializer() != null) { vals.computeIfAbsent(e, k -> new HashSet<>()); writes.merge(e, 1, Integer::sum); argSites.add(new ArgSite(e, vt.getInitializer(), cu)); }
                    else { Set<Object> s = vals.computeIfAbsent(e, k -> new HashSet<>());
                        switch (e.asType().getKind()) { case BOOLEAN -> s.add(false); case DECLARED -> s.add("null"); default -> s.add(0.0); } }
                }
            }
            return super.visitClass(ct, v);
        }
        @Override public Void visitMethod(MethodTree mt, Void v) {
            Element prev = curM; curM = trees.getElement(getCurrentPath());
            if (curM != null) {
                mtrees.put(curM, mt); calls.computeIfAbsent(curM, k -> new LinkedHashSet<>());
                for (VariableTree p : mt.getParameters()) { Element pe = trees.getElement(new TreePath(getCurrentPath(), p)); if (pe != null) paramOwner.put(pe, mt); }
                // return analysis
                boolean ret = mt.getReturnType() != null && !(mt.getReturnType().toString().equals("void"));
                if (!ret) retUnknown.add(curM);
                else {
                    var rk = ((ExecutableElement) curM).getReturnType();
                    boolean trk = rk.getKind().isPrimitive() || (rk.getKind() == TypeKind.DECLARED && (rk.toString().equals("java.lang.String") || ((DeclaredType) rk).asElement().getKind() == ElementKind.ENUM));
                    if (!trk || mt.getBody() == null) retUnknown.add(curM);
                }
            }
            if (curM != null && !retUnknown.contains(curM)) retVals.put(curM, new HashSet<>());
            super.visitMethod(mt, v);
            if (curM != null && !retUnknown.contains(curM) && returnsSeen.getOrDefault(curM, 0) == 0) retUnknown.add(curM);
            curM = prev; return null;
        }
        @Override public Void visitLambdaExpression(LambdaExpressionTree l, Void v) { lambdaDepth.push(true); super.visitLambdaExpression(l, v); lambdaDepth.pop(); return null; }
        @Override public Void visitReturn(ReturnTree rt, Void v) {
            // returns inside lambdas / anonymous classes belong to those, not to curM
            boolean inLambda = !lambdaDepth.isEmpty();
            boolean inAnon = false; for (TreePath p = getCurrentPath(); p != null; p = p.getParentPath()) { if (p.getLeaf() instanceof MethodTree mm) { inAnon = trees.getElement(p) != curM; break; } }
            if (curM != null && !inLambda && !inAnon && !retUnknown.contains(curM)) {
                returnsSeen.merge(curM, 1, Integer::sum);
                if (rt.getExpression() == null) retUnknown.add(curM); else argSites.add(new ArgSite(new Ret(curM), rt.getExpression(), cu));
            }
            return super.visitReturn(rt, v);
        }
        @Override public Void visitAssignment(AssignmentTree at, Void v) { note(el(at.getVariable()), at.getExpression()); return super.visitAssignment(at, v); }
        @Override public Void visitCompoundAssignment(CompoundAssignmentTree at, Void v) { Element e = el(at.getVariable()); if (trackable(e)) { writes.merge(e, 1, Integer::sum); unknownEl.add(e); } return super.visitCompoundAssignment(at, v); }
        @Override public Void visitUnary(UnaryTree ut, Void v) {
            switch (ut.getKind()) { case PREFIX_INCREMENT, PREFIX_DECREMENT, POSTFIX_INCREMENT, POSTFIX_DECREMENT -> { Element e = el(ut.getExpression()); if (trackable(e)) { writes.merge(e, 1, Integer::sum); unknownEl.add(e); } } default -> {} }
            return super.visitUnary(ut, v);
        }
        @Override public Void visitVariable(VariableTree vt, Void v) { return super.visitVariable(vt, v); }
        void edge(Element t) { if (curM != null && t != null) calls.computeIfAbsent(curM, k -> new LinkedHashSet<>()).add(t); }
        @Override public Void visitIdentifier(IdentifierTree id, Void v) { Element e = trees.getElement(getCurrentPath()); if (e != null && (e.getKind() == ElementKind.METHOD || e.getKind() == ElementKind.CONSTRUCTOR)) edge(e); count(e); return super.visitIdentifier(id, v); }
        @Override public Void visitMemberSelect(MemberSelectTree ms, Void v) { Element e = trees.getElement(getCurrentPath()); if (e != null && (e.getKind() == ElementKind.METHOD || e.getKind() == ElementKind.CONSTRUCTOR)) edge(e); count(e); return super.visitMemberSelect(ms, v); }
        void count(Element e) {
            if (e == null || e.getKind() != ElementKind.FIELD) return;
            // a read unless it is the direct LHS of a plain assignment
            TreePath p = getCurrentPath(); Tree parent = p.getParentPath().getLeaf();
            boolean lhs = parent instanceof AssignmentTree at && at.getVariable() == p.getLeaf();
            if (!lhs) reads.merge(e, 1, Integer::sum);
        }
        @Override public Void visitMemberReference(MemberReferenceTree mr, Void v) { Element e = trees.getElement(getCurrentPath()); if (e != null) { methodRefd.add(e); edge(e); } return super.visitMemberReference(mr, v); }
        void site(Element target, List<? extends ExpressionTree> args) {
            if (target == null) return;
            callCount.merge(target, 1, Integer::sum);
            if (!(target instanceof ExecutableElement ex)) return;
            var ps = ex.getParameters();
            if (ex.isVarArgs() || ps.size() != args.size()) { for (var p : ps) unknownEl.add(p); return; }
            for (int i = 0; i < ps.size(); i++) { vals.computeIfAbsent(ps.get(i), k -> new HashSet<>()); argSites.add(new ArgSite(ps.get(i), args.get(i), cu)); }
        }
        @Override public Void visitMethodInvocation(MethodInvocationTree mi, Void v) { site(el(mi.getMethodSelect()), mi.getArguments()); return super.visitMethodInvocation(mi, v); }
        @Override public Void visitNewClass(NewClassTree nc, Void v) { Element e = trees.getElement(getCurrentPath()); edge(e); site(e, nc.getArguments()); return super.visitNewClass(nc, v); }
    }

    /** Least fixpoint over every slot (field, parameter, method result): slot ⊇ valuesOf(expr) for each constraint. */
    static void solveParams() {
        for (var e : mtrees.entrySet()) {
            Element m = e.getKey(); MethodTree mt = e.getValue();
            boolean open = methodRefd.contains(m) || m.getSimpleName().contentEquals("main") || callCount.getOrDefault(m, 0) == 0;
            for (var an : mt.getModifiers().getAnnotations()) if (an.getAnnotationType().toString().equals("Override")) open = true;
            if (open) for (var p : ((ExecutableElement) m).getParameters()) unknownEl.add(p);
            if (methodRefd.contains(m)) retUnknown.add(m);
        }
        boolean changed = true; int guard = 0;
        while (changed && guard++ < 200) {
            changed = false;
            for (ArgSite s : argSites) {
                cu = s.unit; lm = cu.getLineMap();
                boolean isRet = s.slot instanceof Ret;
                Element slot = isRet ? ((Ret) s.slot).m : (Element) s.slot;
                if (isRet ? retUnknown.contains(slot) : unknownEl.contains(slot)) continue;
                Set<Object> av = valuesOf(s.arg);
                if (av == null) { if (isRet) retUnknown.add(slot); else unknownEl.add(slot); changed = true; continue; }
                Set<Object> target = isRet ? retVals.get(slot) : vals.get(slot);
                if (target.addAll(av)) changed = true;
            }
        }
        // slots that never received any value (no constraint resolved) carry no information
        for (Element k : new ArrayList<>(vals.keySet())) if (vals.get(k).isEmpty()) unknownEl.add(k);
        for (Element k : new ArrayList<>(retVals.keySet())) if (retVals.get(k).isEmpty()) retUnknown.add(k);
    }

    // ---------------------------------------------------------------- condition evaluation
    /** possible outcomes of a boolean expression: subset of {TRUE,FALSE}; null means unknown (both). */
    static Set<Boolean> outcomes(ExpressionTree e) {
        e = strip(e);
        Object c = constOf(e); if (c instanceof Boolean b) return Set.of(b);
        if (e instanceof UnaryTree ut && ut.getKind() == Tree.Kind.LOGICAL_COMPLEMENT) {
            Set<Boolean> s = outcomes(ut.getExpression()); Set<Boolean> r = new HashSet<>(); for (boolean b : s) r.add(!b); return r;
        }
        if (e instanceof BinaryTree bt) {
            switch (bt.getKind()) {
                case CONDITIONAL_AND -> { var l = outcomes(bt.getLeftOperand()); var r = outcomes(bt.getRightOperand()); Set<Boolean> o = new HashSet<>(); if (l.contains(false)) o.add(false); if (l.contains(true)) o.addAll(r); return o; }
                case CONDITIONAL_OR -> { var l = outcomes(bt.getLeftOperand()); var r = outcomes(bt.getRightOperand()); Set<Boolean> o = new HashSet<>(); if (l.contains(true)) o.add(true); if (l.contains(false)) o.addAll(r); return o; }
                case EQUAL_TO, NOT_EQUAL_TO, LESS_THAN, LESS_THAN_EQUAL, GREATER_THAN, GREATER_THAN_EQUAL -> {
                    var l = valuesOf(bt.getLeftOperand()); var r = valuesOf(bt.getRightOperand());
                    if (l != null && r != null) { Set<Boolean> o = new HashSet<>(); for (Object x : l) for (Object y : r) { Boolean b = cmp(bt.getKind(), x, y); if (b == null) return both(); o.add(b); } return o; }
                }
                default -> {}
            }
        }
        Set<Object> s = valuesOf(e);
        if (s != null) { Set<Boolean> o = new HashSet<>(); for (Object x : s) if (x instanceof Boolean b) o.add(b); else return both(); return o; }
        return both();
    }
    static Set<Boolean> both() { return Set.of(true, false); }
    static Boolean cmp(Tree.Kind k, Object x, Object y) {
        if (x instanceof Double a && y instanceof Double b) {
            return switch (k) { case EQUAL_TO -> a.equals(b) || a.doubleValue() == b.doubleValue(); case NOT_EQUAL_TO -> a.doubleValue() != b.doubleValue();
                case LESS_THAN -> a < b; case LESS_THAN_EQUAL -> a <= b; case GREATER_THAN -> a > b; case GREATER_THAN_EQUAL -> a >= b; default -> null; };
        }
        if (k == Tree.Kind.EQUAL_TO) return x.equals(y);
        if (k == Tree.Kind.NOT_EQUAL_TO) return !x.equals(y);
        return null;
    }

    static boolean isLoopForever(ExpressionTree c) { c = strip(c); return c.getKind() == Tree.Kind.BOOLEAN_LITERAL; }

    static String why(ExpressionTree cond) {
        // name the tracked variables involved
        Set<String> names = new LinkedHashSet<>();
        new TreeScanner<Void, Void>() {
            @Override public Void visitIdentifier(IdentifierTree id, Void v) { note(id); return null; }
            @Override public Void visitMemberSelect(MemberSelectTree ms, Void v) { note(ms); return super.visitMemberSelect(ms, v); }
            void note(Tree t) {
                Element x = el(t);
                if (x != null && trackable(x) && !unknownEl.contains(x) && vals.containsKey(x) && vals.get(x).size() <= 4) {
                    String kind = x.getKind() == ElementKind.PARAMETER ? "param" : "field";
                    names.add(kind + " `" + x.getSimpleName() + "` only takes " + pretty(vals.get(x)) + (declLoc.containsKey(x) ? " (decl " + declLoc.get(x) + ")" : ""));
                } else if (t instanceof MemberSelectTree || t instanceof IdentifierTree) {
                    Element m = el(t);
                    if (m != null && m.getKind() == ElementKind.METHOD && retVals.containsKey(m) && !retUnknown.contains(m)) names.add("method `" + m.getSimpleName() + "()` always returns " + pretty(retVals.get(m)));
                }
            }
        }.scan(cond, null);
        return String.join("; ", names);
    }
    static String pretty(Set<Object> s) {
        List<String> r = new ArrayList<>();
        for (String o : new TreeSet<String>(s.stream().map(x -> x instanceof Double d && d == Math.rint(d) ? String.valueOf((long) (double) d) : String.valueOf(x)).toList())) r.add(o);
        return r.toString();
    }

    static class Detect extends TreePathScanner<Void, Void> {
        void cond(ExpressionTree c, Tree where, String ctx) {
            c = strip(c);
            if (isLoopForever(c)) return;                       // while(true) etc: not a dead branch
            Set<Boolean> o = outcomes(c);
            if (o.size() == 1) {
                boolean b = o.iterator().next();
                String w = why(c);
                if (w.isEmpty()) report("CONST", where, ctx + " `" + abbr(c) + "` is always " + b + " (compile-time constant)");
                else report("DEAD-BRANCH", where, ctx + " `" + abbr(c) + "` is always " + b + ": " + w);
                return;
            }
            if (c instanceof BinaryTree bt && (bt.getKind() == Tree.Kind.CONDITIONAL_AND || bt.getKind() == Tree.Kind.CONDITIONAL_OR)) { cond(bt.getLeftOperand(), where, ctx + "(lhs)"); cond(bt.getRightOperand(), where, ctx + "(rhs)"); }
            if (c instanceof UnaryTree ut && ut.getKind() == Tree.Kind.LOGICAL_COMPLEMENT) cond(ut.getExpression(), where, ctx + "(!)");
        }
        static String abbr(Tree t) { String s = t.toString().replaceAll("\\s+", " "); return s.length() > 90 ? s.substring(0, 87) + "..." : s; }
        @Override public Void visitIf(IfTree it, Void v) { cond(it.getCondition(), it, "if"); 
            Set<String> seen = new HashSet<>(); Tree cur = it;
            while (cur instanceof IfTree i2) { String k = strip(i2.getCondition()).toString(); if (!seen.add(k) && !k.contains("(") && !k.contains("++") && !k.contains("--")) report("DUP-COND", i2, "else-if repeats earlier condition `" + abbr(i2.getCondition()) + "`"); cur = i2.getElseStatement(); }
            return super.visitIf(it, v); }
        @Override public Void visitWhileLoop(WhileLoopTree w, Void v) { cond(w.getCondition(), w, "while"); return super.visitWhileLoop(w, v); }
        @Override public Void visitDoWhileLoop(DoWhileLoopTree w, Void v) { cond(w.getCondition(), w, "do-while"); return super.visitDoWhileLoop(w, v); }
        @Override public Void visitForLoop(ForLoopTree f, Void v) { if (f.getCondition() != null) cond(f.getCondition(), f, "for"); return super.visitForLoop(f, v); }
        @Override public Void visitConditionalExpression(ConditionalExpressionTree c, Void v) { cond(c.getCondition(), c, "?:"); return super.visitConditionalExpression(c, v); }
        @Override public Void visitSwitch(SwitchTree st, Void v) {
            Set<Object> s = valuesOf(st.getExpression());
            if (s != null && !s.contains(UNKNOWN)) {
                Set<Object> covered = new HashSet<>();
                for (CaseTree ct : st.getCases()) for (ExpressionTree lab : ct.getExpressions()) {
                    Object val = constOf(lab); if (val == null) { Element le = el(lab); val = enumOf(le); }
                    if (val == null) continue; covered.add(val);
                    if (!s.contains(val)) report("DEAD-CASE", ct, "case `" + abbr(lab) + "` can never match: " + why(st.getExpression()));
                }
            }
            return super.visitSwitch(st, v);
        }
    }

    // ---------------------------------------------------------------- enum constants that are tested but never produced
    static void enumsNeverSet(List<CompilationUnitTree> us) {
        Map<Element, int[]> stat = new LinkedHashMap<>();   // [produced, tested]
        Map<Element, Tree> decl = new HashMap<>(); Set<Element> enumsWithValues = new HashSet<>();
        Map<Element, CompilationUnitTree> declUnit = new HashMap<>();
        for (var u : us) { cu = u; lm = u.getLineMap();
            new TreePathScanner<Void, Void>() {
                @Override public Void visitVariable(VariableTree vt, Void v) { Element e = trees.getElement(getCurrentPath()); if (e != null && e.getKind() == ElementKind.ENUM_CONSTANT) { stat.put(e, new int[2]); decl.put(e, vt); declUnit.put(e, cu); } return super.visitVariable(vt, v); }
            }.scan(u, null); }
        for (var u : us) { cu = u; lm = u.getLineMap();
            new TreePathScanner<Void, Void>() {
                void ref() {
                    Element e = trees.getElement(getCurrentPath()); if (e == null) return;
                    if (e.getKind() == ElementKind.METHOD && (e.getSimpleName().contentEquals("values") || e.getSimpleName().contentEquals("valueOf") || e.getSimpleName().contentEquals("ordinal")) && e.getEnclosingElement().getKind() == ElementKind.ENUM) enumsWithValues.add(e.getEnclosingElement());
                    int[] s = stat.get(e); if (s == null) return;
                    Tree parent = getCurrentPath().getParentPath().getLeaf(); Tree me = getCurrentPath().getLeaf();
                    boolean tested = false;
                    if (parent instanceof BinaryTree bt && (bt.getKind() == Tree.Kind.EQUAL_TO || bt.getKind() == Tree.Kind.NOT_EQUAL_TO)) tested = true;
                    if (parent instanceof CaseTree) tested = true;
                    if (tested) s[1]++; else s[0]++;
                }
                @Override public Void visitIdentifier(IdentifierTree t, Void v) { ref(); return super.visitIdentifier(t, v); }
                @Override public Void visitMemberSelect(MemberSelectTree t, Void v) { ref(); return super.visitMemberSelect(t, v); }
            }.scan(u, null); }
        for (var e : stat.entrySet()) {
            if (enumsWithValues.contains(e.getKey().getEnclosingElement())) continue;
            int[] s = e.getValue();
            if (s[0] == 0 && s[1] > 0) { cu = declUnit.get(e.getKey()); lm = cu.getLineMap(); report("ENUM-NEVER-SET", decl.get(e.getKey()), e.getKey().getEnclosingElement().getSimpleName() + "." + e.getKey().getSimpleName() + " is compared/switched on " + s[1] + "x but never assigned or passed anywhere, so those branches can never run"); }
        }
    }

    // ---------------------------------------------------------------- write-only fields
    static void writeOnly(List<CompilationUnitTree> us) {
        for (var u : us) { cu = u; lm = u.getLineMap();
            new TreePathScanner<Void, Void>() {
                @Override public Void visitVariable(VariableTree vt, Void v) {
                    Element e = trees.getElement(getCurrentPath());
                    if (e != null && e.getKind() == ElementKind.FIELD && writes.getOrDefault(e, 0) >= 1 && reads.getOrDefault(e, 0) == 0) {
                        // only report when something actually assigns it
                        if (assignedSomewhere(e)) report("WRITE-ONLY-FIELD", vt, "field `" + vt.getName() + "` is assigned but never read");
                    }
                    return super.visitVariable(vt, v);
                }
            }.scan(u, null); }
    }
    static boolean assignedSomewhere(Element e) { return true; }

    // ---------------------------------------------------------------- unreachable methods
    static void reach(List<CompilationUnitTree> us) {
        Set<Element> live = new HashSet<>(); Deque<Element> work = new ArrayDeque<>();
        for (var e : mtrees.entrySet()) {
            Element m = e.getKey(); MethodTree mt = e.getValue(); boolean root = m.getSimpleName().contentEquals("main");
            for (var an : mt.getModifiers().getAnnotations()) if (an.getAnnotationType().toString().equals("Override")) root = true;
            if (root) { live.add(m); work.add(m); }
        }
        for (var u : us) { cu = u; lm = u.getLineMap();
            new TreePathScanner<Void, Void>() {
                boolean inM;
                @Override public Void visitMethod(MethodTree mt, Void v) { boolean p = inM; inM = true; super.visitMethod(mt, v); inM = p; return null; }
                void root(Element e) { if (!inM && e != null && mtrees.containsKey(e) && live.add(e)) work.add(e); }
                @Override public Void visitMethodInvocation(MethodInvocationTree mi, Void v) { root(el(mi.getMethodSelect())); return super.visitMethodInvocation(mi, v); }
                @Override public Void visitNewClass(NewClassTree nc, Void v) { root(trees.getElement(getCurrentPath())); return super.visitNewClass(nc, v); }
                @Override public Void visitMemberReference(MemberReferenceTree mr, Void v) { root(trees.getElement(getCurrentPath())); return super.visitMemberReference(mr, v); }
            }.scan(u, null); }
        while (!work.isEmpty()) { Element m = work.poll(); for (Element t : calls.getOrDefault(m, Set.of())) if (mtrees.containsKey(t) && live.add(t)) work.add(t); }
        for (var e : mtrees.entrySet()) {
            Element m = e.getKey(); if (m.getKind() == ElementKind.CONSTRUCTOR || live.contains(m)) continue;
            // find unit for location
            for (var u : us) if (u.getTypeDecls() != null) { }
            MethodTree mt = e.getValue();
            CompilationUnitTree unit = unitOf(m, us); cu = unit; lm = unit.getLineMap();
            long n = lm.getLineNumber(sp.getEndPosition(cu, mt)) - line(mt) + 1;
            boolean direct = callCount.getOrDefault(m, 0) == 0;
            report("UNREACHABLE-METHOD", mt, m.getEnclosingElement().getSimpleName() + "." + m + " (" + n + " lines) " + (direct ? "has no callers" : "is only called from other unreachable code"));
        }
    }
    static CompilationUnitTree unitOf(Element m, List<CompilationUnitTree> us) {
        var p = trees.getPath(m); return p != null ? p.getCompilationUnit() : us.get(0);
    }
}
