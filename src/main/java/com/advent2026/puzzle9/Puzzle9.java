package com.advent2026.puzzle9;

import com.advent2026.base.BaseJ;

import java.util.*;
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
    OBSTRUCTION('#', 0,         false,  false,  false,  false),
    VERT_TRACE('|', 2,          false,  false,  true,   true),
    HRZ_TRACE('-', 3,           true,   true,   false,  false),
    SQUARE_UPPER_LEFT('F', 5,   false,  true,   false,  true),
    SQUARE_UPPER_RIGHT('7', 7,  true,   false,  false,  true),
    SQUARE_LOWER_LEFT('L', 11,  false,  true,   true,   false),
    SQUARE_LOWER_RIGHT('J', 13, true,   false,  true,   false),
    ;

    public final char ch;
    public final int printCost;
    public final boolean left;
    public final boolean right;
    public final boolean top;
    public final boolean bottom;

    TileType(char ch, int printCost, boolean left, boolean right, boolean top, boolean bottom) {
        this.ch = ch;
        this.printCost = printCost;
        this.left = left;
        this.right = right;
        this.top = top;
        this.bottom = bottom;
    }
    public static TileType fromCh(char otherCh) {
        return Arrays.stream(TileType.values()).filter(t -> t.ch == otherCh).findFirst().orElse(null);
    }
    public boolean leftOpen() { return left; }
    public boolean rightOpen() { return right; }
    public boolean topOpen() { return top; }
    public boolean bottomOpen() { return bottom; }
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

    public List<Point> getFreeSpots() {
        List<Point> ret = new ArrayList<>();
        for (int row = 0; row < numRows; ++row) {
            for (int col = 0; col < numCols; ++col) {
                Point pos = new Point(row, col);
                if (isFree(pos)) {
                    ret.add(pos);
                }
            }
        }
        return ret;
    }
}

class Puzzle9 extends BaseJ<Data, Long, Long> {
    public static void main(String[] args) {
        try {
            Puzzle9 puz = new Puzzle9();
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
        while (lastCount != data.getNumTiles()) {
            lastCount = data.getNumTiles();
            data.getFreeSpots().forEach(pos -> {
                Tile tile = fillInForPos(data, pos);
                if (tile != null) {
                    data.add(tile);
                }
            });
        }
        return data;
    }

    private Tile fillInForPos(Data data, Point pos) {
        List<Tile> legalTiles =
            Arrays.stream(TileType.values())
                .map(type -> new Tile(pos, type))
                .filter(tile -> tileIsLegal(data, tile))
                .toList();
        if (legalTiles.size() == 1) {
            data.add(legalTiles.get(0));
        }
//
//        if ((leftBlocked && topBlocked) || (connectRight && connectBottom)) {
//            return new Tile(pos, TileType.SQUARE_UPPER_LEFT);
//        } else if ((rightBlocked && topBlocked) || (connectLeft && connectBottom)) {
//            return new Tile(pos, TileType.SQUARE_UPPER_RIGHT);
//        } else if ((leftBlocked && bottomBlocked) || (connectRight && connectTop)) {
//            return new Tile(pos, TileType.SQUARE_LOWER_LEFT);
//        } else if ((rightBlocked && bottomBlocked) || (connectLeft && connectTop)) {
//            return new Tile(pos, TileType.SQUARE_LOWER_RIGHT);
//        } else if (connectRight && connectLeft) {
//            return new Tile(pos, TileType.HRZ_TRACE);
//        } else if ((connectRight || connectLeft) && topBlocked && bottomBlocked) {
//            // if either end is connectable and we cannot go up or down, we must go across
//            return new Tile(pos, TileType.HRZ_TRACE);
//        } else if (connectTop && connectBottom) {
//            return new Tile(pos, TileType.VERT_TRACE);
//        } else if ((connectBottom || connectTop) && leftBlocked && rightBlocked) {
//            // if either end is connectable and we cannot go left or right, we must go down
//            return new Tile(pos, TileType.VERT_TRACE);
//        }
//
        return null;
    }

    private boolean connectableLeft(Tile tile) {
        return tile != null && tile.tileType().left;
    }

    private boolean connectableRight(Tile tile) {
        return tile != null && tile.tileType().right;
    }

    private boolean connectableTop(Tile tile) {
        return tile != null && tile.tileType().top;
    }

    private boolean connectableBottom(Tile tile) {
        return tile != null && tile.tileType().bottom;
    }

    private boolean tileIsLegal(Data data, Tile tile) {
        Point pos = tile.pos();
        TileType type = tile.tileType();
        if (type == TileType.OBSTRUCTION) {
            return false;
        }

        Tile left = data.getTile(pos.left());
        Tile right = data.getTile(pos.right());
        Tile above = data.getTile(pos.above());
        Tile below = data.getTile(pos.below());

        boolean connectLeft = connectableRight(left);
        boolean connectRight = connectableLeft(right);
        boolean connectTop = connectableBottom(above);
        boolean connectBottom = connectableTop(below);
        boolean leftBlocked = blockedRight(data, pos.left());
        boolean rightBlocked = blockedLeft(data, pos.right());
        boolean topBlocked = blockedBottom(data, pos.above());
        boolean bottomBlocked = blockedTop(data, pos.below());

        // if we know either a connection or a block, the port must match
        if (connectLeft && !type.left) return false;
        if (connectRight && !type.right) return false;
        if (connectBottom && !type.bottom) return false;
        if (connectTop && !type.top) return false;
        if (leftBlocked && type.left) return false;
        if (rightBlocked && type.right) return false;
        if (topBlocked && type.top) return false;
        if (bottomBlocked && type.bottom) return false;
        return true;
    }


    // Block if a tile exists there and it does not have the given direction, or its pos is out of bounds

    private boolean blockedLeft(Data data, Point pos) {
        if (blocked(data, pos, TileType::leftOpen)) {
            return true;
        }
        // if the neighbor can connect at the top or the bottom, it would form a T
//        if (connectableBottom(data.getTile(pos.left().above()))
//            || connectableTop(data.getTile(pos.left().below())))
//        {
//            return true;
//        }
        return false;
    }

    private boolean blockedRight(Data data, Point pos) {
        if (blocked(data, pos, TileType::rightOpen)) {
            return true;
        }
        return false;
        // if the neighbor  at the top or the bottom, it would form a T
//        return connectableBottom(data.getTile(pos.right().above()))
//            || connectableTop(data.getTile(pos.right().below()));
    }

    private boolean blockedTop(Data data, Point pos) {
        if (blocked(data, pos, TileType::topOpen)) {
            return true;
        }
        return false;
        // if the neighbor can connect at the right or the left, it would form a T
//        return connectableLeft(data.getTile(pos.above().left()))
//            || connectableRight(data.getTile(pos.above().right()));
    }

    private boolean blockedBottom(Data data, Point pos) {
        if (blocked(data, pos, TileType::bottomOpen)) {
            return true;
        }
        return false;
        // if the neighbor can connect at the right or the left, it would form a T
//        return connectableLeft(data.getTile(pos.below().left()))
//            || connectableRight(data.getTile(pos.below().right()));
    }

    private boolean blocked(Data data, Point pos, Predicate<TileType> isOpenPredicate) {
        boolean inBounds = data.inBounds(pos);
        Tile tile = data.getTile(pos);
        return !inBounds || (tile != null && !isOpenPredicate.test(tile.tileType()));
    }
}
