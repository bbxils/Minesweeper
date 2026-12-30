package minesweeper;

import minesweeper.gui.AppController;
import minesweeper.gui.MainFrame;

import javax.swing.SwingUtilities;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;

public class Main {
    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> {
            AppController controller = new AppController();
            MainFrame frame = new MainFrame(controller, controller, controller);
            controller.attach(frame);
            frame.addWindowListener(new WindowAdapter() {
                @Override
                public void windowClosing(WindowEvent e) {
                    controller.shutdown();
                }
            });
            frame.setVisible(true);
        });
    }
}