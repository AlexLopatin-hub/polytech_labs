import java.awt.Point;
import java.util.List;
import java.util.Random;

class Agent {
    final int level;
    Point position;
    Item target;
    double reward;
    String action = "Старт";
    private int dx, dy, remaining;

    Agent(int level, Point position) {
        this.level = level;
        this.position = position;
    }

    Point explore(List<Point> moves, String method, Random random) {
        if (moves.isEmpty()) return position;

        Point forward = new Point(position.x + dx, position.y + dy);
        if (moves.contains(forward)) {
            if (method.equals("Полёты Леви") && remaining > 0) {
                remaining--;
                return forward;
            }
            if (method.equals("Цепь Маркова") && random.nextDouble() < 0.7) {
                return forward;
            }
        }

        Point next = moves.get(random.nextInt(moves.size()));
        dx = next.x - position.x;
        dy = next.y - position.y;
        remaining = (int) Math.pow(1 - random.nextDouble(), -2.0 / 3) - 1;
        return next;
    }
}
