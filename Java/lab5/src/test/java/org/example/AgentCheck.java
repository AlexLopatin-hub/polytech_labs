package org.example;

import java.util.ArrayDeque;
import java.util.Arrays;
import java.util.Random;

public class AgentCheck {
    public static void main(String[] args) {
        Random random = new Random(51);
        for (int rows = Environment.MIN_DIMENSION; rows <= Environment.MAX_DIMENSION; rows++) {
            for (int columns = Environment.MIN_DIMENSION; columns <= Environment.MAX_DIMENSION; columns++) {
                for (int i = 0; i < 4; i++) {
                    check(new Environment(rows, columns, random));
                }
            }
        }
    }

    private static void check(Environment environment) {
        Agent agent = new Agent(environment);
        int start = environment.start();
        int goal = environment.goal();
        int loss = environment.loss();
        require(start != goal && start != loss && goal != loss);
        require(agent.position() == start && agent.steps() == 0);
        require(reachable(environment, goal, loss));
        require(reachable(environment, loss, goal));

        double[] utilities = new double[environment.size()];
        Arrays.setAll(utilities, agent::utility);
        require(utilities[goal] == 1.0 && utilities[loss] == -1.0);
        for (int state = 0; state < environment.size(); state++) {
            Direction action = agent.chooseDirection(state);
            if (environment.isWall(state) || environment.isTerminal(state)) {
                require(action == null);
                continue;
            }

            require(action != null && Double.isFinite(utilities[state]));
            double best = environment.expectedUtility(state, action, utilities);
            require(Math.abs(utilities[state] - environment.reward(state) - best) < 1e-8);
            for (Direction candidate : Direction.ALL) {
                require(best + 1e-8 >= environment.expectedUtility(state, candidate, utilities));
            }
        }

        Random random = new Random(33);
        for (int i = 0; i < 4000 && !agent.finished(); i++) {
            agent.step(random);
        }
        require(agent.finished());
        require(!agent.path().stream().anyMatch(environment::isWall));
        int finalSteps = agent.steps();
        agent.step(random);
        require(agent.steps() == finalSteps);
        agent.reset();
        require(agent.position() == start && agent.steps() == 0);
    }

    private static boolean reachable(Environment environment, int terminal, int blocked) {
        boolean[] visited = new boolean[environment.size()];
        ArrayDeque<Integer> queue = new ArrayDeque<>();
        queue.add(environment.start());
        visited[environment.start()] = true;
        while (!queue.isEmpty()) {
            int state = queue.removeFirst();
            if (state == terminal) return true;
            for (Direction direction : Direction.ALL) {
                int next = environment.nextState(state, direction);
                if (next != blocked && !visited[next]) {
                    visited[next] = true;
                    queue.addLast(next);
                }
            }
        }
        return false;
    }

    private static void require(boolean condition) {
        if (!condition) throw new AssertionError();
    }
}
