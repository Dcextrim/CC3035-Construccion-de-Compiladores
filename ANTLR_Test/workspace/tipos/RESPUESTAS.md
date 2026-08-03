# Respuestas — Problema 1 (borrador)

> Borrador de las respuestas conceptuales. Ajusta el texto a tus propias
> palabras antes de pasarlo al PDF final; copiar textualmente no demuestra
> comprensión propia. Los fragmentos de código referenciados están en
> `ExprTipos.g4`, `SymbolTable.java` y `TypeCheckVisitor.java`.

## 1. Por qué ANTLR no puede detectar `5 + "hola"` solo con el árbol de parseo

El árbol de parseo que produce `grun Expr prog -tree input.txt` solo
codifica **estructura sintáctica**: agrupa los tokens según qué regla de
la gramática los reconoció (`expr : expr '+' expr | ID | NUM ;`). Para el
parser, un nodo `expr` construido a partir de un `NUM` y un nodo `expr`
construido a partir de un `ID` son ambos, sencillamente, `expr` — la
gramática es libre de contexto (context-free) y no tiene forma de
expresar una restricción como "los dos operandos de `+` deben tener el
mismo tipo declarado". Esa restricción es **sensible al contexto**: depende
de qué tipo se le asignó a cada variable en una declaración anterior,
información que no vive en ningún nodo del árbol ni en la gramática misma.

En otras palabras: ANTLR garantiza que la *forma* del programa es válida
(dónde van los `+`, los paréntesis, etc.), pero no conoce ni el concepto
de "tipo" ni mantiene una tabla de símbolos — eso requiere una fase
adicional (análisis semántico) que recorra el árbol ya construido con
conocimiento extra que el parser no tiene.

## 2. Mecanismo para agregar la verificación sin tocar la gramática

Sin modificar `Expr.g4`, se genera adicionalmente una clase Visitor con
`antlr4 -visitor Expr.g4` (la gramática no cambia, solo la forma de
generar código). Esto produce `ExprVisitor` / `ExprBaseVisitor`, que se
extiende para recorrer el árbol *después* del parseo.

Se prefiere **Visitor sobre Listener** por dos razones:

- Cada método `visitX(ctx)` puede **devolver un valor** (en este caso,
  el tipo calculado de esa subexpresión: `"int"`, `"string"`, etc.), y ese
  valor está disponible para quien lo llamó. El `Listener`
  (`enterX`/`exitX`) no devuelve nada — el recorrido lo controla
  `ParseTreeWalker` de forma automática y para pasar información entre
  nodos habría que mantener una pila auxiliar manualmente.
- El Visitor decide **cuándo y en qué orden** visitar a los hijos (llamando
  `visit(ctx.expr(0))`, etc.), lo cual permite, por ejemplo, evaluar
  primero ambos operandos de un `+` y comparar sus tipos antes de decidir
  el tipo resultante — justo el patrón que necesita un chequeo de tipos
  bottom-up.

## 3. Tabla de símbolos

Ver `SymbolTable.java`:

```java
public class SymbolTable {
    private final Map<String, String> table = new HashMap<>(); // nombre -> tipo

    public boolean declare(String name, String type) {
        if (table.containsKey(name)) return false; // ya existía
        table.put(name, type);
        return true;
    }

    public boolean isDeclared(String name) { return table.containsKey(name); }
    public String typeOf(String name) { return table.get(name); }
}
```

- **Se insertan nuevas entradas** en `visitDecl` (la alternativa
  `type ID ';'` de `stat`), cuando se procesa una declaración como
  `int x;`.
- **Se consultan** en `visitId` (para saber el tipo de una variable usada
  dentro de una expresión) y en `visitAssign` (para comparar el tipo
  declarado de la variable contra el tipo de la expresión que se le
  asigna).

## 4. Cómo `visitExpr` calcula y propaga el tipo

Para `expr : expr '+' expr | ID | NUM ;`, cada alternativa etiquetada
tiene su propio método de visita (`visitAddSub`, `visitId`, `visitInt`,
...) y **todos devuelven un `String` con el tipo** de esa subexpresión:

- `visitInt` devuelve directamente `"int"` (el tipo del literal).
- `visitId` busca el nombre en la tabla de símbolos y devuelve el tipo
  registrado (o reporta error si la variable no fue declarada).
- `visitAddSub` / `visitMulDiv` **visitan recursivamente** ambos
  operandos (`visit(ctx.expr(0))`, `visit(ctx.expr(1))`), obteniendo el
  tipo de cada uno, valida que sean compatibles y devuelve el tipo
  resultante (p. ej. `"int"` si ambos son `int`).

Como cada llamada a `visit(...)` retorna ese tipo, la regla que contiene
la subexpresión (por ejemplo `visitAssign`, en `ID '=' expr ';'`) puede
simplemente hacer `String tipoDerecha = visit(ctx.expr());` y comparar ese
valor contra el tipo declarado de la variable a la izquierda. El tipo
"sube" por el árbol exactamente como el valor de retorno de una función
recursiva.

## 5. Tres casos de prueba con error de tipos

### Caso 1 — literal contra literal (`tests/caso1_literal.txt`)
```
int x;
x = 5 + "hola";
```
- **Nodo del árbol:** el nodo `AddSub` (`5 + "hola"`), hijo de `expr` en
  la regla `assign`.
- **Momento del recorrido:** dentro de `visitAddSub`, después de llamar
  `visit(ctx.expr(0))` (retorna `"int"`, viene de `visitInt`) y
  `visit(ctx.expr(1))` (retorna `"string"`, viene de `visitString`).
- **Información necesaria:** el tipo de cada operando, ya calculado por
  la visita recursiva de los hijos — no se necesita nada más porque son
  literales.
- **Reporte:** se agrega un mensaje a la lista de errores con el número
  de línea (`ctx.getStart().getLine()`) y el texto
  `"operacion '+' invalida entre 'int' y 'string'"`. El análisis
  **no se detiene**: se devuelve un tipo especial `"error"` que se
  propaga hacia arriba sin generar más errores en cascada sobre la misma
  expresión, y el recorrido continúa con la siguiente sentencia.

### Caso 2 — variables con tipos distintos (`tests/caso2_variables.txt`)
```
string s;
s = "hola";
int y;
y = s + 1;
```
- **Nodo del árbol:** el nodo `AddSub` de `s + 1`.
- **Momento del recorrido:** igual que el caso 1, pero ahora
  `visit(ctx.expr(0))` dispara `visitId` para `s`, que consulta la tabla
  de símbolos y devuelve `"string"` (porque `s` fue declarada como
  `string` en una sentencia anterior); `visit(ctx.expr(1))` devuelve
  `"int"` desde `visitInt`.
- **Información necesaria:** el tipo *declarado* de `s`, que solo existe
  porque `visitDecl` ya insertó `("s", "string")` en la tabla de símbolos
  al procesar la declaración anterior (por eso el orden del recorrido —
  de arriba hacia abajo, sentencia por sentencia — importa).
- **Reporte:** mismo mecanismo que el caso 1: mensaje con línea y tipos
  involucrados, se continúa el análisis.

### Caso 3 — tipo de la expresión no coincide con el tipo declarado en la asignación (`tests/caso3_asignacion.txt`)
```
string s;
s = 5;
```
- **Nodo del árbol:** el nodo `assign` (`s = 5;`), no un `AddSub` — aquí
  el error no está en una operación sino en la asignación misma.
- **Momento del recorrido:** dentro de `visitAssign`, después de obtener
  `exprType = visit(ctx.expr())` (que da `"int"`, de `visitInt`) y
  comparar contra `symbols.typeOf("s")` (que da `"string"`).
- **Información necesaria:** el tipo declarado de la variable del lado
  izquierdo (de la tabla de símbolos) y el tipo calculado del lado
  derecho.
- **Reporte:** `"no se puede asignar 'int' a 's' (declarada como
  'string')"`, con línea. Se continúa el análisis normalmente.

## 6. Extensión de `Expr.g4` para declaraciones con tipo

Ver `ExprTipos.g4` completo. Cambios principales respecto a `Expr.g4`:

**Gramática:**
- Se agrega la regla `type : 'int' | 'string' ;`.
- `stat` gana una alternativa `decl`: `type ID ';' # decl`.
- Se cambia el terminador de sentencia de `NEWLINE` a `';'` (para que
  coincida con el formato `int x; x = 5;` del enunciado) y se agrega la
  alternativa `printExpr` como `expr ';'`.
- `expr` gana la alternativa `STRING # string`, y se agrega el token
  léxico `STRING : '"' (~["\r\n])* '"' ;` para reconocer literales de
  cadena.
- Se agrega `COMMENT : '//' ~[\r\n]* -> skip ;` para soportar los
  comentarios `// ...` de los casos de prueba.

**Visitor (`TypeCheckVisitor.java`):**
- Nuevo método `visitDecl`: registra `(nombre, tipo)` en la tabla de
  símbolos, reportando error si la variable ya existía.
- `visitAssign` ahora primero verifica que la variable exista en la
  tabla (si no, error de "variable no declarada") y luego compara su
  tipo declarado contra el tipo calculado del lado derecho.
- `visitId` deja de asumir que toda variable es válida: ahora consulta
  la tabla de símbolos y reporta error si no fue declarada antes de
  usarse.

Así, declaración y uso quedan conectados exclusivamente a través de la
tabla de símbolos que vive en la instancia del Visitor durante todo el
recorrido del árbol.
