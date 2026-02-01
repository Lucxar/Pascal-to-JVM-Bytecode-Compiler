grammar Pascal;

program
    : PROGRAM ID SEMI
      varDeclBlock?
      routineDecl*
      block DOT EOF
    ;

varDeclBlock
    : VAR varDecl+
    ;

varDecl
    : ID (COMMA ID)* COLON type (EQ expr)? SEMI
    ;

routineDecl
    : functionDecl
    | procedureDecl
    ;

functionDecl
    : FUNCTION ID (LPAREN paramList? RPAREN)? COLON type SEMI
      varDeclBlock?
      block SEMI
    ;

procedureDecl
    : PROCEDURE ID (LPAREN paramList? RPAREN)? SEMI
      varDeclBlock?
      block SEMI
    ;

paramList
    : param (SEMI param)*
    ;

param
    : ID (COMMA ID)* COLON type
    ;

type
    : INTEGER
    | DOUBLE
    | STRING
    | BOOLEAN
    ;

block
    : BEGIN stat (SEMI stat)* SEMI? END
    ;

stat
    : ID ASSIGN expr                                         #AssignStat
    | block                                                  #BlockStat
    | IF expr THEN stat (ELSE stat)?                         #IfStat
    | WHILE expr DO stat                                     #WhileStat
    | WRITELN LPAREN expr RPAREN                             #WriteStat
    | ID LPAREN exprList? RPAREN                             #CallStat
    |                                                        #EmptyStat
    ;

expr
    : LPAREN expr RPAREN                                     #ParenExpr
    | NOT expr                                               #UnaryExpr
    | (PLUS | MINUS) expr                                    #UnaryExpr
    | expr (STAR | SLASH | MOD | AND) expr                   #MultExpr
    | expr (PLUS | MINUS | OR) expr                          #AddExpr
    | expr (EQ | NEQ | LT | GT | LE | GE) expr               #CompExpr
    | ID LPAREN exprList? RPAREN                             #CallExpr
    | ID                                                     #VarExpr
    | literal                                                #LitExpr
    ;

exprList
    : expr (COMMA expr)*
    ;

literal
    : INT                                                    #IntLit
    | REAL                                                   #DoubleLit
    | STR                                                    #StringLit
    | TRUE                                                   #BoolLit
    | FALSE                                                  #BoolLit
    ;

PROGRAM   : 'program';
VAR       : 'var';
FUNCTION  : 'function';
PROCEDURE : 'procedure';
BEGIN     : 'begin';
END       : 'end';
IF        : 'if';
THEN      : 'then';
ELSE      : 'else';
WHILE     : 'while';
DO        : 'do';
WRITELN   : 'writeln';

INTEGER   : 'integer';
DOUBLE    : 'double';
STRING    : 'string';
BOOLEAN   : 'boolean';

TRUE      : 'true';
FALSE     : 'false';

NOT       : 'not';
AND       : 'and';
OR        : 'or';
MOD       : 'mod';

ASSIGN    : ':=';
EQ        : '=';
NEQ       : '<>';
LE        : '<=';
GE        : '>=';
LT        : '<';
GT        : '>';

PLUS      : '+';
MINUS     : '-';
STAR      : '*';
SLASH     : '/';

SEMI      : ';';
COLON     : ':';
DOT       : '.';
COMMA     : ',';
LPAREN    : '(';
RPAREN    : ')';

REAL      : [0-9]+ '.' [0-9]+;
INT       : [0-9]+;

STR       : '\'' ( ~['\r\n] | '\'\'' )* '\'' ;

ID        : [a-zA-Z_] [a-zA-Z0-9_]*;

COMMENT_LINE    : '//' ~[\r\n]* -> skip;
COMMENT_BLOCK_1 : '(*' .*? '*)' -> skip;
COMMENT_BLOCK_2 : '{'  .*? '}'  -> skip;

WS        : [ \t\r\n]+ -> skip;