package minesweeper.gui;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Font;
import java.awt.Graphics2D;
import java.util.List;

final class EffectPainter {
    private EffectPainter() {
    }

    static void paint(Graphics2D g, List<VisualEffect> effects,
                      int offsetX, int offsetY, int cell, int columns, int rows) {
        double t = System.currentTimeMillis() / 1000.0;
        for (VisualEffect e : effects) {
            Graphics2D g2 = (Graphics2D) g.create();
            if (e.area == null) {
                stun(g2, offsetX, offsetY, columns * cell, rows * cell, cell, t);
            } else {
                int x = offsetX + e.area.getX() * cell;
                int y = offsetY + e.area.getY() * cell;
                int w = e.area.getWidth() * cell;
                int h = e.area.getHeight() * cell;
                g2.clipRect(x, y, w, h);
                switch (e.type) {
                    case FOG -> fog(g2, x, y, w, h, cell, t);
                    case FREEZE -> freeze(g2, x, y, w, h, cell, t);
                    case BLOCK -> block(g2, x, y, w, h, cell, t);
                    default -> {
                    }
                }
            }
            g2.dispose();
        }
    }

    private static void fog(Graphics2D g, int x, int y, int w, int h, int cell, double t) {
        g.setColor(new Color(0x6F7488));   // непрозрачный: числа под ним не видны
        g.fillRect(x, y, w, h);
        g.setColor(new Color(215, 220, 232, 60));
        int size = cell * 2;
        for (int i = 0; i < 14; i++) {
            int px = x + (int) ((i * 37 % 100) / 100.0 * w + Math.sin(t + i) * cell * 0.6);
            int py = y + (int) ((i * 61 % 100) / 100.0 * h + Math.cos(t * 0.7 + i) * cell * 0.4);
            g.fillOval(px - size / 2, py - size / 2, size, size * 2 / 3);
        }
    }

    private static void freeze(Graphics2D g, int x, int y, int w, int h, int cell, double t) {
        g.setColor(new Color(129, 212, 250, 70 + (int) (30 * Math.sin(t * 3))));
        g.fillRect(x, y, w, h);
        g.setColor(new Color(235, 250, 255, 170));
        g.setStroke(new BasicStroke(1.5f));
        int r = cell / 5;
        for (int cx = x + cell / 2; cx < x + w; cx += cell) {
            for (int cy = y + cell / 2; cy < y + h; cy += cell) {
                g.drawLine(cx - r, cy, cx + r, cy);
                g.drawLine(cx - r / 2, cy - r, cx + r / 2, cy + r);
                g.drawLine(cx - r / 2, cy + r, cx + r / 2, cy - r);
            }
        }
        g.setStroke(new BasicStroke(5f));
        g.drawRect(x, y, w, h);
    }

    private static void block(Graphics2D g, int x, int y, int w, int h, int cell, double t) {
        g.setColor(new Color(239, 83, 80, 60));
        g.fillRect(x, y, w, h);
        g.setColor(new Color(239, 83, 80, 150));
        g.setStroke(new BasicStroke(4f));
        int shift = (int) (t * 30) % cell;   // полосы движутся
        for (int i = -h + shift; i < w; i += cell) {
            g.drawLine(x + i, y + h, x + i + h, y);
        }
        g.setStroke(new BasicStroke(6f));
        g.drawRect(x, y, w, h);
    }

    private static void stun(Graphics2D g, int x, int y, int w, int h, int cell, double t) {
        g.setColor(new Color(255, 202, 40, 50 + (int) (30 * Math.sin(t * 8))));
        g.fillRect(x, y, w, h);
        g.setColor(new Color(255, 236, 179));
        g.setFont(new Font("SansSerif", Font.BOLD, cell));
        for (int i = 0; i < 6; i++) {
            double a = t * 3 + i * Math.PI / 3;
            g.drawString("★", x + w / 2 + (int) (Math.cos(a) * cell * 4),
                    y + h / 2 + (int) (Math.sin(a) * cell * 2));
        }
        String text = "ОГЛУШЕНИЕ";
        g.drawString(text, x + (w - g.getFontMetrics().stringWidth(text)) / 2, y + h / 2 + cell / 3);
    }
}