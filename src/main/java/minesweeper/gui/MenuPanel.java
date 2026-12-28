package minesweeper.gui;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JTextField;
import java.awt.Color;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;

public class MenuPanel extends JPanel {
    private final MenuActions actions;

    private final JTextField serverField = new JTextField("localhost:5555");
    private final JTextField nicknameField = new JTextField();
    private final JTextField roomCodeField = new JTextField();
    private final JLabel statusLabel = new JLabel();
    private final JLabel messageLabel = new JLabel(" ");

    private final JButton createButton =
            new RoundedButton("Создать комнату", Theme.ACCENT, Theme.ACCENT_HOVER);
    private final JButton joinButton =
            new RoundedButton("Подключиться", Theme.ACCENT, Theme.ACCENT_HOVER);
    private final JButton exitButton =
            new RoundedButton("Выход", Theme.DANGER, Theme.DANGER_HOVER);

    public MenuPanel(MenuActions actions) {
        this.actions = actions;
        setBackground(Theme.BACKGROUND);
        setLayout(new GridBagLayout());
        buildUi();
        setConnectionStatus(false, "Нет соединения");
        initListeners();
    }

    private void buildUi() {
        JPanel card = new JPanel(new GridBagLayout());
        card.setBackground(Theme.PANEL);
        card.setBorder(BorderFactory.createEmptyBorder(30, 40, 30, 40));

        GridBagConstraints gbc = new GridBagConstraints();
        gbc.gridx = 0;
        gbc.gridy = 0;
        gbc.weightx = 1;
        gbc.fill = GridBagConstraints.HORIZONTAL;
        gbc.insets = new Insets(4, 0, 4, 0);

        JLabel title = Theme.label("Minesweeper", Theme.TITLE, Theme.ACCENT);
        title.setHorizontalAlignment(JLabel.CENTER);
        card.add(title, gbc);

        statusLabel.setFont(Theme.BODY);
        statusLabel.setHorizontalAlignment(JLabel.CENTER);
        gbc.gridy++;
        gbc.insets = new Insets(0, 0, 16, 0);
        card.add(statusLabel, gbc);

        gbc.insets = new Insets(4, 0, 4, 0);
        addField(card, gbc, "Адрес сервера", serverField);
        addField(card, gbc, "Никнейм", nicknameField);

        gbc.gridy++;
        gbc.insets = new Insets(16, 0, 4, 0);
        card.add(createButton, gbc);

        addField(card, gbc, "Код комнаты", roomCodeField);

        gbc.gridy++;
        gbc.insets = new Insets(4, 0, 4, 0);
        card.add(joinButton, gbc);

        gbc.gridy++;
        card.add(exitButton, gbc);

        messageLabel.setFont(Theme.BODY);
        messageLabel.setForeground(Theme.DANGER);
        messageLabel.setHorizontalAlignment(JLabel.CENTER);
        gbc.gridy++;
        gbc.insets = new Insets(12, 0, 0, 0);
        card.add(messageLabel, gbc);

        add(card);
    }

    private void addField(JPanel card, GridBagConstraints gbc, String caption, JTextField field) {
        Theme.styleField(field);
        gbc.gridy++;
        gbc.insets = new Insets(8, 0, 2, 0);
        card.add(Theme.label(caption, Theme.BODY, Theme.TEXT_MUTED), gbc);
        gbc.gridy++;
        gbc.insets = new Insets(0, 0, 4, 0);
        card.add(field, gbc);
    }

    private void initListeners() {
        createButton.addActionListener(e -> {
            String nickname = readNickname();
            if (nickname != null) {
                actions.onCreateRoom(serverField.getText().trim(), nickname);
            }
        });

        joinButton.addActionListener(e -> {
            String nickname = readNickname();
            if (nickname == null) {
                return;
            }
            String code = roomCodeField.getText().trim().toUpperCase();
            if (code.isEmpty()) {
                showMessage("Введите код комнаты");
                return;
            }
            actions.onJoinRoom(serverField.getText().trim(), nickname, code);
        });

        exitButton.addActionListener(e -> actions.onExit());
    }

    private String readNickname() {
        String nickname = nicknameField.getText().trim();
        if (nickname.isEmpty() || nickname.length() > 16) {
            showMessage("Введите никнейм (от 1 до 16 символов)");
            return null;
        }
        showMessage(" ");
        return nickname;
    }

    public void showMessage(String text) {
        messageLabel.setText(text);
    }

    public void setConnectionStatus(boolean connected, String text) {
        Color color = connected ? Theme.SUCCESS : Theme.DANGER;
        statusLabel.setForeground(color);
        statusLabel.setText("● " + text);
    }

    public void setBusy(boolean busy) {
        createButton.setEnabled(!busy);
        joinButton.setEnabled(!busy);
    }
}