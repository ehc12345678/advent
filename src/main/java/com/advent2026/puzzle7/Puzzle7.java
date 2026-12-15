package com.advent2026.puzzle7;

import com.advent2026.base.BaseJ;
import org.jetbrains.annotations.NotNull;

import java.util.*;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

record Point(int x, int y) {
    public Point plus(int dx, int dy) { return new Point(x + dx, y + dy); }
    public Point subtract(int dx, int dy) { return new Point(x - dx, y - dy); }
    public Point subtract(Point other) { return subtract(other.x(), other.y()); }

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

abstract class Equation implements CalculatePoint {
    String label;
    boolean isSolved = false;

    public Equation(String label) {
        this.label = label;
    }

    public String getExpressionLabel() {
        return label;
    }

    abstract Set<String> allLabels();
    abstract Equation createInverseFor(String from);
}

class Data {
    private final Map<String, List<Equation>> equations = new HashMap<>();
    private final Map<String, Point> solved = new HashMap<>();

    public void add(String name, Equation equation) {
        equations.putIfAbsent(name, new ArrayList<>());
        equations.get(name).add(equation);
    }

    public List<Equation> lookup(String name) {
        return equations.get(name);
    }

    public Point solve(String name) {
        if (isSolved(name)) {
            return getSolution(name);
        }

        List<Equation> eqs = lookup(name);
        if (eqs != null) {
            for (Equation eq : eqs) {
                boolean ready = eq.allLabels().stream()
                    .filter(lbl -> !lbl.equals(name))
                    .allMatch(this::isSolved);

                if (ready) {
                    recordSolution(name, eq.calculate());
                    return getSolution(name);
                }
            }
        }
        return null;
    }
    
    public void recordSolution(String name, Point point) {
        solved.putIfAbsent(name, point);
    }

    public boolean isSolved(String name) {
        return getSolution(name) != null;
    }

    public Point getSolution(String name) {
        return solved.get(name);
    }

    protected Equation locationAt(String label, Point point) {
        return new PointAt(label, point);
    }

    protected Equation delta(String label, Point delta, String reference) {
        return new DeltaCalculation(label, delta, reference);
    }

    protected Equation between(String label, String from, String to) {
        return new BetweenCalculation(label, from, to);
    }

    protected Collection<Equation> getEquations() {
        return equations.values().stream()
            .flatMap(List::stream)
            .toList();
    }

    protected boolean consolidateSameBetweens() {
        boolean changed = false;
        List<BetweenCalculation> betweens = getEquations().stream()
            .filter(BetweenCalculation.class::isInstance)
            .map(BetweenCalculation.class::cast)
            .toList();

        for (BetweenCalculation b1 : betweens) {
            for (BetweenCalculation b2 : betweens) {
                if (b1 == b2) continue;

                // Case 1: Same endpoints -> same midpoint (e.g., X and NBG both between GWSP and NGNWH)
                if (Set.of(b1.from, b1.to).equals(Set.of(b2.from, b2.to))) {
                    if (!isSolved(b1.label) && isSolved(b2.label)) {
                        System.out.println("Transferring solved to other between" + b1.label);
                        recordSolution(b1.label, getSolution(b2.label));
                        changed = true;
                    }
                }

                // Case 2: Same midpoint + 1 shared endpoint -> other endpoints are equal (e.g., PQK between NRCH & PTS/QSH)
                if (b1.label.equals(b2.label)) {
                    String shared = (b1.from.equals(b2.from) || b1.from.equals(b2.to)) ? b1.from
                        : (b1.to.equals(b2.from) || b1.to.equals(b2.to)) ? b1.to : null;
                    if (shared != null) {
                        String other1 = b1.from.equals(shared) ? b1.to : b1.from;
                        String other2 = b2.from.equals(shared) ? b2.to : b2.from;
                        if (!isSolved(other1) && isSolved(other2)) {
                            System.out.println("Transferring solved to other between" + other1);
                            recordSolution(other1, getSolution(other2));
                            changed = true;
                        }
                    }
                }
            }
        }
        return changed;
    }

    protected boolean consolidateSameDeltas() {
        boolean changed = false;
        List<DeltaCalculation> deltas = getEquations().stream()
            .filter(DeltaCalculation.class::isInstance)
            .map(DeltaCalculation.class::cast)
            .toList();

        for (DeltaCalculation d1 : deltas) {
            for (DeltaCalculation d2 : deltas) {
                if (d1 == d2 || !d1.delta.equals(d2.delta)) continue;

                // Case 1: Same delta + same reference -> targets are equal
                if (d1.reference.equals(d2.reference)) {
                    if (!isSolved(d1.label) && isSolved(d2.label)) {
                        System.out.println("Transferring solved to other delta" + d1.label);
                        recordSolution(d1.label, getSolution(d2.label));
                        changed = true;
                    }
                }

                // Case 2: Same delta + same target -> references are equal (e.g., RTDM is -217,-170 from FDSR/NBG)
                if (d1.label.equals(d2.label)) {
                    if (!isSolved(d1.reference) && isSolved(d2.reference)) {
                        System.out.println("Transferring solved to other delta" + d1.reference);
                        recordSolution(d1.reference, getSolution(d2.reference));
                        changed = true;
                    }
                }
            }
        }
        return changed;
    }

    static class PointAt extends Equation {
        private final Point atPoint;

        public PointAt(String label, Point atPoint) {
            super(label);
            this.atPoint = atPoint;
            isSolved = true;
        }

        @Override
        Set<String> allLabels() {
            return Set.of();
        }

        @Override
        Equation createInverseFor(String from) {
            return null;
        }

        @Override
        public Point calculate() {
            return atPoint;
        }

        @Override
        public String toString() {
            return "%s is at %d,%d".formatted(label, atPoint.x(), atPoint.y());
        }
    }

    class DeltaCalculation extends Equation {
        Point delta;
        String reference;

        public DeltaCalculation(String label, Point delta, String reference) {
            super(label);
            this.delta = delta;
            this.reference = reference;
        }

        @Override
        public Point calculate() {
            // answer = reference + delta
            return solve(reference).plus(delta.x(), delta.y());
        }

        @Override
        Set<String> allLabels() {
            return Set.of(reference, label);
        }

        public Equation createInverseFor(String from) {
            // reference = answer - delta
            System.out.printf("%s is delta from %s%n", from, label);
            return new DeltaCalculation(from, new Point(-delta.x(), -delta.y()), label);
        }

        @Override
        public String toString() {
            return "%s is %s,%s from %s%n".formatted(label, delta.x(), delta.y(), reference);
        }
    }

    class BetweenCalculation extends Equation {
        private final String from;
        private final String to;

        public BetweenCalculation(String label, String from, String to) {
            super(label);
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

        @Override
        Set<String> allLabels() {
            return Set.of(label, from, to);
        }

        public Equation createInverseFor(String other) {
            String deltaReference = other.equals(from) ? to : from;
            System.out.printf("%s is invbetween %s and %s%n", other, label, deltaReference);
            Point midPoint = solve(label);
            Point pt2 = solve(deltaReference);
            Point delta = midPoint.subtract(pt2);

            return
                new DeltaCalculation(
                    other,
                    new Point(delta.x() * 2, delta.y() * 2),
                    deltaReference
                );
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
            data.add(label, data.locationAt(label, point));
            data.recordSolution(label, point);
        }
        
        Matcher deltaMatcher = Pattern.compile(deltaRegex).matcher(line);
        if (deltaMatcher.find()) {
            String label = deltaMatcher.group(1);
            int deltaX = Integer.parseInt(deltaMatcher.group(2));
            int deltaY = Integer.parseInt(deltaMatcher.group(3));
            String from = deltaMatcher.group(4);
            data.add(label, data.delta(label, new Point(deltaX, deltaY), from));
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
        fillInUnknowns(data);
        return data.solve("SHOVEL");
    }

    @Override
    protected Point computeSolution2(Data data) {
        fillInUnknowns(data);
        return data.solve("X");
    }

    private void fillInUnknowns(Data data) {
        boolean progress = true;
        while (progress) {
            progress = false;

            // Copy list to avoid ConcurrentModificationException when adding inverses
            for (Equation equation : new ArrayList<>(data.getEquations())) {
                Set<String> all = equation.allLabels();

                // 1. Try forward evaluation if all inputs except the target label are solved
                String target = equation.getExpressionLabel();
                if (!data.isSolved(target) && data.solve(target) != null) {
                    progress = true;
                    continue;
                }

                // 2. If N-1 labels in the equation are solved, invert for the 1 remaining unknown
                List<String> unsolved = all.stream()
                    .filter(lbl -> !data.isSolved(lbl))
                    .toList();

                if (unsolved.size() == 1) {
                    String left = unsolved.get(0);
                    Equation inverseFor = equation.createInverseFor(left);
                    data.add(left, inverseFor);
                    if (data.solve(left) != null) {
                        progress = true;
                    }
                }

                progress = progress || data.consolidateSameBetweens();
                progress = progress || data.consolidateSameDeltas();
            }
        }
    }
}
