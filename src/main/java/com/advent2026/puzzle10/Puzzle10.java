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

record MultiPath(List<Path> paths) {
    public static MultiPath fromPoints(List<Point> points) {
        return new MultiPath(points.stream().map(Path::new).toList());
    }
    public static MultiPath from(MultiPath other, MultiPoint pt) {
        List<Path> paths = new ArrayList<>();
        for (int i = 0; i < other.paths().size(); ++i) {
            Path otherPath = other.paths.get(i);
            Point newPt = pt.points().get(i);
            paths.add(new Path(otherPath, newPt));
        }
        return new MultiPath(paths);
    }

    public MultiPoint getEnds() {
        return MultiPoint.fromPoints(paths.stream().map(Path::getEnd).toList());
    }

    public int size() { return paths.get(0).size(); }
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

            Long solution2 = puz.solvePuzzle2("inputsTest.txt", new Data());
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

        Set<MultiPoint> seen = new HashSet<>();

        PriorityQueue<MultiPath> paths = new PriorityQueue<>(closestBestPath(goal));
        paths.add(MultiPath.fromPoints(robotPositions));

        MultiPath solution = null;

        while (!paths.isEmpty()) {
            MultiPath top = paths.remove();
            MultiPoint robotPos = top.getEnds();
            if (robotPos.equals(goal)) {
                solution = top;
                break;
            }

            final var thePaths = paths;
            Stream.of(
                    getNeighbors(region, robotPos, Point::left),
                    getNeighbors(region, robotPos, Point::right),
                    getNeighbors(region, robotPos, Point::above),
                    getNeighbors(region, robotPos, Point::below)
                )
                .filter(pt -> !seen.contains(pt))
                .forEach(pt -> {
                    thePaths.add(MultiPath.from(top, pt));
                    seen.add(pt);
                });

            paths = prunePossiblePaths(paths, goal);

            //final var thePaths = paths;
//            MultiPoint bestNextPoint = getBestNextPoint(region, robotPos, seen);
//            if (bestNextPoint != null) {
//                paths.add(MultiPath.from(top, bestNextPoint));
//                seen.add(bestNextPoint);
//            }
            //paths = prunePossiblePaths(paths, goal);
        }
        int ret = solution == null ? 0 : solution.size() - 1;
        System.out.println("Solution for region: " + ret);
        return ret;
    }

    private MultiPoint getBestNextPoint(Region region, MultiPoint robotPos, Set<MultiPoint> seen) {
        MultiPoint left = getNeighbors(region, robotPos, Point::left);
        MultiPoint right = getNeighbors(region, robotPos, Point::right);
        MultiPoint above = getNeighbors(region, robotPos, Point::above);
        MultiPoint below = getNeighbors(region, robotPos, Point::below);

        return Stream.of(left, right, above, below)
            .min((pt1, pt2) -> Integer.compare(howManyMoved(pt1, robotPos), howManyMoved(pt2, robotPos)))
            .orElseThrow();
    }

    // How many points actually moved
    private int howManyMoved(MultiPoint other, MultiPoint robotPos) {
        int moved = 0;
        for (int i = 0; i < other.points().size(); ++i) {
            if (!other.points().get(i).equals(robotPos.points().get(i))) {
                moved++;
            }
        }
        return moved;
    }

    private PriorityQueue<MultiPath> prunePossiblePaths(PriorityQueue<MultiPath> paths, MultiPoint goal) {
        // don't hold more than 500,000 paths... unlikely we will find anything there
        final int THRESHOLD = 500000;
        if (paths.size() > THRESHOLD) {
            PriorityQueue<MultiPath> newPaths = new PriorityQueue<>(closestBestPath(goal));
            for (int i = 0; i < THRESHOLD / 2; ++i) {
                newPaths.add(paths.remove());
            }
            System.out.println("Pruned paths");
            return newPaths;
        }
        return paths;
    }

    private Comparator<MultiPath> closestBestPath(MultiPoint solution) {
        return (multiPath1, multiPath2) -> {
            int cmp = Integer.compare(multiPath1.size(), multiPath2.size());
// the computation of distance may not help with the scaling
//            if (cmp == 0) {
//                cmp = Integer.compare(
//                    overallDistance(multiPath1.getEnds(), solution),
//                    overallDistance(multiPath2.getEnds(), solution)
//                );
//            }
            return cmp;
        };
    }

    private int overallDistance(MultiPoint point1, MultiPoint point2) {
        int distance = 0;
        for (int i = 0; i < point1.points().size(); ++i) {
            distance += manhattanDistance(point1.points().get(i), point2.points().get(i));
        }
        return distance;
    }

    private int manhattanDistance(Point pt1, Point pt2) {
        return Math.abs(pt1.col() - pt2.col()) + Math.abs(pt1.row() - pt2.row());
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
