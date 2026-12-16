package com.advent2026.puzzle11;

import com.advent2026.base.BaseJ;
import org.jetbrains.annotations.NotNull;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Stream;

abstract class Instruction {
    private String comparisonOperator = null;
    private Long compareTo = null;

    public long calculate(long registerValue) {
        if (test(registerValue)) {
            registerValue = calculateImpl(registerValue);
        }
        return registerValue;
    }
    public abstract long executeInverse(long goal);
    public abstract long calculateImpl(long newValue);

    public boolean test(long registerValue) {
        if (comparisonOperator == null) {
            return true;
        }
        return comparisonOperator.equals(">") ? (registerValue > compareTo) : (registerValue < compareTo);
    }

    public void setPredicate(String comparisonOp, long compareTo) {
        this.comparisonOperator = comparisonOp;
        this.compareTo = compareTo;
    }

    public boolean hasPredicate() {
        return comparisonOperator != null;
    }

    public String getComparisonOperator() {
        return comparisonOperator;
    }

    public Long getCompareTo() {
        return compareTo;
    }
}

class AddInstruction extends Instruction {
    private final long delta;

    public AddInstruction(long delta) {
        this.delta = delta;
    }

    @Override
    public long calculateImpl(long registerValue) {
        return registerValue + delta;
    }

    public long executeInverse(long goal) {
        return goal - delta;
    }
}

class SubtractInstruction extends Instruction {
    private final long subtractFrom;

    SubtractInstruction(long subtractFrom) {
        this.subtractFrom = subtractFrom;
    }

    @Override
    public long calculateImpl(long registerValue) {
        return subtractFrom - registerValue;
    }

    public long executeInverse(long goal) {
        return subtractFrom - goal;
    }
}

class Data {
    public List<Instruction> instructions = new ArrayList<>();

    public void add(Instruction instruction) {
        instructions.add(instruction);
    }

    public Stream<Instruction> stream() {
        return instructions.stream();
    }
}

record Range(long low, long high) implements Comparable<Range> {
    public Range applyInverseInstruction(Instruction instruction) {
        long invertedLow = instruction.executeInverse(low);
        long invertedHigh = instruction.executeInverse(high);
        return new Range(Math.min(invertedLow, invertedHigh), Math.max(invertedLow, invertedHigh));
    }

    public boolean canMerge(Range other) {
        return (other.low() >= low && other.low() <= high)
            || (other.high() >= low && other.high() <= high)
            || (high + 1 == other.low())
            || (other.high() + 1 == low);
    }

    // merge the two ranges, which takes the full range
    public Range merge(Range other) {
        if (this == other) { return this; }
        if (!canMerge(other)) { throw new IllegalArgumentException("Ranges should overlap"); }
        return new Range(Math.min(other.low, low), Math.max(other.high, high));
    }

    public Range clampHigh(long maxHigh) {
        return new Range(low, Math.min(high, maxHigh));
    }

    public Range clampLow(long minLow) {
        return new Range(Math.max(low, minLow), high);
    }

    public boolean isValid() { return low <= high; }

    @Override
    public int compareTo(@NotNull Range o) {
        int cmp = Long.compare(low, o.low);
        return cmp == 0 ? Long.compare(high, o.high) : cmp;
    }
}

class Puzzle11 extends BaseJ<Data, Long, Long> {

    public static final long YEAR_2026 = 2026L;

    public static void main(String[] args) {
        try {
            Puzzle11 puz = new Puzzle11();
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
        Matcher addMatcher = Pattern.compile("acc = acc \\+ (-?\\d*)( if acc ([<>]) (-?\\d*))?").matcher(line);
        Matcher minusMatcher = Pattern.compile("acc = (-?\\d*) - acc( if acc ([<>]) (-?\\d*))?").matcher(line);

        Instruction instruction;
        Matcher matcher;
        if (addMatcher.find()) {
            matcher = addMatcher;
            instruction = new AddInstruction(Long.parseLong(matcher.group(1)));
        } else if (minusMatcher.find()) {
            matcher = minusMatcher;
            instruction = new SubtractInstruction(Long.parseLong(matcher.group(1)));
        } else {
            throw new IllegalArgumentException("Not sure what " + line + "is");
        }

        boolean hasPredicate = matcher.group(2) != null;
        if (hasPredicate) {
            String lessThan = matcher.group(3);
            long compareTo = Long.parseLong(matcher.group(4));
            instruction.setPredicate(lessThan, compareTo);
        }
        data.add(instruction);
    }

    @Override
    protected Long computeSolution(Data data) {
        long start = YEAR_2026;
        for (Instruction instruction : data.instructions) {
            start = instruction.calculate(start);
        }
        return start;
    }

    @Override
    protected Long computeSolution2(Data data) {
        List<Range> ranges = new ArrayList<>();
        ranges.add(new Range(YEAR_2026, YEAR_2026));

        // easiest to work in reverse
        List<Instruction> instructions = new ArrayList<>(data.instructions);
        Collections.reverse(instructions);

        for (Instruction instruction : instructions) {
            ranges = applyInverses(instruction, ranges);
            ranges = combineRanges(ranges);    // this is pure optimization, but the real data benefits a lot
        }

        return ranges.stream()
            .mapToLong(r -> r.high() - r.low() + 1)
            .sum();
    }

    private List<Range> applyInverses(Instruction instruction, List<Range> ranges) {
        List<Range> newRanges = ranges.stream()
            .map(range -> range.applyInverseInstruction(instruction))
            .toList();

        if (instruction.hasPredicate()) {
            Long operand = instruction.getCompareTo();
            newRanges = switch (instruction.getComparisonOperator()) {
                // extend the ranges based on whether the low or high do or do NOT pass the test
                case "<" -> Stream.concat(
                    newRanges.stream().map(r -> r.clampHigh(operand - 1)),
                    ranges.stream().map(r -> r.clampLow(operand))
                ).filter(Range::isValid).toList();

                case ">" -> Stream.concat(
                    newRanges.stream().map(r -> r.clampLow(operand + 1)),
                    ranges.stream().map(r -> r.clampHigh(operand))
                ).filter(Range::isValid).toList();

                default -> throw new IllegalArgumentException("Illegal comparison op");
            };
        }
        return newRanges;
    }

    private List<Range> combineRanges(List<Range> ranges) {
        List<Range> sortedRanges = ranges.stream().sorted().toList();

        List<Range> ret = new ArrayList<>();
        Range lastRange = sortedRanges.get(0);
        for (Range thisRange : sortedRanges) {
            // keep on merging into the previous range
            if (lastRange.canMerge(thisRange)) {
                lastRange = lastRange.merge(thisRange);
            } else {
                ret.add(lastRange);
                lastRange = thisRange;
            }
        }
        ret.add(lastRange);
        return ret;
    }
}
