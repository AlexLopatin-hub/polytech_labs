
package org.example;

import java.util.Random;

public final class FootballCheck {
    public static void main(String[] args) {
        Minimax.Solution mixed = Minimax.solve(new float[][]{{1, -1}, {-1, 1}});
        check(Math.abs(mixed.value()) < 1e-8 && Math.abs(mixed.policy()[0] - 0.5) < 1e-8,
                "Mixed equilibrium");
        Minimax.Solution pure = Minimax.solve(new float[][]{{1, 0.5f}, {0, -1}});
        check(Math.abs(pure.value() - 0.5) < 1e-8 && Math.abs(pure.policy()[0] - 1) < 1e-8,
                "Pure equilibrium");
        Minimax.Solution sparse = Minimax.solve(new float[][]{{-1, 1, 0}, null, null});
        check(Math.abs(sparse.value()) < 1e-8 && sparse.policy()[0] < 1e-8,
                "Unvisited actions");

        Football field = new Football(false, new Random(1));
        int originalA = field.position(0);
        check(field.ball() == 1 && originalA == 8 && field.position(1) == 11, "Kickoff");
        field.play(4, 3);
        field.play(3, 4);
        int positionB = field.position(1);
        field.play(4, 1);
        check(field.ball() == 0 && field.position(1) == positionB, "Tackle");
        check(field.play(3, 4) == Football.PLAYING, "Approach");
        check(field.play(3, 4) == Football.PLAYING, "Goal line");
        check(field.play(3, 4) == 0, "Goal A");
        field.reset();
        check(field.position(0) == originalA && field.position(1) == 11, "Reset");
        check(field.play(0, 4) == Football.PLAYING && field.position(0) == 3, "Top row");
        check(field.play(0, 4) == Football.PLAYING && field.position(0) == 3, "Boundary");

        Football teams = new Football(true, new Random(2));
        check(teams.players == 4 && teams.width == 7 && teams.height == 6, "Team format");
        check(teams.direction(0, 8) == 3 && teams.direction(2, 8) == 1
                && teams.direction(3, 8) == 0, "Joint actions");

        for (boolean format : new boolean[]{false, true}) {
            Learning.Result[] results = Learning.compare(format, Learning.train(format));
            System.out.println(format ? "7x6" : "5x4");
            for (Learning.Result result : results) {
                check(result.games() > 0 && result.games() <= Learning.TEST_STEPS, "Game count");
                check(result.wins() > 0 && result.losses() > 0 && result.draws() > 0, "Results");
                System.out.printf("%s | %d | %d | %d | %d | %.2f%n", result.match(), result.games(),
                        result.wins(), result.losses(), result.draws(), result.winPercent());
            }
        }
    }

    private static void check(boolean condition, String name) {
        if (!condition) {
            throw new AssertionError(name);
        }
    }
}
