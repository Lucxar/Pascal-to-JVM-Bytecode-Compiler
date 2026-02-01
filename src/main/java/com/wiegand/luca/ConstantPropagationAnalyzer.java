package com.wiegand.luca;

import org.antlr.v4.runtime.ParserRuleContext;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Bonusaufgabe: Constant Propagation (nac / constant). */
public class ConstantPropagationAnalyzer {

    private enum Kind {
        CONST,
        NAC
    }

    private static final class ConstValue {
        final Kind kind;
        final Object value;

        private ConstValue(Kind kind, Object value) {
            this.kind = kind;
            this.value = value;
        }

        static ConstValue nac() {
            return new ConstValue(Kind.NAC, null);
        }

        static ConstValue of(Object value) {
            return new ConstValue(Kind.CONST, value);
        }
    }

    private static final class LineState {
        final List<String> varOrder;
        final Map<String, ConstValue> state;

        LineState(List<String> varOrder, Map<String, ConstValue> state) {
            this.varOrder = varOrder;
            this.state = state;
        }
    }

    private final Map<Integer, LineState> lineStates = new HashMap<>();

    public String analyze(PascalParser.ProgramContext program) {
        for (PascalParser.RoutineDeclContext routine : program.routineDecl()) {
            if (routine.functionDecl() != null) {
                analyzeFunction(routine.functionDecl());
            } else if (routine.procedureDecl() != null) {
                analyzeProcedure(routine.procedureDecl());
            }
        }

        analyzeMain(program);

        List<Integer> lines = new ArrayList<>(lineStates.keySet());
        Collections.sort(lines);

        StringBuilder out = new StringBuilder();
        for (int i = 0; i < lines.size(); i++) {
            int line = lines.get(i);
            LineState ls = lineStates.get(line);
            out.append(formatLine(line, ls));
            if (i + 1 < lines.size()) {
                out.append("\n");
            }
        }
        return out.toString();
    }

    private void analyzeMain(PascalParser.ProgramContext program) {
        List<String> vars = collectVarDeclOrder(program.varDeclBlock());
        Map<String, ConstValue> state = initState(vars, Collections.emptyList());
        analyzeBlock(program.block(), state, vars);
    }

    private void analyzeFunction(PascalParser.FunctionDeclContext func) {
        List<String> params = collectParamOrder(func.paramList());
        List<String> locals = collectVarDeclOrder(func.varDeclBlock());
        List<String> vars = new ArrayList<>();
        vars.addAll(params);
        vars.addAll(locals);

        Map<String, ConstValue> state = initState(locals, params);
        analyzeBlock(func.block(), state, vars);
    }

    private void analyzeProcedure(PascalParser.ProcedureDeclContext proc) {
        List<String> params = collectParamOrder(proc.paramList());
        List<String> locals = collectVarDeclOrder(proc.varDeclBlock());
        List<String> vars = new ArrayList<>();
        vars.addAll(params);
        vars.addAll(locals);

        Map<String, ConstValue> state = initState(locals, params);
        analyzeBlock(proc.block(), state, vars);
    }

    private Map<String, ConstValue> initState(List<String> locals, List<String> params) {
        Map<String, ConstValue> state = new LinkedHashMap<>();
        for (String p : params) {
            state.put(p, ConstValue.nac());
        }
        for (String v : locals) {
            state.put(v, ConstValue.nac());
        }
        return state;
    }

    private List<String> collectVarDeclOrder(PascalParser.VarDeclBlockContext block) {
        List<String> vars = new ArrayList<>();
        if (block == null) {
            return vars;
        }
        for (PascalParser.VarDeclContext decl : block.varDecl()) {
            for (var id : decl.ID()) {
                vars.add(id.getText());
            }
        }
        return vars;
    }

    private List<String> collectParamOrder(PascalParser.ParamListContext paramList) {
        List<String> params = new ArrayList<>();
        if (paramList == null) {
            return params;
        }
        for (PascalParser.ParamContext param : paramList.param()) {
            for (var id : param.ID()) {
                params.add(id.getText());
            }
        }
        return params;
    }

    private Map<String, ConstValue> analyzeBlock(PascalParser.BlockContext block,
                                                 Map<String, ConstValue> in,
                                                 List<String> varOrder) {
        Map<String, ConstValue> state = new LinkedHashMap<>(in);
        for (PascalParser.StatContext stat : block.stat()) {
            state = analyzeStat(stat, state, varOrder);
        }
        return state;
    }

    private Map<String, ConstValue> analyzeStat(PascalParser.StatContext stat,
                                                Map<String, ConstValue> in,
                                                List<String> varOrder) {
        if (stat instanceof PascalParser.AssignStatContext) {
            PascalParser.AssignStatContext assign = (PascalParser.AssignStatContext) stat;
            String name = assign.ID().getText();
            ConstValue value = evalExpr(assign.expr(), in);
            Map<String, ConstValue> out = new LinkedHashMap<>(in);
            out.put(name, value);
            recordLine(assign, out, varOrder);
            return out;
        }

        if (stat instanceof PascalParser.WriteStatContext) {
            recordLine(stat, in, varOrder);
            return in;
        }

        if (stat instanceof PascalParser.CallStatContext) {
            recordLine(stat, in, varOrder);
            return in;
        }

        if (stat instanceof PascalParser.EmptyStatContext) {
            recordLine(stat, in, varOrder);
            return in;
        }

        if (stat instanceof PascalParser.BlockStatContext) {
            PascalParser.BlockStatContext blockStat = (PascalParser.BlockStatContext) stat;
            return analyzeBlock(blockStat.block(), in, varOrder);
        }

        if (stat instanceof PascalParser.IfStatContext) {
            PascalParser.IfStatContext ifStat = (PascalParser.IfStatContext) stat;
            ConstValue cond = evalExpr(ifStat.expr(), in);

            recordLine(ifStat, in, varOrder);

            if (cond.kind == Kind.CONST && cond.value instanceof Boolean) {
                boolean value = (Boolean) cond.value;
                if (value) {
                    return analyzeStat(ifStat.stat(0), in, varOrder);
                }
                if (ifStat.stat().size() > 1) {
                    return analyzeStat(ifStat.stat(1), in, varOrder);
                }
                return in;
            }

            Map<String, ConstValue> thenOut = analyzeStat(ifStat.stat(0), in, varOrder);
            Map<String, ConstValue> elseOut = in;
            if (ifStat.stat().size() > 1) {
                elseOut = analyzeStat(ifStat.stat(1), in, varOrder);
            }
            return mergeStates(thenOut, elseOut);
        }

        if (stat instanceof PascalParser.WhileStatContext) {
            PascalParser.WhileStatContext whileStat = (PascalParser.WhileStatContext) stat;
            ConstValue cond = evalExpr(whileStat.expr(), in);

            recordLine(whileStat, in, varOrder);

            if (cond.kind == Kind.CONST && cond.value instanceof Boolean) {
                boolean value = (Boolean) cond.value;
                if (!value) {
                    return in;
                }
            }

            Map<String, ConstValue> bodyOut = analyzeStat(whileStat.stat(), in, varOrder);
            return mergeStates(in, bodyOut);
        }

        return in;
    }

    private void recordLine(ParserRuleContext ctx, Map<String, ConstValue> state, List<String> varOrder) {
        int line = (ctx != null && ctx.start != null) ? ctx.start.getLine() : -1;
        if (line < 0) {
            return;
        }

        Map<String, ConstValue> copy = new LinkedHashMap<>(state);
        LineState existing = lineStates.get(line);
        if (existing == null) {
            lineStates.put(line, new LineState(varOrder, copy));
            return;
        }

        Map<String, ConstValue> merged = mergeStates(existing.state, copy);
        lineStates.put(line, new LineState(existing.varOrder, merged));
    }

    private Map<String, ConstValue> mergeStates(Map<String, ConstValue> a, Map<String, ConstValue> b) {
        Map<String, ConstValue> merged = new LinkedHashMap<>();
        for (String key : a.keySet()) {
            ConstValue v1 = a.get(key);
            ConstValue v2 = b.get(key);
            merged.put(key, mergeValue(v1, v2));
        }
        return merged;
    }

    private ConstValue mergeValue(ConstValue a, ConstValue b) {
        if (a == null || b == null) {
            return ConstValue.nac();
        }
        if (a.kind == Kind.NAC || b.kind == Kind.NAC) {
            return ConstValue.nac();
        }
        if (a.value == null || b.value == null) {
            return ConstValue.nac();
        }
        if (a.value.equals(b.value)) {
            return ConstValue.of(a.value);
        }
        return ConstValue.nac();
    }

    private String formatLine(int line, LineState ls) {
        StringBuilder sb = new StringBuilder();
        sb.append(line).append(" : ");

        for (int i = 0; i < ls.varOrder.size(); i++) {
            String name = ls.varOrder.get(i);
            ConstValue value = ls.state.getOrDefault(name, ConstValue.nac());
            sb.append(name).append(" : ").append(formatValue(value));
            if (i + 1 < ls.varOrder.size()) {
                sb.append(" , ");
            }
        }

        return sb.toString();
    }

    private String formatValue(ConstValue value) {
        if (value == null || value.kind == Kind.NAC) {
            return "nac";
        }
        if (value.value == null) {
            return "nac";
        }
        return value.value.toString();
    }

    private ConstValue evalExpr(PascalParser.ExprContext expr, Map<String, ConstValue> state) {
        if (expr instanceof PascalParser.LitExprContext) {
            PascalParser.LiteralContext lit = ((PascalParser.LitExprContext) expr).literal();
            if (lit instanceof PascalParser.IntLitContext) {
                int value = Integer.parseInt(((PascalParser.IntLitContext) lit).INT().getText());
                return ConstValue.of(value);
            }
            if (lit instanceof PascalParser.DoubleLitContext) {
                double value = Double.parseDouble(((PascalParser.DoubleLitContext) lit).REAL().getText());
                return ConstValue.of(value);
            }
            if (lit instanceof PascalParser.BoolLitContext) {
                boolean value = ((PascalParser.BoolLitContext) lit).TRUE() != null;
                return ConstValue.of(value);
            }
            if (lit instanceof PascalParser.StringLitContext) {
                String text = ((PascalParser.StringLitContext) lit).STR().getText();
                String value = text.substring(1, text.length() - 1).replace("''", "'");
                return ConstValue.of(value);
            }
        }
        if (expr instanceof PascalParser.VarExprContext) {
            String name = ((PascalParser.VarExprContext) expr).ID().getText();
            ConstValue value = state.get(name);
            return (value != null) ? value : ConstValue.nac();
        }
        if (expr instanceof PascalParser.CallExprContext) {
            return ConstValue.nac();
        }
        if (expr instanceof PascalParser.ParenExprContext) {
            return evalExpr(((PascalParser.ParenExprContext) expr).expr(), state);
        }
        if (expr instanceof PascalParser.UnaryExprContext) {
            PascalParser.UnaryExprContext unary = (PascalParser.UnaryExprContext) expr;
            String op = unary.getChild(0).getText();
            ConstValue inner = evalExpr(unary.expr(), state);
            if (inner.kind == Kind.NAC || inner.value == null) {
                return ConstValue.nac();
            }
            if (op.equalsIgnoreCase("not")) {
                if (inner.value instanceof Boolean) {
                    return ConstValue.of(!((Boolean) inner.value));
                }
                return ConstValue.nac();
            }
            if (op.equals("-")) {
                if (inner.value instanceof Integer) {
                    return ConstValue.of(-((Integer) inner.value));
                }
                if (inner.value instanceof Double) {
                    return ConstValue.of(-((Double) inner.value));
                }
                return ConstValue.nac();
            }
            return inner;
        }
        if (expr instanceof PascalParser.AddExprContext) {
            PascalParser.AddExprContext add = (PascalParser.AddExprContext) expr;
            String op = add.getChild(1).getText();
            if (op.equalsIgnoreCase("or")) {
                ConstValue left = evalExpr(add.expr(0), state);
                ConstValue right = evalExpr(add.expr(1), state);
                if (left.kind == Kind.NAC || right.kind == Kind.NAC) {
                    return ConstValue.nac();
                }
                if (left.value instanceof Boolean && right.value instanceof Boolean) {
                    return ConstValue.of((Boolean) left.value || (Boolean) right.value);
                }
                return ConstValue.nac();
            }
            ConstValue left = evalExpr(add.expr(0), state);
            ConstValue right = evalExpr(add.expr(1), state);
            return evalNumericBinary(left, right, op);
        }
        if (expr instanceof PascalParser.MultExprContext) {
            PascalParser.MultExprContext mult = (PascalParser.MultExprContext) expr;
            String op = mult.getChild(1).getText();
            if (op.equalsIgnoreCase("and")) {
                ConstValue left = evalExpr(mult.expr(0), state);
                ConstValue right = evalExpr(mult.expr(1), state);
                if (left.kind == Kind.NAC || right.kind == Kind.NAC) {
                    return ConstValue.nac();
                }
                if (left.value instanceof Boolean && right.value instanceof Boolean) {
                    return ConstValue.of((Boolean) left.value && (Boolean) right.value);
                }
                return ConstValue.nac();
            }
            if (op.equalsIgnoreCase("mod")) {
                ConstValue left = evalExpr(mult.expr(0), state);
                ConstValue right = evalExpr(mult.expr(1), state);
                if (left.kind == Kind.NAC || right.kind == Kind.NAC) {
                    return ConstValue.nac();
                }
                if (left.value instanceof Integer && right.value instanceof Integer) {
                    return ConstValue.of(((Integer) left.value) % ((Integer) right.value));
                }
                return ConstValue.nac();
            }
            ConstValue left = evalExpr(mult.expr(0), state);
            ConstValue right = evalExpr(mult.expr(1), state);
            if (op.equals("/")) {
                if (left.kind == Kind.NAC || right.kind == Kind.NAC) {
                    return ConstValue.nac();
                }
                Double l = toDouble(left.value);
                Double r = toDouble(right.value);
                if (l == null || r == null) {
                    return ConstValue.nac();
                }
                return ConstValue.of(l / r);
            }
            return evalNumericBinary(left, right, op);
        }
        if (expr instanceof PascalParser.CompExprContext) {
            PascalParser.CompExprContext comp = (PascalParser.CompExprContext) expr;
            String op = comp.getChild(1).getText();
            ConstValue left = evalExpr(comp.expr(0), state);
            ConstValue right = evalExpr(comp.expr(1), state);
            if (left.kind == Kind.NAC || right.kind == Kind.NAC) {
                return ConstValue.nac();
            }
            Object l = left.value;
            Object r = right.value;
            if (l == null || r == null) {
                return ConstValue.nac();
            }
            if (l instanceof String || r instanceof String) {
                if (!(l instanceof String) || !(r instanceof String)) {
                    return ConstValue.nac();
                }
                boolean eq = l.equals(r);
                return ConstValue.of(op.equals("=") ? eq : !eq);
            }
            if (l instanceof Boolean || r instanceof Boolean) {
                if (!(l instanceof Boolean) || !(r instanceof Boolean)) {
                    return ConstValue.nac();
                }
                boolean eq = l.equals(r);
                return ConstValue.of(op.equals("=") ? eq : !eq);
            }
            Double ld = toDouble(l);
            Double rd = toDouble(r);
            if (ld == null || rd == null) {
                return ConstValue.nac();
            }
            boolean result;
            switch (op) {
                case "=":
                    result = ld.equals(rd);
                    break;
                case "<>":
                    result = !ld.equals(rd);
                    break;
                case "<":
                    result = ld < rd;
                    break;
                case ">":
                    result = ld > rd;
                    break;
                case "<=":
                    result = ld <= rd;
                    break;
                case ">=":
                    result = ld >= rd;
                    break;
                default:
                    return ConstValue.nac();
            }
            return ConstValue.of(result);
        }

        return ConstValue.nac();
    }

    private ConstValue evalNumericBinary(ConstValue left, ConstValue right, String op) {
        if (left.kind == Kind.NAC || right.kind == Kind.NAC) {
            return ConstValue.nac();
        }
        if (left.value == null || right.value == null) {
            return ConstValue.nac();
        }
        Double l = toDouble(left.value);
        Double r = toDouble(right.value);
        if (l == null || r == null) {
            return ConstValue.nac();
        }
        boolean useDouble = (left.value instanceof Double) || (right.value instanceof Double) || op.equals("/");
        switch (op) {
            case "+":
                return useDouble ? ConstValue.of(l + r) : ConstValue.of(l.intValue() + r.intValue());
            case "-":
                return useDouble ? ConstValue.of(l - r) : ConstValue.of(l.intValue() - r.intValue());
            case "*":
                return useDouble ? ConstValue.of(l * r) : ConstValue.of(l.intValue() * r.intValue());
            default:
                return ConstValue.nac();
        }
    }

    private Double toDouble(Object value) {
        if (value instanceof Integer) {
            return ((Integer) value).doubleValue();
        }
        if (value instanceof Double) {
            return (Double) value;
        }
        return null;
    }
}
