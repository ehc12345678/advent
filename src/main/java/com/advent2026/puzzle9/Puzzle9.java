package com.advent2026.puzzle9;

import com.advent2026.base.BaseJ;

import java.util.Arrays;
import java.util.HashMap;
import java.util.Map;
import java.util.Set;
import java.util.function.Consumer;
import java.util.function.Predicate;
import java.util.stream.Stream;

record Point(int row, int col) {
    long cost() {
        return 1 + row + col * 1000L;
    }
    Point add(Point pt) { return add(pt.row(), pt.col()); }
    Point add(int dRow, int dCol) { return new Point(dRow + row, dCol + col); }
    Point above() { return add(-1, 0); }
    Point below() { return add(1, 0); }
    Point left() { return add(0, -1); }
    Point right() { return add(0, 1); }
}
enum TileType {
    OBSTRUCTION('#', 0), VERT_TRACE('|', 2), HRZ_TRACE('-', 3),
    SQUARE_UPPER_LEFT('F', 5), SQUARE_UPPER_RIGHT('7', 7),
    SQUARE_LOWER_LEFT('L', 11), SQUARE_LOWER_RIGHT('J', 13),
    ;

    public final char ch;
    public final int printCost;

    TileType(char ch, int printCost) {
        this.ch = ch;
        this.printCost = printCost;
    }
    public static TileType fromCh(char otherCh) {
        return Arrays.stream(TileType.values()).filter(t -> t.ch == otherCh).findFirst().orElse(null);
    }
}

record Tile(Point pos, TileType tileType) { }

class Data {
    public Map<Point, Tile> tiles = new HashMap<>();
    public int numRows = 0;
    public int numCols = 0;

    public void add(Tile tile) {
        tiles.put(tile.pos(), tile);
    }

    public Long computeCost() {
        return tiles.entrySet().stream()
            .map(entry -> entry.getKey().cost() * entry.getValue().tileType().printCost)
            .reduce(Long::sum)
            .orElse(0L);
    }

    public Data copy() {
        Data d = new Data();
        d.tiles = new HashMap<>(tiles);
        d.numRows = numRows;
        d.numCols = numCols;
        return d;
    }

    public int getNumTiles() {
        return tiles.size();
    }

    public Stream<Tile> getTiles() {
        return tiles.values().stream();
    }

    public Tile getTile(Point point) {
        return tiles.get(point);
    }

    public boolean tileExists(Point point) {
        return tiles.containsKey(point);
    }

    public boolean isFree(Point point) {
        return !tileExists(point);
    }

    public boolean inBounds(Point point) {
        return point.row() >= 0 && point.row() < numRows 
            && point.col() >= 0 && point.col() < numCols;
    }

    public Point upperLeft() { return new Point(0, 0) ; }
    public Point upperRight() { return new Point(0, numCols - 1); }
    public Point lowerLeft() { return new Point(numRows - 1, 0); }
    public Point lowerRight() { return new Point(numRows - 1, numCols - 1); }

    @Override
    public String toString() {
        StringBuilder builder = new StringBuilder();
        for (int r = 0; r < numRows; ++r) {
            for (int c = 0; c < numCols; ++c) {
                Tile tile = getTile(new Point(r, c));
                builder.append(tile != null ? tile.tileType().ch : '.');
            }
            builder.append("\n");
        }
        return builder.toString();
    }
}

class Puzzle9 extends BaseJ<Data, Long, Long> {
    public static void main(String[] args) {
        try {
            Puzzle9 puz = new Puzzle9();
            Long solution1 = puz.solvePuzzle("inputsTest.txt", new Data());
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
        for (int col = 0; col < line.length(); ++col) {
            TileType type = TileType.fromCh(line.charAt(col));
            if (type != null) {
                data.add(new Tile(new Point(data.numRows, col), type));
            }
            if (data.numRows == 0) { data.numCols++; }
        }
        data.numRows++;
    }

    @Override
    protected Long computeSolution(Data data) {
        Data filled = fillInGaps(data);
        return filled.computeCost();
    }

    @Override
    protected Long computeSolution2(Data data) {
        return computeSolution(data);
    }

    private Data fillInGaps(Data data) {
        int lastCount = 0;
        
        // add in the corners if necessary
        isFree(data, data.upperLeft(), pt -> data.add(new Tile(pt, TileType.SQUARE_UPPER_LEFT)));
        isFree(data, data.upperRight(), pt -> data.add(new Tile(pt, TileType.SQUARE_UPPER_RIGHT)));
        isFree(data, data.lowerLeft(), pt -> data.add(new Tile(pt, TileType.SQUARE_LOWER_LEFT)));
        isFree(data, data.lowerRight(), pt -> data.add(new Tile(pt, TileType.SQUARE_LOWER_RIGHT)));

        Data copy = data.copy();
        while (lastCount != copy.getNumTiles()) {
            lastCount = copy.getNumTiles();

            Data working = copy.copy();
            copy.getTiles().forEach(tile -> {
                switch(tile.tileType()) {
                    case OBSTRUCTION -> fillNearObstruction(working, tile);
                    case VERT_TRACE -> fillNearVertTrace(working, tile);
                    case HRZ_TRACE -> fillNearHorizTrace(working, tile);
                    case SQUARE_UPPER_LEFT -> fillNearUpperLeft(working, tile);
                    case SQUARE_UPPER_RIGHT -> fillNearUpperRight(working, tile);
                    case SQUARE_LOWER_LEFT -> fillNearLowerLeft(working, tile);
                    case SQUARE_LOWER_RIGHT -> fillNearLowerRight(working, tile);
                }
            });

            copy = working;
        }
        return copy;
    }

    private void letWithPoint(Point pt, Predicate<Point> test, Consumer<Point> consumer) {
        if (test.test(pt)) {
            consumer.accept(pt);
        }
    }

    private void isFree(Data data, Point pt, Consumer<Point> consumer) {
        letWithPoint(pt, data::isFree, consumer);
    }

    final Set<TileType> CAN_CONNECT_FROM_BELOW =
        Set.of(TileType.VERT_TRACE, TileType.SQUARE_UPPER_LEFT, TileType.SQUARE_UPPER_RIGHT);
    final Set<TileType> CAN_CONNECT_FROM_ABOVE =
        Set.of(TileType.VERT_TRACE, TileType.SQUARE_LOWER_LEFT, TileType.SQUARE_LOWER_RIGHT);
    final Set<TileType> CAN_CONNECT_FROM_RIGHT =
        Set.of(TileType.HRZ_TRACE, TileType.SQUARE_UPPER_LEFT, TileType.SQUARE_LOWER_LEFT);
    final Set<TileType> CAN_CONNECT_FROM_LEFT =
        Set.of(TileType.HRZ_TRACE, TileType.SQUARE_UPPER_RIGHT, TileType.SQUARE_LOWER_RIGHT);

    private void fillNearObstruction(Data data, Tile tile) {
        isFree(data, tile.pos().left(), left -> {
            if (blockedOn(data, tile.pos().above(), CAN_CONNECT_FROM_BELOW)) {
                data.add(new Tile(left, TileType.SQUARE_UPPER_RIGHT));
            }
            if (blockedOn(data, tile.pos().below(), CAN_CONNECT_FROM_ABOVE)) {
                data.add(new Tile(left, TileType.SQUARE_LOWER_RIGHT));
            }
        });
        isFree(data, tile.pos().right(), right -> {
            if (blockedOn(data, tile.pos().above(), CAN_CONNECT_FROM_BELOW)) {
                data.add(new Tile(right, TileType.SQUARE_UPPER_LEFT));
            }
            if (blockedOn(data, tile.pos().below(), CAN_CONNECT_FROM_ABOVE)) {
                data.add(new Tile(right, TileType.SQUARE_LOWER_LEFT));
            }
        });
    }

    private void fillNearVertTrace(Data data, Tile tile) {
        connectPossiblesToAbove(data, tile);
        connectPossiblesToBelow(data, tile);
    }

    private void fillNearHorizTrace(Data data, Tile tile) {
        connectPossiblesToLeft(data, tile);
        connectPossiblesToRight(data, tile);
    }

    private void fillNearUpperLeft(Data data, Tile tile) {
        connectPossiblesToBelow(data, tile);
        connectPossiblesToRight(data, tile);
    }

    private void fillNearUpperRight(Data data, Tile tile) {
        connectPossiblesToBelow(data, tile);
        connectPossiblesToLeft(data, tile);
    }

    private void fillNearLowerLeft(Data data, Tile tile) {
        connectPossiblesToAbove(data, tile);
        connectPossiblesToRight(data, tile);
    }

    private void fillNearLowerRight(Data data, Tile tile) {
        connectPossiblesToAbove(data, tile);
        connectPossiblesToLeft(data, tile);
    }

    private void connectPossiblesToAbove(Data data, Tile tile) {
        isFree(data, tile.pos().above(), above -> {
            Tile evenMoreAbove = data.getTile(above.above());
            if (evenMoreAbove != null) {
                if (CAN_CONNECT_FROM_BELOW.contains(evenMoreAbove.tileType())) {
                    data.add(new Tile(above, TileType.VERT_TRACE));
                } else if (connectPossible(data, evenMoreAbove.pos().right(), CAN_CONNECT_FROM_LEFT)) {
                    data.add(new Tile(above, TileType.SQUARE_UPPER_LEFT));
                } else if (connectPossible(data, evenMoreAbove.pos().left(), CAN_CONNECT_FROM_RIGHT)) {
                    data.add(new Tile(above, TileType.SQUARE_UPPER_RIGHT));
                }
            }
        });
    }

    private void connectPossiblesToBelow(Data data, Tile tile) {
        isFree(data, tile.pos().below(), below -> {
            Tile evenMoreBelow = data.getTile(below.below());
            if (evenMoreBelow != null) {
                if (CAN_CONNECT_FROM_ABOVE.contains(evenMoreBelow.tileType())) {
                    data.add(new Tile(below, TileType.VERT_TRACE));
                } else if (connectPossible(data, evenMoreBelow.pos().right(), CAN_CONNECT_FROM_LEFT)) {
                    data.add(new Tile(below, TileType.SQUARE_LOWER_LEFT));
                } else if (connectPossible(data, evenMoreBelow.pos().left(), CAN_CONNECT_FROM_RIGHT)) {
                    data.add(new Tile(below, TileType.SQUARE_LOWER_RIGHT));
                }
            }
        });
    }

    private void connectPossiblesToLeft(Data data, Tile tile) {
        isFree(data, tile.pos().left(), left -> {
            Tile evenMoreLeft = data.getTile(left.left());
            if (evenMoreLeft != null) {
                if (CAN_CONNECT_FROM_RIGHT.contains(evenMoreLeft.tileType())) {
                    data.add(new Tile(left, TileType.HRZ_TRACE));
                } else if (connectPossible(data, evenMoreLeft.pos().above(), CAN_CONNECT_FROM_BELOW)) {
                    data.add(new Tile(left, TileType.SQUARE_LOWER_LEFT));
                } else if (connectPossible(data, evenMoreLeft.pos().below(), CAN_CONNECT_FROM_ABOVE)) {
                    data.add(new Tile(left, TileType.SQUARE_LOWER_RIGHT));
                }
            }
        });
    }

    private void connectPossiblesToRight(Data data, Tile tile) {
        isFree(data, tile.pos().right(), right -> {
            Tile evenMoreRight = data.getTile(right.right());
            if (evenMoreRight != null) {
                if (CAN_CONNECT_FROM_LEFT.contains(evenMoreRight.tileType())) {
                    data.add(new Tile(right, TileType.HRZ_TRACE));
                } else if (connectPossible(data, evenMoreRight.pos().above(), CAN_CONNECT_FROM_BELOW)) {
                    data.add(new Tile(right, TileType.SQUARE_UPPER_LEFT));
                } else if (connectPossible(data, evenMoreRight.pos().below(), CAN_CONNECT_FROM_ABOVE)) {
                    data.add(new Tile(right, TileType.SQUARE_UPPER_RIGHT));
                }
            }
        });
    }

    private boolean connectPossible(Data data, Point pt, Set<TileType> canConnectSet) {
        return data.inBounds(pt) && (data.getTile(pt) == null || canConnectSet.contains(data.getTile(pt).tileType()));
    }

    private boolean blockedOn(Data data, Point pt, Set<TileType> canConnectSet) {
        return !connectPossible(data, pt, canConnectSet);
    }
}
