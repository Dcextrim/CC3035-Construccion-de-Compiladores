import java.util.ArrayList;
import java.util.List;

/**
 * Visitor que recorre el arbol generado por ExprTiposParser y hace
 * verificacion de tipos, sin tocar la gramatica.
 *
 * Estrategia de error: se acumulan todos los errores en `errors` y el
 * recorrido continua (no se detiene en el primer error), para poder
 * reportar todos los problemas de una sola pasada, como hace un
 * compilador real. Un tipo invalido se propaga como "error" para no
 * generar mensajes en cascada sobre la misma variable.
 */
public class TypeCheckVisitor extends ExprTiposBaseVisitor<String> {

    private final SymbolTable symbols = new SymbolTable();
    private final List<String> errors = new ArrayList<>();

    public List<String> getErrors() {
        return errors;
    }

    private void error(int line, String msg) {
        errors.add("Linea " + line + ": " + msg);
    }

    // ---- Declaraciones: int x;  string s; ----
    @Override
    public String visitDecl(ExprTiposParser.DeclContext ctx) {
        String type = ctx.type().getText();      // "int" | "string"
        String name = ctx.ID().getText();

        if (!symbols.declare(name, type)) {
            error(ctx.getStart().getLine(),
                  "variable '" + name + "' ya fue declarada");
        }
        return null;
    }

    // ---- Asignaciones: x = expr; ----
    @Override
    public String visitAssign(ExprTiposParser.AssignContext ctx) {
        String name = ctx.ID().getText();
        String exprType = visit(ctx.expr());

        if (!symbols.isDeclared(name)) {
            error(ctx.getStart().getLine(),
                  "variable '" + name + "' no ha sido declarada");
            return null;
        }

        String declaredType = symbols.typeOf(name);
        if (!"error".equals(exprType) && !declaredType.equals(exprType)) {
            error(ctx.getStart().getLine(),
                  "no se puede asignar '" + exprType + "' a '" + name +
                  "' (declarada como '" + declaredType + "')");
        }
        return null;
    }

    // ---- Expresion como sentencia: expr; ----
    @Override
    public String visitPrintExpr(ExprTiposParser.PrintExprContext ctx) {
        visit(ctx.expr());
        return null;
    }

    // ---- expr : expr ('+'|'-') expr y expr ('*'|'/') expr ----
    @Override
    public String visitAddSub(ExprTiposParser.AddSubContext ctx) {
        return checkBinaryOp(ctx.expr(0), ctx.expr(1), ctx.op.getText(),
                              ctx.getStart().getLine());
    }

    @Override
    public String visitMulDiv(ExprTiposParser.MulDivContext ctx) {
        return checkBinaryOp(ctx.expr(0), ctx.expr(1), ctx.op.getText(),
                              ctx.getStart().getLine());
    }

    private String checkBinaryOp(ExprTiposParser.ExprContext leftCtx,
                                  ExprTiposParser.ExprContext rightCtx,
                                  String op, int line) {
        String leftType = visit(leftCtx);
        String rightType = visit(rightCtx);

        if ("error".equals(leftType) || "error".equals(rightType)) {
            return "error";
        }
        if (!leftType.equals(rightType) || !leftType.equals("int")) {
            error(line, "operacion '" + op + "' invalida entre '" +
                  leftType + "' y '" + rightType + "'");
            return "error";
        }
        return "int";
    }

    // ---- Literales e identificadores ----
    @Override
    public String visitInt(ExprTiposParser.IntContext ctx) {
        return "int";
    }

    @Override
    public String visitString(ExprTiposParser.StringContext ctx) {
        return "string";
    }

    @Override
    public String visitId(ExprTiposParser.IdContext ctx) {
        String name = ctx.ID().getText();
        if (!symbols.isDeclared(name)) {
            error(ctx.getStart().getLine(),
                  "variable '" + name + "' no ha sido declarada");
            return "error";
        }
        return symbols.typeOf(name);
    }

    @Override
    public String visitParens(ExprTiposParser.ParensContext ctx) {
        return visit(ctx.expr());
    }
}
