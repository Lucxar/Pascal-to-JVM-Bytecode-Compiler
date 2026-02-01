package com.wiegand.luca.cfg;

import java.util.*;

/** Liveness analysis. */
public class LivenessAnalyzer {

    public ControlFlowGraph buildCFG(List<Instruction> instructions) {
        ControlFlowGraph cfg = new ControlFlowGraph();
        if (instructions.isEmpty())
            return cfg;

        Set<Integer> leaders = new HashSet<>();
        leaders.add(0);

        Map<String, Integer> labelIndices = new HashMap<>();
        for (int i = 0; i < instructions.size(); i++) {
            Instruction inst = instructions.get(i);
            if (inst instanceof Instruction.Label) {
                labelIndices.put(((Instruction.Label) inst).name, i);
                leaders.add(i);
            }
        }

        for (int i = 0; i < instructions.size(); i++) {
            Instruction inst = instructions.get(i);
            if (inst instanceof Instruction.Jump || inst instanceof Instruction.Branch) {
                String target = (inst instanceof Instruction.Jump) ? ((Instruction.Jump) inst).target
                        : ((Instruction.Branch) inst).target;
                if (labelIndices.containsKey(target)) {
                    leaders.add(labelIndices.get(target));
                }
                if (i + 1 < instructions.size()) {
                    leaders.add(i + 1);
                }
            }
        }

        List<Integer> sortedLeaders = new ArrayList<>(leaders);
        Collections.sort(sortedLeaders);

        Map<Integer, BasicBlock> leaderToBlock = new HashMap<>();
        for (int i = 0; i < sortedLeaders.size(); i++) {
            int start = sortedLeaders.get(i);
            int end = (i + 1 < sortedLeaders.size()) ? sortedLeaders.get(i + 1) : instructions.size();

            BasicBlock block = new BasicBlock(i);
            block.instructions.addAll(instructions.subList(start, end));
            block.computeDefUse();

            cfg.addBlock(block);
            leaderToBlock.put(start, block);
        }

        for (int i = 0; i < sortedLeaders.size(); i++) {
            int start = sortedLeaders.get(i);
            BasicBlock block = leaderToBlock.get(start);
            Instruction last = block.instructions.get(block.instructions.size() - 1);

            if (last instanceof Instruction.Branch) {
                String target = ((Instruction.Branch) last).target;
                BasicBlock targetBlock = leaderToBlock.get(labelIndices.get(target));
                cfg.addEdge(block, targetBlock);

                if (i + 1 < sortedLeaders.size()) {
                    BasicBlock nextBlock = leaderToBlock.get(sortedLeaders.get(i + 1));
                    cfg.addEdge(block, nextBlock);
                }
            }
            else if (last instanceof Instruction.Jump) {
                String target = ((Instruction.Jump) last).target;
                BasicBlock targetBlock = leaderToBlock.get(labelIndices.get(target));
                cfg.addEdge(block, targetBlock);
            }
            else {
                if (i + 1 < sortedLeaders.size()) {
                    BasicBlock nextBlock = leaderToBlock.get(sortedLeaders.get(i + 1));
                    cfg.addEdge(block, nextBlock);
                }
            }
        }

        return cfg;
    }

    public void computeLiveness(ControlFlowGraph cfg) {
        boolean changed = true;
        while (changed) {
            changed = false;
            for (int i = cfg.blocks.size() - 1; i >= 0; i--) {
                BasicBlock b = cfg.blocks.get(i);

                Set<String> oldIn = new HashSet<>(b.liveIn);
                Set<String> oldOut = new HashSet<>(b.liveOut);

                b.liveOut.clear();
                for (BasicBlock succ : b.succs) {
                    b.liveOut.addAll(succ.liveIn);
                }

                Set<String> outMinusDef = new HashSet<>(b.liveOut);
                outMinusDef.removeAll(b.def);

                b.liveIn.clear();
                b.liveIn.addAll(b.use);
                b.liveIn.addAll(outMinusDef);

                if (!b.liveIn.equals(oldIn) || !b.liveOut.equals(oldOut)) {
                    changed = true;
                }
            }
        }
    }

    public int countRegisters(ControlFlowGraph cfg) {
        Set<String> allVars = new HashSet<>();
        for (BasicBlock b : cfg.blocks) {
            allVars.addAll(b.def);
            allVars.addAll(b.use);
        }

        Map<String, Set<String>> interference = new HashMap<>();
        for (String v : allVars) {
            interference.put(v, new HashSet<>());
        }

        for (BasicBlock b : cfg.blocks) {
            Set<String> live = new HashSet<>(b.liveOut);

            List<Instruction> instructions = b.instructions;
            for (int i = instructions.size() - 1; i >= 0; i--) {
                Instruction inst = instructions.get(i);

                for (String d : inst.getDef()) {
                    for (String l : live) {
                        if (!d.equals(l)) {
                            interference.get(d).add(l);
                            interference.get(l).add(d);
                        }
                    }
                    live.remove(d);
                }

                for (String u : inst.getUse()) {
                    live.add(u);
                }
            }
        }

        return performGreedyColoring(interference);
    }

    private int performGreedyColoring(Map<String, Set<String>> graph) {
        if (graph.isEmpty())
            return 0;

        Map<String, Integer> colors = new HashMap<>();
        int maxColor = 0;

        List<String> nodes = new ArrayList<>(graph.keySet());
        Collections.sort(nodes);

        for (String node : nodes) {
            Set<Integer> neighborColors = new HashSet<>();
            for (String neighbor : graph.get(node)) {
                if (colors.containsKey(neighbor)) {
                    neighborColors.add(colors.get(neighbor));
                }
            }

            int color = 1;
            while (neighborColors.contains(color)) {
                color++;
            }
            colors.put(node, color);
            maxColor = Math.max(maxColor, color);
        }

        return maxColor;
    }
}
