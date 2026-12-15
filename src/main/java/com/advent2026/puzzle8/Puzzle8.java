package com.advent2026.puzzle8;

import com.advent2026.base.BaseJ;
import org.jetbrains.annotations.NotNull;

import java.util.function.Consumer;

class Data {
    String seed;
    int start;
    int length;
}

class Puzzle8 extends BaseJ<Data, String, String> {
    public static void main(String[] args) {
        try {
            Puzzle8 puz = new Puzzle8();
            String solution1 = puz.solvePuzzle("inputs.txt", new Data());
            System.out.println("Solution1: " + solution1);

            String solution2 = puz.solvePuzzle2("inputs.txt", new Data());
            System.out.println("Solution2: " + solution2);
        } catch (Throwable e) {
            //noinspection CallToPrintStackTrace
            e.printStackTrace();
        }
    }

    void fieldValueFunc(String line, String prefix, Consumer<String> matchFunc) {
        if (line.startsWith(prefix)) {
            matchFunc.accept(line.substring(prefix.length()));
        }
    }

    @Override
    protected void parseLine(String line, Data data) {
        fieldValueFunc(line,"Seed: ", seed -> data.seed = seed);
        fieldValueFunc(line,"Password start: ", str -> data.start = Integer.parseInt(str));
        fieldValueFunc(line,"Password length: ", str -> data.length = Integer.parseInt(str));
    }

    @Override
    protected String computeSolution(Data data) {
        return compute(data, 0L);
    }

    @Override
    protected String computeSolution2(Data data) {
        return compute(data, 100000000000000L);
    }

    @NotNull
    private String compute(Data data, long offset) {
        StringBuilder builder = new StringBuilder();
        String seed = data.seed;

        long start = data.start - 1 + offset;
        for (long pos = start; pos < start + data.length; ++pos) {
            char charAt = getCharAt(seed, pos); // calculate character at position
            builder.append(charAt);
        }
        return builder.toString();
    }


    private char getCharAt(String seed, long pos) {
        int seedOffset = getSeedOffset(seed, pos);
        return seed.charAt(seedOffset);
    }

    private int getSeedOffset(String seed, long pos) {
        int length = seed.length();
        if (pos < length) {
            return (int) pos;
        }

        long overflow = pos - length;
        long step = (long) ((1.0 + Math.sqrt(1.0 + 8.0 * overflow)) / 2.0);

        long prevAdded = step * (step - 1) / 2;
        long offset = overflow - prevAdded;
        long sourcePos = (2 * step - 2) - offset;

        return getSeedOffset(seed, sourcePos);
    }
}
