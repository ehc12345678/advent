package com.advent2026.puzzle6;

import com.advent2026.base.BaseJ;
import org.jetbrains.annotations.NotNull;

import java.util.*;
import java.util.function.Predicate;
import java.util.stream.Collectors;
import java.util.stream.Stream;

class Node {
    final int key;
    final Set<Integer> edges = new HashSet<>();

    Node(int key) {
        this.key = key;
    }

    void addEdge(int key) {
        edges.add(key);
    }

    public boolean isCorner() { return edges.size() == 2; }
    public boolean isEdge() { return isCorner() || edges.size() == 3; }

    @Override
    public String toString() {
        return "%d->%s".formatted(key, edges.toString());
    }
}

class Data {
    public HashMap<Integer, Node> allNodes = new HashMap<>();
    public void addEdge(int key1, int key2) {
        allNodes.putIfAbsent(key1, new Node(key1));
        allNodes.putIfAbsent(key2, new Node(key2));
        allNodes.get(key1).addEdge(key2);
        allNodes.get(key2).addEdge(key1);
    }

    public List<Node> getEdges(Node node) {
        return node.edges.stream().map(edgeKey -> allNodes.get(edgeKey)).collect(Collectors.toList());
    }
}

record Position(int row, int col) {
    Position prevRow() { return new Position(row - 1, col); }
    Position prevCol() { return new Position(row , col - 1); }
    Position nextCol() { return new Position(row , col + 1); }
    Position wrap() { return new Position(row + 1, 0); }

    Position add(Position other) {
        return new Position(row() + other.row(), col() + other.col());
    }
    Position subtract(Position other) {
        return new Position(row() - other.row(), col() - other.col());
    }

}

class Grid {
    private final List<List<Node>> nodes = new ArrayList<>();
    private final Set<Integer> seen = new HashSet<>();
    private final Data data;
    private int numCorners = 0;

    Grid(Data data) {
        this.data = data;
    }

    public Node addToRow(Position pos, Node node) {
        if (pos.row() >= rows()) {
            nodes.add(new ArrayList<>());
        }
        seen.add(node.key);
        nodes.get(pos.row()).add(node);
        if (node.isCorner()) {
            ++numCorners;
        }
        return node;
    }

    public boolean hasSeen(Node node) {
        return seen.contains(node.key);
    }

    public Stream<Node> getEdges(Node node, Predicate<Node> predicate) {
        return data.getEdges(node).stream().filter(edge ->
            !hasSeen(edge) && predicate.test(edge)
        );
    }

    public Node getNode(Position pos) {
        return nodes.get(pos.row()).get(pos.col());
    }

    public Position center() {
        int centerRow = rows() / 2;
        int centerCol = cols() / 2;
        return new Position(centerRow, centerCol);
    }

    private int cols() {
        return nodes.get(0).size();
    }

    private int rows() {
        return nodes.size();
    }

    public boolean isLastRow() {
        return numCorners > 2;
    }

    public boolean isDone() {
        return numCorners == 4;
    }

    public boolean connected(Node prevCell, Node node) {
        return prevCell.edges.contains(node.key);
    }

    protected Position posOf(int key) {
        Position pos = new Position(0, 0);
        while (pos.row() < rows()) {
           while (pos.col() < cols()) {
               if (getNode(pos).key == key) {
                   return pos;
               }
               pos = pos.nextCol();
           }
           pos = pos.wrap();
        }
        return null;
    }

    @Override
    public String toString() {
        StringBuilder builder = new StringBuilder();
        for (var row : nodes) {
            builder.append(row.stream().map(node -> Integer.toString(node.key)).collect(Collectors.joining("--")));
            builder.append("\n");
            builder.append("|  ".repeat(Math.max(0, nodes.size() - 1)));
            builder.append("|\n");
        }
        return builder.toString();
    }
}

class Puzzle6 extends BaseJ<Data, Integer, String> {
    public static void main(String[] args) {
        try {
            Puzzle6 puz = new Puzzle6();
            Integer solution1 = puz.solvePuzzle("inputs.txt", new Data());
            System.out.println("Solution1: " + solution1);

            String solution2 = puz.solvePuzzle2("inputs.txt", new Data());
            System.out.println("Solution2: " + solution2);
        } catch (Throwable e) {
            //noinspection CallToPrintStackTrace
            e.printStackTrace();
        }
    }

    @Override
    protected void parseLine(String line, Data data) {
        String[] keyValues = line.split("-");
        String[] edgeKeyes = keyValues[1].split(",");

        int key1 = Integer.parseInt(keyValues[0]);
        for (String edgeKey : edgeKeyes) {
            data.addEdge(key1, Integer.parseInt(edgeKey));
        }
    }

    @Override
    protected Integer computeSolution(Data data) {
        Grid grid = getGrid(data);
        return grid.getNode(grid.center()).key;
    }


    @Override
    protected String computeSolution2(Data data) {
        Grid grid = getGrid(data);
        Position pos1 = grid.posOf(1);
        Position pos2 = grid.posOf(2);
        Position pos3 = grid.posOf(3);
        Position answer = grid.posOf(2026);

        Position goal1 = new Position(47, 30);
        Position goal2 = new Position(29, 59);
        Position goal3 = new Position(56, 35);
// This is for the test data
//        Position goal1 = new Position(11, 20);
//        Position goal2 = new Position(10, 22);
//        Position goal3 = new Position(12, 20);
//        answer = grid.posOf(7);

        Position center = grid.center();

        // rotate, flip, flip should go through all the possibilities
        PositionTransform[] transforms = { flipTransform(center), flipTransform(center), rotateTransform(center) };
        int count = 0;

        Position answerTranslated = reachedGoal(pos1, pos2, pos3, goal1, goal2, goal3, answer);
        while (answerTranslated == null) {
            for (PositionTransform transform : transforms) {
                pos1 = transform.transform(pos1);
                pos2 = transform.transform(pos2);
                pos3 = transform.transform(pos3);
                answer = transform.transform(answer);
                answerTranslated = reachedGoal(pos1, pos2, pos3, goal1, goal2, goal3, answer);
                if (answerTranslated != null) {
                    break;
                }
            }
            if (++count > 3) {
                System.out.println("problems");
                break;
            }
        }
        if (answerTranslated == null) {
            return "No solution";
        }
        return "%d,%d".formatted(answerTranslated.row(), answerTranslated.col());
    }

    @NotNull
    private Grid getGrid(Data data) {
        Grid grid = new Grid(data);

        // start from a corner and arbitrarily pick one edge to go across and one to go down
        Node workingPiece = data.allNodes.values().stream().filter(Node::isCorner).findFirst().orElseThrow();
        Position pos = new Position(0, 0);
        grid.addToRow(pos, workingPiece);

        pos = pos.nextCol();
        while (!grid.isDone()) {
            workingPiece = placeNext(grid, pos);
            pos = getNextPos(pos, grid, workingPiece);
        }
        return grid;
    }

    private boolean isEndOfRow(Position pos, Grid grid, Node nextNode) {
        if (pos.row() == 0 || grid.isLastRow()) {
            return pos.col() != 0 && nextNode.isCorner();
        }
        return pos.row() > 0 && pos.col() > 0 && nextNode.isEdge();
    }

    private Node placeNext(Grid grid, Position pos) {
        Node next;
        if (pos.row() == 0 || grid.isLastRow()) {
            Node prevCell = grid.getNode(pos.prevCol());
            List<Node> candidateEdges = grid.getEdges(prevCell, Node::isEdge).toList();
            next = candidateEdges.isEmpty() ? null : grid.addToRow(pos, candidateEdges.get(0));
        } else if (pos.col() == 0) {
            Node prevRow = grid.getNode(pos.prevRow());
            next = grid.addToRow(pos, grid.getEdges(prevRow, Node::isEdge).findFirst().orElseThrow());
        } else {
            Node prevRow = grid.getNode(pos.prevRow());
            Node prevCell = grid.getNode(pos.prevCol());
            List<Node> candidateEdges = grid.getEdges(prevCell, edge -> grid.connected(prevRow, edge)).toList();
            next = candidateEdges.isEmpty() ? null : candidateEdges.get(0);
            if (next != null) {
                grid.addToRow(pos, next);
            }
        }
        return next;
    }

    private Position getNextPos(Position pos, Grid grid, Node nextNode) {
        return (isEndOfRow(pos, grid, nextNode)) ? pos.wrap() : pos.nextCol();
    }

    private Position reachedGoal(Position pos1, Position pos2, Position pos3,
                                Position goal1, Position goal2, Position goal3, Position answer) {
        Position delta = goal1.subtract(pos1);
        boolean secondGood = pos2.add(delta).equals(goal2);
        boolean thirdGood = pos3.add(delta).equals(goal3);
        if (secondGood && thirdGood) {
            return answer.add(delta);
        }
        return null;
    }

    @FunctionalInterface
    interface PositionTransform {
        Position transform(Position pos);
    }

    private PositionTransform rotateTransform(final Position center) {
        return pos -> {
            int deltaRow = pos.row() - center.row();
            int deltaCol = pos.col() - center.col();
            return new Position(center.row() + deltaCol, center.col() - deltaRow);
        };
    }

    private PositionTransform flipTransform(final Position center) {
        return pos -> {
            int deltaCol = pos.col() - center.col();
            return new Position(pos.row(), center.col() - deltaCol);
        };
    }
}
