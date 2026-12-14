package com.advent2026.puzzle11;

import com.advent2026.base.BaseJ;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.function.Predicate;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Stream;

abstract class Instruction {
    private Predicate<Long> shouldExecute = (a) -> true;
    public Long calculate(Long registerValue) {
        if (shouldExecute.test(registerValue)) {
            registerValue = calculateImpl(registerValue);
        }
        return registerValue;
    }
    public abstract Long calculateImpl(Long newValue);

    public void setShouldExecute(Predicate<Long> shouldExecute) {
        this.shouldExecute = shouldExecute;
    }
}

class AddInstruction extends Instruction {
    private final Long delta;

    public AddInstruction(Long delta) {
        this.delta = delta;
    }

    @Override
    public Long calculateImpl(Long registerValue) {
        return registerValue + delta;
    }
}
class SubtractInstruction extends Instruction {
    private final Long substractFrom;

    SubtractInstruction(Long substractFrom) {
        this.substractFrom = substractFrom;
    }

    @Override
    public Long calculateImpl(Long registerValue) {
        return substractFrom - registerValue;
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

class Puzzle11 extends BaseJ<Data, Long, Long> {
    public static void main(String[] args) {
        try {
            Puzzle11 puz = new Puzzle11();
            Long solution1 = puz.solvePuzzle("inputs.txt", new Data());
            System.out.println("Solution1: " + solution1);

            Long solution2 = puz.solvePuzzle2("inputsTest.txt", new Data());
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
            boolean lessThan = Objects.equals(matcher.group(3), "<");
            long compareTo = Long.parseLong(matcher.group(4));
            if (lessThan) {
                instruction.setShouldExecute((registerValue) -> registerValue < compareTo);
            } else {
                instruction.setShouldExecute((registerValue) -> registerValue > compareTo);
            }
        }
        data.add(instruction);
    }

    @Override
    protected Long computeSolution(Data data) {
        long acc = 2026L;
        for (Instruction instruction : data.instructions) {
            acc = instruction.calculate(acc);
        }
        return acc;
    }

    @Override
    protected Long computeSolution2(Data data) {
        return computeSolution(data);
    }
}
