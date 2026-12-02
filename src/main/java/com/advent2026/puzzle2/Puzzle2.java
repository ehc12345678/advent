package com.advent2026.puzzle2;

import com.advent2026.base.BaseJ;
import org.jetbrains.annotations.NotNull;

import java.io.IOException;
import java.util.*;

class Data {
    public String program;
}

class Puzzle2 extends BaseJ<Data, Integer, Integer> {
    private static final String ROYGBV = "roygbv";
    public static void main(String[] args) {
        try {
            Puzzle2 puz = new Puzzle2();

            Integer solution1 = puz.solvePuzzle("inputs.txt", new Data());
            System.out.println("Solution1: " + solution1);

            Integer solution2 = puz.solvePuzzle2("inputs.txt", new Data());
            System.out.println("Solution2: " + solution2);
        } catch (IOException e) {
            //noinspection CallToPrintStackTrace
            e.printStackTrace();
        }
    }

    @Override
    protected void parseLine(String line, Data data) {
        data.program = line;
    }

    @Override
    protected Integer computeSolution(Data data) {
        int pos = 0;
        int distance = 0;
        for (int i = 0; i < data.program.length(); ++i) {
            char ch = data.program.charAt(i);
            int nextPos = charToPosition(ch);
            int delta = getCharDelta(ch, pos);
            distance += delta;

            pos = nextPos;
        }
        return distance;
    }

    @Override
    protected Integer computeSolution2(Data data) {
        // ok, I fully confess to cheating on this one... I know that the best strategy is to group letters, so start
        // with a counting
        HashMap<Character, Integer> valueMap = new HashMap<>();
        data.program.chars().forEach(value -> valueMap.put((char) value, valueMap.getOrDefault((char) value, 0) + 1));

        // we can arrange the letters by distance to the last
        int firstPos = 0;
        Set<Character> keys = new HashSet<>(valueMap.keySet());
        List<Character> sorted = new ArrayList<>();
        while (!keys.isEmpty()) {
            Character biggestDelta = keys.stream().min(deltaComparator(firstPos)).orElseThrow();
            sorted.add(biggestDelta);
            keys.remove(biggestDelta);
            firstPos = charToPosition(biggestDelta);
        }

        // if we see b three times, we know that b wrapped twice, so add that to the delta
        int pos = 0;
        int distance = 0;
        for (var key : sorted) {
            int nextPos = charToPosition(key);
            int delta = getCharDelta(key, pos);
            distance += delta;

            int numTimes = valueMap.getOrDefault(key, 0) - 1;
            distance += (ROYGBV.length() * numTimes);
            pos = nextPos;
        }
        return distance;
    }

    private static int getDelta(int nextPos, int pos) {
        return nextPos > pos ? nextPos - pos : ROYGBV.length() - pos + nextPos;
    }

    private int getCharDelta(char ch, int pos) {
        int nextPos = charToPosition(ch);
        return nextPos > pos ? nextPos - pos : ROYGBV.length() - pos + nextPos;
    }

    private int charToPosition(char ch) {
        return ROYGBV.indexOf(ch);
    }

    @NotNull
    private Comparator<Character> deltaComparator(int firstPos) {
        return (a, b) -> -Integer.compare(getCharDelta(a, firstPos), getCharDelta(b, firstPos));
    }
}
