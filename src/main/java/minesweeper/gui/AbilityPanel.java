package minesweeper.gui;

import javax.swing.BorderFactory;
import javax.swing.JPanel;
import java.awt.Dimension;
import java.awt.GridLayout;
import java.util.EnumMap;
import java.util.Map;
import java.util.function.Consumer;

public class AbilityPanel extends JPanel {
    private final Map<AbilityInfo, RoundedButton> buttons = new EnumMap<>(AbilityInfo.class);
    private int charges;
    private boolean blocked;

    public AbilityPanel(Consumer<AbilityInfo> onClick) {
        setLayout(new GridLayout(0, 1, 0, 6));
        setBackground(Theme.PANEL);
        setBorder(BorderFactory.createEmptyBorder(10, 14, 10, 14));
        add(Theme.label("Способности", Theme.HEADER, Theme.TEXT));

        for (AbilityInfo info : AbilityInfo.values()) {
            RoundedButton button = new RoundedButton(
                    info.title + " (" + info.cost + ")", Theme.ACCENT, Theme.ACCENT_HOVER);
            button.setPreferredSize(new Dimension(260, 32));
            button.setToolTipText(info.description);
            button.addActionListener(e -> onClick.accept(info));
            buttons.put(info, button);
            add(button);
        }
        add(Theme.label("Правый клик по полю - отмена", Theme.BODY, Theme.TEXT_MUTED));
        update();
    }

    public void setCharges(int charges) {
        this.charges = charges;
        update();
    }

    public void setBlocked(boolean blocked) {
        this.blocked = blocked;
        update();
    }

    /** Подсвечивает способность, для которой сейчас выбирается цель (null - никакую). */
    public void setSelected(AbilityInfo selected) {
        buttons.forEach((info, button) -> button.setSelected(info == selected));
    }

    private void update() {
        buttons.forEach((info, button) -> button.setEnabled(!blocked && charges >= info.cost));
    }
}