package com.advent2026.puzzle7;

import com.advent2026.base.BaseJ;

import java.math.BigInteger;
import java.util.*;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Stream;

record Equation(Map<String, Integer> coefficients, int rhsX, int rhsY) {}
record Point(int x, int y) {}

class Data {
    List<Equation> equations = new ArrayList<>();
    Set<String> vars = new LinkedHashSet<>();

    public void add(Equation value) {
        equations.add(value);
    }

    public Stream<Equation> stream() {
        return equations.stream();
    }
}

class Puzzle7 extends BaseJ<Data, Point, Point> {
    public static void main(String[] args) {
        try {
            Puzzle7 puz = new Puzzle7();
            Point solution1 = puz.solvePuzzle("inputs.txt", new Data());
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

            data.vars.add(label);
            data.equations.add(new Equation(Map.of(label, 1), x, y));
        }

        Matcher deltaMatcher = Pattern.compile(deltaRegex).matcher(line);
        if (deltaMatcher.find()) {
            String label = deltaMatcher.group(1);
            int deltaX = Integer.parseInt(deltaMatcher.group(2));
            int deltaY = Integer.parseInt(deltaMatcher.group(3));
            String from = deltaMatcher.group(4);

            data.vars.addAll(List.of(label, from));
            data.equations.add(new Equation(Map.of(label, 1, from, -1), deltaX, deltaY));
        }

        Matcher betweenMatcher = Pattern.compile(betweenRegex).matcher(line);
        if (betweenMatcher.find()) {
            String mid = betweenMatcher.group(1);
            String refA = betweenMatcher.group(2);
            String refB= betweenMatcher.group(3);

            data.vars.addAll(List.of(mid, refA, refB));
            Map<String, Integer> map = new HashMap<>();
            map.put(mid, 2);
            map.merge(refA, -1, Integer::sum);
            map.merge(refB, -1, Integer::sum);
            data.equations.add(new Equation(map, 0, 0));
        }
    }

    @Override
    protected Point computeSolution(Data data) {
        return solve(data, "SHOVEL");
    }

    @Override
    protected Point computeSolution2(Data data) {
        return solve(data, "X");
    }

    /**
     * Solves a system of simultaneous linear equations using fraction-free Gauss-Jordan elimination
     * (reducing the augmented matrix to Reduced Row Echelon Form without division).
     *
     * @see <a href="https://en.wikipedia.org/wiki/Gaussian_elimination">Gaussian / Gauss-Jordan Elimination (Wikipedia)</a>
     * @see <a href="https://en.wikipedia.org/wiki/Bareiss_algorithm">Fraction-Free Integer Elimination / Bareiss Algorithm (Wikipedia)</a>
     */
    private Point solve(Data data, String target) {
        List<String> varList = new ArrayList<>(data.vars);
        Map<String, Integer> colOf = new HashMap<>();

        // This is the map of variable = [col, col, col]
        for (int i = 0; i < varList.size(); i++) {
            colOf.put(varList.get(i), i);
        }

        // Start out with a big matrix full of zeros
        int nVars = varList.size();
        int nEqs = data.equations.size();
        BigInteger[][] mat = new BigInteger[nEqs][nVars + 2];
        for (BigInteger[] row : mat) {
            Arrays.fill(row, BigInteger.ZERO);
        }

        // then we go through the equation coefficients and if that equation references a variable, we put a non-zero
        // number in that column of the matrix.  The order of the equations in the matrix is not important, so
        // we just keep the order they came in.  Since we need to solve for both x and y, those are each their own
        // columns in the matrix
        for (int r = 0; r < nEqs; r++) {
            Equation eq = data.equations.get(r);
            for (var entry : eq.coefficients().entrySet()) {
                mat[r][colOf.get(entry.getKey())] = BigInteger.valueOf(entry.getValue());
            }
            mat[r][nVars] = BigInteger.valueOf(eq.rhsX());
            mat[r][nVars + 1] = BigInteger.valueOf(eq.rhsY());
        }

        // Fraction-free Gauss-Jordan Elimination:
        // Walk through each variable (column) one by one and pick a single equation (the "pivot" row)
        // to represent it. Then use that pivot equation to cancel this variable out of all other rows.
        int pivotRow = 0;
        for (int col = 0; col < nVars && pivotRow < nEqs; col++) {
            // 1. Find an unused equation (at or below pivotRow) that actually uses this variable
            int pivot = -1;
            for (int r = pivotRow; r < nEqs; r++) {
                if (!mat[r][col].equals(BigInteger.ZERO)) {
                    pivot = r;
                    break;
                }
            }
            // If no remaining equation mentions this variable, it's unconstrained (a "free" variable,
            // like GWSP or NGNWH). Skip it and move on to the next variable.
            if (pivot == -1) continue;

            // 2. Swap our chosen equation up into the current pivotRow slot so solved rows stay neatly at the top
            BigInteger[] tmp = mat[pivotRow];
            mat[pivotRow] = mat[pivot];
            mat[pivot] = tmp;

            BigInteger pVal = mat[pivotRow][col];

            // 3. Eliminate this variable from every other row (both above and below) by cross-multiplying
            // and subtracting. Doing this without dividing keeps every entry an exact integer.
            for (int r = 0; r < nEqs; r++) {
                if (r != pivotRow && !mat[r][col].equals(BigInteger.ZERO)) {
                    BigInteger rVal = mat[r][col];
                    for (int c = 0; c < nVars + 2; c++) {
                        mat[r][c] = mat[r][c].multiply(pVal).subtract(mat[pivotRow][c].multiply(rVal));
                    }
                }
            }
            pivotRow++;
        }

        // we look up which column our target is in for the eventual solution
        Integer targetCol = colOf.get(target);
        if (targetCol == null) {
            return null;
        }

        // Scan the rows for an equation where `target` is the ONLY non-zero variable left
        // (meaning it reduced to `k * target = rhsX, rhsY`). Divide by `k` to get the exact answer.
        for (int r = 0; r < nEqs; r++) {
            if (!mat[r][targetCol].equals(BigInteger.ZERO)) {
                boolean unique = true;
                for (int c = 0; c < nVars; c++) {
                    if (c != targetCol && !mat[r][c].equals(BigInteger.ZERO)) {
                        unique = false;
                        break;
                    }
                }

                // the solution lies in the x and y columns of the target
                if (unique) {
                    int x = mat[r][nVars].divide(mat[r][targetCol]).intValueExact();
                    int y = mat[r][nVars + 1].divide(mat[r][targetCol]).intValueExact();
                    return new Point(x, y);
                }
            }
        }
        return null;
    }
}
