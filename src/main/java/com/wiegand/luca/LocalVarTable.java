package com.wiegand.luca;

/** Verwaltung lokaler Variablen und deren Slot-Indices für die JVM. */
public class LocalVarTable {

    private int nextSlot = 0;

    private final java.util.Map<String, VarInfo> variables = new java.util.HashMap<>();

    public static class VarInfo {
        public final int slot;
        public final String type;

        public VarInfo(int slot, String type) {
            this.slot = slot;
            this.type = type;
        }
    }

    public LocalVarTable(int startSlot) {
        this.nextSlot = startSlot;
    }

    public LocalVarTable() {
        this(0);
    }

    public int register(String name, String type) {
        if (variables.containsKey(name)) {
            throw new RuntimeException("Variable '" + name + "' already declared in this scope");
        }

        int slot = nextSlot;
        variables.put(name, new VarInfo(slot, type));

        if (type.equals("double")) {
            nextSlot += 2;
        } else {
            nextSlot += 1;
        }

        return slot;
    }

    public int reserveTemp(String type) {
        int slot = nextSlot;
        if (type.equals("double")) {
            nextSlot += 2;
        } else {
            nextSlot += 1;
        }
        return slot;
    }

    public VarInfo lookup(String name) {
        return variables.get(name);
    }

    public boolean contains(String name) {
        return variables.containsKey(name);
    }

    public int getSlot(String name) {
        VarInfo info = variables.get(name);
        if (info == null) {
            throw new RuntimeException("Variable '" + name + "' not found in LocalVarTable");
        }
        return info.slot;
    }

    public String getType(String name) {
        VarInfo info = variables.get(name);
        if (info == null) {
            throw new RuntimeException("Variable '" + name + "' not found in LocalVarTable");
        }
        return info.type;
    }

    public int getLocalCount() {
        return nextSlot;
    }

    public java.util.Map<String, VarInfo> getAllVariables() {
        return java.util.Collections.unmodifiableMap(variables);
    }

    @Override
    public String toString() {
        StringBuilder sb = new StringBuilder("LocalVarTable {\n");
        for (var entry : variables.entrySet()) {
            sb.append("  ").append(entry.getKey())
                    .append(" -> slot=").append(entry.getValue().slot)
                    .append(", type=").append(entry.getValue().type)
                    .append("\n");
        }
        sb.append("}");
        return sb.toString();
    }
}
