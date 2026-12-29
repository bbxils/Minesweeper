package minesweeper.gui;

import javax.swing.JComponent;
import java.awt.BasicStroke;
import java.awt.Dimension;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;

public class ChargesIndicator extends JComponent {
    private int max;
    private int charges;

    public ChargesIndicator(int max) {
        this.max = max;
        setPreferredSize(new Dimension(160, 36));
    }

    public void setCharges(int charges) {
        this.charges = Math.max(0, Math.min(charges, max));
        repaint();
    }

    public void setMaxCharges(int max) {
        this.max = max;
        this.charges = Math.min(charges, max);
        repaint();
    }

    @Override
    protected void paintComponent(Graphics g) {
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g2.setStroke(new BasicStroke(2f));

        int d = Math.min(getHeight() - 8, 28);
        int gap = 10;
        int x = (getWidth() - (max * d + (max - 1) * gap)) / 2;
        int y = (getHeight() - d) / 2;

        for (int i = 0; i < max; i++) {
            if (i < charges) {
                g2.setColor(Theme.ACCENT);
                g2.fillOval(x, y, d, d);
            } else {
                g2.setColor(Theme.PANEL_LIGHT.brighter());
                g2.drawOval(x + 1, y + 1, d - 2, d - 2);
            }
            x += d + gap;
        }
        g2.dispose();
    }
}