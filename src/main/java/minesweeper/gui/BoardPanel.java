package minesweeper.gui;

import javax.swing.JPanel;
import javax.swing.SwingUtilities;
import javax.swing.Timer;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Point;
import java.awt.Polygon;
import java.awt.RenderingHints;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.util.List;

public class BoardPanel extends JPanel {
    private static final int PADDING = 12;
    private static final int GAP = 2;
    private static final long FADE_MS = 250;

    private static final Color CELL_CLOSED = new Color(0x3A3E50);
    private static final Color CELL_CLOSED_HOVER = new Color(0x4A4F66);
    private static final Color CELL_OPEN = new Color(0x23252E);
    private static final Color CELL_MINE = new Color(0x7A2E32);
    private static final Color[] NUMBER_COLORS = {
            null,
            new Color(0x4FC3F7),
            new Color(0x66BB6A),
            new Color(0xEF5350),
            new Color(0xAB82FF),
            new Color(0xFFA726),
            new Color(0x26C6DA),
            new Color(0xECEFF4),
            new Color(0x9AA0B4)
    };

    private int rows;
    private int columns;
    private boolean[][] opened;
    private boolean[][] flagged;
    private int[][] adjacent;
    private long[][] openedAt;
    private boolean[][] mineHit;
    private long[][] mineAt;
    private long lastBlastAt;

    private int cellSize;
    private int offsetX;
    private int offsetY;
    private int hoverX = -1;
    private int hoverY = -1;

    private BoardListener listener;
    private boolean inputEnabled = true;
    private boolean dimmed;
    private int targetSize;
    private TargetListener targetListener;
    private final Timer animationTimer;

    private List<VisualEffect> effects = List.of();

    private static final long EXPLOSION_MS = 700;
    private static final long SHAKE_MS = 300;

    public BoardPanel(int rows, int columns) {
        setBackground(Theme.BACKGROUND);
        setPreferredSize(new Dimension(640, 640));

        animationTimer = new Timer(16, e -> {
            repaint();
            if (!hasActiveAnimation()) {
                ((Timer) e.getSource()).stop();
            }
        });

        resetBoard(rows, columns);

        MouseAdapter mouse = new MouseAdapter() {
            @Override
            public void mousePressed(MouseEvent e) {
                handlePress(e);
            }

            @Override
            public void mouseMoved(MouseEvent e) {
                Point cell = cellAt(e.getX(), e.getY());
                int newX = cell == null ? -1 : cell.x;
                int newY = cell == null ? -1 : cell.y;
                if (newX != hoverX || newY != hoverY) {
                    hoverX = newX;
                    hoverY = newY;
                    repaint();
                }
            }

            @Override
            public void mouseExited(MouseEvent e) {
                hoverX = -1;
                hoverY = -1;
                repaint();
            }
        };
        addMouseListener(mouse);
        addMouseMotionListener(mouse);
    }

    //Публичный API: вызывается по данным от сервера

    public void setBoardListener(BoardListener listener) {
        this.listener = listener;
    }

    public void setInputEnabled(boolean inputEnabled) {
        this.inputEnabled = inputEnabled;
        repaint();
    }

    public void setDimmed(boolean dimmed) {
        this.dimmed = dimmed;
        repaint();
    }

    public void startTargeting(int size, TargetListener listener) {
        targetSize = size;
        targetListener = listener;
        repaint();
    }

    public void cancelTargeting() {
        if (targetListener == null) {
            return;
        }
        TargetListener cancelled = targetListener;
        targetListener = null;
        cancelled.onTargetingCancelled();
        repaint();
    }

    // Область вокруг курсора, не выходящая за края поля
    private Point targetCorner(int cellX, int cellY) {
        int x = Math.max(0, Math.min(cellX - targetSize / 2, columns - targetSize));
        int y = Math.max(0, Math.min(cellY - targetSize / 2, rows - targetSize));
        return new Point(x, y);
    }

    private void handleTargetPress(MouseEvent e) {
        if (SwingUtilities.isRightMouseButton(e)) {
            cancelTargeting();
            return;
        }
        Point cell = cellAt(e.getX(), e.getY());
        if (cell == null || !SwingUtilities.isLeftMouseButton(e)) {
            return;
        }
        Point corner = targetCorner(cell.x, cell.y);
        TargetListener selected = targetListener;
        targetListener = null;
        repaint();
        selected.onAreaSelected(corner.x, corner.y);
    }

    private void drawTarget(Graphics2D g2) {
        Point corner = targetCorner(hoverX, hoverY);
        int px = offsetX + corner.x * cellSize;
        int py = offsetY + corner.y * cellSize;
        int side = targetSize * cellSize;
        g2.setColor(new Color(0x4F, 0xC3, 0xF7, 60));
        g2.fillRoundRect(px, py, side, side, 12, 12);
        g2.setColor(Theme.ACCENT);
        g2.setStroke(new BasicStroke(3f));
        g2.drawRoundRect(px, py, side, side, 12, 12);
    }

    public void resetBoard(int rows, int columns) {
        this.rows = rows;
        this.columns = columns;
        opened = new boolean[rows][columns];
        flagged = new boolean[rows][columns];
        adjacent = new int[rows][columns];
        openedAt = new long[rows][columns];
        mineHit = new boolean[rows][columns];
        mineAt = new long[rows][columns];
        lastBlastAt = 0;
        repaint();
    }

    public void showMine(int x, int y) {
        showMine(x, y, true);
    }

    public void showMine(int x, int y, boolean animate) {
        if (!isInside(x, y)) {
            return;
        }
        mineHit[y][x] = true;
        if (animate) {
            mineAt[y][x] = System.currentTimeMillis();
            lastBlastAt = mineAt[y][x];
            if (!animationTimer.isRunning()) {
                animationTimer.start();
            }
        } else {
            mineAt[y][x] = 0L;
        }
        repaint();
    }

    public void showOpenedCell(int x, int y, int adjacentMines) {
        if (!isInside(x, y)) {
            return;
        }
        opened[y][x] = true;
        flagged[y][x] = false;
        adjacent[y][x] = adjacentMines;
        openedAt[y][x] = System.currentTimeMillis();
        if (!animationTimer.isRunning()) {
            animationTimer.start();
        }
        repaint();
    }

    public void setFlag(int x, int y, boolean value) {
        if (!isInside(x, y) || opened[y][x]) {
            return;
        }
        flagged[y][x] = value;
        repaint();
    }

    // Ввод

    private void handlePress(MouseEvent e) {
        if (targetListener != null) {
            handleTargetPress(e);
            return;
        }
        if (!inputEnabled || listener == null) {
            return;
        }
        Point cell = cellAt(e.getX(), e.getY());
        if (cell == null || opened[cell.y][cell.x]) {
            return;
        }
        if (isRestricted(cell.x, cell.y, SwingUtilities.isRightMouseButton(e))) {
            return;
        }
        if (SwingUtilities.isRightMouseButton(e)) {
            listener.onFlagRequested(cell.x, cell.y, !flagged[cell.y][cell.x]);
        } else if (SwingUtilities.isLeftMouseButton(e) && !flagged[cell.y][cell.x]) {
            listener.onOpenRequested(cell.x, cell.y);
        }
    }

    private Point cellAt(int px, int py) {
        computeLayout();
        if (px < offsetX || py < offsetY) {
            return null;
        }
        int x = (px - offsetX) / cellSize;
        int y = (py - offsetY) / cellSize;
        if (x >= columns || y >= rows) {
            return null;
        }
        return new Point(x, y);
    }

    private boolean isInside(int x, int y) {
        return x >= 0 && x < columns && y >= 0 && y < rows;
    }

    // отрисовка

    private void computeLayout() {
        int availableW = getWidth() - 2 * PADDING;
        int availableH = getHeight() - 2 * PADDING;
        cellSize = Math.max(1, Math.min(availableW / columns, availableH / rows));
        offsetX = (getWidth() - cellSize * columns) / 2;
        offsetY = (getHeight() - cellSize * rows) / 2;
    }

    @Override
    protected void paintComponent(Graphics g) {
        super.paintComponent(g);
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);

        computeLayout();
        long now = System.currentTimeMillis();
        long sinceBlast = now - lastBlastAt;
        if (sinceBlast < SHAKE_MS) {
            double power = (1 - sinceBlast / (double) SHAKE_MS) * cellSize * 0.25;
            g2.translate((int) (Math.sin(sinceBlast * 0.09) * power),
                    (int) (Math.cos(sinceBlast * 0.13) * power));
        }
        int size = cellSize - GAP;
        int arc = Math.max(4, cellSize / 5);
        g2.setFont(new Font("SansSerif", Font.BOLD, Math.max(10, cellSize * 11 / 20)));

        for (int y = 0; y < rows; y++) {
            for (int x = 0; x < columns; x++) {
                int px = offsetX + x * cellSize + GAP / 2;
                int py = offsetY + y * cellSize + GAP / 2;
                drawCell(g2, x, y, px, py, size, arc, now);
            }
        }
        EffectPainter.paint(g2, effects, offsetX, offsetY, cellSize, columns, rows);
        if (targetListener != null && hoverX >= 0) {
            drawTarget(g2);
        }
        drawExplosions(g2, now);
        if (dimmed) {
            g2.setColor(new Color(0, 0, 0, 140));
            g2.fillRect(0, 0, getWidth(), getHeight());
        }
        g2.dispose();
    }

    private void drawCell(Graphics2D g2, int x, int y, int px, int py, int size, int arc, long now) {
        if (opened[y][x]) {
            float t = Math.min(1f, (now - openedAt[y][x]) / (float) FADE_MS);
            g2.setColor(blend(CELL_CLOSED, CELL_OPEN, t));
            g2.fillRoundRect(px, py, size, size, arc, arc);

            int n = adjacent[y][x];
            if (n > 0 && n < NUMBER_COLORS.length) {
                Color c = NUMBER_COLORS[n];
                g2.setColor(new Color(c.getRed(), c.getGreen(), c.getBlue(), (int) (255 * t)));
                drawCentered(g2, String.valueOf(n), px, py, size);
            }
        } else {
            boolean hover = inputEnabled && x == hoverX && y == hoverY;
            g2.setColor(mineHit[y][x] ? CELL_MINE : (hover ? CELL_CLOSED_HOVER : CELL_CLOSED));
            g2.fillRoundRect(px, py, size, size, arc, arc);
            if (mineHit[y][x]) {
                drawMine(g2, px, py, size);
            } else if (flagged[y][x]) {
                drawFlag(g2, px, py, size);
            }
        }
    }

    private void drawMine(Graphics2D g2, int px, int py, int size) {
        int cx = px + size / 2;
        int cy = py + size / 2;
        int r = size / 5;
        g2.setColor(Theme.TEXT);
        g2.setStroke(new BasicStroke(Math.max(2f, size / 14f)));
        for (int i = 0; i < 4; i++) {
            double a = Math.PI / 4 * i;
            int dx = (int) (Math.cos(a) * r * 1.8);
            int dy = (int) (Math.sin(a) * r * 1.8);
            g2.drawLine(cx - dx, cy - dy, cx + dx, cy + dy);
        }
        g2.fillOval(cx - r, cy - r, r * 2, r * 2);
    }

    private void drawExplosions(Graphics2D g2, long now) {
        Color[] sparks = {new Color(0xFFEE58), new Color(0xFFA726), new Color(0xEF5350)};
        for (int y = 0; y < rows; y++) {
            for (int x = 0; x < columns; x++) {
                long age = now - mineAt[y][x];
                if (age >= EXPLOSION_MS) {
                    continue;
                }
                float t = Math.max(0f, age / (float) EXPLOSION_MS);
                float ease = 1 - (1 - t) * (1 - t);   // быстро в начале, медленнее в конце
                int cx = offsetX + x * cellSize + cellSize / 2;
                int cy = offsetY + y * cellSize + cellSize / 2;

                if (t < 0.25f) {
                    int r = (int) (cellSize * (0.4 + t * 4));
                    g2.setColor(new Color(255, 250, 220, (int) (230 * (1 - t / 0.25f))));
                    g2.fillOval(cx - r, cy - r, r * 2, r * 2);
                }

                int ring = (int) (cellSize * (0.5 + 2.2 * ease));
                g2.setColor(new Color(255, 152, 0, (int) (255 * (1 - t))));
                g2.setStroke(new BasicStroke(Math.max(1f, cellSize * 0.25f * (1 - t))));
                g2.drawOval(cx - ring, cy - ring, ring * 2, ring * 2);

                int size = Math.max(2, (int) (cellSize * 0.28 * (1 - t)));
                for (int i = 0; i < 14; i++) {
                    double angle = i * Math.PI * 2 / 14 + (i % 2) * 0.25;
                    double distance = cellSize * (0.4 + (1.8 + (i % 3) * 0.6) * ease);
                    int px = cx + (int) (Math.cos(angle) * distance);
                    int py = cy + (int) (Math.sin(angle) * distance);
                    g2.setColor(sparks[i % sparks.length]);
                    g2.fillOval(px - size / 2, py - size / 2, size, size);
                }
            }
        }
    }

    private void drawCentered(Graphics2D g2, String text, int px, int py, int size) {
        FontMetrics fm = g2.getFontMetrics();
        int tx = px + (size - fm.stringWidth(text)) / 2;
        int ty = py + (size - fm.getHeight()) / 2 + fm.getAscent();
        g2.drawString(text, tx, ty);
    }

    private void drawFlag(Graphics2D g2, int px, int py, int size) {
        int poleX = px + size * 2 / 5;
        int top = py + size / 5;
        int bottom = py + size * 4 / 5;

        g2.setColor(Theme.TEXT_MUTED);
        g2.setStroke(new BasicStroke(Math.max(2f, size / 12f)));
        g2.drawLine(poleX, top, poleX, bottom);

        g2.setColor(Theme.DANGER);
        Polygon cloth = new Polygon(
                new int[]{poleX, poleX + size * 2 / 5, poleX},
                new int[]{top, top + size / 6, top + size / 3},
                3);
        g2.fillPolygon(cloth);
    }

    private static Color blend(Color a, Color b, float t) {
        return new Color(
                (int) (a.getRed() + (b.getRed() - a.getRed()) * t),
                (int) (a.getGreen() + (b.getGreen() - a.getGreen()) * t),
                (int) (a.getBlue() + (b.getBlue() - a.getBlue()) * t));
    }

    private boolean hasActiveAnimation() {
        long now = System.currentTimeMillis();
        for (int y = 0; y < rows; y++) {
            for (int x = 0; x < columns; x++) {
                if (opened[y][x] && now - openedAt[y][x] < FADE_MS) {
                    return true;
                }
                if (now - mineAt[y][x] < EXPLOSION_MS) {
                    return true;
                }
            }
        }
        return false;
    }

    public void setEffects(List<VisualEffect> effects) {
        this.effects = effects;
        repaint();
    }

    // Удобство для игрока; настоящую проверку делает сервер
    private boolean isRestricted(int x, int y, boolean flag) {
        for (VisualEffect e : effects) {
            if (e.area == null || (flag && e.type.name().equals("FREEZE"))) {
                continue;
            }
            if (x >= e.area.getX() && x < e.area.getX() + e.area.getWidth()
                    && y >= e.area.getY() && y < e.area.getY() + e.area.getHeight()) {
                return true;
            }
        }
        return false;
    }
}