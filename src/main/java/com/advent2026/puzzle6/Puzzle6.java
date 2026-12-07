package com.advent2026.puzzle6;

import com.advent2022.puzzle12.Pos;
import com.advent2026.base.BaseJ;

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

    public int center() {
        int centerRow = rows() / 2;
        int centerCol = cols() / 2;
        return getNode(new Position(centerRow, centerCol)).key;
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

class Puzzle6 extends BaseJ<Data, Integer, Integer> {
    public static void main(String[] args) {
        try {
            Puzzle6 puz = new Puzzle6();
            Integer solution1 = puz.solvePuzzle("inputs.txt", new Data());
            System.out.println("Solution1: " + solution1);

            Integer solution2 = puz.solvePuzzle2("inputsTest.txt", new Data());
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

        System.out.println("1 is in Position " + grid.posOf(1));
        System.out.println("2 is in Position " + grid.posOf(2));
        System.out.println("3 is in Position " + grid.posOf(3));
        System.out.println(grid);

        return grid.center();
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

    @Override
    protected Integer computeSolution2(Data data) {
        return computeSolution(data);
    }
}
