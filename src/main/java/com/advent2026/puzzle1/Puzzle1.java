package com.advent2026.puzzle1;

import com.advent2026.base.BaseJ;
import org.jetbrains.annotations.NotNull;

import java.io.IOException;
import java.util.*;
import java.util.function.Function;
import java.util.stream.Collectors;

public class Puzzle1 extends BaseJ<ArrayList<Integer>, Integer, Integer> {
    public static void main(String[] args) {
        try {
            Puzzle1 puz = new Puzzle1();
            Integer solution1 = puz.solvePuzzle("inputs.txt", new ArrayList<>());
            System.out.println("Solution1: " + solution1);

            Integer solution2 = puz.solvePuzzle2("inputs.txt", new ArrayList<>());
            System.out.println("Solution2: " + solution2);
        } catch (IOException e) {
            e.printStackTrace();
        }
    }

    @Override
    protected void parseLine(String line, ArrayList<Integer> data) {
        data.add(Integer.parseInt(line));
    }

    @Override
    protected Integer computeSolution(ArrayList<Integer> data) {
        return multiplyTopNEntries(
            3,
            data,
            Comparator.comparingInt(Map.Entry<Integer, Integer>::getValue).reversed()
        );
    }

    @Override
    protected Integer computeSolution2(ArrayList<Integer> data) {
        return multiplyTopNEntries(
            3,
            data,
            Comparator.comparingInt(Map.Entry::getValue)
        );
    }

    @NotNull
    private static Integer multiplyTopNEntries(
        int n,
        List<Integer> data,
        Comparator<Map.Entry<Integer, Integer>> comparator
    ) {
        // This was an AI suggestion, I like it, but I wouldn't have thought to use it, so commenting out
//        Map<Integer, Integer> valueMap = data.stream()
//            .collect(Collectors.groupingBy(Function.identity(), Collectors.summingInt(e -> 1)));
        HashMap<Integer, Integer> valueMap = new HashMap<>();
        data.forEach(value -> valueMap.put(value, valueMap.getOrDefault(value, 0) + 1));

        List<Map.Entry<Integer, Integer>> sortedEntries = new ArrayList<>(valueMap.entrySet());
        sortedEntries.sort(comparator);
        return sortedEntries.subList(0, n)
            .stream()
            .mapToInt(Map.Entry::getKey)
            .reduce(1, (total, value) -> total * value);
    }
}
