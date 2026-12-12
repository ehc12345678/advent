package com.advent2026.puzzle10;

import com.advent2026.base.BaseJ;

import java.io.IOException;
import java.util.*;

record Point(int row, int col) {
    Point add(int dRow, int dCol) { return new Point(dRow + row, dCol + col); }
    Point above() { return add(-1, 0); }
    Point below() { return add(1, 0); }
    Point left() { return add(0, -1); }
    Point right() { return add(0, 1); }
    List<Point> neighbors() { return List.of(above(), below(), left(), right()); }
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

    void add(Point pt) { pts.add(pt); }
    int size() { return pts.size(); }
    Point getEnd() { return pts.get(pts.size() - 1); }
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
        } catch (IOException e) {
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
        return computeSolution(data);
    }

    private Integer solveRegion(Region region) {
        return region.getRobotPositions().stream()
            .map(pt -> solveForRobot(region, pt))
            .reduce(Integer::sum)
            .orElse(0);
    }

    private Integer solveForRobot(Region region, Point robot) {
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
        return solution == null ? 0 : solution.size() - 1;
    }
}
