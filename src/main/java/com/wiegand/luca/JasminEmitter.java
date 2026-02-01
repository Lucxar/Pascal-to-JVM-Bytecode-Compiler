package com.wiegand.luca;

/** Hilfsklasse zum Generieren von Jasmin-Assembler-Code. */
public class JasminEmitter {

    private final StringBuilder code = new StringBuilder();
    private int indentLevel = 0;
    private static final String INDENT = "    ";

    private int currentStackDepth = 0;
    private int maxStackDepth = 0;

    public void emit(String line) {
        for (int i = 0; i < indentLevel; i++) {
            code.append(INDENT);
        }
        code.append(line).append("\n");
    }

    public void emitRaw(String line) {
        code.append(line).append("\n");
    }

    public void emitComment(String comment) {
        emit("; " + comment);
    }

    public void emitBlankLine() {
        code.append("\n");
    }

    public void indent() {
        indentLevel++;
    }

    public void dedent() {
        if (indentLevel > 0) {
            indentLevel--;
        }
    }

    public void adjustStack(int delta) {
        currentStackDepth += delta;
        if (currentStackDepth > maxStackDepth) {
            maxStackDepth = currentStackDepth;
        }
    }

    public void resetStack() {
        currentStackDepth = 0;
        maxStackDepth = 0;
    }

    public int getMaxStackDepth() {
        return maxStackDepth;
    }

    public void emitLoadInt(int value) {
        if (value >= -1 && value <= 5) {
            emit("iconst_" + (value == -1 ? "m1" : value));
        } else if (value >= -128 && value <= 127) {
            emit("bipush " + value);
        } else if (value >= -32768 && value <= 32767) {
            emit("sipush " + value);
        } else {
            emit("ldc " + value);
        }
        adjustStack(1);
    }

    public void emitLoadDouble(double value) {
        if (value == 0.0) {
            emit("dconst_0");
        } else if (value == 1.0) {
            emit("dconst_1");
        } else {
            emit("ldc2_w " + value);
        }
        adjustStack(2);
    }

    public void emitLoadString(String value) {
        emit("ldc \"" + escapeString(value) + "\"");
        adjustStack(1);
    }

    private String escapeString(String s) {
        return s.replace("\\", "\\\\")
                .replace("\"", "\\\"")
                .replace("\n", "\\n")
                .replace("\r", "\\r")
                .replace("\t", "\\t");
    }

    public void emitILoad(int slot) {
        if (slot <= 3) {
            emit("iload_" + slot);
        } else {
            emit("iload " + slot);
        }
        adjustStack(1);
    }

    public void emitDLoad(int slot) {
        if (slot <= 3) {
            emit("dload_" + slot);
        } else {
            emit("dload " + slot);
        }
        adjustStack(2);
    }

    public void emitALoad(int slot) {
        if (slot <= 3) {
            emit("aload_" + slot);
        } else {
            emit("aload " + slot);
        }
        adjustStack(1);
    }

    public void emitIStore(int slot) {
        if (slot <= 3) {
            emit("istore_" + slot);
        } else {
            emit("istore " + slot);
        }
        adjustStack(-1);
    }

    public void emitDStore(int slot) {
        if (slot <= 3) {
            emit("dstore_" + slot);
        } else {
            emit("dstore " + slot);
        }
        adjustStack(-2);
    }

    public void emitAStore(int slot) {
        if (slot <= 3) {
            emit("astore_" + slot);
        } else {
            emit("astore " + slot);
        }
        adjustStack(-1);
    }

    public void emitIAdd() {
        emit("iadd");
        adjustStack(-1);
    }

    public void emitISub() {
        emit("isub");
        adjustStack(-1);
    }

    public void emitIMul() {
        emit("imul");
        adjustStack(-1);
    }

    public void emitIDiv() {
        emit("idiv");
        adjustStack(-1);
    }

    public void emitIRem() {
        emit("irem");
        adjustStack(-1);
    }

    public void emitINeg() {
        emit("ineg");
    }

    public void emitDAdd() {
        emit("dadd");
        adjustStack(-2);
    }

    public void emitDSub() {
        emit("dsub");
        adjustStack(-2);
    }

    public void emitDMul() {
        emit("dmul");
        adjustStack(-2);
    }

    public void emitDDiv() {
        emit("ddiv");
        adjustStack(-2);
    }

    public void emitDNeg() {
        emit("dneg");
    }

    public void emitI2D() {
        emit("i2d");
        adjustStack(1);
    }

    public void emitD2I() {
        emit("d2i");
        adjustStack(-1);
    }

    public void emitIAnd() {
        emit("iand");
        adjustStack(-1);
    }

    public void emitIOr() {
        emit("ior");
        adjustStack(-1);
    }

    public void emitIXor() {
        emit("ixor");
        adjustStack(-1);
    }

    public void emitLabel(String label) {
        emitRaw(label + ":");
    }

    public void emitGoto(String label) {
        emit("goto " + label);
    }

    public void emitIfEq(String label) {
        emit("ifeq " + label);
        adjustStack(-1);
    }

    public void emitIfNe(String label) {
        emit("ifne " + label);
        adjustStack(-1);
    }

    public void emitIfLt(String label) {
        emit("iflt " + label);
        adjustStack(-1);
    }

    public void emitIfGe(String label) {
        emit("ifge " + label);
        adjustStack(-1);
    }

    public void emitIfGt(String label) {
        emit("ifgt " + label);
        adjustStack(-1);
    }

    public void emitIfLe(String label) {
        emit("ifle " + label);
        adjustStack(-1);
    }

    public void emitIfIcmpEq(String label) {
        emit("if_icmpeq " + label);
        adjustStack(-2);
    }

    public void emitIfIcmpNe(String label) {
        emit("if_icmpne " + label);
        adjustStack(-2);
    }

    public void emitIfIcmpLt(String label) {
        emit("if_icmplt " + label);
        adjustStack(-2);
    }

    public void emitIfIcmpGe(String label) {
        emit("if_icmpge " + label);
        adjustStack(-2);
    }

    public void emitIfIcmpGt(String label) {
        emit("if_icmpgt " + label);
        adjustStack(-2);
    }

    public void emitIfIcmpLe(String label) {
        emit("if_icmple " + label);
        adjustStack(-2);
    }

    public void emitDcmpg() {
        emit("dcmpg");
        adjustStack(-3);
    }

    public void emitDcmpl() {
        emit("dcmpl");
        adjustStack(-3);
    }

    public void emitInvokeStatic(String method) {
        emit("invokestatic " + method);
        // note: stack adjust in caller
    }

    public void emitInvokeVirtual(String method) {
        emit("invokevirtual " + method);
    }

    public void emitGetStatic(String field) {
        emit("getstatic " + field);
        adjustStack(1);
    }

    public void emitReturn() {
        emit("return");
    }

    public void emitIReturn() {
        emit("ireturn");
        adjustStack(-1);
    }

    public void emitDReturn() {
        emit("dreturn");
        adjustStack(-2);
    }

    public void emitAReturn() {
        emit("areturn");
        adjustStack(-1);
    }

    public void emitPop() {
        emit("pop");
        adjustStack(-1);
    }

    public void emitPop2() {
        emit("pop2");
        adjustStack(-2);
    }

    public void emitDup() {
        emit("dup");
        adjustStack(1);
    }

    public String getCode() {
        return code.toString();
    }

    public void clear() {
        code.setLength(0);
        indentLevel = 0;
        resetStack();
    }

    @Override
    public String toString() {
        return code.toString();
    }
}
