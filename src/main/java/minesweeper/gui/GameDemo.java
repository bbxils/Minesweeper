package minesweeper.gui;

import minesweeper.protocol.dto.AbilityType;
import minesweeper.protocol.dto.AreaData;

import javax.swing.JButton;
import javax.swing.JFrame;
import javax.swing.JPanel;
import javax.swing.SwingUtilities;
import javax.swing.Timer;
import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.Random;

public class GameDemo implements GameActions {
    private static final int ROWS = 16;
    private static final int COLS = 16;
    private static final int MINES = 40;
    private static final int SAFE = ROWS * COLS - MINES;

    private final boolean[][] mine = new boolean[ROWS][COLS];
    private final boolean[][] opened = new boolean[ROWS][COLS];
    private final Random random = new Random();
    private final GamePanel panel = new GamePanel(this);

    private int myOpened;
    private int opponentOpened;
    private int streak;
    private int charges;
    private boolean connected = true;

    private String lastEffectId = "";

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> new GameDemo().start());
    }

    private void start() {
        int placed = 0;
        while (placed < MINES) {
            int x = random.nextInt(COLS);
            int y = random.nextInt(ROWS);
            if (!mine[y][x]) {
                mine[y][x] = true;
                placed++;
            }
        }
        panel.startGame(ROWS, COLS, SAFE, "Вы", "Соперник");

        JFrame frame = new JFrame("GameDemo");
        frame.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        frame.add(panel, BorderLayout.CENTER);
        frame.add(buildTestButtons(), BorderLayout.SOUTH);
        frame.setSize(1200, 800);
        frame.setLocationRelativeTo(null);
        frame.setVisible(true);

        // Имитация соперника
        new Timer(1500, e -> {
            opponentOpened = Math.min(SAFE, opponentOpened + 1 + random.nextInt(4));
            panel.setOpponentProgress(opponentOpened);
        }).start();
    }

    @Override
    public void onUseAbility(AbilityType type, AreaData target) {
        charges -= AbilityInfo.valueOf(type.name()).cost;
        panel.setCharges(charges);
        int seconds = switch (type) {
            case FOG, FREEZE -> 5;
            case STUN -> 3;
            case BLOCK -> 2;
            case COUNTER -> 0;
        };
        if (type == AbilityType.COUNTER) {
            panel.removeEffect(lastEffectId);
            return;
        }
        String id = "demo-" + type;
        if (type != AbilityType.STUN) {
            lastEffectId = id;
        }
        panel.addEffect(id, type, true, target, seconds);
    }

    private JPanel buildTestButtons() {
        JPanel bar = new JPanel(new FlowLayout(FlowLayout.CENTER));

        JButton pause = new JButton("Пауза");
        pause.addActionListener(e -> {
            panel.setPaused(true, "Соперник отключился. Матч на паузе.");
            panel.startReconnectCountdown(30);
        });

        JButton resume = new JButton("Продолжить");
        resume.addActionListener(e -> panel.setPaused(false, null));

        JButton link = new JButton("Связь вкл/выкл");
        link.addActionListener(e -> {
            connected = !connected;
            panel.setConnectionStatus(connected, connected ? "Подключено" : "Соединение потеряно");
        });

        bar.add(pause);
        bar.add(resume);
        bar.add(link);
        return bar;
    }

    @Override
    public void onOpenCell(int x, int y) {
        if (opened[y][x]) {
            return;
        }
        if (mine[y][x]) {
            streak = 0;
            System.out.println("Мина: оглушение обработает сервер");
            return;
        }
        openArea(x, y);
        panel.setMyProgress(myOpened);
        panel.setCharges(charges);
    }

    @Override
    public void onPlaceFlag(int x, int y, boolean flagged) {
        panel.setFlag(x, y, flagged);
    }

    @Override
    public void onSendChat(String text) {
        panel.addChatMessage("Вы", text);
        Timer reply = new Timer(800, e -> panel.addChatMessage("Соперник", "Принято: " + text));
        reply.setRepeats(false);
        reply.start();
    }

    private int countMines(int x, int y) {
        int count = 0;
        for (int dy = -1; dy <= 1; dy++) {
            for (int dx = -1; dx <= 1; dx++) {
                int nx = x + dx;
                int ny = y + dy;
                if ((dx != 0 || dy != 0) && nx >= 0 && nx < COLS && ny >= 0 && ny < ROWS && mine[ny][nx]) {
                    count++;
                }
            }
        }
        return count;
    }

    private void openArea(int startX, int startY) {
        boolean[][] seen = new boolean[ROWS][COLS];
        Deque<int[]> queue = new ArrayDeque<>();
        queue.add(new int[]{startX, startY});
        seen[startY][startX] = true;

        while (!queue.isEmpty()) {
            int[] c = queue.poll();
            int n = countMines(c[0], c[1]);
            opened[c[1]][c[0]] = true;
            myOpened++;
            streak++;
            if (streak % 5 == 0 && charges < 3) {
                charges++;
            }
            panel.showOpenedCell(c[0], c[1], n);

            if (n == 0) {
                for (int dy = -1; dy <= 1; dy++) {
                    for (int dx = -1; dx <= 1; dx++) {
                        int nx = c[0] + dx;
                        int ny = c[1] + dy;
                        if (nx >= 0 && nx < COLS && ny >= 0 && ny < ROWS
                                && !seen[ny][nx] && !mine[ny][nx] && !opened[ny][nx]) {
                            seen[ny][nx] = true;
                            queue.add(new int[]{nx, ny});
                        }
                    }
                }
            }
        }
    }
}