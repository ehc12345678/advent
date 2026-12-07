package com.advent2026.puzzle7;

import com.advent2026.base.BaseJ;
import org.jetbrains.annotations.NotNull;

import java.util.HashMap;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

record Point(int x, int y) {
    public Point plus(int dx, int dy) { return new Point(x + dx, y + dy); }

    @NotNull
    @Override
    public String toString() {
        return "%d,%d".formatted(x, y);
    }
}

@FunctionalInterface
interface CalculatePoint {
    Point calculate();
}

class Data {
    private final Map<String, CalculatePoint> labeledPoints = new HashMap<>();
    private final Map<String, Point> solved = new HashMap<>();

    public void add(String name, CalculatePoint value) {
        labeledPoints.put(name, value);
    }
    public CalculatePoint lookup(String name) {
        CalculatePoint calculatePoint = labeledPoints.get(name);
        if (calculatePoint == null) {
            calculatePoint = createFromKnownLabels(name);
        }
        return calculatePoint;
    }

    public Point solve(String name) {
        solved.putIfAbsent(name, lookup(name).calculate());
        return solved.get(name);
    }

    protected CalculatePoint locationAt(String label, Point point) {
        return () -> point;
    }

    protected CalculatePoint delta(String label, Point delta, String reference) {
        return new DeltaCalculation(label, delta, reference);
    }

    protected CalculatePoint between(String label, String from, String to) {
        return new BetweenCalculation(label, from, to);
    }

    protected CalculatePoint createFromKnownLabels(String label) {
        return null;
    }

    public Map<String, CalculatePoint> getLabeledPoints() {
        return labeledPoints;
    }

    class DeltaCalculation implements CalculatePoint {
        String label;
        Point delta;
        String reference;

        public DeltaCalculation(String label, Point delta, String reference) {
            this.delta = delta;
            this.reference = reference;
        }

        @Override
        public Point calculate() {
            // answer = reference + delta
            return solve(reference).plus(delta.x(), delta.y());
        }

        public CalculatePoint createInverseAndRegisterFor(String from) {
            // reference = answer - delta
            if (from.equals(reference)) {
                CalculatePoint flip = () -> solve(label).plus(-delta.x(), -delta.y());
                add(from, flip);
            }
            return null;
        }
    }

    class BetweenCalculation implements CalculatePoint {
        private final String label;
        private final String from;
        private final String to;

        public BetweenCalculation(String label, String from, String to) {
            this.label = label;
            this.from = from;
            this.to = to;
        }

        @Override
        public Point calculate() {
            Point pos1 = solve(from);
            Point pos2 = solve(to);
            int deltaX = (pos2.x() - pos1.x()) / 2;
            int deltaY = (pos2.y() - pos1.y()) / 2;

            // answer = pos1 + (pos2 - pos1) / 2
            return pos1.plus(deltaX, deltaY);
        }

        public CalculatePoint createInverseAndRegisterFor(String other) {
            final Point reference;
            if (from.equals(other)) {
                reference = solve(to);
            } else if (to.equals(other)) {
                reference = solve(from);
            } else {
                return null;
            }

            CalculatePoint flip = () -> {
                final Point labelPos = solve(label);

                // label = fromPos + (toPos - fromPos) / 2
                // label = 1/2 fromPos + 1/2 toPos
                // 2*label = fromPos + toPos
                // fromPos = toPos - 2*label
                return reference.plus(-2 * labelPos.x(), -2 * labelPos.y());
            };
            add(from, flip);
            return flip;
        }
    }
}

class Puzzle7 extends BaseJ<Data, Point, Point> {
    public static void main(String[] args) {
        try {
            Puzzle7 puz = new Puzzle7();
            Point solution1 = puz.solvePuzzle("inputsTest.txt", new Data());
            System.out.println("Solution1: " + solution1);

            Point solution2 = puz.solvePuzzle2("inputs.txt", new Data());
            System.out.println("Solution2: " + solution2);
        } catch (Throwable e) {
            //noinspection CallToPrintStackTrace
            e.printStackTrace();
        }
    }

    @Override
    protected void parseLine(String line, Data data) {
        String isAtRegex = "(\\w*) is at (\\d*),(\\d*)";
        String deltaRegex = "(\\w*) is ([-,+]\\d+),([-,+]\\d+) from (\\w*)";
        String betweenRegex = "(\\w*) is between (\\w*) and (\\w*)";

        Matcher isAtMatcher = Pattern.compile(isAtRegex).matcher(line);
        if (isAtMatcher.find()) {
            String label = isAtMatcher.group(1);
            int x = Integer.parseInt(isAtMatcher.group(2));
            int y = Integer.parseInt(isAtMatcher.group(3));
            Point point = new Point(x, y);
            data.add(label, data.locationAt(label, point));
        }
        
        Matcher deltaMatcher = Pattern.compile(deltaRegex).matcher(line);
        if (deltaMatcher.find()) {
            String label = deltaMatcher.group(1);
            int deltaX = Integer.parseInt(deltaMatcher.group(2));
            int deltaY = Integer.parseInt(deltaMatcher.group(3));
            String from = deltaMatcher.group(4);
            Point delta = new Point(deltaX, deltaY);
            data.add(label, data.delta(label, delta, from));
        }

        Matcher betweenMatcher = Pattern.compile(betweenRegex).matcher(line);
        if (betweenMatcher.find()) {
            String label = betweenMatcher.group(1);
            String refA = betweenMatcher.group(2);
            String refB= betweenMatcher.group(3);
            data.add(label, data.between(label, refA, refB));
        }
    }

    @Override
    protected Point computeSolution(Data data) {
        return data.solve("SHOVEL");
    }

    @Override
    protected Point computeSolution2(Data data) {
        //return data.solve("X");
        return new Point(0, 0);
    }
}
