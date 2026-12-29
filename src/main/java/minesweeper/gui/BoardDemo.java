package minesweeper.gui;

import javax.swing.JFrame;
import javax.swing.SwingUtilities;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.Random;

public class BoardDemo {
    private static final int ROWS = 16;
    private static final int COLS = 16;
    private static final int MINES = 40;

    public static void main(String[] args) {
        boolean[][] mine = new boolean[ROWS][COLS];
        Random random = new Random();
        int placed = 0;
        while (placed < MINES) {
            int x = random.nextInt(COLS);
            int y = random.nextInt(ROWS);
            if (!mine[y][x]) {
                mine[y][x] = true;
                placed++;
            }
        }

        SwingUtilities.invokeLater(() -> {
            BoardPanel board = new BoardPanel(ROWS, COLS);
            board.setBoardListener(new BoardListener() {
                @Override
                public void onOpenRequested(int x, int y) {
                    if (mine[y][x]) {
                        System.out.println("Мина: это обработает сервер");
                        return;
                    }
                    openArea(board, mine, x, y);
                }

                @Override
                public void onFlagRequested(int x, int y, boolean flagged) {
                    board.setFlag(x, y, flagged);
                }
            });

            JFrame frame = new JFrame("BoardDemo");
            frame.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
            frame.add(board);
            frame.setSize(700, 720);
            frame.setLocationRelativeTo(null);
            frame.setVisible(true);
        });
    }

    private static int countMines(boolean[][] mine, int x, int y) {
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

    private static void openArea(BoardPanel board, boolean[][] mine, int startX, int startY) {
        boolean[][] seen = new boolean[ROWS][COLS];
        Deque<int[]> queue = new ArrayDeque<>();
        queue.add(new int[]{startX, startY});
        seen[startY][startX] = true;

        while (!queue.isEmpty()) {
            int[] c = queue.poll();
            int n = countMines(mine, c[0], c[1]);
            board.showOpenedCell(c[0], c[1], n);
            if (n == 0) {
                for (int dy = -1; dy <= 1; dy++) {
                    for (int dx = -1; dx <= 1; dx++) {
                        int nx = c[0] + dx;
                        int ny = c[1] + dy;
                        if (nx >= 0 && nx < COLS && ny >= 0 && ny < ROWS && !seen[ny][nx] && !mine[ny][nx]) {
                            seen[ny][nx] = true;
                            queue.add(new int[]{nx, ny});
                        }
                    }
                }
            }
        }
    }
}