package com.wiegand.luca;

import java.util.*;

final class Symbol {
    enum Kind { VAR, FUNC, PROC }

    final Kind kind;
    final String type;
    final List<String> paramTypes;

    private Symbol(Kind kind, String type, List<String> paramTypes) {
        this.kind = kind;
        this.type = type;
        this.paramTypes = List.copyOf(paramTypes);
    }

    static Symbol var(String type) {
        return new Symbol(Kind.VAR, type, List.of());
    }

    static Symbol func(String returnType, List<String> paramTypes) {
        return new Symbol(Kind.FUNC, returnType, paramTypes);
    }

    static Symbol proc(List<String> paramTypes) {
        return new Symbol(Kind.PROC, "void", paramTypes);
    }
}

public class SymbolTable {
    private final Deque<Map<String, Symbol>> scopes = new ArrayDeque<>();

    public SymbolTable() {
        enterScope();
    }

    public void enterScope() {
        scopes.push(new HashMap<>());
    }

    public void exitScope() {
        if (!scopes.isEmpty()) scopes.pop();
    }

    public void put(String name, Symbol sym) {
        Map<String, Symbol> cur = scopes.peek();
        if (cur == null) return;
        if (cur.containsKey(name)) {
            throw new RuntimeException("Type Error: conflicts - '" + name + "' already declared in this scope.");
        }
        cur.put(name, sym);
    }

    public Symbol lookupAny(String name) {
        for (Map<String, Symbol> scope : scopes) {
            Symbol s = scope.get(name);
            if (s != null) return s;
        }
        return null;
    }

    public Symbol lookupVar(String name) {
        for (Map<String, Symbol> scope : scopes) {
            Symbol s = scope.get(name);
            if (s != null && s.kind == Symbol.Kind.VAR) return s;
        }
        return null;
    }

    public Symbol lookupRoutine(String name) {
        for (Map<String, Symbol> scope : scopes) {
            Symbol s = scope.get(name);
            if (s != null && (s.kind == Symbol.Kind.FUNC || s.kind == Symbol.Kind.PROC)) return s;
        }
        return null;
    }
}