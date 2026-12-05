package org.example;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Rectangle;
import java.awt.RenderingHints;
import java.util.List;
import java.util.Locale;
import javax.swing.JPanel;

final class GridPanel extends JPanel {
    private static final Color PAPER = new Color(0xF5F7F5);
    private static final Color INK = new Color(0x17343C);
    private static final Color ROUTE = new Color(0x00636B);
    private static final Color RULE = new Color(0xA4B5B6);
    private static final Color WALL = new Color(0x364B54);
    private static final Color GOAL = new Color(0xD5E8DC);
    private static final Color LOSS = new Color(0xF0DEDA);
    private static final int PAD = 27;

    private final Environment environment;
    private final Agent agent;

    GridPanel(Environment environment, Agent agent) {
        this.environment = environment;
        this.agent = agent;
        setBackground(PAPER);
        setFont(new Font("Segoe UI", Font.PLAIN, 14));
        setPreferredSize(new Dimension(Math.max(710, PAD + environment.columns() * 136),
                Math.max(350, PAD + environment.rows() * 82)));
    }

    @Override
    protected void paintComponent(Graphics graphics) {
        super.paintComponent(graphics);
        Graphics2D g = (Graphics2D) graphics.create();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        int width = cellWidth();
        int height = cellHeight();
        g.setColor(RULE);
        g.fillRect(PAD, 0, environment.columns() * width + 1, environment.rows() * height + 1);

        for (int state = 0; state < environment.size(); state++) {
            int x = PAD + state % environment.columns() * width;
            int y = state / environment.columns() * height;
            Color fill = PAPER;
            String label = String.format(Locale.forLanguageTag("ru"), "U = %.3f", agent.utility(state));
            if (environment.isWall(state)) {
                fill = WALL;
                label = "Стена";
            } else if (state == environment.goal()) {
                fill = GOAL;
                label = "Цель  +1";
            } else if (state == environment.loss()) {
                fill = LOSS;
                label = "Терминал  −1";
            }
            g.setColor(fill);
            g.fillRect(x + 1, y + 1, width - 1, height - 1);

            g.setColor(environment.isWall(state) ? Color.WHITE : INK);
            g.setFont(getFont().deriveFont(Font.BOLD, 16f));
            g.drawString(label, x + 12, y + 24);

            Direction direction = agent.chooseDirection(state);
            if (direction != null) {
                g.setFont(getFont().deriveFont(24f));
                g.drawString(direction.arrow, x + width - 40, y + 30);
            }
            if (state == environment.start()) {
                g.setFont(getFont().deriveFont(Font.PLAIN, 13f));
                g.drawString("Старт", x + 12, y + height - 12);
            }
        }

        g.setFont(getFont().deriveFont(Font.BOLD, 13f));
        g.setColor(INK);
        for (int row = 0; row < environment.rows(); row++) {
            g.drawString("" + (environment.rows() - row), 8, row * height + height / 2 + 5);
        }
        for (int column = 0; column < environment.columns(); column++) {
            g.drawString("" + (column + 1), PAD + column * width + width / 2 - 4,
                    environment.rows() * height + 18);
        }

        List<Integer> path = agent.path();
        g.setColor(ROUTE);
        g.setStroke(new BasicStroke(4f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        for (int i = 1; i < path.size(); i++) {
            int from = path.get(i - 1);
            int to = path.get(i);
            g.drawLine(centerX(from, width), centerY(from, height),
                    centerX(to, width), centerY(to, height));
        }

        int x = centerX(agent.position(), width);
        int y = centerY(agent.position(), height);
        g.setColor(PAPER);
        g.fillOval(x - 13, y - 13, 26, 26);
        g.setColor(ROUTE);
        g.fillOval(x - 10, y - 10, 20, 20);
        g.dispose();
    }

    private int centerX(int state, int width) {
        return PAD + state % environment.columns() * width + width * 2 / 3;
    }

    private int centerY(int state, int height) {
        return state / environment.columns() * height + height * 2 / 3;
    }

    void revealAgent() {
        int width = cellWidth();
        int height = cellHeight();
        if (width <= 0 || height <= 0) return;
        int state = agent.position();
        int x = PAD + state % environment.columns() * width;
        int y = state / environment.columns() * height;
        scrollRectToVisible(new Rectangle(x, y, width, height));
    }

    private int cellWidth() {
        return (getWidth() - PAD) / environment.columns();
    }

    private int cellHeight() {
        return (getHeight() - PAD) / environment.rows();
    }
}
