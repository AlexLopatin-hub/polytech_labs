
package org.example;

import java.util.Random;

final class Football {
    static final int DRAW = -2;
    static final int PLAYING = -1;
    static final String[] DIRECTIONS = {"↑", "↓", "→", "←", "·"};
    static final String[] NAMES = {"A1", "B1", "A2", "B2"};
    private static final int[] DX = {0, 0, 1, -1, 0};
    private static final int[] DY = {-1, 1, 0, 0, 0};
    private static final int[] OPPOSITE = {1, 0, 3, 2, 4};

    final int width;
    final int height;
    final int players;
    final int actions;
    private final Random random;
    private final int[] positions;
    private final int[] moves;
    private final int[] order;
    private int ball;

    Football(boolean teams, Random random) {
        width = teams ? 7 : 5;
        height = teams ? 6 : 4;
        players = teams ? 4 : 2;
        actions = teams ? 25 : 5;
        this.random = random;
        positions = new int[players];
        moves = new int[players];
        order = new int[players];
        reset();
        ball = 1;
    }

    void reset() {
        positions[0] = (height / 2 - 1) * width + width - 2;
        positions[1] = height / 2 * width + 1;
        if (players == 4) {
            positions[2] = height / 2 * width + width - 3;
            positions[3] = (height / 2 - 1) * width + 2;
        }
        ball = random.nextInt(players);
    }

    int position(int player) {
        return positions[player];
    }

    int ball() {
        return ball;
    }

    boolean goalRow(int row) {
        return row == height / 2 - 1 || row == height / 2;
    }

    int state(int team) {
        int cells = width * height;
        int key = ball ^ team;
        for (int i = 0; i < players; i++) {
            int cell = positions[i ^ team];
            key = key * cells + (team == 0 ? cell : cells - 1 - cell);
        }
        return key;
    }

    int direction(int player, int action) {
        int direction = player < 2 ? action % 5 : action / 5;
        return player % 2 == 0 ? direction : OPPOSITE[direction];
    }

    int play(int actionA, int actionB) {
        for (int i = 0; i < players; i++) {
            moves[i] = direction(i, i % 2 == 0 ? actionA : actionB);
            order[i] = i;
        }
        for (int i = players - 1; i > 0; i--) {
            int j = random.nextInt(i + 1);
            int player = order[i];
            order[i] = order[j];
            order[j] = player;
        }
        for (int player : order) {
            int winner = move(player);
            if (winner != PLAYING) {
                return winner;
            }
        }
        return PLAYING;
    }

    private int move(int player) {
        int action = moves[player];
        int x = positions[player] % width + DX[action];
        int y = positions[player] / width + DY[action];
        if (x < 0 || x >= width) {
            boolean attacksGoal = player % 2 == 0 ? x < 0 : x >= width;
            return ball == player && attacksGoal && goalRow(y) ? player % 2 : PLAYING;
        }
        if (y < 0 || y >= height || action == 4) {
            return PLAYING;
        }

        int target = y * width + x;
        for (int other = 0; other < players; other++) {
            if (positions[other] == target) {
                if (ball == player) {
                    ball = other;
                }
                return PLAYING;
            }
        }
        positions[player] = target;
        return PLAYING;
    }

    int trialStep(int actionA, int actionB) {
        int result = play(actionA, actionB);
        return result == PLAYING && random.nextDouble() < 0.1 ? DRAW : result;
    }
}
