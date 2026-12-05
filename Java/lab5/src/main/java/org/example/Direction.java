package org.example;

enum Direction {
    UP(-1, 0, "↑", "вверх"),
    RIGHT(0, 1, "→", "вправо"),
    DOWN(1, 0, "↓", "вниз"),
    LEFT(0, -1, "←", "влево");

    static final Direction[] ALL = values();

    final int row;
    final int column;
    final String arrow;
    final String label;

    Direction(int row, int column, String arrow, String label) {
        this.row = row;
        this.column = column;
        this.arrow = arrow;
        this.label = label;
    }

    Direction left() {
        return ALL[(ordinal() + 3) % ALL.length];
    }

    Direction right() {
        return ALL[(ordinal() + 1) % ALL.length];
    }

    Direction opposite() {
        return ALL[(ordinal() + 2) % ALL.length];
    }
}
