package com.advent2026.puzzle10;

import com.advent2026.base.BaseJ;

import java.util.*;
import java.util.function.Function;
import java.util.stream.Stream;

record Point(int row, int col) {
    Point add(int dRow, int dCol) { return new Point(dRow + row, dCol + col); }
    Point above() { return add(-1, 0); }
    Point below() { return add(1, 0); }
    Point left() { return add(0, -1); }
    Point right() { return add(0, 1); }
    List<Point> neighbors() { return List.of(above(), below(), left(), right()); }
}
record MultiPoint(List<Point> points) {
    static MultiPoint fromPoints(List<Point> points) {
        return new MultiPoint(new ArrayList<>(points));
    }
}

enum CellType {
    CRYSTAL('#'), ROBOT('@'), PATH('.'), SHELTER('S');

    final char ch;
    CellType(char ch) {
        this.ch = ch;
    }

    public static CellType fromChar(char input) {
        return Arrays.stream(values()).filter(type -> type.ch == input).findFirst().orElse(null);
    }
}

class Path {
    private final List<Point> pts = new ArrayList<>();

    public Path(Point pt) {
        add(pt);
    }
    public Path(Path other, Point pt) {
        pts.addAll(other.pts);
        add(pt);
    }

    public void add(Point pt) { pts.add(pt); }
    public int size() { return pts.size(); }
    public Point getEnd() { return pts.get(pts.size() - 1); }

    public String toString() {
        StringBuilder buffer = new StringBuilder();
        for (int i = 1; i < pts.size(); ++i) {
            Point thisPt = pts.get(i);
            Point lastPt = pts.get(i - 1);
            if (lastPt.right().equals(thisPt)) {
                buffer.append("R");
            } else if (lastPt.left().equals(thisPt)) {
                buffer.append("L");
            } else if (lastPt.above().equals(thisPt)) {
                buffer.append("U");
            } else if (lastPt.below().equals(thisPt)) {
                buffer.append("D");
            } else {
                buffer.append(".");
            }
        }
        return buffer.toString();
    }
}

record SearchState(MultiPoint positions, int steps) {}

// dist[row][col] is the fewest steps from that tile to the goal shelter in its compartment.
// The shelter itself is 0. Each open step away adds 1. Crystals stay -1.
class GoalDistance {
    private final int[][] dist;

    public GoalDistance(Region region, MultiPoint goal) {
        dist = new int[region.numRows()][region.numCols()];
        for (int[] row : dist) {
            Arrays.fill(row, -1);
        }

        ArrayDeque<Point> queue = new ArrayDeque<>();
        for (Point pt : goal.points()) {
            dist[pt.row()][pt.col()] = 0;
            queue.add(pt);
        }

        while (!queue.isEmpty()) {
            Point pt = queue.remove();
            for (Point neighbor : pt.neighbors()) {
                CellType cell = region.cell(neighbor);
                if (cell != null && cell != CellType.CRYSTAL && at(neighbor) < 0) {
                    dist[neighbor.row()][neighbor.col()] = at(pt) + 1;
                    queue.add(neighbor);
                }
            }
        }
    }

    public int at(Point pt) {
        return dist[pt.row()][pt.col()];
    }

    public int farthest(MultiPoint positions) {
        return positions.points().stream().map(this::at).reduce(Integer::max).orElse(0);
    }

    public int spread(MultiPoint positions) {
        return positions.points().stream().map(this::at).reduce(Integer::sum).orElse(0);
    }
}

class Region {
    public List<String> lines = new ArrayList<>();

    public CellType cell(Point pt) {
        if (pt.row() >= 0 && pt.row() < numRows() && pt.col() >= 0 && pt.col() < numCols()) {
            return CellType.fromChar(lines.get(pt.row()).charAt(pt.col()));
        }
        return null;
    }

    public void addRow(String line) {
        lines.add(line);
    }

    public int numRows() {
        return lines.size();
    }

    public int numCols() {
        return lines.get(0).length();
    }

    public List<Point> getRobotPositions() {
        ArrayList<Point> ret = new ArrayList<>();
        for (int row = 0; row < numRows(); ++row) {
            for (int col = 0; col < numCols(); ++col) {
                Point pt = new Point(row, col);
                if (cell(pt) == CellType.ROBOT) {
                    ret.add(pt);
                }
            }
        }
        return ret;
    }
}

class Data {
    public List<Region> regions = new ArrayList<>();

    public Data() {
        this.createRegion();
    }

    public void createRegion() {
        regions.add(new Region());
    }

    public Region getCurrent() {
        return regions.get(regions.size() - 1);
    }
}

class Puzzle10 extends BaseJ<Data, Long, Long> {
    public static void main(String[] args) {
        try {
            Puzzle10 puz = new Puzzle10();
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
        if (line.isBlank()) {
            data.createRegion();
        } else {
            data.getCurrent().addRow(line);
        }
    }

    @Override
    protected Long computeSolution(Data data) {
        return data.regions.stream()
            .mapToLong(this::solveRegion)
            .reduce((x, total) -> x * total)
            .orElse(0L);
    }

    @Override
    protected Long computeSolution2(Data data) {
        return data.regions.stream()
            .mapToLong(this::solveRegion2)
            .reduce((x, total) -> x * total)
            .orElse(0L);
    }

    private Integer solveRegion(Region region) {
        return region.getRobotPositions().stream()
            .map(pt -> solveForRobot(region, pt))
            .map(path -> path == null ? 0 : path.size() - 1)
            .reduce(Integer::sum)
            .orElse(0);
    }

    private Path solveForRobot(Region region, Point robot) {
        Set<Point> seen = new HashSet<>();

        Stack<Path> paths = new Stack<>();
        paths.add(new Path(robot));

        Path solution = null;
        while (!paths.isEmpty()) {
            Path top = paths.pop();
            Point robotPos = top.getEnd();
            if (region.cell(robotPos) == CellType.SHELTER) {
                solution = top;
                break;
            }

            robotPos.neighbors().stream()
                .filter(pt -> region.cell(pt) != CellType.CRYSTAL && !seen.contains(pt))
                .forEach(pt -> {
                    paths.add(new Path(top, pt));
                    seen.add(pt);
                });
        }
        return solution;
    }

    private Integer solveRegion2(Region region) {
        List<Point> robotPositions = region.getRobotPositions();
        final MultiPoint goal =
            new MultiPoint(robotPositions.stream().map(pt -> solveForRobot(region, pt).getEnd()).toList());
        GoalDistance dist = new GoalDistance(region, goal);
        MultiPoint start = MultiPoint.fromPoints(robotPositions);

        Map<MultiPoint, Integer> best = new HashMap<>();
        best.put(start, 0);

        PriorityQueue<SearchState> paths = new PriorityQueue<>(closestBestState(dist));
        paths.add(new SearchState(start, 0));

        Integer solution = null;
        while (!paths.isEmpty()) {
            SearchState top = paths.remove();
            if (top.steps() > best.getOrDefault(top.positions(), Integer.MAX_VALUE)) {
                continue;
            }
            if (top.positions().equals(goal)) {
                solution = top.steps();
                break;
            }

            int nextSteps = top.steps() + 1;
            Stream.of(
                    getNeighbors(region, top.positions(), Point::left),
                    getNeighbors(region, top.positions(), Point::right),
                    getNeighbors(region, top.positions(), Point::above),
                    getNeighbors(region, top.positions(), Point::below)
                )
                .filter(pt -> nextSteps < best.getOrDefault(pt, Integer.MAX_VALUE))
                .forEach(pt -> {
                    best.put(pt, nextSteps);
                    paths.add(new SearchState(pt, nextSteps));
                });
        }
        int ret = solution == null ? 0 : solution;
        System.out.println("Solution for region: " + ret);
        return ret;
    }

    private Comparator<SearchState> closestBestState(GoalDistance dist) {
        return (state1, state2) -> {
            int farthest1 = dist.farthest(state1.positions());
            int farthest2 = dist.farthest(state2.positions());
            int cmp = Integer.compare(state1.steps() + farthest1, state2.steps() + farthest2);
            if (cmp == 0 && state1.positions().points().size() >= 4) {
                cmp = Integer.compare(
                    dist.spread(state1.positions()),
                    dist.spread(state2.positions())
                );
            }
            if (cmp == 0) {
                cmp = Integer.compare(state1.steps(), state2.steps());
            }
            return cmp;
        };
    }

    private MultiPoint getNeighbors(Region region, MultiPoint triPoint, Function<Point, Point> dirFunc) {
        return new MultiPoint(triPoint.points().stream().map(pt -> tryToGo(region, pt, dirFunc)).toList());
    }

    private Point tryToGo(Region region, Point point, Function<Point, Point> dirFunc) {
        Point neighbor = dirFunc.apply(point);
        CellType cell = region.cell(neighbor);
        return cell != null && cell != CellType.CRYSTAL ? neighbor : point;
    }
}
