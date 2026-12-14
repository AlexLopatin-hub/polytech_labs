import java.awt.Point;
import java.util.*;

class Simulation {
    final List<Agent> agents = new ArrayList<>();
    final List<Item> items = new ArrayList<>();
    final int size, vision, signal, total;
    final String method;
    private final Random random;
    int steps;
    private int idle;
    String event = "";

    Simulation(int size, int count, int[] levels, int vision, int signal,
               String method, boolean together, long seed) {
        this.size = size;
        this.vision = vision;
        this.signal = signal;
        this.method = method;
        random = new Random(seed);

        List<Point> cells = new ArrayList<>();
        List<Point> places = new ArrayList<>();
        for (int x = 0; x < size; x++) {
            for (int y = 0; y < size; y++) {
                Point p = new Point(x, y);
                cells.add(p);
                if (x > 0 && y > 0 && x < size - 1 && y < size - 1) places.add(p);
            }
        }
        int power = Arrays.stream(levels).sum();
        for (int attempt = 0; attempt < 50 && items.size() < count; attempt++) {
            items.clear();
            Collections.shuffle(places, random);
            for (Point p : places) {
                if (items.size() == count) break;
                if (items.stream().anyMatch(i -> distance(p, i.position()) <= 2)) continue;
                items.add(new Item(p, together ? power : 1 + random.nextInt(power)));
            }
        }
        for (Item item : items) cells.remove(item.position());
        if (items.size() < count) {
            throw new IllegalArgumentException("Для такого числа предметов увеличьте поле или уменьшите число предметов.");
        }
        total = items.stream().mapToInt(Item::level).sum();
        Collections.shuffle(cells, random);
        for (int level : levels) agents.add(new Agent(level, cells.remove(0)));
    }

    static int distance(Point a, Point b) {
        return Math.abs(a.x - b.x) + Math.abs(a.y - b.y);
    }

    private Item choose(Agent agent) {
        Item best = null;
        double max = 0;
        for (Item item : items) {
            int d = distance(agent.position, item.position());
            if (d > vision) continue;
            double value = (double) Math.min(item.level(), agent.level) / d;
            if (value > max) {
                max = value;
                best = item;
            }
        }
        return best;
    }

    private void coordinate() {
        if (idle >= 2 * size) {
            for (Agent a : agents) a.target = null;
            if (idle >= 3 * size) idle = 0;
            return;
        }
        List<Agent> callers = new ArrayList<>();
        for (Agent a : agents) {
            a.target = choose(a);
            if (a.target != null && a.level < a.target.level()
                    && distance(a.position, a.target.position()) == 1) {
                callers.add(a);
            }
        }
        Map<Agent, Item> answers = new HashMap<>();
        for (Agent a : agents) {
            for (Agent caller : callers) {
                if (distance(a.position, caller.position) <= signal) {
                    answers.put(a, caller.target);
                    break;
                }
            }
        }
        answers.forEach((agent, item) -> agent.target = item);
    }

    private List<Point> neighbors(Point p, Set<Point> blocked) {
        List<Point> result = new ArrayList<>();
        for (Point q : List.of(new Point(p.x + 1, p.y), new Point(p.x - 1, p.y),
                new Point(p.x, p.y + 1), new Point(p.x, p.y - 1))) {
            if (q.x >= 0 && q.y >= 0 && q.x < size && q.y < size && !blocked.contains(q)) {
                result.add(q);
            }
        }
        return result;
    }

    private Point approach(Agent a, Set<Point> blocked) {
        Queue<Point> queue = new ArrayDeque<>();
        Map<Point, Point> first = new HashMap<>();
        queue.add(a.position);
        while (!queue.isEmpty()) {
            Point p = queue.remove();
            for (Point q : neighbors(p, blocked)) {
                if (first.containsKey(q)) continue;
                first.put(q, first.getOrDefault(p, q));
                if (distance(q, a.target.position()) == 1) return first.get(q);
                queue.add(q);
            }
        }
        return a.position;
    }

    void step() {
        if (items.isEmpty()) return;
        steps++;
        idle++;
        coordinate();
        Set<Point> blocked = new HashSet<>();
        for (Agent a : agents) blocked.add(a.position);
        for (Item i : items) blocked.add(i.position());
        Map<Item, List<Agent>> groups = new LinkedHashMap<>();
        for (Agent a : agents) {
            if (a.target != null && distance(a.position, a.target.position()) == 1) {
                groups.computeIfAbsent(a.target, k -> new ArrayList<>()).add(a);
                a.action = "Вызов";
                continue;
            }
            Point next = a.target == null ? a.explore(neighbors(a.position, blocked), method, random)
                    : approach(a, blocked);
            a.action = a.target == null ? "Поиск" : "К цели";
            if (next.equals(a.position)) a.action = "Ожидание";
            a.position = next;
            blocked.add(next);
        }
        for (Item item : groups.keySet()) collect(item, groups.get(item));
    }

    private void collect(Item item, List<Agent> group) {
        int power = group.stream().mapToInt(a -> a.level).sum();
        if (power < item.level()) return;
        for (Agent a : group) {
            a.reward += (double) item.level() * a.level / (total * power);
            a.action = "Сбор";
        }
        items.remove(item);
        idle = 0;
        event = "Шаг " + steps + "   ·   Сбор уровня " + item.level() + "   ·   Агентов " + group.size();
    }
}
