package com.wiegand.luca;

import org.antlr.v4.runtime.ParserRuleContext;
import org.antlr.v4.runtime.tree.TerminalNode;

import java.util.ArrayList;
import java.util.List;

public class TypeCheckVisitor extends PascalBaseVisitor<String> {
    private final SymbolTable symbolTable = new SymbolTable();
    private final String expectedProgramName;

    private String currentFunctionName = null;

    private static final String STAT_RETURNED = "RETURNED";
    private static final String STAT_NOT_RETURNED = "NOT_RETURNED";

    public TypeCheckVisitor(String expectedProgramName) {
        this.expectedProgramName = expectedProgramName;
    }

    private void error(ParserRuleContext ctx, String message) {
        int line = (ctx != null && ctx.start != null) ? ctx.start.getLine() : -1;
        int col  = (ctx != null && ctx.start != null) ? ctx.start.getCharPositionInLine() : -1;
        String loc = (line >= 0) ? ("Line " + line + ":" + col + " ") : "";
        throw new RuntimeException("Type Error: " + loc + message);
    }

    @Override
    public String visitProgram(PascalParser.ProgramContext ctx) {
        String actualName = ctx.ID().getText();
        if (!actualName.equals(expectedProgramName)) {
            throw new RuntimeException("Parse Error: Program name '" + actualName + "' does not match filename '" + expectedProgramName + "'");
        }
        visitChildren(ctx);
        return null;
    }

    @Override
    public String visitVarDecl(PascalParser.VarDeclContext ctx) {
        String typeStr = ctx.type().getText().toLowerCase();

        for (TerminalNode idNode : ctx.ID()) {
            symbolTable.put(idNode.getText(), Symbol.var(typeStr));
        }

        if (ctx.expr() != null) {
            if (ctx.ID().size() != 1) {
                error(ctx, "Initialization is only allowed for a single variable (no 'a, b : T = ...').");
            }
            String exprType = visit(ctx.expr());
            checkAssignmentCompatibility(typeStr, exprType, ctx);
        }
        return null;
    }

    @Override
    public String visitFunctionDecl(PascalParser.FunctionDeclContext ctx) {
        String funcName = ctx.ID().getText();
        String returnType = ctx.type().getText().toLowerCase();

        List<String> paramTypes = collectParamTypes(ctx.paramList());
        symbolTable.put(funcName, Symbol.func(returnType, paramTypes));

        symbolTable.enterScope();

        symbolTable.put(funcName, Symbol.var(returnType));

        declareParamsAsVars(ctx.paramList());
        if (ctx.varDeclBlock() != null) visit(ctx.varDeclBlock());

        String prev = currentFunctionName;
        currentFunctionName = funcName;

        String blockRes = visit(ctx.block());
        if (!STAT_RETURNED.equals(blockRes)) {
            error(ctx, "Function '" + funcName + "' might not return a value on all paths.");
        }

        currentFunctionName = prev;
        symbolTable.exitScope();
        return null;
    }

    @Override
    public String visitProcedureDecl(PascalParser.ProcedureDeclContext ctx) {
        String procName = ctx.ID().getText();

        List<String> paramTypes = collectParamTypes(ctx.paramList());
        symbolTable.put(procName, Symbol.proc(paramTypes));

        symbolTable.enterScope();

        declareParamsAsVars(ctx.paramList());
        if (ctx.varDeclBlock() != null) visit(ctx.varDeclBlock());

        String prev = currentFunctionName;
        currentFunctionName = null;
        visit(ctx.block());
        currentFunctionName = prev;

        symbolTable.exitScope();
        return null;
    }

    private List<String> collectParamTypes(PascalParser.ParamListContext pl) {
        List<String> out = new ArrayList<>();
        if (pl == null) return out;
        for (PascalParser.ParamContext p : pl.param()) {
            String t = p.type().getText().toLowerCase();
            for (int i = 0; i < p.ID().size(); i++) out.add(t);
        }
        return out;
    }

    private void declareParamsAsVars(PascalParser.ParamListContext pl) {
        if (pl == null) return;
        for (PascalParser.ParamContext p : pl.param()) {
            String t = p.type().getText().toLowerCase();
            for (TerminalNode idNode : p.ID()) {
                symbolTable.put(idNode.getText(), Symbol.var(t));
            }
        }
    }

    @Override
    public String visitBlock(PascalParser.BlockContext ctx) {
        boolean hasReturnedSomewhere = false;
        for (PascalParser.StatContext s : ctx.stat()) {
            String res = visit(s);
            if (STAT_RETURNED.equals(res)) hasReturnedSomewhere = true;
        }
        return hasReturnedSomewhere ? STAT_RETURNED : STAT_NOT_RETURNED;
    }

    @Override
    public String visitBlockStat(PascalParser.BlockStatContext ctx) {
        return visit(ctx.block());
    }

    @Override
    public String visitEmptyStat(PascalParser.EmptyStatContext ctx) {
        return STAT_NOT_RETURNED;
    }

    @Override
    public String visitAssignStat(PascalParser.AssignStatContext ctx) {
        String name = ctx.ID().getText();

        Symbol var = symbolTable.lookupVar(name);
        if (var == null) {
            Symbol any = symbolTable.lookupAny(name);
            if (any != null && (any.kind == Symbol.Kind.FUNC || any.kind == Symbol.Kind.PROC)) {
                error(ctx, "Cannot assign to routine '" + name + "'.");
            }
            error(ctx, "Unknown variable '" + name + "' not declared.");
        }

        String exprType = visit(ctx.expr());
        checkAssignmentCompatibility(var.type, exprType, ctx);

        if (currentFunctionName != null && name.equals(currentFunctionName)) {
            return STAT_RETURNED;
        }
        return STAT_NOT_RETURNED;
    }

    @Override
    public String visitIfStat(PascalParser.IfStatContext ctx) {
        String condType = visit(ctx.expr());
        if (!condType.equals("boolean")) {
            error(ctx, "If-condition must be boolean, got " + condType);
        }

        String thenRes = visit(ctx.stat(0));
        String elseRes = STAT_NOT_RETURNED;

        if (ctx.stat().size() > 1) {
            elseRes = visit(ctx.stat(1));
        }

        return (STAT_RETURNED.equals(thenRes) && STAT_RETURNED.equals(elseRes))
                ? STAT_RETURNED
                : STAT_NOT_RETURNED;
    }

    @Override
    public String visitWhileStat(PascalParser.WhileStatContext ctx) {
        String condType = visit(ctx.expr());
        if (!condType.equals("boolean")) {
            error(ctx, "While-condition must be boolean, got " + condType);
        }
        visit(ctx.stat());
        return STAT_NOT_RETURNED;
    }

    @Override
    public String visitWriteStat(PascalParser.WriteStatContext ctx) {
        visit(ctx.expr());
        return STAT_NOT_RETURNED;
    }

    @Override
    public String visitCallStat(PascalParser.CallStatContext ctx) {
        String name = ctx.ID().getText();
        Symbol routine = symbolTable.lookupRoutine(name);
        if (routine == null) error(ctx, "Procedure/Function '" + name + "' not declared.");

        checkCall(ctx.exprList(), routine.paramTypes, name, ctx);
        return STAT_NOT_RETURNED;
    }

    @Override public String visitIntLit(PascalParser.IntLitContext ctx) { return "integer"; }
    @Override public String visitDoubleLit(PascalParser.DoubleLitContext ctx) { return "double"; }
    @Override public String visitStringLit(PascalParser.StringLitContext ctx) { return "string"; }
    @Override public String visitBoolLit(PascalParser.BoolLitContext ctx) { return "boolean"; }

    @Override
    public String visitVarExpr(PascalParser.VarExprContext ctx) {
        String name = ctx.ID().getText();
        Symbol var = symbolTable.lookupVar(name);
        if (var == null) {
            Symbol r = symbolTable.lookupRoutine(name);
            if (r != null) error(ctx, "Routine '" + name + "' cannot be used as a variable; use '" + name + "(...)'.");
            error(ctx, "Unknown variable '" + name + "' not declared.");
        }
        return var.type;
    }

    @Override
    public String visitCallExpr(PascalParser.CallExprContext ctx) {
        String name = ctx.ID().getText();
        Symbol routine = symbolTable.lookupRoutine(name);
        if (routine == null) error(ctx, "Function '" + name + "' not declared.");
        if (routine.kind != Symbol.Kind.FUNC) error(ctx, "Procedure '" + name + "' cannot be used in expression.");

        checkCall(ctx.exprList(), routine.paramTypes, name, ctx);
        return routine.type;
    }

    @Override
    public String visitParenExpr(PascalParser.ParenExprContext ctx) {
        return visit(ctx.expr());
    }

    @Override
    public String visitUnaryExpr(PascalParser.UnaryExprContext ctx) {
        String type = visit(ctx.expr());
        String op = ctx.getChild(0).getText();

        if (op.equalsIgnoreCase("not")) {
            if (!type.equals("boolean")) error(ctx, "'not' requires boolean.");
            return "boolean";
        } else {
            checkNumber(type, ctx);
            return type;
        }
    }

    @Override
    public String visitMultExpr(PascalParser.MultExprContext ctx) {
        String left = visit(ctx.expr(0));
        String right = visit(ctx.expr(1));
        String op = ctx.getChild(1).getText();

        if (op.equalsIgnoreCase("and")) {
            if (!left.equals("boolean") || !right.equals("boolean")) error(ctx, "Operator 'and' requires booleans.");
            return "boolean";
        }

        if (op.equalsIgnoreCase("mod")) {
            if (!left.equals("integer") || !right.equals("integer")) error(ctx, "Operator 'mod' requires integers.");
            return "integer";
        }

        if (op.equals("/")) {
            checkNumber(left, ctx);
            checkNumber(right, ctx);
            return "double";
        }

        checkNumber(left, ctx);
        checkNumber(right, ctx);
        return (left.equals("double") || right.equals("double")) ? "double" : "integer";
    }

    @Override
    public String visitAddExpr(PascalParser.AddExprContext ctx) {
        String left = visit(ctx.expr(0));
        String right = visit(ctx.expr(1));
        String op = ctx.getChild(1).getText();

        if (op.equalsIgnoreCase("or")) {
            if (!left.equals("boolean") || !right.equals("boolean")) error(ctx, "Operator 'or' requires booleans.");
            return "boolean";
        }

        checkNumber(left, ctx);
        checkNumber(right, ctx);
        return (left.equals("double") || right.equals("double")) ? "double" : "integer";
    }

    @Override
    public String visitCompExpr(PascalParser.CompExprContext ctx) {
        String left = visit(ctx.expr(0));
        String right = visit(ctx.expr(1));
        String op = ctx.getChild(1).getText();

        boolean isEq = op.equals("=") || op.equals("<>");

        if (left.equals("string") || right.equals("string")) {
            if (!left.equals("string") || !right.equals("string")) error(ctx, "Cannot compare string with non-string.");
            if (!isEq) error(ctx, "Strings only support = and <>.");
            return "boolean";
        }

        if (left.equals("boolean") || right.equals("boolean")) {
            if (!left.equals("boolean") || !right.equals("boolean")) error(ctx, "Cannot compare boolean with non-boolean.");
            if (!isEq) error(ctx, "Booleans only support = and <>.");
            return "boolean";
        }

        checkNumber(left, ctx);
        checkNumber(right, ctx);
        return "boolean";
    }

    private void checkNumber(String type, ParserRuleContext ctx) {
        if (!type.equals("integer") && !type.equals("double")) {
            error(ctx, "Expected number, got " + type);
        }
    }

    private void checkAssignmentCompatibility(String varType, String exprType, ParserRuleContext ctx) {
        if (varType.equals(exprType)) return;
        if (varType.equals("double") && exprType.equals("integer")) return;
        error(ctx, "Cannot assign " + exprType + " to " + varType);
    }

    private void checkCall(PascalParser.ExprListContext argsCtx, List<String> paramTypes,
                           String routineName, ParserRuleContext ctx) {
        List<String> argTypes = new ArrayList<>();
        if (argsCtx != null) {
            for (PascalParser.ExprContext e : argsCtx.expr()) argTypes.add(visit(e));
        }

        if (argTypes.size() != paramTypes.size()) {
            error(ctx, "Call to '" + routineName + "': expected " + paramTypes.size()
                    + " args, got " + argTypes.size());
        }

        for (int i = 0; i < argTypes.size(); i++) {
            String expected = paramTypes.get(i);
            String actual = argTypes.get(i);

            if (expected.equals(actual)) continue;
            if (expected.equals("double") && actual.equals("integer")) continue;

            error(ctx, "Call to '" + routineName + "': arg " + (i + 1)
                    + " expected " + expected + " got " + actual);
        }
    }
}