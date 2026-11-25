
package org.example;

import java.awt.BasicStroke;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.util.Locale;
import java.util.Random;
import java.util.concurrent.ExecutionException;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.SwingWorker;
import javax.swing.Timer;
import javax.swing.table.DefaultTableModel;
import javax.swing.table.DefaultTableCellRenderer;

final class FootballWindow extends JFrame {
    private static final Color INK = new Color(20, 45, 37);
    private static final Color PAPER = new Color(247, 250, 246);
    private static final Color BLUE = new Color(39, 96, 198);
    private static final Color RED = new Color(172, 54, 59);
    private static final Color GOLD = new Color(255, 217, 103);

    private final Random random = new Random();
    private final JComboBox<String> format = new JComboBox<>(new String[]{"5 × 4 · 1 на 1", "7 × 6 · 2 на 2"});
    private final JComboBox<String> left = strategies();
    private final JComboBox<String> right = strategies();
    private final JButton step = new JButton("Шаг");
    private final JButton auto = new JButton("Авто");
    private final JButton reset = new JButton("Сброс");
    private final JButton test = new JButton("Проверка · 100 000 шагов");
    private final JLabel score = new JLabel();
    private final JLabel status = new JLabel();
    private final JLabel turn = new JLabel();
    private final Pitch pitch = new Pitch();
    private final Timer timer = new Timer(240, event -> advance());
    private final Learning.Policies[] trained = new Learning.Policies[2];
    private final Learning.Result[][] results = new Learning.Result[2][];
    private final DefaultTableModel table = new DefaultTableModel(
            new String[]{"Соперники", "Игры", "Победы", "Поражения", "Ничьи", "Победы, %"}, 0) {
        @Override
        public boolean isCellEditable(int row, int column) {
            return false;
        }
    };

    private Football field;
    private Learning.Policies policies;
    private int scoreA;
    private int scoreB;
    private int steps;
    private String lastMove;

    FootballWindow() {
        super("Футбол · MR и QR");
        setDefaultCloseOperation(EXIT_ON_CLOSE);
        setMinimumSize(new Dimension(820, 700));
        JPanel content = new JPanel(new BorderLayout(0, 8));
        content.setBackground(PAPER);
        content.setBorder(BorderFactory.createEmptyBorder(12, 18, 12, 18));
        setContentPane(content);

        JPanel top = new JPanel(new BorderLayout(0, 8));
        top.setOpaque(false);
        JPanel board = new JPanel(new BorderLayout());
        board.setBackground(INK);
        board.setBorder(BorderFactory.createEmptyBorder(12, 16, 12, 16));
        JLabel title = new JLabel("ФУТБОЛ");
        title.setForeground(Color.WHITE);
        title.setFont(title.getFont().deriveFont(Font.BOLD, 25f));
        score.setForeground(Color.WHITE);
        score.setHorizontalAlignment(JLabel.CENTER);
        score.setFont(score.getFont().deriveFont(Font.BOLD, 25f));
        turn.setForeground(new Color(206, 229, 216));
        board.add(title, BorderLayout.WEST);
        board.add(score, BorderLayout.CENTER);
        board.add(turn, BorderLayout.EAST);

        right.setSelectedIndex(1);
        JPanel setup = row(new JLabel("Поле"), format, new JLabel("Команда A"), left,
                new JLabel("Команда B"), right);
        JPanel commands = row(step, auto, reset, test);
        top.add(board, BorderLayout.NORTH);
        top.add(setup, BorderLayout.CENTER);
        top.add(commands, BorderLayout.SOUTH);
        content.add(top, BorderLayout.NORTH);
        content.add(pitch, BorderLayout.CENTER);

        JTable statistics = new JTable(table);
        statistics.setRowHeight(23);
        statistics.getTableHeader().setReorderingAllowed(false);
        statistics.getColumnModel().getColumn(0).setPreferredWidth(190);
        DefaultTableCellRenderer number = new DefaultTableCellRenderer();
        number.setHorizontalAlignment(JLabel.RIGHT);
        for (int i = 1; i < table.getColumnCount(); i++) {
            statistics.getColumnModel().getColumn(i).setCellRenderer(number);
        }
        JScrollPane scroll = new JScrollPane(statistics);
        scroll.setPreferredSize(new Dimension(790, 98));
        JPanel bottom = new JPanel(new BorderLayout(0, 6));
        bottom.setOpaque(false);
        JPanel labels = new JPanel(new BorderLayout());
        labels.setOpaque(false);
        labels.add(status, BorderLayout.CENTER);
        labels.add(new JLabel("Жёлтое кольцо — мяч"), BorderLayout.EAST);
        bottom.add(labels, BorderLayout.NORTH);
        bottom.add(scroll, BorderLayout.CENTER);
        content.add(bottom, BorderLayout.SOUTH);

        format.addActionListener(event -> changeFormat());
        left.addActionListener(event -> resetMatch());
        right.addActionListener(event -> resetMatch());
        step.addActionListener(event -> advance());
        auto.addActionListener(event -> {
            if (timer.isRunning()) {
                stopAuto();
            } else {
                timer.start();
                auto.setText("Пауза");
            }
        });
        reset.addActionListener(event -> resetMatch());
        test.addActionListener(event -> compare());

        changeFormat();
        pack();
        setLocationRelativeTo(null);
        setVisible(true);
    }

    private static JComboBox<String> strategies() {
        return new JComboBox<>(new String[]{"MR", "QR", "Случайная"});
    }

    private static JPanel row(Component... controls) {
        JPanel row = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 2));
        row.setOpaque(false);
        for (Component control : controls) {
            row.add(control);
        }
        return row;
    }

    private void setBusy(boolean busy) {
        for (Component control : new Component[]{format, left, right, step, auto, reset, test}) {
            control.setEnabled(!busy);
        }
        if (!busy && policies == null) {
            for (JButton button : new JButton[]{step, auto, test}) {
                button.setEnabled(false);
            }
        }
    }

    private void changeFormat() {
        int index = format.getSelectedIndex();
        boolean teams = index == 1;
        policies = trained[index];
        resetMatch();
        showResults(results[index]);
        if (policies != null) {
            setBusy(false);
            return;
        }

        setBusy(true);
        status.setText("Обучение MR и QR…");
        new SwingWorker<Learning.Policies, Void>() {
            @Override
            protected Learning.Policies doInBackground() {
                return Learning.train(teams);
            }

            @Override
            protected void done() {
                try {
                    policies = trained[index] = get();
                    refresh();
                } catch (InterruptedException error) {
                    Thread.currentThread().interrupt();
                    status.setText("Обучение прервано. Переключите формат поля.");
                } catch (ExecutionException error) {
                    status.setText("Ошибка обучения. Переключите формат поля.");
                } finally {
                    setBusy(false);
                }
            }
        }.execute();
    }

    private void compare() {
        stopAuto();
        int index = format.getSelectedIndex();
        Learning.Policies current = policies;
        setBusy(true);
        status.setText("Проверка трёх пар стратегий…");
        new SwingWorker<Learning.Result[], Void>() {
            @Override
            protected Learning.Result[] doInBackground() {
                return Learning.compare(index == 1, current);
            }

            @Override
            protected void done() {
                try {
                    results[index] = get();
                    showResults(results[index]);
                    status.setText("Проверка завершена · по 100 000 шагов на строку");
                } catch (InterruptedException error) {
                    Thread.currentThread().interrupt();
                    status.setText("Проверка прервана");
                } catch (ExecutionException error) {
                    status.setText("Ошибка проверки");
                } finally {
                    setBusy(false);
                }
            }
        }.execute();
    }

    private void showResults(Learning.Result[] rows) {
        table.setRowCount(0);
        if (rows != null) {
            for (Learning.Result result : rows) {
                table.addRow(new Object[]{result.match(), result.games(), result.wins(), result.losses(),
                        result.draws(), String.format(Locale.forLanguageTag("ru"), "%.2f", result.winPercent())});
            }
        }
    }

    private void stopAuto() {
        timer.stop();
        auto.setText("Авто");
    }

    private void resetMatch() {
        stopAuto();
        field = new Football(format.getSelectedIndex() == 1, random);
        scoreA = 0;
        scoreB = 0;
        steps = 0;
        lastMove = "Готово к началу игры";
        refresh();
    }

    private Learning.Strategy strategy(JComboBox<String> selection) {
        return switch (selection.getSelectedIndex()) {
            case 0 -> policies.mr();
            case 1 -> policies.qr();
            default -> policies.random();
        };
    }

    private void advance() {
        int actionA = strategy(left).choose(field.state(0), random);
        int actionB = strategy(right).choose(field.state(1), random);
        StringBuilder actions = new StringBuilder();
        for (int i = 0; i < field.players; i++) {
            if (i > 0) {
                actions.append("    ");
            }
            int action = i % 2 == 0 ? actionA : actionB;
            actions.append(Football.NAMES[i]).append(' ').append(Football.DIRECTIONS[field.direction(i, action)]);
        }
        int winner = field.play(actionA, actionB);
        steps++;
        lastMove = actions.toString();
        if (winner != Football.PLAYING) {
            if (winner == 0) {
                scoreA++;
            } else {
                scoreB++;
            }
            lastMove = "Гол команды " + (winner == 0 ? "A" : "B") + "  ·  " + lastMove;
            field.reset();
        }
        refresh();
    }

    private void refresh() {
        score.setText("A   " + scoreA + " : " + scoreB + "   B");
        turn.setText("Шаг " + steps);
        status.setText(lastMove);
        pitch.repaint();
    }

    private final class Pitch extends JPanel {
        Pitch() {
            setPreferredSize(new Dimension(790, 420));
            setBackground(PAPER);
        }

        @Override
        protected void paintComponent(Graphics graphics) {
            super.paintComponent(graphics);
            if (field == null) {
                return;
            }
            Graphics2D g = (Graphics2D) graphics.create();
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            int cell = Math.min((getWidth() - 60) / (field.width + 1), (getHeight() - 24) / field.height);
            int width = field.width * cell;
            int height = field.height * cell;
            int left = (getWidth() - width) / 2;
            int top = (getHeight() - height) / 2;
            int goalY = top + (field.height / 2 - 1) * cell;
            int goalWidth = cell / 2;
            g.setColor(BLUE);
            g.fillRoundRect(left - goalWidth, goalY, goalWidth + 8, 2 * cell, 10, 10);
            g.setColor(RED);
            g.fillRoundRect(left + width - 8, goalY, goalWidth + 8, 2 * cell, 10, 10);
            for (int col = 0; col < field.width; col++) {
                g.setColor(col % 2 == 0 ? new Color(37, 117, 79) : new Color(32, 106, 72));
                g.fillRect(left + col * cell, top, cell, height);
            }
            g.setColor(new Color(174, 215, 186));
            for (int col = 0; col <= field.width; col++) {
                g.drawLine(left + col * cell, top, left + col * cell, top + height);
            }
            for (int row = 0; row <= field.height; row++) {
                g.drawLine(left, top + row * cell, left + width, top + row * cell);
            }
            g.setStroke(new BasicStroke(2));
            g.drawLine(left + width / 2, top, left + width / 2, top + height);
            g.drawOval(left + (width - cell) / 2, top + (height - cell) / 2, cell, cell);
            g.setFont(getFont().deriveFont(Font.BOLD, Math.max(13f, cell / 4f)));
            int radius = cell / 3;
            for (int player = 0; player < field.players; player++) {
                int position = field.position(player);
                int x = left + (position % field.width) * cell + cell / 2;
                int y = top + (position / field.width) * cell + cell / 2;
                g.setColor(player % 2 == 0 ? BLUE : RED);
                g.fillOval(x - radius, y - radius, 2 * radius, 2 * radius);
                g.setColor(player == field.ball() ? GOLD : Color.WHITE);
                g.setStroke(new BasicStroke(player == field.ball() ? 4 : 1));
                g.drawOval(x - radius, y - radius, 2 * radius, 2 * radius);
                g.setColor(Color.WHITE);
                String name = Football.NAMES[player];
                g.drawString(name, x - g.getFontMetrics().stringWidth(name) / 2,
                        y + (g.getFontMetrics().getAscent() - g.getFontMetrics().getDescent()) / 2);
            }
            g.dispose();
        }
    }
}
