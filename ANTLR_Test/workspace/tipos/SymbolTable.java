import java.util.HashMap;
import java.util.Map;

/**
 * Tabla de simbolos: nombre de variable -> tipo declarado.
 * La usa el Visitor para registrar declaraciones (visitDecl) y
 * consultarlas al usar una variable (visitId, visitAssign).
 */
public class SymbolTable {
    private final Map<String, String> table = new HashMap<>();

    /** Devuelve false si la variable ya existia para evitar una redeclaracion. */
    public boolean declare(String name, String type) {
        if (table.containsKey(name)) {
            return false;
        }
        table.put(name, type);
        return true;
    }

    public boolean isDeclared(String name) {
        return table.containsKey(name);
    }

    /** Devuelve el tipo de la variable, o null si no fue declarada. */
    public String typeOf(String name) {
        return table.get(name);
    }
}
