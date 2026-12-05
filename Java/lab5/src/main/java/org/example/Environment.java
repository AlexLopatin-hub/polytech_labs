package org.example;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Random;

final class Environment {
    static final int MIN_DIMENSION = 2;
    static final int MAX_DIMENSION = 12;

    private static final double STRAIGHT = 0.8;
    private static final double SIDE = 0.1;

    private final int rows;
    private final int columns;
    private final int start;
    private final int goal;
    private final int loss;
    private final boolean[] walls;

    Environment(int rows, int columns, Random random) {
        if (rows < MIN_DIMENSION || rows > MAX_DIMENSION
                || columns < MIN_DIMENSION || columns > MAX_DIMENSION) {
            throw new IllegalArgumentException("Размер поля должен быть от 2 до 12 в каждом измерении.");
        }
        this.rows = rows;
        this.columns = columns;
        walls = new boolean[rows * columns];

        List<Integer> cells = new ArrayList<>();
        for (int state = 0; state < size(); state++) cells.add(state);
        Collections.shuffle(cells, random);
        start = cells.get(0);
        goal = cells.get(1);
        loss = cells.get(2);

        int remaining = size();
        int wallTarget = size() / 6;
        for (int i = 3; i < cells.size() && size() - remaining < wallTarget; i++) {
            int state = cells.get(i);
            walls[state] = true;
            if (reachableWithout(goal) == remaining - 2 && reachableWithout(loss) == remaining - 2) {
                remaining--;
            } else {
                walls[state] = false;
            }
        }
    }

    int rows() {
        return rows;
    }

    int columns() {
        return columns;
    }

    int size() {
        return walls.length;
    }

    int start() {
        return start;
    }

    int goal() {
        return goal;
    }

    int loss() {
        return loss;
    }

    boolean isWall(int state) {
        return walls[state];
    }

    boolean isTerminal(int state) {
        return state == goal || state == loss;
    }

    double reward(int state) {
        if (state == goal) return 1.0;
        if (state == loss) return -1.0;
        return -0.04;
    }

    int neighbor(int state, Direction direction) {
        int row = state / columns + direction.row;
        int column = state % columns + direction.column;
        if (row < 0 || row >= rows || column < 0 || column >= columns) return state;
        int next = row * columns + column;
        return isWall(next) ? state : next;
    }

    int nextState(int state, Direction direction) {
        return isTerminal(state) ? state : neighbor(state, direction);
    }

    double expectedUtility(int state, Direction direction, double[] utilities) {
        return STRAIGHT * utilities[nextState(state, direction)]
                + SIDE * utilities[nextState(state, direction.left())]
                + SIDE * utilities[nextState(state, direction.right())];
    }

    int move(int state, Direction direction, Random random) {
        double chance = random.nextDouble();
        if (chance >= STRAIGHT + SIDE) direction = direction.right();
        else if (chance >= STRAIGHT) direction = direction.left();
        return nextState(state, direction);
    }

    String coordinates(int state) {
        int row = rows - state / columns;
        int column = state % columns + 1;
        return "(" + row + ", " + column + ")";
    }

    private int reachableWithout(int blocked) {
        boolean[] visited = new boolean[size()];
        visited[start] = true;
        ArrayDeque<Integer> queue = new ArrayDeque<>();
        queue.add(start);
        int count = 0;
        while (!queue.isEmpty()) {
            int state = queue.removeFirst();
            count++;
            for (Direction direction : Direction.ALL) {
                int next = neighbor(state, direction);
                if (next != blocked && !visited[next]) {
                    visited[next] = true;
                    queue.addLast(next);
                }
            }
        }
        return count;
    }
}
