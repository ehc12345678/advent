package com.advent2026.puzzle9;

import com.advent2026.base.BaseJ;
import org.jetbrains.annotations.NotNull;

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

record Tile(Point pos, TileType tileType) {
    public boolean isObstruction() { return tileType == TileType.OBSTRUCTION; }
}

class Data {
    public Map<Point, Tile> tiles = new HashMap<>();
    public int numRows = 0;
    public int numCols = 0;

    public Data add(Tile tile) {
        tiles.put(tile.pos(), tile); return this;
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

    public boolean solved() {
        // need to start with a tile (pick top left), follow the circuit path, if we hit a loop, stop
        long fullGridSize = (long) numRows * numCols;
        if (getTiles().count() == fullGridSize) {
            return isValid();
        }
        return false;
    }

    public boolean hasPrematureCircuit() {
        Set<Point> visited = new HashSet<>();

        long requiredTiles = getTiles()
            .filter(t -> t.tileType() != TileType.OBSTRUCTION)
            .count();

        for (Tile tile : getTiles().toList()) {
            Point start = tile.pos();

            if (tile.tileType() == TileType.OBSTRUCTION || visited.contains(start)) {
                continue;
            }

            Queue<Point> queue = new ArrayDeque<>();
            queue.add(start);
            visited.add(start);

            int componentSize = 0;
            boolean closed = true;

            while (!queue.isEmpty()) {
                Point current = queue.remove();
                componentSize++;

                if (getPathNext(current).size() != 2) {
                    closed = false;
                }

                for (Point next : getPathNext(current)) {
                    if (visited.add(next)) {
                        queue.add(next);
                    }
                }
            }

            if (closed && componentSize < requiredTiles) {
                return true;
            }
        }

        return false;
    }
    
    private List<Point> getPathNext(Point point) {
        Tile tile = getTile(point);
        if (tile == null) return Collections.emptyList();

        List<Point> neighbors = new ArrayList<>();

        if (tile.tileType().left && connects(point.left(), TileType::rightOpen)) {
            neighbors.add(point.left());
        }
        if (tile.tileType().right && connects(point.right(), TileType::leftOpen)) {
            neighbors.add(point.right());
        }
        if (tile.tileType().top && connects(point.above(), TileType::bottomOpen)) {
            neighbors.add(point.above());
        }
        if (tile.tileType().bottom && connects(point.below(), TileType::topOpen)) {
            neighbors.add(point.below());
        }

        return neighbors;
    }

    public boolean isValid() {
        return !hasPrematureCircuit();
    }

    private boolean connects(Point pos, Predicate<TileType> predicate) {
        Tile neighbor = getTile(pos);
        return neighbor != null && predicate.test(neighbor.tileType());
    }
}

class Puzzle9 extends BaseJ<Data, Long, Long> {
    public static void main(String[] args) {
        try {
            Puzzle9 puz = new Puzzle9();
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
        // Use a priority queue to order boards, favoring ones with more filled in
        PriorityQueue<Data> allValidBoards = new PriorityQueue<>(Comparator.comparingInt(Data::getNumTiles).reversed());
        Map<Integer, Data> seen = new HashMap<>();

        Data solution = null;
        allValidBoards.add(data);
        while (solution == null && !allValidBoards.isEmpty()) {
            Data board = allValidBoards.remove();
            if (board.solved()) {
                solution = board;
            } else {
                Data filled = fillInGaps(board);
                Point bestSpot = getBestFreeSpot(filled);
                if (bestSpot != null) {
                    getPossibleTiles(filled, bestSpot).forEach(possibleTile -> {
                        Data newBoard = fillInGaps(filled.copy().add(possibleTile));

                        int key = newBoard.toString().hashCode();
                        if (!seen.containsKey(key)) {
                            seen.put(key, newBoard);
                            if (newBoard.isValid()) {
                                allValidBoards.add(newBoard);
                            }
                        }
                    });
                }
            }
        }
        return solution == null ? 0 : solution.computeCost();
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
        List<Tile> legalTiles = getPossibleTiles(data, pos);
        if (legalTiles.size() == 1) {
            data.add(legalTiles.get(0));
        }
        return null;
    }

    @NotNull
    private List<Tile> getPossibleTiles(Data data, Point pos) {
        return Arrays.stream(TileType.values())
            .map(type -> new Tile(pos, type))
            .filter(tile -> tileIsLegal(data, tile))
            .toList();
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
        if (tile.isObstruction()) {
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
        return blocked(data, pos, TileType::leftOpen);
    }

    private boolean blockedRight(Data data, Point pos) {
        return blocked(data, pos, TileType::rightOpen);
    }

    private boolean blockedTop(Data data, Point pos) {
        return blocked(data, pos, TileType::topOpen);
    }

    private boolean blockedBottom(Data data, Point pos) {
        return blocked(data, pos, TileType::bottomOpen);
    }

    private boolean blocked(Data data, Point pos, Predicate<TileType> isOpenPredicate) {
        boolean inBounds = data.inBounds(pos);
        Tile tile = data.getTile(pos);
        return !inBounds || (tile != null && !isOpenPredicate.test(tile.tileType()));
    }

    private Point getBestFreeSpot(Data data) {
        Point bestSpot = null;
        int fewestOptions = Integer.MAX_VALUE;

        for (Point spot : data.getFreeSpots()) {
            int options = getPossibleTiles(data, spot).size();

            if (options == 0) {
                return null;
            }

            if (options < fewestOptions) {
                bestSpot = spot;
                fewestOptions = options;
            }
        }

        return bestSpot;
    }
}
