package minesweeper;

import com.google.gson.JsonObject;

import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.SwingConstants;
import javax.swing.SwingUtilities;

public class Main {
    public static void main(String[] args) {
        JsonObject test = new JsonObject();
        test.addProperty("type", "PING");
        System.out.println(test);

        SwingUtilities.invokeLater(() -> {
            JFrame frame = new JFrame("MineRush");
            frame.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
            frame.add(new JLabel("MineRush: проект запущен", SwingConstants.CENTER));
            frame.setSize(400, 200);
            frame.setLocationRelativeTo(null);
            frame.setVisible(true);
        });
    }
}