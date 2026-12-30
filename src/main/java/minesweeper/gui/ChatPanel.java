package minesweeper.gui;

import javax.swing.BorderFactory;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import java.awt.BorderLayout;
import java.awt.Dimension;
import java.awt.event.ActionListener;
import java.util.function.Consumer;

public class ChatPanel extends JPanel {
    private final JTextArea history = new JTextArea();
    private final JTextField input = new JTextField();

    public ChatPanel(Consumer<String> sender) {
        setLayout(new BorderLayout(0, 8));
        setBackground(Theme.PANEL);
        setBorder(BorderFactory.createEmptyBorder(10, 14, 12, 14));

        add(Theme.label("Чат", Theme.HEADER, Theme.TEXT), BorderLayout.NORTH);

        history.setEditable(false);
        history.setLineWrap(true);
        history.setWrapStyleWord(true);
        history.setBackground(Theme.PANEL_LIGHT);
        history.setForeground(Theme.TEXT);
        history.setFont(Theme.BODY);
        history.setBorder(BorderFactory.createEmptyBorder(8, 8, 8, 8));
        JScrollPane scroll = new JScrollPane(history);
        scroll.setBorder(BorderFactory.createEmptyBorder());
        add(scroll, BorderLayout.CENTER);

        Theme.styleField(input);
        RoundedButton sendButton = new RoundedButton("Отправить", Theme.ACCENT, Theme.ACCENT_HOVER);
        sendButton.setMargin(new java.awt.Insets(0, 0, 0, 0));
        sendButton.setPreferredSize(new Dimension(130, 36));

        JPanel bottom = new JPanel(new BorderLayout(8, 0));
        bottom.setOpaque(false);
        bottom.add(input, BorderLayout.CENTER);
        bottom.add(sendButton, BorderLayout.EAST);
        add(bottom, BorderLayout.SOUTH);

        ActionListener send = e -> {
            String text = input.getText().trim();
            if (!text.isEmpty()) {
                sender.accept(text);
                input.setText("");
            }
        };
        input.addActionListener(send);
        sendButton.addActionListener(send);
    }

    public void addMessage(String nickname, String text) {
        history.append(nickname + ": " + text + "\n");
        history.setCaretPosition(history.getDocument().getLength());
    }

    public void clear() {
        history.setText("");
    }
}