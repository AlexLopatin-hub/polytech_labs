
package org.example;

import java.util.Arrays;

final class Minimax {
    private static final double EPSILON = 1e-9;

    record Solution(double[] policy, double value) {}

    static Solution solve(float[][] values) {
        int size = values.length;
        int[] rows = new int[size];
        int[] columns = new int[size];
        int rowCount = 0;
        int zeroRows = 0;
        boolean[] usedColumns = new boolean[size];
        for (int row = 0; row < size; row++) {
            if (values[row] == null) {
                zeroRows++;
            } else {
                rows[rowCount++] = row;
                for (int column = 0; column < size; column++) {
                    usedColumns[column] |= values[row][column] != 0;
                }
            }
        }
        double[] policy = new double[size];
        if (rowCount == 0) {
            Arrays.fill(policy, 1.0 / size);
            return new Solution(policy, 0);
        }

        int columnCount = 0;
        for (int column = 0; column < size; column++) {
            if (usedColumns[column]) {
                columns[columnCount++] = column;
            }
        }
        if (columnCount < size) {
            columns[columnCount++] = -1;
        }
        if (zeroRows > 0) {
            rows[rowCount++] = -1;
        }

        int rhs = columnCount + rowCount;
        double[][] table = new double[rowCount + 1][rhs + 1];
        for (int row = 0; row < rowCount; row++) {
            for (int column = 0; column < columnCount; column++) {
                float payoff = rows[row] < 0 || columns[column] < 0
                        ? 0 : values[rows[row]][columns[column]];
                table[row][column] = 2 + payoff;
            }
            table[row][columnCount + row] = 1;
            table[row][rhs] = 1;
        }
        double[] objective = table[rowCount];
        Arrays.fill(objective, 0, columnCount, -1);
        int[] basis = new int[rowCount];
        for (int row = 0; row < rowCount; row++) {
            basis[row] = columnCount + row;
        }
        for (int column = enteringColumn(objective); column >= 0; column = enteringColumn(objective)) {
            int pivot = leavingRow(table, basis, column, rhs);
            pivot(table, pivot, column);
            basis[pivot] = column;
        }
        double total = objective[rhs];
        for (int row = 0; row < rowCount; row++) {
            double probability = Math.max(0, objective[columnCount + row] / total);
            if (rows[row] >= 0) {
                policy[rows[row]] = probability;
            } else {
                for (int i = 0; i < size; i++) {
                    if (values[i] == null) {
                        policy[i] = probability / zeroRows;
                    }
                }
            }
        }
        return new Solution(policy, 1 / total - 2);
    }

    private static int enteringColumn(double[] objective) {
        for (int column = 0; column < objective.length - 1; column++) {
            if (objective[column] < -EPSILON) {
                return column;
            }
        }
        return -1;
    }

    private static int leavingRow(double[][] table, int[] basis, int column, int rhs) {
        double best = Double.POSITIVE_INFINITY;
        int pivot = -1;
        for (int row = 0; row < basis.length; row++) {
            if (table[row][column] > EPSILON) {
                double ratio = table[row][rhs] / table[row][column];
                if (ratio < best - EPSILON || Math.abs(ratio - best) <= EPSILON
                        && basis[row] < basis[pivot]) {
                    best = ratio;
                    pivot = row;
                }
            }
        }
        return pivot;
    }

    private static void pivot(double[][] table, int row, int column) {
        double[] pivotRow = table[row];
        double scale = pivotRow[column];
        for (int j = 0; j < pivotRow.length; j++) {
            pivotRow[j] /= scale;
        }
        for (int i = 0; i < table.length; i++) {
            if (i != row) {
                double factor = table[i][column];
                for (int j = 0; j < pivotRow.length; j++) {
                    table[i][j] -= factor * pivotRow[j];
                }
            }
        }
    }
}
