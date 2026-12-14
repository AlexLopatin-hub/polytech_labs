import javax.swing.*;
import java.awt.*;
import java.util.Arrays;
import java.util.concurrent.ThreadLocalRandom;

public class Main extends JPanel {
    final JSpinner size = number(8, 5, 20);
    final JSpinner count = number(5, 1, 40);
    final JTextField levels = new JTextField("1 2 3");
    final JSpinner vision = number(3, 1, 40);
    final JSpinner signal = number(8, 0, 40);
    final JComboBox<String> method = new JComboBox<>(new String[]{
            "Случайный поиск", "Полёты Леви", "Цепь Маркова"});
    final JCheckBox together = new JCheckBox("Обязательное сотрудничество");
    final JButton play = new JButton("Старт");
    final JButton step = new JButton("Шаг");
    final JLabel status = new JLabel();
    final JLabel event = new JLabel();
    final JLabel[] labels = new JLabel[4];
    final Timer timer = new Timer(350, e -> advance());
    final Board board = new Board();

    static JSpinner number(int value, int min, int max) {
        return new JSpinner(new SpinnerNumberModel(value, min, max, 1));
    }

    Main() {
        super(new BorderLayout(12, 8));
        setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));
        add(board, BorderLayout.CENTER);
        JPanel side = new JPanel(new GridLayout(15, 1, 0, 5));
        side.setPreferredSize(new Dimension(330, 520));
        row(side, "Размер поля", size);
        row(side, "Предметы", count);
        row(side, "Уровни (1–4 агента)", levels);
        row(side, "Радиус обзора", vision);
        row(side, "Радиус сигнала", signal);
        row(side, "Метод поиска", method);
        side.add(together);
        JButton reset = new JButton("Создать поле");
        reset.addActionListener(e -> reset());
        side.add(reset);
        JPanel buttons = new JPanel(new GridLayout(1, 2, 8, 0));
        buttons.add(play);
        buttons.add(step);
        side.add(buttons);
        play.addActionListener(e -> {
            if (timer.isRunning()) pause();
            else {
                timer.start();
                play.setText("Пауза");
                step.setEnabled(false);
            }
        });
        step.addActionListener(e -> advance());
        side.add(new JLabel("Агент      Уровень      Действие      Награда"));
        for (int i = 0; i < 4; i++) {
            JLabel label = new JLabel();
            label.setFont(new Font("Monospaced", Font.PLAIN, 14));
            labels[i] = label;
            side.add(label);
        }
        side.add(event);
        add(side, BorderLayout.EAST);
        add(status, BorderLayout.SOUTH);
        reset();
    }

    private void row(JPanel panel, String text, JComponent input) {
        JPanel row = new JPanel(new GridLayout(1, 2));
        row.add(new JLabel(text));
        row.add(input);
        panel.add(row);
    }

    private void pause() {
        timer.stop();
        play.setText("Старт");
        step.setEnabled(true);
    }

    void reset() {
        pause();
        try {
            int[] skills = Arrays.stream(levels.getText().trim().split("[, ]+"))
                    .mapToInt(Integer::parseInt).toArray();
            if (skills.length > 4 || Arrays.stream(skills).anyMatch(x -> x < 1 || x > 9)) {
                throw new NumberFormatException();
            }
            board.model = new Simulation((int) size.getValue(), (int) count.getValue(), skills,
                    (int) vision.getValue(), (int) signal.getValue(), (String) method.getSelectedItem(),
                    together.isSelected(), ThreadLocalRandom.current().nextLong());
        } catch (NumberFormatException e) {
            JOptionPane.showMessageDialog(this, "Введите от 1 до 4 уровней от 1 до 9 через пробел.");
        } catch (IllegalArgumentException e) {
            JOptionPane.showMessageDialog(this, e.getMessage());
        }
        refresh();
    }

    void advance() {
        board.model.step();
        refresh();
    }

    private void refresh() {
        Simulation m = board.model;
        boolean done = m.items.isEmpty();
        if (done) pause();
        play.setEnabled(!done);
        step.setEnabled(!done && !timer.isRunning());
        status.setText("Шаг " + m.steps + "      " + (done ? "Все предметы собраны" :
                "Осталось предметов: " + m.items.size()));
        event.setText(m.event);
        for (int i = 0; i < 4; i++) {
            JLabel label = labels[i];
            label.setText("");
            if (i < m.agents.size()) {
                Agent a = m.agents.get(i);
                label.setText(String.format("  %c        %d      %-10s  %.4f", 'A' + i, a.level, a.action, a.reward));
            }
        }
        board.repaint();
    }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> {
            JFrame frame = new JFrame("Лаба 7");
            frame.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
            frame.setContentPane(new Main());
            frame.pack();
            frame.setMinimumSize(frame.getSize());
            frame.setLocationRelativeTo(null);
            frame.setVisible(true);
        });
    }
}

