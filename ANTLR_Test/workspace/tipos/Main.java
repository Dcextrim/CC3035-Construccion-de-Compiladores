import org.antlr.v4.runtime.CharStreams;
import org.antlr.v4.runtime.CommonTokenStream;
import org.antlr.v4.runtime.tree.ParseTree;

import java.util.List;

/**
 * Uso: java Main archivo.txt
 * Parsea el archivo con ExprTipos.g4 y corre TypeCheckVisitor sobre el
 * arbol resultante, imprimiendo los errores de tipos encontrados.
 */
public class Main {
    public static void main(String[] args) throws Exception {
        if (args.length < 1) {
            System.err.println("Uso: java Main <archivo>");
            System.exit(1);
        }

        ExprTiposLexer lexer = new ExprTiposLexer(CharStreams.fromFileName(args[0]));
        CommonTokenStream tokens = new CommonTokenStream(lexer);
        ExprTiposParser parser = new ExprTiposParser(tokens);
        ParseTree tree = parser.prog();

        TypeCheckVisitor visitor = new TypeCheckVisitor();
        visitor.visit(tree);

        List<String> errors = visitor.getErrors();
        if (errors.isEmpty()) {
            System.out.println("Sin errores de tipos.");
        } else {
            System.out.println("Errores de tipos encontrados:");
            for (String e : errors) {
                System.out.println("  " + e);
            }
        }
    }
}
