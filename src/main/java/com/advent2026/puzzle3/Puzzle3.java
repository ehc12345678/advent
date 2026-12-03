package com.advent2026.puzzle3;

import com.advent2026.base.BaseJ;

import java.io.IOException;
import java.util.*;

record Point(int row, int col) {
    Point add(int r, int c) { return new Point(r + row, c + col); }
}
record Square(Set<Point> pts) { }

class Data {
    public LinkedHashSet<Point> values = new LinkedHashSet<>();
    private int row = 0;

    public void add(Point value) {
        values.add(value);
    }
    public int getRow() { return row; }
    public void nextRow() { ++row; }

    public boolean existsPoint(Point ...pts) {
        return Arrays.stream(pts).allMatch(pt -> values.contains(pt));
    }
}

class Puzzle3 extends BaseJ<Data, Integer, Integer> {
    public static void main(String[] args) {
        try {
            Puzzle3 puz = new Puzzle3();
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
        for (int col = 0; col < line.length(); ++col) {
            if (line.charAt(col) == '#') {
                data.add(new Point(data.getRow(), col));
            }
        }
        data.nextRow();
    }

    @Override
    protected Integer computeSolution(Data data) {
        var count = 0;
        var index = 0;
        var points = new ArrayList<>(data.values);

        for (Point point : points) {
            var candidatesInRow = findCandidatesInRow(points, point, index++);
            for (Point candidate: candidatesInRow) {
                if (findSquare(data, point, candidate)) {
                    ++count;
                }
            }
        }
        return count;
    }

    @Override
    protected Integer computeSolution2(Data data) {
        var squares = new HashSet<Square>();
        var points = new ArrayList<>(data.values);

        // may be a better way to do this, but brute force works
        for (int i = 0; i < points.size(); ++i) {
            Point point = points.get(i);
            for (int j = i + 1; j < points.size(); ++j) {
                Point candidate = points.get(j);
                findRotatedSquares(data, point, candidate, squares);
            }
        }

        return squares.size();
    }

    private List<Point> findCandidatesInRow(ArrayList<Point> points, Point point, int index) {
        List<Point> answer = new ArrayList<>();
        for (int i = index + 1; i < points.size(); ++i) {
            Point other = points.get(i);
            if (other.row() == point.row()) {
                answer.add(other);
            } else {
                break; // we know the points are ordered, so we don't have to look further
            }
        }
        return answer;
    }

    private boolean findSquare(Data data, Point point, Point candidate) {
        var deltaCol = candidate.col() - point.col();
        Point lowerLeft = point.add(deltaCol, 0);
        Point lowerRight = point.add(deltaCol, deltaCol);
        return data.existsPoint(lowerLeft, lowerRight);
    }

    private void findRotatedSquares(Data data, Point point, Point candidate, Set<Square> allSquares) {
        int deltaX = candidate.col() - point.col();
        int deltaY = candidate.row() - point.row();

        Point p1 = point.add(-deltaX, deltaY);
        Point p2 = candidate.add(-deltaX, deltaY);
        if (data.existsPoint(p1, p2)) {
            allSquares.add(new Square(Set.of(point, candidate, p1, p2)));
        }

        Point p3 = point.add(deltaX, -deltaY);
        Point p4 = candidate.add(deltaX, -deltaY);
        if (data.existsPoint(p3, p4)) {
            allSquares.add(new Square(Set.of(point, candidate, p3, p4)));
        }
    }
}
