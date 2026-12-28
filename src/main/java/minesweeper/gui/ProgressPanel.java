package minesweeper.gui;

import javax.swing.BorderFactory;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JProgressBar;
import javax.swing.Timer;
import javax.swing.plaf.basic.BasicProgressBarUI;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.util.Locale;

public class ProgressPanel extends JPanel {
    private static final int BAR_SCALE = 1000;

    private final JLabel nameLabel = Theme.label(" ", Theme.HEADER, Theme.TEXT);
    private final JLabel valueLabel = Theme.label(" ", Theme.BODY, Theme.TEXT_MUTED);
    private final JProgressBar bar = new JProgressBar(0, BAR_SCALE);
    private final Timer timer;

    private int total = 1;
    private double shown;
    private double target;

    public ProgressPanel(Color accent) {
        setLayout(new BorderLayout(0, 6));
        setBackground(Theme.PANEL);
        setBorder(BorderFactory.createEmptyBorder(10, 14, 12, 14));

        JPanel header = new JPanel(new BorderLayout());
        header.setOpaque(false);
        header.add(nameLabel, BorderLayout.WEST);
        header.add(valueLabel, BorderLayout.EAST);

        bar.setUI(new BasicProgressBarUI());
        bar.setForeground(accent);
        bar.setBackground(Theme.PANEL_LIGHT);
        bar.setBorderPainted(false);
        bar.setPreferredSize(new Dimension(100, 14));

        add(header, BorderLayout.NORTH);
        add(bar, BorderLayout.CENTER);

        timer = new Timer(16, e -> step());
    }

    public void reset(String playerName, int totalSafeCells) {
        total = Math.max(1, totalSafeCells);
        nameLabel.setText(playerName);
        shown = 0;
        bar.setValue(0);
        setOpened(0);
    }

    public void setOpened(int opened) {
        target = Math.min(1.0, (double) opened / total);
        valueLabel.setText(String.format(Locale.forLanguageTag("ru"),
                "%d / %d - %.2f%%", opened, total, target * 100));
        if (!timer.isRunning()) {
            timer.start();
        }
    }

    private void step() {
        double diff = target - shown;
        if (Math.abs(diff) < 0.0005) {
            shown = target;
            timer.stop();
        } else {
            shown += diff * 0.15;
        }
        bar.setValue((int) Math.round(shown * BAR_SCALE));
    }
}