package com.advent2026.puzzle7;

import com.advent2026.base.BaseJ;
import org.jetbrains.annotations.NotNull;

import java.util.*;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

record Point(int x, int y) {
    public Point plus(int dx, int dy) { return new Point(x + dx, y + dy); }
    public Point substract(int dx, int dy) { return new Point(x - dx, y - dy); }
    public Point substract(Point other) { return substract(other.x(), other.y()); }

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

interface Flippable {
    CalculatePoint createInverseFor(String from);
    Set<String> getLabels();
    String getExpressionLabel();
}

class Data {
    private final Map<String, CalculatePoint> labeledPoints = new HashMap<>();
    private final Map<String, Point> solved = new HashMap<>();

    public void add(String name, CalculatePoint value) {
        labeledPoints.put(name, value);
    }

    public CalculatePoint lookup(String name) {
        return labeledPoints.get(name);
    }

    public Flippable lookupFlippable(String name) {
        CalculatePoint calc = lookup(name);
        if (calc instanceof Flippable f) {
            return f;
        }
        return null;
    }

    public Point solve(String name) {
        solved.putIfAbsent(name, lookup(name).calculate());
        return getSolution(name);
    }

    public Point getSolution(String name) {
        return solved.get(name);
    }

    protected CalculatePoint locationAt(Point point) {
        return () -> point;
    }

    protected CalculatePoint delta(String label, CalculatePoint deltaCalc, String reference) {
        return new DeltaCalculation(label, deltaCalc, reference);
    }

    protected CalculatePoint between(String label, String from, String to) {
        return new BetweenCalculation(label, from, to);
    }

    protected Collection<CalculatePoint> getCalcs() { return labeledPoints.values(); }

    class DeltaCalculation implements CalculatePoint, Flippable {
        String label;
        CalculatePoint deltaCalc;
        String reference;

        public DeltaCalculation(String label, CalculatePoint delta, String reference) {
            this.label = label;
            this.deltaCalc = delta;
            this.reference = reference;
        }

        @Override
        public Point calculate() {
            // answer = reference + delta
            Point delta = deltaCalc.calculate();
            return solve(reference).plus(delta.x(), delta.y());
        }

        public CalculatePoint createInverseFor(String from) {
            // reference = answer - delta
            System.out.printf("%s is delta from %s%n", from, label);
            return new DeltaCalculation(from, () -> {
                Point delta = deltaCalc.calculate();
                return new Point(-delta.x(), -delta.y());
            }, label);
        }

        @Override
        public Set<String> getLabels() {
            return Set.of(reference);
        }

        @Override
        public String getExpressionLabel() {
            return label;
        }

        @Override
        public String toString() {
            return "%s is %s,%s from %s%n".formatted(label, "x", "y", reference);
        }
    }

    class BetweenCalculation implements CalculatePoint, Flippable {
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

        public CalculatePoint createInverseFor(String other) {
            String deltaReference = other.equals(from) ? to : from;
            return
                new DeltaCalculation(
                    other,
                    () -> {
                        System.out.printf("%s is invbetween %s and %s%n", other, label, deltaReference);
                        Point midPoint = solve(label);
                        Point pt2 = solve(deltaReference);
                        Point delta = midPoint.substract(pt2);
                        return new Point(delta.x() * 2, delta.y() * 2);
                    },
                    deltaReference
                );
        }

        @Override
        public Set<String> getLabels() {
            return Set.of(from, to);
        }

        @Override
        public String getExpressionLabel() {
            return label;
        }

        @Override
        public String toString() {
            return "%s is between %s and %s".formatted(label, from, to);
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
            data.add(label, data.locationAt(point));
        }
        
        Matcher deltaMatcher = Pattern.compile(deltaRegex).matcher(line);
        if (deltaMatcher.find()) {
            String label = deltaMatcher.group(1);
            int deltaX = Integer.parseInt(deltaMatcher.group(2));
            int deltaY = Integer.parseInt(deltaMatcher.group(3));
            String from = deltaMatcher.group(4);
            data.add(label, data.delta(label, () -> new Point(deltaX, deltaY), from));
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
        fillInUnknowns(data);
        return data.solve("X");
    }

    private void fillInUnknowns(Data data) {
        Set<String> seen = new HashSet<>();

        Set<String> unknowns = new HashSet<>();
        data.getCalcs().forEach(calc -> {
            if (calc instanceof Flippable f) {
                unknowns.addAll(
                    f.getLabels().stream()
                        .filter(sublabel -> data.lookup(sublabel) == null)
                        .map(subLabel -> f.getExpressionLabel() + "." + subLabel)
                        .toList());
            }
        });

        int lastCount = 0;
        while (!unknowns.isEmpty() && lastCount != unknowns.size()) {
            Set<String> working = new HashSet<>(unknowns);
            working.forEach(compoundLabel -> {
                String fromLabel = compoundLabel.substring(0, compoundLabel.indexOf("."));
                String subLabel = compoundLabel.substring(fromLabel.length() + 1);

                List<CalculatePoint> containsLabel = data.getCalcs().stream().filter(calc -> {
                    if (calc instanceof Flippable f1) {
                        return f1.getLabels().contains(subLabel);
                    }
                    return false;
                }).toList();

                if (containsLabel.isEmpty()) {
                    System.out.println("No more information for " + subLabel);
                } else {
                    containsLabel.forEach(calc -> {
                        if (calc instanceof Flippable f1) {
                            if (f1.getLabels().contains(subLabel) && !f1.getExpressionLabel().equals(fromLabel)) {
                                CalculatePoint flip = f1.createInverseFor(subLabel);
                                data.add(subLabel, flip);
                                unknowns.remove(compoundLabel);
                            }
                        }
                    });
                }
            });
            lastCount = unknowns.size();
        }
    }
}
