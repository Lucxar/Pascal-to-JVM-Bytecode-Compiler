package com.wiegand.luca.cfg;

import java.util.HashSet;
import java.util.Set;

/** IR instruction base. */
public abstract class Instruction {

    public Set<String> getDef() {
        return new HashSet<>();
    }

    public Set<String> getUse() {
        return new HashSet<>();
    }

    @Override
    public abstract String toString();

    public static class Def extends Instruction {
        public final String variable;

        public Def(String variable) {
            this.variable = variable;
        }

        @Override
        public Set<String> getDef() {
            return Set.of(variable);
        }

        @Override
        public String toString() {
            return "DEF " + variable;
        }
    }

    public static class Use extends Instruction {
        public final String variable;

        public Use(String variable) {
            this.variable = variable;
        }

        @Override
        public Set<String> getUse() {
            return Set.of(variable);
        }

        @Override
        public String toString() {
            return "USE " + variable;
        }
    }

    public static class Move extends Instruction {
        public final String target;
        public final String source;

        public Move(String target, String source) {
            this.target = target;
            this.source = source;
        }

        @Override
        public Set<String> getDef() {
            return Set.of(target);
        }

        @Override
        public Set<String> getUse() {
            return Set.of(source);
        }

        @Override
        public String toString() {
            return target + " := " + source;
        }
    }

    public static class Label extends Instruction {
        public final String name;

        public Label(String name) {
            this.name = name;
        }

        @Override
        public String toString() {
            return name + ":";
        }
    }

    public static class Jump extends Instruction {
        public final String target;

        public Jump(String target) {
            this.target = target;
        }

        @Override
        public String toString() {
            return "GOTO " + target;
        }
    }

    public static class Branch extends Instruction {
        public final String target;

        public Branch(String target) {
            this.target = target;
        }

        @Override
        public String toString() {
            return "IF_GOTO " + target;
        }
    }

    public static class Op extends Instruction {
        public final Set<String> uses;
        public final String description;

        public Op(String description, String... uses) {
            this.description = description;
            this.uses = Set.of(uses);
        }

        @Override
        public Set<String> getUse() {
            return uses;
        }

        @Override
        public String toString() {
            return description + " " + uses;
        }
    }
}
