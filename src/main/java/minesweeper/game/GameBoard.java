package minesweeper.game;
import java.util.*;

/** Общее минное поле. Клиенту никогда не передаётся. */
public class GameBoard {
    public static final int SIZE = 16, MINES = 40, SAFE = SIZE * SIZE - MINES;
    private final boolean[] mines = new boolean[SIZE * SIZE];

    public GameBoard(Random random) {
        List<Integer> cells = new ArrayList<>();
        for (int i = 0; i < SIZE * SIZE; i++) cells.add(i);
        Collections.shuffle(cells, random);
        for (int i = 0; i < MINES; i++) mines[cells.get(i)] = true;
    }

    public static boolean inside(int x, int y) {
        return x >= 0 && y >= 0 && x < SIZE && y < SIZE;
    }

    public boolean isMine(int x, int y) {
        return mines[y * SIZE + x];
    }

    public static List<int[]> neighbours(int x, int y) {
        List<int[]> r = new ArrayList<>();
        for (int dy = -1; dy <= 1; dy++)
            for (int dx = -1; dx <= 1; dx++)
                if ((dx != 0 || dy != 0) && inside(x + dx, y + dy)) r.add(new int[]{x + dx, y + dy});
        return r;
    }

    public int adjacentMines(int x, int y) {
        int count = 0;
        for (int[] n : neighbours(x, y)) if (isMine(n[0], n[1])) count++;
        return count;
    }
}
