
package org.example;

import java.util.HashMap;
import java.util.Map;
import java.util.Random;

final class Learning {
    static final int TEST_STEPS = 100_000;
    private static final double GAMMA = 0.9;
    private static final double ALPHA = 0.25;

    interface Strategy {
        int choose(int state, Random random);
    }

    record Policies(Strategy mr, Strategy qr, Strategy random) {}

    record Result(String match, int wins, int losses, int draws) {
        int games() {
            return wins + losses + draws;
        }

        double winPercent() {
            return 100.0 * wins / games();
        }
    }

    static final class QLearning implements Strategy {
        private final Map<Integer, float[]> values = new HashMap<>();
        private final int actions;

        QLearning(int actions) {
            this.actions = actions;
        }

        @Override
        public int choose(int state, Random random) {
            float[] row = values.get(state);
            if (row == null) {
                return random.nextInt(actions);
            }
            float best = Float.NEGATIVE_INFINITY;
            int selected = 0;
            int ties = 0;
            for (int action = 0; action < actions; action++) {
                if (row[action] > best) {
                    best = row[action];
                    selected = action;
                    ties = 1;
                } else if (row[action] == best && random.nextInt(++ties) == 0) {
                    selected = action;
                }
            }
            return selected;
        }

        double value(int state) {
            float[] row = values.get(state);
            if (row == null) {
                return 0;
            }
            float best = row[0];
            for (float estimate : row) {
                best = Math.max(best, estimate);
            }
            return best;
        }

        void update(int state, int action, double target) {
            float[] row = values.computeIfAbsent(state, key -> new float[actions]);
            row[action] += (float) (ALPHA * (target - row[action]));
        }
    }

    static final class MinimaxQ implements Strategy {
        private final Map<Integer, float[][]> values = new HashMap<>();
        private final Map<Integer, Minimax.Solution> policies = new HashMap<>();
        private final int actions;

        MinimaxQ(int actions) {
            this.actions = actions;
        }

        @Override
        public int choose(int state, Random random) {
            Minimax.Solution solution = solution(state);
            if (solution == null) {
                return random.nextInt(actions);
            }
            double sample = random.nextDouble();
            double[] policy = solution.policy();
            int selected = 0;
            for (int action = 0; action < actions; action++) {
                if (policy[action] > 0) {
                    selected = action;
                    sample -= policy[action];
                    if (sample <= 0) {
                        break;
                    }
                }
            }
            return selected;
        }

        double value(int state) {
            Minimax.Solution solution = solution(state);
            return solution == null ? 0 : solution.value();
        }

        private Minimax.Solution solution(int state) {
            float[][] matrix = values.get(state);
            return matrix == null ? null : policies.computeIfAbsent(state, key -> Minimax.solve(matrix));
        }

        void update(int state, int action, int opponent, double target) {
            if (target == 0 && !values.containsKey(state)) {
                return;
            }
            float[][] matrix = values.computeIfAbsent(state, key -> new float[actions][]);
            if (matrix[action] == null) {
                if (target == 0) {
                    return;
                }
                matrix[action] = new float[actions];
            }
            float old = matrix[action][opponent];
            float estimate = old + (float) (ALPHA * (target - old));
            if (estimate != old) {
                matrix[action][opponent] = estimate;
                policies.remove(state);
            }
        }
    }

    static int trainingSteps(boolean teams) {
        return teams ? 3_000_000 : 700_000;
    }

    static Policies train(boolean teams) {
        Random random = new Random(24);
        Football field = new Football(teams, random);
        int actions = field.actions;
        QLearning qr = new QLearning(actions);
        MinimaxQ mr = new MinimaxQ(actions);
        int steps = trainingSteps(teams);
        for (Strategy strategy : new Strategy[]{mr, qr}) {
            field.reset();
            for (int step = 0; step < steps; step++) {
                int state = field.state(0);
                double epsilon = 0.4 - 0.35 * step / steps;
                int action = random.nextDouble() < epsilon
                        ? random.nextInt(actions) : strategy.choose(state, random);
                int opponent = random.nextInt(actions);
                int winner = field.play(action, opponent);
                boolean continues = winner == Football.PLAYING;
                double reward = winner == 0 ? 1 : winner == 1 ? -1 : 0;
                int nextState = field.state(0);

                if (strategy == mr) {
                    double target = continues ? GAMMA * mr.value(nextState) : reward;
                    mr.update(state, action, opponent, target);
                } else {
                    double target = continues ? GAMMA * qr.value(nextState) : reward;
                    qr.update(state, action, target);
                }
                if (!continues) {
                    field.reset();
                }
            }
        }
        return new Policies(mr, qr, (state, rng) -> rng.nextInt(actions));
    }

    static Result[] compare(boolean teams, Policies policies) {
        return new Result[]{
                evaluate(teams, "MR / случайная", policies.mr(), policies.random()),
                evaluate(teams, "QR / случайная", policies.qr(), policies.random()),
                evaluate(teams, "MR / QR", policies.mr(), policies.qr())
        };
    }

    private static Result evaluate(boolean teams, String name, Strategy left, Strategy right) {
        Random random = new Random(120);
        Football field = new Football(teams, random);
        field.reset();
        int wins = 0;
        int losses = 0;
        int draws = 0;
        for (int step = 0; step < TEST_STEPS; step++) {
            int actionA = left.choose(field.state(0), random);
            int actionB = right.choose(field.state(1), random);
            int result = field.trialStep(actionA, actionB);
            switch (result) {
                case 0 -> wins++;
                case 1 -> losses++;
                case Football.DRAW -> draws++;
                default -> {
                    continue;
                }
            }
            field.reset();
        }
        return new Result(name, wins, losses, draws);
    }
}
