import javax.swing.*;
import java.awt.*;

class Board extends JPanel {
    Simulation model;

    Board() {
        setPreferredSize(new Dimension(520, 520));
        setBackground(Color.WHITE);
    }

    protected void paintComponent(Graphics g) {
        super.paintComponent(g);
        int cell = Math.max(1, (Math.min(getWidth(), getHeight()) - 1) / model.size);
        int width = cell * model.size;
        g.translate((getWidth() - width) / 2, (getHeight() - width) / 2);
        g.setColor(Color.GRAY);
        for (int i = 0; i <= width; i += cell) {
            g.drawLine(i, 0, i, width);
            g.drawLine(0, i, width, i);
        }

        g.setFont(new Font("SansSerif", Font.BOLD, cell / 2));
        g.setColor(Color.BLACK);
        for (Item item : model.items) {
            draw(g, item.position(), cell, String.valueOf(item.level()));
        }
        g.setColor(Color.BLUE);
        g.setFont(new Font("SansSerif", Font.BOLD, Math.max(1, cell * 2 / 5)));
        for (int i = 0; i < model.agents.size(); i++) {
            Agent agent = model.agents.get(i);
            char name = (char) ('A' + i);
            draw(g, agent.position, cell, name + "(" + agent.level + ")");
        }
    }

    private void draw(Graphics g, Point p, int cell, String text) {
        FontMetrics fm = g.getFontMetrics();
        int x = p.x * cell + (cell - fm.stringWidth(text)) / 2;
        int y = p.y * cell + (cell + fm.getAscent() - fm.getDescent()) / 2;
        g.drawString(text, x, y);
    }
}
