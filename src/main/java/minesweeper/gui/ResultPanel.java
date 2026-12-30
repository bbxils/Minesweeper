package minesweeper.gui;

import javax.swing.BorderFactory;
import javax.swing.JLabel;
import javax.swing.JPanel;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;

public class ResultPanel extends JPanel {
    private final JLabel titleLabel = Theme.label(" ", Theme.TITLE, Theme.ACCENT);
    private final JLabel winnerLabel = Theme.label(" ", Theme.HEADER, Theme.TEXT);
    private final JLabel loserLabel = Theme.label(" ", Theme.HEADER, Theme.TEXT);
    private final JLabel reasonLabel = Theme.label(" ", Theme.BODY, Theme.TEXT_MUTED);

    public ResultPanel(Runnable onBackToMenu) {
        setBackground(Theme.BACKGROUND);
        setLayout(new GridBagLayout());

        JPanel card = new JPanel(new GridBagLayout());
        card.setBackground(Theme.PANEL);
        card.setBorder(BorderFactory.createEmptyBorder(30, 60, 30, 60));

        GridBagConstraints gbc = new GridBagConstraints();
        gbc.gridx = 0;
        gbc.gridy = 0;
        gbc.weightx = 1;
        gbc.fill = GridBagConstraints.HORIZONTAL;
        gbc.insets = new Insets(6, 0, 6, 0);

        for (JLabel label : new JLabel[]{titleLabel, winnerLabel, loserLabel, reasonLabel}) {
            label.setHorizontalAlignment(JLabel.CENTER);
            card.add(label, gbc);
            gbc.gridy++;
        }

        RoundedButton back = new RoundedButton("В меню", Theme.ACCENT, Theme.ACCENT_HOVER);
        back.addActionListener(e -> onBackToMenu.run());
        gbc.insets = new Insets(24, 0, 0, 0);
        card.add(back, gbc);

        add(card);
    }

    public void showResult(boolean won, String winner, String loser, String reason) {
        titleLabel.setText(won ? "Победа!" : "Поражение");
        titleLabel.setForeground(won ? Theme.SUCCESS : Theme.DANGER);
        winnerLabel.setText("Победитель: " + winner);
        loserLabel.setText("Проигравший: " + loser);
        reasonLabel.setText(reason);
    }
}