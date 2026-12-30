package minesweeper.gui;

import minesweeper.protocol.dto.AbilityType;
import minesweeper.protocol.dto.AreaData;

import javax.swing.BorderFactory;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.Timer;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.GridLayout;

public class GamePanel extends JPanel {
    private static final int MAX_CHARGES = 3;
    private static final Color WARNING = new Color(0xFFA726);

    private final GameActions actions;
    private final BoardPanel board = new BoardPanel(16, 16);
    private final ProgressPanel myProgress = new ProgressPanel(Theme.ACCENT);
    private final ProgressPanel opponentProgress = new ProgressPanel(Theme.DANGER);
    private final ChargesIndicator charges = new ChargesIndicator(MAX_CHARGES);
    private final JLabel chargesLabel =
            Theme.label("Заряды: 0 / " + MAX_CHARGES, Theme.HEADER, Theme.TEXT);
    private final JLabel streakLabel =
            Theme.label("Серия: 0", Theme.BODY, Theme.TEXT_MUTED);
    private final AbilityPanel abilities = new AbilityPanel(this::onAbilityClicked);
    private final ChatPanel chat;
    private final JLabel connectionLabel = new JLabel();
    private final JLabel bannerLabel = new JLabel(" ", JLabel.CENTER);
    private final Timer reconnectTimer;
    private final Timer stunTimer;

    private AbilityInfo aiming;
    private boolean paused;
    private String pauseText = "";
    private int reconnectLeft = -1;
    private int stunLeft;

    private final EffectTracker effects = new EffectTracker(this::refreshState);
    private final JLabel effectsLabel = Theme.label(" ", Theme.BODY, Theme.TEXT);

    public GamePanel(GameActions actions) {
        this.actions = actions;
        setBackground(Theme.BACKGROUND);
        setLayout(new BorderLayout(12, 12));
        setBorder(BorderFactory.createEmptyBorder(12, 12, 12, 12));

        chat = new ChatPanel(actions::onSendChat);

        add(buildTop(), BorderLayout.NORTH);
        add(board, BorderLayout.CENTER);
        add(buildSide(), BorderLayout.EAST);

        board.setBoardListener(new BoardListener() {
            @Override
            public void onOpenRequested(int x, int y) {
                actions.onOpenCell(x, y);
            }

            @Override
            public void onFlagRequested(int x, int y, boolean flagged) {
                actions.onPlaceFlag(x, y, flagged);
            }
        });

        reconnectTimer = new Timer(1000, e -> tickReconnect());
        stunTimer = new Timer(1000, e -> tickStun());
        setConnectionStatus(true, "Подключено");
    }

    private JPanel buildTop() {
        JPanel top = new JPanel(new BorderLayout(0, 8));
        top.setOpaque(false);

        JPanel bars = new JPanel(new GridLayout(1, 2, 12, 0));
        bars.setOpaque(false);
        bars.add(myProgress);
        bars.add(opponentProgress);
        top.add(bars, BorderLayout.NORTH);

        bannerLabel.setOpaque(true);
        bannerLabel.setForeground(Theme.BACKGROUND);
        bannerLabel.setFont(Theme.HEADER);
        bannerLabel.setBorder(BorderFactory.createEmptyBorder(8, 12, 8, 12));
        bannerLabel.setVisible(false);
        top.add(bannerLabel, BorderLayout.CENTER);

        connectionLabel.setFont(Theme.BODY);
        JPanel status = new JPanel(new BorderLayout(20, 0));
        status.setOpaque(false);
        status.add(connectionLabel, BorderLayout.WEST);
        status.add(effectsLabel, BorderLayout.CENTER);
        top.add(status, BorderLayout.SOUTH);
        return top;
    }

    private JPanel buildSide() {
        JPanel side = new JPanel(new BorderLayout(0, 12));
        side.setOpaque(false);
        side.setPreferredSize(new Dimension(300, 0));

        JPanel chargesBox = new JPanel(new BorderLayout(0, 4));
        chargesBox.setBackground(Theme.PANEL);
        chargesBox.setBorder(BorderFactory.createEmptyBorder(10, 14, 10, 14));
        chargesLabel.setHorizontalAlignment(JLabel.CENTER);
        JPanel chargeInfo = new JPanel(new GridLayout(2, 1, 0, 3));
        chargeInfo.setOpaque(false);
        chargeInfo.add(chargesLabel);
        chargeInfo.add(streakLabel);
        chargesBox.add(chargeInfo, BorderLayout.NORTH);
        chargesBox.add(charges, BorderLayout.CENTER);

        JPanel upper = new JPanel(new BorderLayout(0, 12));
        upper.setOpaque(false);
        upper.add(chargesBox, BorderLayout.NORTH);
        upper.add(abilities, BorderLayout.CENTER);

        side.add(upper, BorderLayout.NORTH);
        side.add(chat, BorderLayout.CENTER);
        return side;
    }

    // Способности

    private void onAbilityClicked(AbilityInfo info) {
        boolean sameAgain = info == aiming;
        board.cancelTargeting();
        if (sameAgain) {
            return;   // повторное нажатие отменяет выбор
        }
        if (info.areaSize == 0) {
            actions.onUseAbility(info.type, null);
            return;
        }
        aiming = info;
        abilities.setSelected(info);
        board.startTargeting(info.areaSize, new TargetListener() {
            @Override
            public void onAreaSelected(int x, int y) {
                clearAiming();
                actions.onUseAbility(info.type, new AreaData(x, y, info.areaSize, info.areaSize));
            }

            @Override
            public void onTargetingCancelled() {
                clearAiming();
            }
        });
    }

    private void clearAiming() {
        aiming = null;
        abilities.setSelected(null);
    }

    // Публичный API: вызывается по данным от сервера

    public void startGame(int rows, int columns, int safeCellCount,
                          String myNickname, String opponentNickname) {
        board.cancelTargeting();
        board.resetBoard(rows, columns);
        myProgress.reset(myNickname + " (вы)", safeCellCount);
        opponentProgress.reset(opponentNickname, safeCellCount);
        setCharges(0);
        setStreak(0);
        chat.clear();
        stunTimer.stop();
        stunLeft = 0;
        effects.clear();
        setPaused(false, null);
        setConnectionStatus(true, "Подключено");
    }

    public void showOpenedCell(int x, int y, int adjacentMines) {
        board.showOpenedCell(x, y, adjacentMines);
    }

    public void showMine(int x, int y) {
        showMine(x, y, false);
    }

    public void showMine(int x, int y, boolean animate) {
        board.showMine(x, y, animate);
    }

    public void showMineStun(int seconds) {
        if (seconds <= 0) {
            stunLeft = 0;
            stunTimer.stop();
        } else {
            stunLeft = seconds;
            stunTimer.restart();
        }
        refreshState();
    }

    public void resetForMenu() {
        board.cancelTargeting();
        board.resetBoard(16, 16);
        clearAiming();
        stunTimer.stop();
        stunLeft = 0;
        effects.clear();
        effects.setPaused(false);
        reconnectTimer.stop();
        reconnectLeft = -1;
        paused = false;
        pauseText = "";
        setCharges(0);
        setStreak(0);
        myProgress.reset("Вы", 216);
        opponentProgress.reset("Соперник", 216);
        chat.clear();
        setConnectionStatus(false, "Нет соединения");
        refreshState();
    }

    public void addEffect(String id, AbilityType type, boolean onMe, AreaData area, int seconds) {
        effects.add(new VisualEffect(id, type, onMe, area, seconds));
    }

    public void removeEffect(String id) {
        effects.remove(id);
    }

    private String effectsText() {
        StringBuilder text = new StringBuilder();
        for (VisualEffect e : effects.all()) {
            if (text.length() > 0) {
                text.append("   |   ");
            }
            text.append(e.onMe ? "На вас: " : "На сопернике: ")
                    .append(AbilityInfo.valueOf(e.type.name()).title)
                    .append(String.format(" %.1f с", Math.max(0, e.remainingMs) / 1000.0));
            if (!e.onMe && e.area != null) {
                text.append(" (столбцы ").append(e.area.getX() + 1).append("-")
                        .append(e.area.getX() + e.area.getWidth())
                        .append(", строки ").append(e.area.getY() + 1).append("-")
                        .append(e.area.getY() + e.area.getHeight()).append(")");
            }
        }
        return text.length() == 0 ? " " : text.toString();
    }


    public void setFlag(int x, int y, boolean flagged) {
        board.setFlag(x, y, flagged);
    }

    public void setMyProgress(int openedSafeCount) {
        myProgress.setOpened(openedSafeCount);
    }

    public void setOpponentProgress(int openedSafeCount) {
        opponentProgress.setOpened(openedSafeCount);
    }

    public void setStreak(int streak) {
        streakLabel.setText("Серия: " + Math.max(0, streak));
    }

    public void setCharges(int count) {
        int value = Math.max(0, Math.min(count, MAX_CHARGES));
        charges.setCharges(value);
        chargesLabel.setText("Заряды: " + value + " / " + MAX_CHARGES);
        abilities.setCharges(value);
        if (aiming != null && value < aiming.cost) {
            board.cancelTargeting();
        }
    }

    public void setPaused(boolean paused, String message) {
        reconnectTimer.stop();
        reconnectLeft = -1;
        this.paused = paused;
        effects.setPaused(paused);
        pauseText = message == null ? "" : message;
        refreshState();
    }

    public void startReconnectCountdown(int seconds) {
        reconnectLeft = seconds;
        refreshState();
        reconnectTimer.restart();
    }

    public void setConnectionStatus(boolean connected, String text) {
        connectionLabel.setForeground(connected ? Theme.SUCCESS : Theme.DANGER);
        connectionLabel.setText("● " + text);
    }

    public void addChatMessage(String nickname, String text) {
        chat.addMessage(nickname, text);
    }

    private void tickReconnect() {
        reconnectLeft--;
        if (reconnectLeft <= 0) {
            reconnectLeft = 0;
            reconnectTimer.stop();
        }
        refreshState();
    }

    private void tickStun() {
        if (paused) {
            return;
        }
        stunLeft--;
        if (stunLeft <= 0) {
            stunLeft = 0;
            stunTimer.stop();
        }
        refreshState();
    }

    private void refreshState() {
        boolean stunned = effects.isStunned();
        board.setInputEnabled(!paused && stunLeft == 0 && !stunned);
        board.setDimmed(paused);
        board.setEffects(effects.onMe());
        abilities.setBlocked(paused || stunned);
        if (paused || stunned) {
            board.cancelTargeting();
        }
        effectsLabel.setText(effectsText());

        if (paused) {
            bannerLabel.setBackground(WARNING);
            bannerLabel.setText(reconnectLeft >= 0
                    ? pauseText + " Осталось: " + reconnectLeft + " с"
                    : pauseText);
            bannerLabel.setVisible(true);
        } else if (stunLeft > 0) {
            bannerLabel.setBackground(Theme.DANGER);
            bannerLabel.setText("Мина! Вы оглушены: " + stunLeft + " с");
            bannerLabel.setVisible(true);
        } else {
            bannerLabel.setVisible(false);
        }
    }
}