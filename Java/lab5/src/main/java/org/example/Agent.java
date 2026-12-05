package org.example;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;

final class Agent {
    private static final double TOLERANCE = 1e-10;

    private final Environment environment;
    private final Direction[] policy;
    private final double[] utilities;
    private final List<Integer> path = new ArrayList<>();
    private int position;
    private double totalReward;

    Agent(Environment environment) {
        this.environment = environment;
        policy = new Direction[environment.size()];
        utilities = new double[environment.size()];
        findPolicy();
        reset();
    }

    void reset() {
        position = environment.start();
        totalReward = environment.reward(position);
        path.clear();
        path.add(position);
    }

    void step(Random random) {
        if (finished()) return;
        position = environment.move(position, chooseDirection(position), random);
        totalReward += environment.reward(position);
        path.add(position);
    }

    Direction chooseDirection(int state) {
        return policy[state];
    }

    double utility(int state) {
        return utilities[state];
    }

    int position() {
        return position;
    }

    List<Integer> path() {
        return List.copyOf(path);
    }

    int steps() {
        return path.size() - 1;
    }

    double totalReward() {
        return totalReward;
    }

    boolean finished() {
        return environment.isTerminal(position);
    }

    private void findPolicy() {
        initializePolicy();
        do {
            evaluatePolicy();
        } while (improvePolicy());
    }

    private void initializePolicy() {
        ArrayDeque<Integer> queue = new ArrayDeque<>();
        queue.add(environment.goal());
        queue.add(environment.loss());
        while (!queue.isEmpty()) {
            int state = queue.removeFirst();
            for (Direction direction : Direction.ALL) {
                int next = environment.neighbor(state, direction);
                if (next == state || environment.isTerminal(next) || policy[next] != null) continue;
                policy[next] = direction.opposite();
                queue.addLast(next);
            }
        }
    }

    private void evaluatePolicy() {
        utilities[environment.goal()] = environment.reward(environment.goal());
        utilities[environment.loss()] = environment.reward(environment.loss());
        double change;
        do {
            change = 0.0;
            for (int state = 0; state < policy.length; state++) {
                if (policy[state] == null) continue;
                double updated = environment.reward(state)
                        + environment.expectedUtility(state, policy[state], utilities);
                change = Math.max(change, Math.abs(utilities[state] - updated));
                utilities[state] = updated;
            }
        } while (change > TOLERANCE);
    }

    private boolean improvePolicy() {
        boolean changed = false;
        for (int state = 0; state < policy.length; state++) {
            if (policy[state] == null) continue;
            Direction best = policy[state];
            double bestUtility = environment.expectedUtility(state, best, utilities);
            for (Direction direction : Direction.ALL) {
                double candidate = environment.expectedUtility(state, direction, utilities);
                if (candidate > bestUtility + TOLERANCE) {
                    bestUtility = candidate;
                    best = direction;
                }
            }
            if (best != policy[state]) {
                policy[state] = best;
                changed = true;
            }
        }
        return changed;
    }
}
