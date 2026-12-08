import com.sun.source.tree.*;
import com.sun.source.util.*;
import javax.lang.model.element.*;
import javax.tools.*;
import java.io.File;
import java.nio.file.*;
import java.util.*;

/** java PruneImports.java <dir> : rewrite each .java in dir keeping only imports that the file actually uses. */
public class PruneImports {
    public static void main(String[] a) throws Exception {
        List<File> fs; try (var st = Files.list(Path.of(a[0]))) { fs = st.filter(p -> p.toString().endsWith(".java")).map(Path::toFile).toList(); }
        JavaCompiler jc = ToolProvider.getSystemJavaCompiler();
        StandardJavaFileManager fm = jc.getStandardFileManager(null, null, null);
        JavacTask task = (JavacTask) jc.getTask(null, fm, d -> {}, List.of("-proc:none", "-encoding", "UTF-8"), null, fm.getJavaFileObjectsFromFiles(fs));
        List<CompilationUnitTree> cus = new ArrayList<>(); task.parse().forEach(cus::add); task.analyze();
        Trees trees = Trees.instance(task);
        int removed = 0;
        for (CompilationUnitTree cu : cus) {
            Set<String> usedQual = new HashSet<>(), usedPkgs = new HashSet<>();
            new TreePathScanner<Void, Void>() {
                void note(Element e) {
                    if (!(e instanceof TypeElement te)) return;
                    usedQual.add(te.getQualifiedName().toString());
                    Element p = te; while (p != null && p.getKind() != ElementKind.PACKAGE) p = p.getEnclosingElement();
                    if (p != null) usedPkgs.add(((PackageElement) p).getQualifiedName().toString());
                }
                @Override public Void visitIdentifier(IdentifierTree id, Void v) { note(trees.getElement(getCurrentPath())); return null; }
                @Override public Void visitImport(ImportTree it, Void v) { return null; }
            }.scan(cu, null);
            String src = cu.getSourceFile().getCharContent(true).toString();
            SourcePositions sp = trees.getSourcePositions();
            StringBuilder sb = new StringBuilder(src);
            List<ImportTree> imps = new ArrayList<>(cu.getImports()); Collections.reverse(imps);
            for (ImportTree it : imps) {
                String q = it.getQualifiedIdentifier().toString(); boolean keep;
                if (it.isStatic()) keep = true;
                else if (q.endsWith(".*")) keep = usedPkgs.contains(q.substring(0, q.length() - 2));
                else keep = usedQual.contains(q);
                if (!keep) {
                    int s = (int) sp.getStartPosition(cu, it), e = (int) sp.getEndPosition(cu, it);
                    while (e < sb.length() && (sb.charAt(e) == '\n' || sb.charAt(e) == '\r')) { e++; break; }
                    sb.delete(s, e); removed++;
                }
            }
            Files.writeString(Path.of(cu.getSourceFile().toUri()), sb.toString());
        }
        System.err.println("removed " + removed + " unused imports");
    }
}
