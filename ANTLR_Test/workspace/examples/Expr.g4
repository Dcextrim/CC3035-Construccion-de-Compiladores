/* Expr.g4 - A small arithmetic grammar: the "hello world" of ANTLR.
 *
 * It recognizes lines of assignments and expressions, for example:
 *     x = 3
 *     y = x * 2 + 1
 *     ( y - 1 ) / 2
 *
 * Generate + run it with grun to see the token stream and parse tree
 * (no Java main required). See the README for the full workflow.
 */
grammar Expr;

// ---- Parser rules (lowercase) ----
prog : stat+ ;

stat : expr NEWLINE            # printExpr
     | ID '=' expr NEWLINE     # assign
     | NEWLINE                 # blank
     ;

expr : expr op=('*'|'/') expr  # MulDiv
     | expr op=('+'|'-') expr  # AddSub
     | INT                     # int
     | ID                      # id
     | '(' expr ')'            # parens
     ;

// ---- Lexer rules (UPPERCASE) ----
ID      : [a-zA-Z]+ ;
INT     : [0-9]+ ;
NEWLINE : '\r'? '\n' ;
WS      : [ \t]+ -> skip ;
