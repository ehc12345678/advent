package com.advent2026.puzzle4;

import com.advent2026.base.BaseJ;

import java.io.IOException;
import java.util.*;
import java.util.stream.Stream;

class Data {
    public List<String> values = new ArrayList<>();

    public void add(String value) {
        values.add(value);
    }
    public Stream<String> stream() { return values.stream(); }
}

class Puzzle4 extends BaseJ<Data, Integer, Integer> {
    public static void main(String[] args) {
        try {
            Puzzle4 puz = new Puzzle4();
            Integer solution1 = puz.solvePuzzle("inputsTest.txt", new Data());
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
        data.add(line);
    }

    @Override
    protected Integer computeSolution(Data data) {
        int total = 0;
        for (String line : data.values) {
            total += findMinimumPatternLength(line);
        }
        return total;
    }

    @Override
    protected Integer computeSolution2(Data data) {
        String oneBigLine = String.join("", data.values);
        Data newData = new Data();
        newData.add(oneBigLine);
        return computeSolution(newData);
    }

    private int findMinimumPatternLength(String fullString) {
        int segmentLength = 0;
        for (int i = 0; i < fullString.length(); ++i) {
            ++segmentLength;
            if (allMatchingSegments(fullString, segmentLength)) {
                break;
            }
        }
        return segmentLength;
    }

    private boolean allMatchingSegments(String fullString, int segmentLength) {
        String pattern = fullString.substring(0, segmentLength);
        for (int i = segmentLength; i < fullString.length() && pattern != null; i += segmentLength) {
            pattern = merge(pattern, fullString.substring(i, Math.min(i + segmentLength, fullString.length())));
        }
        return pattern != null;
    }

    // The pattern is the current running pattern, which could have a "?" in it
    // The segment is the next part of the string we want to match
    // We merge the two, replacing '?' with real-characters, and return null if they cannot agree
    private String merge(String pattern, String segment) {
        StringBuilder buf = new StringBuilder();
        for (int i = 0; i < pattern.length() && i < segment.length(); ++i) {
            char patternCh = pattern.charAt(i);
            char segmentCh = segment.charAt(i);
            if (patternCh == segmentCh) {
                buf.append(patternCh);
            } else if (patternCh == '?') {
                buf.append(segmentCh);
            } else if (segmentCh == '?') {
                buf.append(patternCh);
            } else {
                // this is the short-circuit where we know there is no match
                return null;
            }
        }
        return buf.toString();
    }
}
