package org.example;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.GridLayout;
import java.util.Locale;
import java.util.Random;
import java.util.stream.IntStream;
import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.SwingUtilities;
import javax.swing.Timer;
import javax.swing.plaf.basic.BasicButtonUI;
import javax.swing.plaf.basic.BasicComboBoxUI;

final class SimulationPanel extends JPanel {
    private static final Color PAPER = new Color(0xF5F7F5);
    private static final Color RAIL = new Color(0xE7EEEB);
    private static final Color INK = new Color(0x17343C);
    private static final Color ACCENT = new Color(0x00636B);
    private static final Color MUTED = new Color(0x465F66);
    private static final Color EDGE = new Color(0xA4B5B6);
    private static final Font BODY = new Font("Segoe UI", Font.PLAIN, 14);

    private Environment environment;
    private Agent agent;
    private GridPanel grid;
    private final Random random;
    private final JComboBox<Integer> rows = sizeSelector(3);
    private final JComboBox<Integer> columns = sizeSelector(4);
    private final JScrollPane scroll = new JScrollPane();
    private final JLabel status = label("", BODY.deriveFont(Font.BOLD, 15f), INK);
    private final JLabel lastMove = label("", BODY, MUTED);
    private final JButton step = button("Шаг", false);
    private final JButton run = button("Пуск", false);
    private final JButton reset = button("Сброс", false);
    private final Timer timer = new Timer(420, event -> advance());

    SimulationPanel() {
        this(new Random());
    }

    SimulationPanel(Random random) {
        this.random = random;
        setLayout(new BorderLayout());
        setBackground(PAPER);

        JPanel field = new JPanel(new BorderLayout(0, 15));
        field.setOpaque(false);
        field.setBorder(BorderFactory.createEmptyBorder(22, 24, 19, 24));

        JPanel header = new JPanel(new BorderLayout(0, 5));
        header.setOpaque(false);
        header.add(label("Движение агента", new Font("Georgia", Font.PLAIN, 32), INK), BorderLayout.NORTH);
        header.add(label("Координаты поля указаны в порядке (строка, столбец).", BODY, MUTED),
                BorderLayout.SOUTH);
        field.add(header, BorderLayout.NORTH);

        scroll.setBorder(BorderFactory.createEmptyBorder());
        scroll.getViewport().setBackground(PAPER);
        scroll.setPreferredSize(new Dimension(710, 376));
        scroll.getHorizontalScrollBar().setUnitIncrement(24);
        scroll.getVerticalScrollBar().setUnitIncrement(24);
        field.add(scroll, BorderLayout.CENTER);

        JPanel details = new JPanel(new BorderLayout(0, 4));
        details.setOpaque(false);
        details.setBorder(BorderFactory.createCompoundBorder(BorderFactory.createMatteBorder(1, 0, 0, 0, EDGE),
                BorderFactory.createEmptyBorder(10, 0, 0, 0)));
        details.add(status, BorderLayout.NORTH);
        details.add(lastMove, BorderLayout.SOUTH);
        field.add(details, BorderLayout.SOUTH);

        add(buildControls(), BorderLayout.WEST);
        add(field, BorderLayout.CENTER);

        step.addActionListener(event -> advance());
        run.addActionListener(event -> {
            if (timer.isRunning()) timer.stop();
            else timer.start();
            refresh();
        });
        reset.addActionListener(event -> resetAttempt());
        createField();
    }

    private JPanel buildControls() {
        JPanel rail = new JPanel();
        rail.setLayout(new BoxLayout(rail, BoxLayout.Y_AXIS));
        rail.setBackground(RAIL);
        rail.setBorder(BorderFactory.createEmptyBorder(26, 19, 20, 19));
        rail.setPreferredSize(new Dimension(218, 0));

        Font section = new Font("Georgia", Font.PLAIN, 21);
        addControl(rail, label("Поле", section, INK));
        rail.add(Box.createVerticalStrut(12));
        JPanel dimensions = new JPanel(new GridLayout(1, 2, 8, 0));
        dimensions.setOpaque(false);
        dimensions.add(dimension("Строки", rows));
        dimensions.add(dimension("Столбцы", columns));
        addControl(rail, dimensions);
        rail.add(Box.createVerticalStrut(9));
        JButton generate = button("Новое поле", true);
        generate.addActionListener(event -> createField());
        addControl(rail, generate);

        rail.add(Box.createVerticalStrut(28));
        addControl(rail, label("Управление", section, INK));
        rail.add(Box.createVerticalStrut(12));
        JPanel playback = new JPanel(new GridLayout(1, 2, 8, 0));
        playback.setOpaque(false);
        playback.add(step);
        playback.add(run);
        addControl(rail, playback);
        rail.add(Box.createVerticalStrut(8));
        addControl(rail, reset);

        rail.add(Box.createVerticalGlue());
        addControl(rail, label("U   Полезность клетки", BODY, MUTED));
        addControl(rail, label("↑   Направление", BODY, MUTED));
        addControl(rail, label("●   Агент и его маршрут", BODY, ACCENT));
        return rail;
    }

    private static JPanel dimension(String caption, JComboBox<Integer> selector) {
        JPanel panel = new JPanel(new BorderLayout(0, 4));
        panel.setOpaque(false);
        JLabel text = label(caption, BODY, MUTED);
        text.setLabelFor(selector);
        panel.add(text, BorderLayout.NORTH);
        panel.add(selector, BorderLayout.CENTER);
        return panel;
    }

    private static void addControl(JPanel panel, JComponent control) {
        control.setAlignmentX(LEFT_ALIGNMENT);
        control.setMaximumSize(new Dimension(Integer.MAX_VALUE, control.getPreferredSize().height));
        panel.add(control);
    }

    private static JLabel label(String value, Font font, Color color) {
        JLabel label = new JLabel(value);
        label.setFont(font);
        label.setForeground(color);
        return label;
    }

    private static JButton button(String text, boolean primary) {
        JButton button = new JButton(text) {
            @Override
            protected void paintBorder(Graphics graphics) {
                graphics.setColor(hasFocus() ? ACCENT : EDGE);
                graphics.drawRect(0, 0, getWidth() - 1, getHeight() - 1);
                if (hasFocus()) {
                    graphics.setColor(PAPER);
                    graphics.drawRect(2, 2, getWidth() - 5, getHeight() - 5);
                }
            }
        };
        button.setUI(new BasicButtonUI());
        button.setFont(BODY.deriveFont(Font.BOLD));
        button.setForeground(primary ? Color.WHITE : INK);
        button.setBorder(BorderFactory.createEmptyBorder(8, 10, 8, 10));
        button.setOpaque(true);
        button.setRolloverEnabled(true);
        button.setBackground(primary ? ACCENT : PAPER);
        button.getModel().addChangeListener(event -> {
            if (!button.isEnabled()) button.setBackground(RAIL);
            else if (button.getModel().isPressed()) button.setBackground(primary ? INK : EDGE);
            else button.setBackground(primary ? ACCENT : PAPER);
        });
        return button;
    }

    private static JComboBox<Integer> sizeSelector(int selected) {
        Integer[] sizes = IntStream.rangeClosed(Environment.MIN_DIMENSION, Environment.MAX_DIMENSION)
                .boxed().toArray(Integer[]::new);
        JComboBox<Integer> selector = new JComboBox<>(sizes);
        selector.setUI(new BasicComboBoxUI() {
            @Override
            protected JButton createArrowButton() {
                JButton arrow = new JButton() {
                    @Override
                    protected void paintComponent(Graphics graphics) {
                        super.paintComponent(graphics);
                        int x = getWidth() / 2;
                        int y = getHeight() / 2;
                        graphics.setColor(INK);
                        graphics.fillPolygon(new int[]{x - 3, x + 3, x}, new int[]{y - 2, y - 2, y + 2}, 3);
                    }
                };
                arrow.setUI(new BasicButtonUI());
                arrow.setBackground(PAPER);
                arrow.setOpaque(true);
                arrow.setFocusable(false);
                arrow.setBorder(null);
                arrow.setPreferredSize(new Dimension(24, 30));
                return arrow;
            }
        });
        selector.setFont(BODY);
        selector.setBackground(PAPER);
        selector.setForeground(INK);
        selector.setBorder(BorderFactory.createLineBorder(EDGE));
        selector.setPreferredSize(new Dimension(78, 32));
        selector.setSelectedItem(selected);
        return selector;
    }

    private void createField() {
        timer.stop();
        environment = new Environment((Integer) rows.getSelectedItem(), (Integer) columns.getSelectedItem(), random);
        agent = new Agent(environment);
        grid = new GridPanel(environment, agent);
        scroll.setViewportView(grid);
        resetAttempt();
    }

    private void resetAttempt() {
        timer.stop();
        agent.reset();
        lastMove.setText("Награда обычной клетки −0,04.");
        refresh();
        SwingUtilities.invokeLater(() -> grid.revealAgent());
    }

    private void advance() {
        if (agent.finished()) return;
        int before = agent.position();
        Direction chosen = agent.chooseDirection(before);
        agent.step(random);
        int after = agent.position();
        String actual = before == after ? "Агент остался на месте." : "Переход в " + environment.coordinates(after) + ".";
        lastMove.setText("Выбрано движение " + chosen.label + ". " + actual);
        if (agent.finished()) timer.stop();
        refresh();
        grid.revealAgent();
    }

    private void refresh() {
        int position = agent.position();
        String outcome = "Позиция " + environment.coordinates(position);
        if (position == environment.goal()) outcome = "Цель достигнута";
        else if (position == environment.loss()) outcome = "Достигнут терминал −1";
        status.setText(String.format(Locale.forLanguageTag("ru"),
                "%d × %d     %s     Шагов: %d     Награда: %+.2f",
                environment.rows(), environment.columns(), outcome, agent.steps(), agent.totalReward()));
        step.setEnabled(!timer.isRunning() && !agent.finished());
        run.setEnabled(!agent.finished());
        run.setText(timer.isRunning() ? "Пауза" : "Пуск");
        grid.repaint();
    }
}
