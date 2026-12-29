package minesweeper.gui;

import javax.swing.BorderFactory;
import javax.swing.JLabel;
import javax.swing.JTextField;
import java.awt.Color;
import java.awt.Font;

public final class Theme {
    public static final Color BACKGROUND = new Color(0x1E1F26);
    public static final Color PANEL = new Color(0x2A2C36);
    public static final Color PANEL_LIGHT = new Color(0x363948);
    public static final Color ACCENT = new Color(0x4FC3F7);
    public static final Color ACCENT_HOVER = new Color(0x81D4FA);
    public static final Color DANGER = new Color(0xEF5350);
    public static final Color DANGER_HOVER = new Color(0xE57373);
    public static final Color SUCCESS = new Color(0x66BB6A);
    public static final Color TEXT = new Color(0xECEFF4);
    public static final Color TEXT_MUTED = new Color(0x9AA0B4);

    public static final Font TITLE = new Font("SansSerif", Font.BOLD, 48);
    public static final Font HEADER = new Font("SansSerif", Font.BOLD, 20);
    public static final Font BODY = new Font("SansSerif", Font.PLAIN, 15);
    public static final Font BUTTON = new Font("SansSerif", Font.BOLD, 15);

    private Theme() {
    }

    public static void styleField(JTextField field) {
        field.setBackground(PANEL_LIGHT);
        field.setForeground(TEXT);
        field.setCaretColor(TEXT);
        field.setFont(BODY);
        field.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(PANEL_LIGHT.brighter(), 1),
                BorderFactory.createEmptyBorder(8, 10, 8, 10)));
    }

    public static JLabel label(String text, Font font, Color color) {
        JLabel label = new JLabel(text);
        label.setFont(font);
        label.setForeground(color);
        return label;
    }
}