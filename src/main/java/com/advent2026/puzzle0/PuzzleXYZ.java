package com.advent2026.puzzle0;

import com.advent2026.base.BaseJ;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Stream;

class Data<T> {
    public List<T> values = new ArrayList<>();

    public void add(T value) {
        values.add(value);
    }

    public Stream<T> stream() {
        return values.stream();
    }
}

class PuzzleXYZ extends BaseJ<Data<Integer>, Integer, Integer> {
    public static void main(String[] args) {
        try {
            PuzzleXYZ puz = new PuzzleXYZ();
            Integer solution1 = puz.solvePuzzle("inputsTest.txt", new Data<>());
            System.out.println("Solution1: " + solution1);

            Integer solution2 = puz.solvePuzzle2("inputsTest.txt", new Data<>());
            System.out.println("Solution2: " + solution2);
        } catch (IOException e) {
            //noinspection CallToPrintStackTrace
            e.printStackTrace();
        }
    }

    @Override
    protected void parseLine(String line, Data<Integer> data) {
        data.add(Integer.parseInt(line));
    }

    @Override
    protected Integer computeSolution(Data<Integer> data) {
        return data.stream().reduce(Integer::sum).orElse(0);
    }

    @Override
    protected Integer computeSolution2(Data<Integer> data) {
        return data.stream().reduce(Integer::sum).orElse(0);
    }
}
