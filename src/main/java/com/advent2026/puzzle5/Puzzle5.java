package com.advent2026.puzzle5;

import com.advent2026.base.BaseJ;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

@FunctionalInterface
interface Instruction {
    Long apply(Long value);
}

class Data {
    public List<Instruction> instructions = new ArrayList<>();
    public void add(Instruction value) {
        instructions.add(value);
    }
}

class Puzzle5 extends BaseJ<Data, Long, Long> {
    public static void main(String[] args) {
        try {
            Puzzle5 puz = new Puzzle5();
            Long solution1 = puz.solvePuzzle("inputs.txt", new Data());
            System.out.println("Solution1: " + solution1);

            Long solution2 = puz.solvePuzzle2("inputs.txt", new Data());
            System.out.println("Solution2: " + solution2);
        } catch (Throwable e) {
            //noinspection CallToPrintStackTrace
            e.printStackTrace();
        }
    }

    @Override
    protected void parseLine(String line, Data data) {
        String[] strs = line.split(" ");
        for (var str : strs) {
            str = str.substring(1, str.length() - 1); // strip the brackets
            data.add(parseInstruction(str));
        }
    }

    @Override
    protected Long computeSolution(Data data) {
        Set<Long> allValues = new HashSet<>();
        allValues.add(0L);

        for (var i = 0; i < 3; ++i) {
            Set<Long> working = new HashSet<>(allValues);
            for (var value : working) {
                for (Instruction ins : data.instructions) {
                    allValues.add(ins.apply(value));
                }
            }
        }

        return allValues.stream().reduce(Long::sum).orElse(0L);
    }

    @Override
    protected Long computeSolution2(Data data) {
        Set<Long> allValues = new HashSet<>();
        allValues.add(0L);

        int lastCount = 0;
        while (allValues.size() != lastCount) {
            lastCount = allValues.size();

            Set<Long> working = new HashSet<>(allValues);
            for (var value : working) {
                for (Instruction ins : data.instructions) {
                    Long candidate = ins.apply(value);
                    if (candidate.toString().length() <= 4) {
                        allValues.add(candidate);
                    }
                }
            }
        }

        return allValues.stream().reduce(Long::sum).orElse(0L);
    }

    private Instruction parseInstruction(final String str) {
        Instruction ins;
        if (str.startsWith("*")) {
            final long multiplier = Long.parseLong(str.substring(1));
            ins = (value -> value * multiplier);
        } else if (str.startsWith("/")) {
            final long divisor = Long.parseLong(str.substring(1));
            ins = (value -> value / divisor);
        } else if (str.contains("->")) {
            final String[] parts = str.split("->");
            ins = ( value -> {
                String strValue = value.toString().replace(parts[0], parts[1]);
                return Long.parseLong(strValue);
            });
        } else if (str.equals("oct")) {
            ins = (value -> Long.parseLong(Long.toOctalString(value)));
        } else if (str.equals("bksp")) {
            ins = ( value -> {
                String strValue = value.toString();
                strValue = strValue.substring(0, strValue.length() - 1);
                return (strValue.isEmpty() ? 0L : Long.parseLong(strValue));
            });
        } else {
            ins = (value -> Long.parseLong(value.toString() + str));
        }
        return ins;
    }
}
