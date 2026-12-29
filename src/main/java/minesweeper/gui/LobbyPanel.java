package minesweeper.gui;

import javax.swing.BorderFactory;
import javax.swing.JLabel;
import javax.swing.JPanel;
import java.awt.Font;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.awt.Toolkit;
import java.awt.datatransfer.StringSelection;
import java.util.List;

public class LobbyPanel extends JPanel {
    public static class PlayerInfo {
        private final String nickname;
        private final boolean ready;

        public PlayerInfo(String nickname, boolean ready) {
            this.nickname = nickname;
            this.ready = ready;
        }
    }

    private final LobbyActions actions;
    private final JLabel codeLabel =
            Theme.label("----", new Font("Monospaced", Font.BOLD, 56), Theme.ACCENT);
    private final JLabel[] slotLabels = new JLabel[2];
    private final JLabel statusLabel = Theme.label(" ", Theme.BODY, Theme.TEXT_MUTED);

    private final RoundedButton copyButton =
            new RoundedButton("Копировать код", Theme.PANEL_LIGHT, Theme.PANEL_LIGHT.brighter());
    private final RoundedButton readyButton =
            new RoundedButton("Готов", Theme.SUCCESS, Theme.SUCCESS.brighter());
    private final RoundedButton leaveButton =
            new RoundedButton("Выйти из комнаты", Theme.DANGER, Theme.DANGER_HOVER);

    private boolean ready;

    public LobbyPanel(LobbyActions actions) {
        this.actions = actions;
        setBackground(Theme.BACKGROUND);
        setLayout(new GridBagLayout());
        copyButton.setForeground(Theme.TEXT);

        JPanel card = new JPanel(new GridBagLayout());
        card.setBackground(Theme.PANEL);
        card.setBorder(BorderFactory.createEmptyBorder(30, 50, 30, 50));

        GridBagConstraints gbc = new GridBagConstraints();
        gbc.gridx = 0;
        gbc.gridy = 0;
        gbc.weightx = 1;
        gbc.fill = GridBagConstraints.HORIZONTAL;
        gbc.insets = new Insets(4, 0, 4, 0);

        JLabel caption = Theme.label("Код комнаты", Theme.HEADER, Theme.TEXT_MUTED);
        caption.setHorizontalAlignment(JLabel.CENTER);
        card.add(caption, gbc);

        codeLabel.setHorizontalAlignment(JLabel.CENTER);
        gbc.gridy++;
        card.add(codeLabel, gbc);

        gbc.gridy++;
        card.add(copyButton, gbc);

        for (int i = 0; i < 2; i++) {
            slotLabels[i] = Theme.label(" ", Theme.HEADER, Theme.TEXT);
            slotLabels[i].setHorizontalAlignment(JLabel.CENTER);
            gbc.gridy++;
            gbc.insets = new Insets(i == 0 ? 24 : 4, 0, 4, 0);
            card.add(slotLabels[i], gbc);
        }

        statusLabel.setHorizontalAlignment(JLabel.CENTER);
        gbc.gridy++;
        gbc.insets = new Insets(12, 0, 12, 0);
        card.add(statusLabel, gbc);

        gbc.gridy++;
        gbc.insets = new Insets(4, 0, 4, 0);
        card.add(readyButton, gbc);

        gbc.gridy++;
        card.add(leaveButton, gbc);

        add(card);

        copyButton.addActionListener(e -> Toolkit.getDefaultToolkit().getSystemClipboard()
                .setContents(new StringSelection(codeLabel.getText()), null));

        readyButton.addActionListener(e -> {
            ready = !ready;
            readyButton.setText(ready ? "Не готов" : "Готов");
            actions.onReadyChanged(ready);
        });

        leaveButton.addActionListener(e -> actions.onLeaveRoom());

        setPlayers(List.of());
    }

    public void setRoomCode(String code) {
        codeLabel.setText(code);
    }

    public void setPlayers(List<PlayerInfo> players) {
        for (int i = 0; i < 2; i++) {
            if (i < players.size()) {
                PlayerInfo p = players.get(i);
                slotLabels[i].setText("● " + p.nickname + (p.ready ? "  (готов)" : "  (не готов)"));
                slotLabels[i].setForeground(p.ready ? Theme.SUCCESS : Theme.TEXT);
            } else {
                slotLabels[i].setText("○ Ожидание игрока...");
                slotLabels[i].setForeground(Theme.TEXT_MUTED);
            }
        }
        boolean full = players.size() == 2;
        readyButton.setEnabled(full);
        statusLabel.setText(full
                ? "Нажмите «Готов», когда будете готовы"
                : "Ожидание второго игрока...");
    }

    public void resetState() {
        ready = false;
        readyButton.setText("Готов");
        setRoomCode("----");
        setPlayers(List.of());
    }

    public void setMyReady(boolean value) {
        ready = value;
        readyButton.setText(ready ? "Не готов" : "Готов");
    }
}