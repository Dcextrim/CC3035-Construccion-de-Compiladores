/* ExprTipos.g4 - Extensión de Expr.g4 con declaración de variables con tipo.
 *
 * Agrega:
 *   - Declaraciones:  int x;   string s;
 *   - Asignaciones:   x = 5;
 *   - Literales de cadena: "hola"
 *   - Comentarios de línea: // ...
 *
 * La gramática NO hace verificación de tipos: eso lo hace el Visitor
 * (ver TypeCheckVisitor.java) recorriendo el árbol después del parseo.
 */
grammar ExprTipos;

// ---- Reglas de parser (minúsculas) ----
prog : stat+ ;

stat : type ID ';'        # decl
     | ID '=' expr ';'    # assign
     | expr ';'           # printExpr
     ;

type : 'int'
     | 'string'
     ;

expr : expr op=('*'|'/') expr  # MulDiv
     | expr op=('+'|'-') expr  # AddSub
     | INT                     # int
     | STRING                  # string
     | ID                      # id
     | '(' expr ')'            # parens
     ;

// ---- Reglas de lexer (MAYÚSCULAS) ----
ID      : [a-zA-Z_][a-zA-Z_0-9]* ;
INT     : [0-9]+ ;
STRING  : '"' (~["\r\n])* '"' ;
COMMENT : '//' ~[\r\n]* -> skip ;
WS      : [ \t\r\n]+ -> skip ;
