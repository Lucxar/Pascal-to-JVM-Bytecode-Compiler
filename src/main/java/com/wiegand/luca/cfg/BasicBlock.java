package com.wiegand.luca.cfg;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/** Basic block in the CFG. */
public class BasicBlock {

    public final int id;

    public final List<Instruction> instructions = new ArrayList<>();

    public final Set<BasicBlock> preds = new HashSet<>();

    public final Set<BasicBlock> succs = new HashSet<>();

    public final Set<String> liveIn = new HashSet<>();

    public final Set<String> liveOut = new HashSet<>();

    public final Set<String> def = new HashSet<>();

    public final Set<String> use = new HashSet<>();

    public BasicBlock(int id) {
        this.id = id;
    }

    public void computeDefUse() {
        def.clear();
        use.clear();

        for (Instruction inst : instructions) {
            for (String u : inst.getUse()) {
                if (!def.contains(u)) {
                    use.add(u);
                }
            }
            for (String d : inst.getDef()) {
                def.add(d);
            }
        }
    }

    @Override
    public String toString() {
        return "Block " + id;
    }
}
