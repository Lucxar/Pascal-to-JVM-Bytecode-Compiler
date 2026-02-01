package com.wiegand.luca.cfg;

import java.util.ArrayList;
import java.util.List;

/** Control flow graph. */
public class ControlFlowGraph {

    public final List<BasicBlock> blocks = new ArrayList<>();

    public void addBlock(BasicBlock block) {
        blocks.add(block);
    }

    public void addEdge(BasicBlock from, BasicBlock to) {
        from.succs.add(to);
        to.preds.add(from);
    }

    @Override
    public String toString() {
        StringBuilder sb = new StringBuilder("CFG {\n");
        for (BasicBlock b : blocks) {
            sb.append("  ").append(b).append(" => ").append(b.succs).append("\n");
            for (Instruction i : b.instructions) {
                sb.append("    ").append(i).append("\n");
            }
        }
        sb.append("}");
        return sb.toString();
    }
}
